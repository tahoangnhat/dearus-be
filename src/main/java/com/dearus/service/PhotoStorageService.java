package com.dearus.service;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.channels.Channels;
import java.nio.file.*;
import java.util.Iterator;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PhotoStorageService {
    private final ObjectProvider<Storage> cloudStorage;
    @Value("${app.storage.provider:local}") private String provider;
    @Value("${app.storage.location:./data/uploads}") private String location;
    @Value("${app.storage.bucket:}") private String bucket;
    @Value("${app.storage.max-upload-bytes:15728640}") private long maxUploadBytes;
    @Value("${app.storage.max-image-edge:2000}") private int maxImageEdge;
    @Value("${app.storage.thumbnail-edge:480}") private int thumbnailEdge;

    public StoredImage store(MultipartFile upload) {
        if (upload.isEmpty()) throw ApiException.badRequest("empty_image", "Tệp ảnh đang trống.");
        if (upload.getSize() > maxUploadBytes) throw ApiException.badRequest("image_too_large", "Mỗi ảnh được tải lên tối đa 15 MB.");
        try (InputStream input = upload.getInputStream(); ImageInputStream imageInput = ImageIO.createImageInputStream(input)) {
            if (imageInput == null) throw ApiException.badRequest("invalid_image", "Tệp không phải ảnh được hỗ trợ.");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) throw ApiException.badRequest("invalid_image", "Chỉ hỗ trợ ảnh JPEG và PNG.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > 60_000_000L)
                    throw ApiException.badRequest("image_dimensions", "Kích thước ảnh vượt quá giới hạn xử lý.");
                BufferedImage source = reader.read(0);
                BufferedImage main = resize(source, maxImageEdge);
                BufferedImage thumbnail = resize(source, thumbnailEdge);
                String id = UUID.randomUUID().toString();
                String mainKey = id + ".jpg", thumbKey = id + "-thumb.jpg";
                byte[] mainBytes = encodeJpeg(main);
                byte[] thumbnailBytes = encodeJpeg(thumbnail);
                save(mainKey, mainBytes);
                save(thumbKey, thumbnailBytes);
                return new StoredImage(mainKey, thumbKey, main.getWidth(), main.getHeight(), mainBytes.length);
            } finally { reader.dispose(); }
        } catch (ApiException exception) { throw exception; }
        catch (IOException exception) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "invalid_image", "Không thể đọc ảnh này. Hãy thử tệp JPEG hoặc PNG.");
        }
    }
    public Path resolve(String key) {
        validateKey(key);
        Path root = root().normalize(), target = path(key).normalize();
        if (!target.startsWith(root)) throw ApiException.notFound("Ảnh không tồn tại.");
        return target;
    }
    public Resource resource(String key) {
        validateKey(key);
        if (!isGcs()) return new FileSystemResource(resolve(key));
        Storage storage = cloudStorage();
        BlobId id = BlobId.of(bucket, key);
        Blob blob = storage.get(id);
        if (blob == null) throw ApiException.notFound("Ảnh không tồn tại.");
        return new InputStreamResource(Channels.newInputStream(storage.reader(id))) {
            @Override public long contentLength() { return blob.getSize(); }
            @Override public String getFilename() { return key; }
        };
    }
    public void delete(com.dearus.domain.Photo photo) {
        try {
            if (isGcs()) {
                Storage storage = cloudStorage();
                storage.delete(BlobId.of(bucket, photo.getStorageKey()));
                storage.delete(BlobId.of(bucket, photo.getThumbnailKey()));
            } else {
                Files.deleteIfExists(resolve(photo.getStorageKey()));
                Files.deleteIfExists(resolve(photo.getThumbnailKey()));
            }
        }
        catch (IOException e) { throw new IllegalStateException("Unable to remove photo files", e); }
    }
    private void save(String key, byte[] bytes) throws IOException {
        if (isGcs()) {
            BlobInfo blob = BlobInfo.newBuilder(BlobId.of(bucket, key)).setContentType("image/jpeg").build();
            cloudStorage().create(blob, bytes);
        } else {
            Path output = path(key);
            Files.createDirectories(output.getParent());
            Files.write(output, bytes, StandardOpenOption.CREATE_NEW);
        }
    }
    private void validateKey(String key) {
        if (key == null || !key.matches("[a-f0-9-]{36}(-thumb)?\\.jpg")) throw ApiException.notFound("Ảnh không tồn tại.");
    }
    private boolean isGcs() {
        if ("gcs".equalsIgnoreCase(provider)) return true;
        if (!"local".equalsIgnoreCase(provider)) throw new IllegalStateException("STORAGE_PROVIDER must be 'local' or 'gcs'.");
        return false;
    }
    private Storage cloudStorage() {
        if (bucket == null || bucket.isBlank()) throw new IllegalStateException("GCS_BUCKET must be set when STORAGE_PROVIDER=gcs.");
        Storage storage = cloudStorage.getIfAvailable();
        if (storage == null) throw new IllegalStateException("Google Cloud Storage client is not configured.");
        return storage;
    }
    private Path root() {
        Path root = Path.of(location).toAbsolutePath().normalize();
        try { Files.createDirectories(root); } catch (IOException e) { throw new IllegalStateException("Unable to create upload directory", e); }
        return root;
    }
    private Path path(String key) { return root().resolve(key); }
    private BufferedImage resize(BufferedImage source, int edge) {
        double scale = Math.min(1d, (double) edge / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = output.createGraphics();
        g.setColor(Color.WHITE); g.fillRect(0, 0, width, height);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(source, 0, 0, width, height, null); g.dispose();
        return output;
    }
    private byte[] encodeJpeg(BufferedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) throw new IOException("JPEG writer unavailable");
        ImageWriter writer = writers.next();
        try (ImageOutputStream imageOutput = ImageIO.createImageOutputStream(output)) {
            writer.setOutput(imageOutput);
            ImageWriteParam params = writer.getDefaultWriteParam();
            if (params.canWriteCompressed()) { params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); params.setCompressionQuality(.84f); }
            writer.write(null, new IIOImage(image, null, null), params);
            imageOutput.flush();
        } finally { writer.dispose(); image.flush(); }
        return output.toByteArray();
    }
    public record StoredImage(String storageKey, String thumbnailKey, int width, int height, long byteSize) { }
}

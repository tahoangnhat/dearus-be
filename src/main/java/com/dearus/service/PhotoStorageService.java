package com.dearus.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Iterator;
import java.util.UUID;

@Service
public class PhotoStorageService {
    @Value("${app.storage.location:./data/uploads}") private String location;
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
                writeJpeg(main, path(mainKey));
                writeJpeg(thumbnail, path(thumbKey));
                return new StoredImage(mainKey, thumbKey, main.getWidth(), main.getHeight(), Files.size(path(mainKey)));
            } finally { reader.dispose(); }
        } catch (ApiException exception) { throw exception; }
        catch (IOException exception) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "invalid_image", "Không thể đọc ảnh này. Hãy thử tệp JPEG hoặc PNG.");
        }
    }
    public Path resolve(String key) {
        if (key == null || !key.matches("[a-f0-9-]{36}(-thumb)?\\.jpg")) throw ApiException.notFound("Ảnh không tồn tại.");
        Path root = root().normalize(), target = path(key).normalize();
        if (!target.startsWith(root)) throw ApiException.notFound("Ảnh không tồn tại.");
        return target;
    }
    public void delete(com.dearus.domain.Photo photo) {
        try { Files.deleteIfExists(resolve(photo.getStorageKey())); Files.deleteIfExists(resolve(photo.getThumbnailKey())); }
        catch (IOException e) { throw new IllegalStateException("Unable to remove photo files", e); }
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
    private void writeJpeg(BufferedImage image, Path output) throws IOException {
        Files.createDirectories(output.getParent());
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) throw new IOException("JPEG writer unavailable");
        ImageWriter writer = writers.next();
        try (OutputStream stream = Files.newOutputStream(output, StandardOpenOption.CREATE_NEW);
             ImageOutputStream imageOutput = ImageIO.createImageOutputStream(stream)) {
            writer.setOutput(imageOutput);
            ImageWriteParam params = writer.getDefaultWriteParam();
            if (params.canWriteCompressed()) { params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); params.setCompressionQuality(.84f); }
            writer.write(null, new IIOImage(image, null, null), params);
        } finally { writer.dispose(); image.flush(); }
    }
    public record StoredImage(String storageKey, String thumbnailKey, int width, int height, long byteSize) { }
}

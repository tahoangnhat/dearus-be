package com.dearus.service;
import com.dearus.api.ApiDtos.PhotoView;
import com.dearus.api.ApiMapper;
import com.dearus.domain.Couple;
import com.dearus.domain.Photo;
import com.dearus.domain.UserAccount;
import com.dearus.repository.PhotoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class PhotoService {
    private final PhotoRepository photos;
    private final PhotoStorageService storage;
    @Transactional
    public List<PhotoView> list(Couple couple) { return photos.findAllByCouple_IdOrderByCreatedAtDesc(couple.getId()).stream().map(ApiMapper::photo).toList(); }
    @Transactional
    public List<PhotoView> upload(List<MultipartFile> files, Couple couple, UserAccount user) {
        if (files.size() > 30) throw ApiException.badRequest("too_many_files", "Tải tối đa 30 ảnh trong một lượt.");
        return files.stream().map(file -> {
            PhotoStorageService.StoredImage stored = storage.store(file);
            Photo photo = new Photo();
            photo.setCouple(couple); photo.setUploadedBy(user);
            photo.setOriginalName(safeName(file.getOriginalFilename()));
            photo.setStorageKey(stored.storageKey()); photo.setThumbnailKey(stored.thumbnailKey());
            photo.setWidth(stored.width()); photo.setHeight(stored.height()); photo.setByteSize(stored.byteSize());
            return ApiMapper.photo(photos.save(photo));
        }).toList();
    }
    @Transactional(readOnly = true)
    public Resource content(UUID id, UUID coupleId, boolean thumbnail) {
        Photo photo = photos.findByIdAndCouple_Id(id, coupleId).orElseThrow(() -> ApiException.notFound("Ảnh không tồn tại."));
        Path file = storage.resolve(thumbnail ? photo.getThumbnailKey() : photo.getStorageKey());
        if (!file.toFile().isFile()) throw ApiException.notFound("Ảnh không tồn tại.");
        return new FileSystemResource(file);
    }
    @Transactional
    public void delete(UUID id, Couple couple) {
        Photo photo = photos.findByIdAndCouple_Id(id, couple.getId()).orElseThrow(() -> ApiException.notFound("Ảnh không tồn tại."));
        storage.delete(photo); photos.delete(photo);
    }
    private String safeName(String name) {
        if (name == null || name.isBlank()) return "ky-niem.jpg";
        String base = Path.of(name.replace("\\", "/")).getFileName().toString().replaceAll("[^A-Za-z0-9._ -]", "_");
        return base.substring(0, Math.min(base.length(), 180));
    }
}

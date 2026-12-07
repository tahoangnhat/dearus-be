package com.dearus.api;
import com.dearus.api.ApiDtos.PublicWorkspace;
import com.dearus.service.PublicPageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
@RestController @RequestMapping("/api/public") @RequiredArgsConstructor
public class PublicController {
    private final PublicPageService publicPages;
    @GetMapping("/{token}") public PublicWorkspace workspace(@PathVariable String token) { return publicPages.workspace(token); }
    @GetMapping("/{token}/photos/{id}/content")
    public ResponseEntity<Resource> photo(@PathVariable String token, @PathVariable UUID id, @RequestParam(defaultValue = "false") boolean thumbnail) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore()).body(publicPages.photo(token, id, thumbnail));
    }
}

package com.dearus.api;

import com.dearus.api.ApiDtos.StoreItemRequest;
import com.dearus.api.ApiDtos.StoreItemView;
import com.dearus.service.AdminStoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/store/items")
@RequiredArgsConstructor
public class AdminStoreController {
    private final AdminStoreService store;

    @GetMapping public List<StoreItemView> list() { return store.list(); }
    @PostMapping public StoreItemView create(@Valid @RequestBody StoreItemRequest body) { return store.create(body); }
    @PutMapping("/{id}") public StoreItemView update(@PathVariable UUID id, @Valid @RequestBody StoreItemRequest body) { return store.update(id, body); }
}

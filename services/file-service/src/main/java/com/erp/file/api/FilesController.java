// FilesController: tenant document upload, metadata, presigned URLs, download and deletion.
package com.erp.file.api;

import com.erp.file.model.StoredObject;
import com.erp.file.service.StorageService;
import com.erp.shared.security.AuthContext;
import java.io.InputStream;
import java.util.Map;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class FilesController {

    private final StorageService storage;

    public FilesController(StorageService storage) {
        this.storage = storage;
    }

    public record StoredObjectView(String id, String tenantId, String originalName, String contentType,
                                   long size, String purpose, String createdAt) {
        static StoredObjectView of(StoredObject object) {
            return new StoredObjectView(object.getId(), object.getTenantId(), object.getOriginalName(),
                    object.getContentType(), object.getSize(), object.getPurpose(),
                    object.getCreatedAt().toString());
        }
    }

    @PostMapping("/api/v1/files")
    public ResponseEntity<StoredObjectView> upload(@RequestParam("file") MultipartFile file,
                                                   @RequestParam(defaultValue = "document") String purpose) {
        AuthContext context = AuthContext.current().orElseThrow();
        StoredObject object = storage.upload(context.tenantId(), purpose, file, false);
        return ResponseEntity.status(201).body(StoredObjectView.of(object));
    }

    @GetMapping("/api/v1/files/{id}")
    public StoredObjectView metadata(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return StoredObjectView.of(storage.get(id, context.tenantId()));
    }

    @GetMapping("/api/v1/files/{id}/presigned-url")
    public Map<String, String> presigned(@PathVariable String id,
                                         @RequestParam(defaultValue = "3600") int expiry) {
        AuthContext context = AuthContext.current().orElseThrow();
        return Map.of("url", storage.presignedUrl(id, context.tenantId(), expiry));
    }

    @GetMapping("/api/v1/files/{id}/content")
    public ResponseEntity<InputStreamResource> content(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        StoredObject object = storage.get(id, context.tenantId());
        InputStream stream = storage.download(id, context.tenantId());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + object.getOriginalName() + "\"")
                .contentType(MediaType.parseMediaType(object.getContentType() == null
                        ? "application/octet-stream" : object.getContentType()))
                .body(new InputStreamResource(stream));
    }

    @DeleteMapping("/api/v1/files/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        storage.delete(id, context.tenantId());
        return ResponseEntity.noContent().build();
    }
}

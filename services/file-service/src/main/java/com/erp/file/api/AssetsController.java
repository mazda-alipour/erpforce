// AssetsController: public CDN asset upload returning the canonical public URL.
package com.erp.file.api;

import com.erp.file.model.StoredObject;
import com.erp.file.service.StorageService;
import com.erp.shared.security.AuthContext;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class AssetsController {

    private final StorageService storage;

    public AssetsController(StorageService storage) {
        this.storage = storage;
    }

    @PostMapping("/api/v1/assets")
    public ResponseEntity<Map<String, String>> upload(@RequestParam("file") MultipartFile file,
                                                      @RequestParam(defaultValue = "asset") String purpose) {
        AuthContext context = AuthContext.current().orElseThrow();
        StoredObject object = storage.upload(context.tenantId(), purpose, file, true);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("url", storage.publicCdnUrl(object)));
    }
}

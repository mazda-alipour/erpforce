// ImportsController: REST surface of the import wizard (upload, map, preview, validate, commit, history).
package com.erp.integration.api;

import com.erp.integration.adapter.AdapterRegistry;
import com.erp.integration.canonical.EntityType;
import com.erp.integration.mapping.MappingProfile;
import com.erp.integration.pipeline.ImportService;
import com.erp.integration.staging.ImportSessionDocument;
import com.erp.shared.security.AuthContext;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/imports")
public class ImportsController {

    private final ImportService imports;
    private final AdapterRegistry adapters;

    public ImportsController(ImportService imports, AdapterRegistry adapters) {
        this.imports = imports;
        this.adapters = adapters;
    }

    public record SessionView(String id, String filename, String adapterCode, String entityType,
                              String status, int totalRows, int validRows, int errorRows, String createdAt) {
        static SessionView of(ImportSessionDocument session) {
            return new SessionView(session.getId(), session.getFilename(), session.getAdapterCode(),
                    session.getEntityType(), session.getStatus(), session.getTotalRows(),
                    session.getValidRows(), session.getErrorRows(), session.getCreatedAt().toString());
        }
    }

    public record MappingRequest(String entityType, List<ImportService.ColumnMappingDto> columns) {
        MappingProfile toProfile() {
            List<com.erp.integration.mapping.ColumnMapping> columns = this.columns.stream()
                    .map(ImportService.ColumnMappingDto::toDomain).toList();
            return new MappingProfile("inline", "inline", EntityType.valueOf(entityType), null, columns);
        }
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionView upload(@RequestParam("file") MultipartFile file,
                              @RequestParam(required = false) String adapter) throws Exception {
        AuthContext context = AuthContext.current().orElseThrow();
        return SessionView.of(imports.createSession(context.tenantId(), file.getOriginalFilename(),
                file.getBytes(), adapter));
    }

    @GetMapping("/sessions")
    public List<SessionView> history() {
        AuthContext context = AuthContext.current().orElseThrow();
        return imports.history(context.tenantId()).stream().map(SessionView::of).toList();
    }

    @GetMapping("/sessions/{id}")
    public SessionView get(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return SessionView.of(imports.requireSession(id, context.tenantId()));
    }

    @PostMapping("/sessions/{id}/mapping")
    public SessionView applyMapping(@PathVariable String id, @RequestBody MappingRequest request) {
        AuthContext context = AuthContext.current().orElseThrow();
        return SessionView.of(imports.applyMapping(id, context.tenantId(), request.toProfile()));
    }

    @GetMapping("/sessions/{id}/preview")
    public List<Map<String, Object>> preview(@PathVariable String id,
                                             @RequestParam(defaultValue = "20") int limit) {
        AuthContext context = AuthContext.current().orElseThrow();
        return imports.preview(id, context.tenantId(), limit);
    }

    @PostMapping("/sessions/{id}/validate")
    public ImportService.ValidationReport validate(@PathVariable String id) {
        AuthContext context = AuthContext.current().orElseThrow();
        return imports.validate(id, context.tenantId());
    }

    @PostMapping("/sessions/{id}/commit")
    public ImportService.CommitReport commit(@PathVariable String id, jakarta.servlet.http.HttpServletRequest http) {
        AuthContext context = AuthContext.current().orElseThrow();
        return imports.commit(id, context.tenantId(), http.getHeader("Authorization"));
    }

    @GetMapping("/adapters")
    public List<Map<String, String>> adapters() {
        return adapters.all().stream()
                .map(adapter -> Map.of("code", adapter.code(), "name", adapter.displayName()))
                .toList();
    }
}

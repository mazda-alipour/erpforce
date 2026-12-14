// ImportSessionDocument: staging session for one uploaded import file (MongoDB).
package com.erp.integration.staging;

import java.time.Instant;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "import_sessions")
public class ImportSessionDocument {

    @Id
    private String id;

    private String tenantId;

    private String filename;

    private String adapterCode;

    private String entityType;

    private String sheetName;

    private String status;

    private Map<String, Object> mappingProfile;

    private int totalRows;

    private int validRows;

    private int errorRows;

    private Instant createdAt;

    private Instant updatedAt;

    public ImportSessionDocument(String tenantId, String filename, String adapterCode, String sheetName,
                                 int totalRows) {
        this.tenantId = tenantId;
        this.filename = filename;
        this.adapterCode = adapterCode;
        this.sheetName = sheetName;
        this.status = "PARSED";
        this.totalRows = totalRows;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getFilename() {
        return filename;
    }

    public String getAdapterCode() {
        return adapterCode;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getSheetName() {
        return sheetName;
    }

    public String getStatus() {
        return status;
    }

    public Map<String, Object> getMappingProfile() {
        return mappingProfile;
    }

    public int getTotalRows() {
        return totalRows;
    }

    public int getValidRows() {
        return validRows;
    }

    public int getErrorRows() {
        return errorRows;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
        touch();
    }

    public void setMappingProfile(Map<String, Object> mappingProfile) {
        this.mappingProfile = mappingProfile;
        touch();
    }

    public void setStatus(String status) {
        this.status = status;
        touch();
    }

    public void setCounts(int validRows, int errorRows) {
        this.validRows = validRows;
        this.errorRows = errorRows;
        touch();
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }
}

// StoredObject: metadata record of an object stored in MinIO, owned by a tenant.
package com.erp.file.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stored_objects")
public class StoredObject {

    @Id
    private String id;

    private String tenantId;

    private String bucket;

    private String objectKey;

    private String originalName;

    private String contentType;

    private long size;

    private String purpose;

    private Instant createdAt;

    protected StoredObject() {
    }

    public StoredObject(String tenantId, String bucket, String objectKey, String originalName,
                        String contentType, long size, String purpose) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.bucket = bucket;
        this.objectKey = objectKey;
        this.originalName = originalName;
        this.contentType = contentType;
        this.size = size;
        this.purpose = purpose;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getBucket() {
        return bucket;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }

    public String getPurpose() {
        return purpose;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

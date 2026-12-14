// StorageService: uploads, downloads, presigned URLs and CDN links backed by MinIO.
package com.erp.file.service;

import com.erp.file.model.StoredObject;
import com.erp.file.repository.StoredObjectRepository;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import com.erp.shared.security.AuthContext;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.http.Method;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class StorageService {

    private final MinioClient minio;
    private final StoredObjectRepository objects;
    private final String privateBucket;
    private final String publicBucket;
    private final String cdnBaseUrl;

    public StorageService(MinioClient minio,
                          StoredObjectRepository objects,
                          @Value("${erp.minio.private-bucket}") String privateBucket,
                          @Value("${erp.minio.public-bucket}") String publicBucket,
                          @Value("${erp.minio.cdn-base-url}") String cdnBaseUrl) {
        this.minio = minio;
        this.objects = objects;
        this.privateBucket = privateBucket;
        this.publicBucket = publicBucket;
        this.cdnBaseUrl = cdnBaseUrl;
    }

    public StoredObject upload(String tenantId, String purpose, MultipartFile file, boolean publicAsset) {
        String bucket = publicAsset ? publicBucket : privateBucket;
        String key = tenantId + "/" + purpose + "/" + UUID.randomUUID() + "-" + sanitize(file.getOriginalFilename());
        try (InputStream content = file.getInputStream()) {
            minio.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(content, file.getSize(), -1)
                    .contentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType())
                    .build());
        } catch (Exception exc) {
            throw new com.erp.shared.exception.BadRequestException("upload failed: " + exc.getMessage());
        }
        return objects.save(new StoredObject(tenantId, bucket, key,
                file.getOriginalFilename(), file.getContentType(), file.getSize(), purpose));
    }

    public StoredObject get(String objectId, String callerTenantId) {
        StoredObject object = objects.findById(objectId)
                .orElseThrow(() -> new NotFoundException("object " + objectId + " not found"));
        requireSameTenant(object, callerTenantId);
        return object;
    }

    public InputStream download(String objectId, String callerTenantId) {
        StoredObject object = get(objectId, callerTenantId);
        try {
            return minio.getObject(GetObjectArgs.builder().bucket(object.getBucket()).object(object.getObjectKey()).build());
        } catch (Exception exc) {
            throw new com.erp.shared.exception.BadRequestException("download failed: " + exc.getMessage());
        }
    }

    public String presignedUrl(String objectId, String callerTenantId, int expirySeconds) {
        StoredObject object = get(objectId, callerTenantId);
        try {
            return minio.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(object.getBucket())
                    .object(object.getObjectKey())
                    .expiry(expirySeconds, TimeUnit.SECONDS)
                    .build());
        } catch (Exception exc) {
            throw new com.erp.shared.exception.BadRequestException("presigning failed: " + exc.getMessage());
        }
    }

    public void delete(String objectId, String callerTenantId) {
        StoredObject object = get(objectId, callerTenantId);
        try {
            minio.removeObject(RemoveObjectArgs.builder().bucket(object.getBucket()).object(object.getObjectKey()).build());
        } catch (Exception exc) {
            throw new com.erp.shared.exception.BadRequestException("delete failed: " + exc.getMessage());
        }
        objects.delete(object);
    }

    public String publicCdnUrl(StoredObject object) {
        return cdnBaseUrl + "/" + object.getObjectKey();
    }

    private void requireSameTenant(StoredObject object, String callerTenantId) {
        boolean platformAdmin = AuthContext.current().map(ctx -> ctx.hasPermission("*")).orElse(false);
        if (!object.getTenantId().equals(callerTenantId) && !platformAdmin) {
            throw new ForbiddenException("object belongs to another tenant");
        }
    }

    private String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        return name.replaceAll("[^a-zA-Z0-9._\\-\u0600-\u06FF]", "_");
    }
}

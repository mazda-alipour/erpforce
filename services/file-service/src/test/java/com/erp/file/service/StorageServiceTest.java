// StorageServiceTest: upload object key building, tenant scoping, presigned URLs and CDN links.
package com.erp.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.erp.file.model.StoredObject;
import com.erp.file.repository.StoredObjectRepository;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.security.AuthContext;
import io.minio.MinioClient;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

class StorageServiceTest {

    private MinioClient minio;
    private StoredObjectRepository repository;
    private StorageService storage;

    @BeforeEach
    void setUp() {
        minio = mock(MinioClient.class);
        repository = mock(StoredObjectRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        storage = new StorageService(minio, repository, "erp-private", "erp-public", "https://cdn.example.com/cdn");
        AuthContext.set(new AuthContext("user-1", "tenant-1", Set.of(), Set.of("file.write")));
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void uploadBuildsTenantScopedKeyAndStoresMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "invoice.xlsx", "application/vnd.ms-excel", new byte[]{1, 2, 3});
        StoredObject object = storage.upload("tenant-1", "import", file, false);
        ArgumentCaptor<StoredObject> captor = ArgumentCaptor.forClass(StoredObject.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getObjectKey()).startsWith("tenant-1/import/");
        assertThat(captor.getValue().getBucket()).isEqualTo("erp-private");
        assertThat(object.getOriginalName()).isEqualTo("invoice.xlsx");
    }

    @Test
    void uploadToPublicBucketForAssets() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "logo.png", "image/png", new byte[]{1});
        storage.upload("tenant-1", "asset", file, true);
        ArgumentCaptor<StoredObject> captor = ArgumentCaptor.forClass(StoredObject.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getBucket()).isEqualTo("erp-public");
    }

    @Test
    void getRejectsForeignTenantObjects() {
        StoredObject object = new StoredObject("tenant-9", "erp-private", "t/x", "f.pdf", "application/pdf", 3, "document");
        when(repository.findById("obj-1")).thenReturn(Optional.of(object));
        assertThatThrownBy(() -> storage.get("obj-1", "tenant-1")).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void presignedUrlDelegatesToMinio() throws Exception {
        StoredObject object = new StoredObject("tenant-1", "erp-private", "t/x/f.pdf", "f.pdf", "application/pdf", 3, "document");
        when(repository.findById("obj-1")).thenReturn(Optional.of(object));
        when(minio.getPresignedObjectUrl(any())).thenReturn("https://minio/signed");
        assertThat(storage.presignedUrl("obj-1", "tenant-1", 600)).isEqualTo("https://minio/signed");
    }

    @Test
    void publicCdnUrlUsesCdnBase() {
        StoredObject object = new StoredObject("tenant-1", "erp-public", "tenant-1/asset/logo.png", "logo.png", "image/png", 3, "asset");
        assertThat(storage.publicCdnUrl(object)).isEqualTo("https://cdn.example.com/cdn/tenant-1/asset/logo.png");
    }

    @Test
    void deleteRemovesObjectAndMetadata() throws Exception {
        StoredObject object = new StoredObject("tenant-1", "erp-private", "t/x/f.pdf", "f.pdf", "application/pdf", 3, "document");
        when(repository.findById("obj-1")).thenReturn(Optional.of(object));
        storage.delete("obj-1", "tenant-1");
        verify(minio).removeObject(any());
        verify(repository).delete(object);
    }

    @Test
    void unknownObjectIsNotFound() {
        when(repository.findById("missing")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> storage.get("missing", "tenant-1"))
                .isInstanceOf(com.erp.shared.exception.NotFoundException.class);
    }

    @Test
    void platformAdminMayReadOtherTenantObjects() {
        AuthContext.set(new AuthContext("user-1", "tenant-1", Set.of("admin"), Set.of("*")));
        StoredObject object = new StoredObject("tenant-9", "erp-private", "t/x", "f.pdf", "application/pdf", 3, "document");
        when(repository.findById("obj-1")).thenReturn(Optional.of(object));
        assertThat(storage.get("obj-1", "tenant-1")).isNotNull();
    }
}

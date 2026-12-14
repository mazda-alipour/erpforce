// FilesControllerTest: HTTP contract for upload metadata and presigned URL endpoints.
package com.erp.file.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.erp.file.model.StoredObject;
import com.erp.file.service.StorageService;
import com.erp.shared.security.AuthContext;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class FilesControllerTest {

    private StorageService storage;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        storage = mock(StorageService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new FilesController(storage)).build();
        AuthContext.set(new AuthContext("user-1", "tenant-1", Set.of(), Set.of("file.write")));
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    @Test
    void uploadReturnsCreatedMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[]{1, 2});
        when(storage.upload(eq("tenant-1"), eq("document"), any(), eq(false)))
                .thenReturn(new StoredObject("tenant-1", "erp-private", "k", "doc.pdf", "application/pdf", 2, "document"));
        String body = mockMvc.perform(MockMvcRequestBuilders.multipart("/api/v1/files").file(file))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"originalName\":\"doc.pdf\"");
        assertThat(body).contains("\"purpose\":\"document\"");
    }

    @Test
    void presignedEndpointReturnsUrl() throws Exception {
        when(storage.presignedUrl("obj-1", "tenant-1", 600)).thenReturn("https://signed");
        String body = mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/files/obj-1/presigned-url?expiry=600"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("https://signed");
    }
}

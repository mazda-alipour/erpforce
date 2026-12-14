// MinioConfig: MinIO client bean configured from environment.
package com.erp.file.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {

    @Bean
    public MinioClient minioClient(@Value("${erp.minio.endpoint}") String endpoint,
                                   @Value("${erp.minio.access-key}") String accessKey,
                                   @Value("${erp.minio.secret-key}") String secretKey) {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }
}

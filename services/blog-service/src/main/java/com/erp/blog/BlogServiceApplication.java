// BlogServiceApplication: platform blog — public site on blog.ROOT_DOMAIN, authoring on app.ROOT_DOMAIN.
package com.erp.blog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.erp")
@EnableScheduling
public class BlogServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlogServiceApplication.class, args);
    }
}

// BlogInternalController: service-to-service endpoints hit by the ops watchdog.
//
// These are not user routes: the only caller is ops/periodic/publish_scheduled.py,
// which proves itself with X-Internal-Token (the same INTERNAL_SERVICE_TOKEN the
// rest of the stack shares). The comparison is constant time.
package com.erp.blog.api;

import com.erp.blog.service.PostService;
import com.erp.shared.exception.UnauthorizedException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blog/internal")
public class BlogInternalController {

    private final PostService posts;
    private final byte[] expected;

    public BlogInternalController(PostService posts,
                                  @Value("${erp.internal.token:}") String internalToken) {
        this.posts = posts;
        this.expected = internalToken == null ? new byte[0] : internalToken.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/publish-due")
    public Map<String, Integer> publishDue(
            @RequestHeader(name = "X-Internal-Token", required = false) String provided) {
        byte[] actual = provided == null ? new byte[0] : provided.getBytes(StandardCharsets.UTF_8);
        if (expected.length == 0 || !MessageDigest.isEqual(expected, actual)) {
            throw new UnauthorizedException("invalid internal token");
        }
        return Map.of("published", posts.publishDue());
    }
}
// SearchService: best-effort Elasticsearch read model for blog search.
//
// Never in the write path: if Elasticsearch is down or disabled the post is still
// saved and search falls back to the SQL LIKE query in PostService. Failures are
// logged, not thrown, so publishing can never be blocked by the search cluster.
package com.erp.blog.service;

import com.erp.blog.model.Post;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final RestTemplate restTemplate = new RestTemplate();
    private final boolean enabled;
    private final String url;
    private final String username;
    private final String password;
    private final String index;

    public SearchService(@Value("${erp.blog.search.enabled:true}") boolean enabled,
                         @Value("${erp.blog.search.url:http://elasticsearch:9200}") String url,
                         @Value("${erp.blog.search.username:}") String username,
                         @Value("${erp.blog.search.password:}") String password,
                         @Value("${erp.blog.search.index-prefix:erp_blog}") String indexPrefix) {
        this.enabled = enabled;
        this.url = url;
        this.username = username;
        this.password = password;
        this.index = indexPrefix + "_posts";
    }

    public void index(Post post) {
        if (!enabled || !post.isPublished()) {
            return;
        }
        try {
            restTemplate.exchange(url + "/" + index + "/_doc/" + post.getSlug(), HttpMethod.PUT,
                    new HttpEntity<>(document(post), headers()), String.class);
        } catch (Exception exc) {
            log.warn("elasticsearch index failed for {}: {}", post.getSlug(), exc.getMessage());
        }
    }

    public void remove(Post post) {
        if (!enabled) {
            return;
        }
        try {
            restTemplate.exchange(url + "/" + index + "/_doc/" + post.getSlug(), HttpMethod.DELETE,
                    new HttpEntity<>(headers()), String.class);
        } catch (Exception exc) {
            log.debug("elasticsearch delete skipped for {}: {}", post.getSlug(), exc.getMessage());
        }
    }

    /** Search hits (slug + title), empty when ES is unavailable so the caller can fall back. */
    public Optional<List<Map<String, Object>>> search(String query, int page, int size) {
        if (!enabled || query == null || query.isBlank()) {
            return Optional.empty();
        }
        try {
            Map<String, Object> body = Map.of(
                    "from", page * size, "size", size,
                    "query", Map.of("multi_match", Map.of("query", query,
                            "fields", List.of("title^3", "excerpt^2", "body", "tags"))));
            Map<?, ?> response = restTemplate.exchange(url + "/" + index + "/_search", HttpMethod.POST,
                    new HttpEntity<>(body, headers()), Map.class).getBody();
            List<Map<String, Object>> hits = new ArrayList<>();
            if (response != null && response.get("hits") instanceof Map<?, ?> hitsBlock
                    && hitsBlock.get("hits") instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> hit && hit.get("_source") instanceof Map<?, ?> source) {
                        hits.add(cast(source));
                    }
                }
            }
            return Optional.of(hits);
        } catch (Exception exc) {
            log.warn("elasticsearch search failed, falling back to SQL: {}", exc.getMessage());
            return Optional.empty();
        }
    }

    private Map<String, Object> document(Post post) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("slug", post.getSlug());
        doc.put("title", post.getTitle());
        doc.put("excerpt", post.getExcerpt());
        doc.put("body", HtmlSanitizer.toPlainText(post.getBodyHtml()));
        doc.put("category", post.getCategoryId());
        doc.put("tags", post.getTags().stream().map(tag -> tag.getName()).toList());
        doc.put("author", post.getAuthorName());
        doc.put("cover", post.getCoverImageUrl());
        doc.put("view_count", post.getViewCount());
        doc.put("reading_minutes", post.getReadingMinutes());
        doc.put("published_at", post.getPublishedAt() == null ? null : post.getPublishedAt().toString());
        doc.put("updated_at", post.getUpdatedAt().toString());
        return doc;
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (username != null && !username.isBlank()) {
            String raw = username + ":" + password;
            headers.set("Authorization", "Basic " + Base64.getEncoder().encodeToString(raw.getBytes()));
        }
        return headers;
    }

    private Map<String, Object> cast(Map<?, ?> source) {
        Map<String, Object> out = new HashMap<>();
        source.forEach((key, value) -> out.put(String.valueOf(key), value));
        return out;
    }
}

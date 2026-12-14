// PublishingScheduler: promotes SCHEDULED posts to PUBLISHED every minute.
//
// The ops periodic task `publish_scheduled` calls the same service method over
// HTTP, so a restarted container still publishes on time.
package com.erp.blog.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PublishingScheduler {

    private static final Logger log = LoggerFactory.getLogger(PublishingScheduler.class);

    private final PostService posts;

    public PublishingScheduler(PostService posts) {
        this.posts = posts;
    }

    @Scheduled(fixedDelayString = "${erp.blog.publish-interval-ms:60000}", initialDelay = 20000)
    public void publishDue() {
        try {
            int published = posts.publishDue();
            if (published > 0) {
                log.info("published {} scheduled post(s)", published);
            }
        } catch (Exception exc) {
            log.error("scheduled publishing failed: {}", exc.getMessage());
        }
    }
}

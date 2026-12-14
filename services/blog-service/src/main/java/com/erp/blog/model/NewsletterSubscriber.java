// NewsletterSubscriber: double opt-in list; a subscriber is only CONFIRMED after the link.
package com.erp.blog.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "blog_newsletter")
public class NewsletterSubscriber {

    @Id
    private String id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String status = "PENDING";

    @Column(name = "confirm_token")
    private String confirmToken;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    protected NewsletterSubscriber() {
    }

    public NewsletterSubscriber(String email, String confirmToken) {
        this.id = UUID.randomUUID().toString();
        this.email = email;
        this.confirmToken = confirmToken;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getStatus() {
        return status;
    }

    public String getConfirmToken() {
        return confirmToken;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public void confirm() {
        this.status = "CONFIRMED";
        this.confirmedAt = Instant.now();
        this.confirmToken = null;
    }

    /** Re-subscribe after an unsubscribe (or a lost confirmation): back to PENDING with a fresh token. */
    public void reissue(String token) {
        this.status = "PENDING";
        this.confirmToken = token;
        this.confirmedAt = null;
    }

    public void unsubscribe() {
        this.status = "UNSUBSCRIBED";
    }
}
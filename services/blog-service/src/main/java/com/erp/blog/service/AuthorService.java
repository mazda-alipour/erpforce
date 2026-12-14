// AuthorService: who may write — staff write immediately, contributors are approved by an admin.
package com.erp.blog.service;

import com.erp.blog.model.AuthorProfile;
import com.erp.blog.repository.AuthorProfileRepository;
import com.erp.shared.exception.BadRequestException;
import com.erp.shared.exception.ForbiddenException;
import com.erp.shared.exception.NotFoundException;
import com.erp.shared.security.AuthContext;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthorService {

    private final AuthorProfileRepository authors;
    private final PostService posts;

    public AuthorService(AuthorProfileRepository authors, PostService posts) {
        this.authors = authors;
        this.posts = posts;
    }

    /** Self-service registration: a staff member with blog.publish becomes STAFF (auto-approved). */
    @Transactional
    public AuthorProfile register(AuthContext caller, String displayName) {
        AuthorProfile existing = authors.findByUserId(caller.userId()).orElse(null);
        if (existing != null) {
            return existing;
        }
        String kind = posts.canPublish(caller) ? AuthorProfile.STAFF : AuthorProfile.CONTRIBUTOR;
        return authors.save(new AuthorProfile(caller.userId(), caller.tenantId(), kind,
                displayName == null || displayName.isBlank() ? caller.userId() : displayName.trim()));
    }

    /** Guard used by the writer endpoints. */
    public AuthorProfile requireWriter(AuthContext caller) {
        AuthorProfile profile = authors.findByUserId(caller.userId())
                .orElseThrow(() -> new ForbiddenException("برای نوشتن ابتدا پروفایل نویسندگی بسازید"));
        if (!profile.canWrite()) {
            throw new ForbiddenException("حساب نویسندگی شما تایید نشده است");
        }
        return profile;
    }

    @Transactional
    public AuthorProfile updateOwnProfile(AuthContext caller, String displayName, String bio, String avatarUrl,
                                          String jobTitle, String websiteUrl, String twitter, String linkedin) {
        AuthorProfile profile = requireWriter(caller);
        profile.updateProfile(displayName, bio, avatarUrl, jobTitle, websiteUrl, twitter, linkedin);
        return authors.save(profile);
    }

    @Transactional
    public AuthorProfile approve(String userId, AuthContext caller) {
        requireAdmin(caller);
        AuthorProfile profile = byUser(userId);
        profile.approve(caller.userId());
        return authors.save(profile);
    }

    @Transactional
    public AuthorProfile suspend(String userId, AuthContext caller) {
        requireAdmin(caller);
        AuthorProfile profile = byUser(userId);
        profile.suspend();
        return authors.save(profile);
    }

    @Transactional
    public AuthorProfile promoteToStaff(String userId, AuthContext caller) {
        requireAdmin(caller);
        AuthorProfile profile = byUser(userId);
        profile.setKind(AuthorProfile.STAFF);
        profile.approve(caller.userId());
        return authors.save(profile);
    }

    public List<AuthorProfile> pending() {
        return authors.findByStatusOrderByCreatedAtAsc(AuthorProfile.PENDING);
    }

    public List<AuthorProfile> all() {
        return authors.findAllByOrderByCreatedAtAsc();
    }

    public AuthorProfile byUser(String userId) {
        return authors.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("author profile not found"));
    }

    public AuthorProfile publicProfile(String userId) {
        AuthorProfile profile = byUser(userId);
        if (!profile.canWrite()) {
            throw new NotFoundException("author not found");
        }
        return profile;
    }

    private void requireAdmin(AuthContext caller) {
        if (!posts.canAdmin(caller)) {
            throw new ForbiddenException("missing blog.admin");
        }
    }

    /** Keeps the request validation in one place for the controller. */
    public static void requireName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new BadRequestException("نام نمایشی الزامی است");
        }
    }
}

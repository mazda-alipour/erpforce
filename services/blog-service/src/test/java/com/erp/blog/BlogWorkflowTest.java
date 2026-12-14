// BlogWorkflowTest: the editorial path end to end on H2 — a staff author creates a
// draft, submits it (staff publish directly), reads it back publicly, and a visitor
// comment waits in moderation until an editor approves it.
package com.erp.blog;

import static org.assertj.core.api.Assertions.assertThat;

import com.erp.blog.model.AuthorProfile;
import com.erp.blog.model.Comment;
import com.erp.blog.model.Post;
import com.erp.blog.repository.AuthorProfileRepository;
import com.erp.blog.service.AuthorService;
import com.erp.blog.service.CommentService;
import com.erp.blog.service.PostService;
import com.erp.shared.security.AuthContext;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "erp.blog.search.enabled=false",
        "erp.internal.token=test-internal",
        "erp.blog.mail.resend-api-key="
})
class BlogWorkflowTest {

    private static final AuthContext STAFF = new AuthContext("u1", "t1", Set.of("editor"),
            Set.of("blog.write", "blog.publish", "blog.review", "blog.admin"));

    @Autowired
    private PostService posts;
    @Autowired
    private CommentService comments;
    @Autowired
    private AuthorService authors;
    @Autowired
    private AuthorProfileRepository authorProfiles;

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    @Test
    void staffDraftIsPublishedAndPubliclyReadable() {
        AuthContext.set(STAFF);
        authorProfiles.save(new AuthorProfile("u1", "t1", AuthorProfile.STAFF, "نویسنده تست"));

        Post draft = posts.create(STAFF, "نویسنده تست", AuthorProfile.STAFF, request("راه اندازی حسابداری"));
        assertThat(draft.getStatus()).isEqualTo(Post.DRAFT);
        assertThat(draft.getSlug()).isEqualTo("راه-اندازی-حسابداری");
        assertThat(draft.getReadingMinutes()).isGreaterThanOrEqualTo(1);

        Post published = posts.submit(draft.getId(), STAFF);
        assertThat(published.getStatus()).isEqualTo(Post.PUBLISHED);
        assertThat(published.getPublishedAt()).isNotNull();
        assertThat(posts.publicBySlug(published.getSlug())).isPresent();

        assertThat(authors.requireWriter(STAFF).getDisplayName()).isEqualTo("نویسنده تست");
    }

    @Test
    void visitorCommentWaitsForModerationThenAppears() {
        AuthContext.set(STAFF);
        authorProfiles.save(new AuthorProfile("u2", "t1", AuthorProfile.STAFF, "نویسنده دوم"));
        Post published = posts.submit(posts.create(STAFF, "نویسنده دوم", AuthorProfile.STAFF,
                request("تنظیم فاکتور فروش")).getId(), STAFF);

        Comment pending = comments.submit(published.getSlug(), "کاربر مهمان", "guest@example.com",
                "خیلی مفید بود", null, "203.0.113.5", "");
        assertThat(pending.getStatus()).isEqualTo(Comment.PENDING);
        assertThat(comments.approved(published.getSlug())).isEmpty();

        comments.moderate(pending.getId(), STAFF, Comment.APPROVED);
        assertThat(comments.approved(published.getSlug())).hasSize(1);
    }

    @Test
    void honeypotIsSilentlyRejected() {
        AuthContext.set(STAFF);
        authorProfiles.save(new AuthorProfile("u3", "t1", AuthorProfile.STAFF, "نویسنده سوم"));
        Post published = posts.submit(posts.create(STAFF, "نویسنده سوم", AuthorProfile.STAFF,
                request("گزارش سود و زیان")).getId(), STAFF);

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        comments.submit(published.getSlug(), "ربات", "bot@example.com", "spam",
                                null, "203.0.113.9", "http://spam.example.com"))
                .isInstanceOf(com.erp.shared.exception.BadRequestException.class);
    }

    private PostService.WriteRequest request(String title) {
        return new PostService.WriteRequest(title, "زیرعنوان", "", "<p>متن کافی برای انتشار این پست آزمایشی "
                + "که طول کافی برای محاسبه زمان مطالعه دارد و اسلاگ هم از عنوان ساخته می‌شود.</p>",
                null, null, null, null, null, List.of("حسابداری"), true, null, null, null, null,
                null, "PUBLIC", true, null);
    }
}

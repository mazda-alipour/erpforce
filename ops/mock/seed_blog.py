"""Seeds the platform blog with Persian content through the blog-service API.

Posts are created as DRAFT by the service, so every post is created and then submitted —
with `blog.publish` (this script's token carries `*`) submit publishes immediately.
Comments are submitted anonymously and then approved through the moderation queue, and
newsletter subscribers are confirmed with a locally computed double-opt-in token.
"""
from __future__ import annotations

import base64
import hashlib
import hmac

from ops.lib.env import EnvFile
from ops.mock import catalog
from ops.mock.client import Api, Seed, mint_token
from ops.mock.images import Images


def _body_html(index: int, title: str, cover: str, alt: str) -> str:
    return (
        f"<p>{catalog.BODY_OPENING[index % len(catalog.BODY_OPENING)]}</p>"
        f'<figure><img src="{cover}" alt="{alt}"><figcaption>{title}</figcaption></figure>'
        f"<p>{catalog.BODY_MIDDLE[index % len(catalog.BODY_MIDDLE)]}</p>"
        f"<p><strong>جمع‌بندی:</strong> {catalog.BODY_CLOSING[index % len(catalog.BODY_CLOSING)]}</p>"
    )


def _confirm_token(env: EnvFile, email: str) -> str:
    """The same HMAC the newsletter service signs its double opt-in links with."""
    secret = env.get("BLOG_TOKEN_SECRET") or "dev-blog-token-secret"
    digest = hmac.new(secret.encode(), email.strip().lower().encode(), hashlib.sha256).digest()
    return base64.urlsafe_b64encode(digest).rstrip(b"=").decode()


def _authors(env: EnvFile, images: Images, seed: Seed, dry_run: bool) -> list[tuple[str, Api]]:
    """Registers one blog author profile per catalog entry (its own token = its own user)."""
    authors: list[tuple[str, Api]] = []
    for index, (name, job) in enumerate(catalog.BLOG_AUTHORS):
        api = Api(env, mint_token(env, f"mock-author-{index + 1}"), dry_run)
        profile = Seed(api)
        profile.call(f"author {name}: register", "blog", "author/register", {"displayName": name})
        avatar = images.publish(api, images.avatar(index), f"mock-author-{index + 1}.jpg")
        profile.call(f"author {name}: profile", "blog", "author/profile",
                     {"displayName": name, "jobTitle": job, "avatarUrl": avatar,
                      "bio": f"{job} در تیم {catalog.SITE_NAME}؛ علاقه‌مند به ساده‌سازی فرایندهای مالی و عملیاتی."},
                     method="PUT")
        authors.append((name, api))
        seed.lines += profile.lines
    return authors


def _categories(seed: Seed) -> list[tuple[str, str]]:
    """Creates categories; the blog service returns the generated slug (Persian)."""
    out: list[tuple[str, str]] = []
    for index, (name, description) in enumerate(catalog.BLOG_CATEGORIES):
        result = seed.call(f"category {name}", "blog", "categories",
                           {"name": name, "description": description, "sortOrder": index})
        out.append((name, result.get("slug") or name))
    return out


def _posts(seed: Seed, images: Images, authors: list[tuple[str, Api]], categories: list[tuple[str, str]]) -> list[str]:
    """Creates every post, then publishes it. Returns the published slugs."""
    for index, (title, slug, category_index, tags, author_index, cover_seed, _minutes) in enumerate(catalog.BLOG_POSTS):
        author_api = authors[author_index % len(authors)][1]
        editor = Seed(author_api)
        cover = images.publish(author_api, images.cover(cover_seed), f"mock-cover-{cover_seed}.jpg")
        alt = f"تصویر شاخص مقاله {title}"
        excerpt = catalog.BODY_OPENING[index % len(catalog.BODY_OPENING)]
        created = editor.call(f"post {slug}: create", "blog", "posts", {
            "title": title,
            "subtitle": catalog.BLOG_CATEGORIES[category_index][0],
            "excerpt": excerpt,
            "bodyHtml": _body_html(index, title, cover, alt),
            "coverImageUrl": cover,
            "coverImageAlt": alt,
            "coverWidth": 1200,
            "coverHeight": 630,
            "categorySlug": categories[category_index][1],
            "tags": tags,
            "allowComments": True,
            "seoTitle": f"{title} | {catalog.SITE_NAME}",
            "seoDescription": excerpt,
            "ogImageUrl": cover,
            "slug": slug,
            "visibility": "PUBLIC",
            "featured": index < 3,
        })
        post_id = created.get("id")
        if post_id:
            editor.call(f"post {slug}: publish", "blog", f"posts/{post_id}/submit")
        seed.lines += editor.lines
    return [post[1] for post in catalog.BLOG_POSTS]


def _comments(seed: Seed, slugs: list[str]) -> None:
    """Two anonymous comments per post, then approve them through the moderation queue.

    Each comment gets its own `X-Forwarded-For`: the service rate-limits 5/hour per sender.
    """
    for index, slug in enumerate(slugs):
        for offset in range(2):
            number = index * 2 + offset
            body = catalog.BLOG_COMMENTS[number % len(catalog.BLOG_COMMENTS)]
            seed.call(f"comment on {slug}", "blog", f"public/posts/{slug}/comments", {
                "authorName": catalog.BLOG_AUTHORS[number % len(catalog.BLOG_AUTHORS)][0],
                "authorEmail": catalog.BLOG_NEWSLETTER[number % len(catalog.BLOG_NEWSLETTER)],
                "body": body,
                "website": "",  # honeypot must stay empty
            }, headers={"X-Forwarded-For": f"198.51.100.{number + 1}"})
    queue = seed.call("comment queue", "blog", "comments/queue?status=PENDING&size=50", method="GET")
    for comment in queue.get("content", []) if isinstance(queue, dict) else []:
        seed.call(f"comment {comment.get('id')}: approve", "blog",
                  f"comments/{comment.get('id')}/moderate", {"status": "APPROVED"})


def _newsletter(env: EnvFile, seed: Seed, confirmed: int = 9) -> None:
    """Subscribes every address; the first `confirmed` ones also complete the double opt-in."""
    for index, email in enumerate(catalog.BLOG_NEWSLETTER):
        seed.call(f"newsletter {email}: subscribe", "blog", "public/newsletter/subscribe", {"email": email})
        if index < confirmed:
            seed.call(f"newsletter {email}: confirm", "blog", "public/newsletter/confirm",
                      {"token": _confirm_token(env, email)})


def _counters(seed: Seed, slugs: list[str]) -> None:
    """View/like counters so cards and the popular list do not all show zero."""
    for slug in slugs:
        seed.call(f"like {slug}", "blog", f"public/posts/{slug}/like")
        for _ in range(2):
            seed.call(f"view {slug}", "blog", f"public/posts/{slug}/view")


def seed(env: EnvFile, seed: Seed, images: Images, dry_run: bool) -> list[str]:
    authors = _authors(env, images, seed, dry_run)
    categories = _categories(seed)
    for name in catalog.BLOG_TAGS:
        seed.call(f"tag {name}", "blog", "tags", {"name": name})
    slugs = _posts(seed, images, authors, categories)
    _counters(seed, slugs)
    _comments(seed, slugs)
    _newsletter(env, seed)
    return slugs

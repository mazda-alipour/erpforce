"""Tests for the edge token verifier shared with auth-service."""
import jwt
import pytest

from app.security import TokenVerifier, UnauthorizedError

SECRET = "test-secret-key-at-least-32-bytes!!"
ISSUER = "erp-auth"


def token(claims: dict) -> str:
    return jwt.encode(claims, SECRET, algorithm="HS256", headers={"issuer": ISSUER})


def make_token(sub="user-1", tid="tenant-1", roles=None, perms=None, exp_offset=3600) -> str:
    import time

    payload = {
        "iss": ISSUER,
        "sub": sub,
        "tid": tid,
        "roles": roles or [],
        "perms": perms or [],
        "exp": int(time.time()) + exp_offset,
    }
    return token(payload)


def test_verifies_valid_token_and_extracts_claims():
    verifier = TokenVerifier(SECRET, ISSUER)
    context = verifier.verify(make_token(roles=["admin"], perms=["invoice.read"]))
    assert context.user_id == "user-1"
    assert context.tenant_id == "tenant-1"
    assert context.has_permission("invoice.read")
    assert not context.has_permission("invoice.write")


def test_rejects_expired_token():
    verifier = TokenVerifier(SECRET, ISSUER)
    with pytest.raises(UnauthorizedError):
        verifier.verify(make_token(exp_offset=-10))


def test_rejects_wrong_signature():
    verifier = TokenVerifier(SECRET, ISSUER)
    forged = jwt.encode({"iss": ISSUER, "sub": "x", "exp": 9999999999}, "other-secret", algorithm="HS256")
    with pytest.raises(UnauthorizedError):
        verifier.verify(forged)


def test_rejects_wrong_issuer():
    verifier = TokenVerifier(SECRET, "other-issuer")
    with pytest.raises(UnauthorizedError):
        verifier.verify(make_token())


def test_verify_header_returns_none_without_bearer():
    verifier = TokenVerifier(SECRET, ISSUER)
    assert verifier.verify_header(None) is None
    assert verifier.verify_header("Basic abc") is None


def test_verify_header_parses_bearer_token():
    verifier = TokenVerifier(SECRET, ISSUER)
    context = verifier.verify_header("Bearer " + make_token())
    assert context is not None
    assert context.user_id == "user-1"

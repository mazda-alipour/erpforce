"""JWT verification shared with auth-service so the gateway authenticates callers at the edge."""
import jwt
from pydantic import BaseModel


class UnauthorizedError(Exception):
    pass


class AuthContext(BaseModel):
    user_id: str
    tenant_id: str
    roles: list[str]
    permissions: list[str]

    def has_permission(self, permission: str) -> bool:
        return "*" in self.permissions or permission in self.permissions


class TokenVerifier:
    def __init__(self, secret: str, issuer: str, algorithm: str = "HS256"):
        self._secret = secret
        self._issuer = issuer
        self._algorithm = algorithm

    def verify(self, token: str) -> AuthContext:
        try:
            claims = jwt.decode(token, self._secret, algorithms=[self._algorithm], issuer=self._issuer)
        except jwt.PyJWTError as exc:
            raise UnauthorizedError(str(exc)) from exc
        return AuthContext(
            user_id=str(claims.get("sub", "")),
            tenant_id=str(claims.get("tid", "")),
            roles=list(claims.get("roles", [])),
            permissions=list(claims.get("perms", [])),
        )

    def verify_header(self, authorization: str | None) -> AuthContext | None:
        if not authorization or not authorization.startswith("Bearer "):
            return None
        return self.verify(authorization[len("Bearer "):].strip())

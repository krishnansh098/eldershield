"""FastAPI dependencies that resolve the current authenticated user from the Bearer token."""

from __future__ import annotations

from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

import jwt

from ..core.security import decode_access_token
from ..schemas.auth import UserProfile

_bearer_required = HTTPBearer(auto_error=True)
_bearer_optional = HTTPBearer(auto_error=False)


def _profile_from_token(token: str) -> UserProfile:
    try:
        payload = decode_access_token(token)
    except jwt.ExpiredSignatureError:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Session expired.")
    except jwt.PyJWTError:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid session.")

    user_id = payload.get("sub")
    phone = payload.get("phone")
    email = payload.get("email")
    if not user_id or (not phone and not email):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid session payload.")
    return UserProfile(user_id=user_id, phone=phone, email=email)


def get_current_user(creds: HTTPAuthorizationCredentials = Depends(_bearer_required)) -> UserProfile:
    """401 if no/invalid token. Use for endpoints that require auth."""
    return _profile_from_token(creds.credentials)


def get_current_user_optional(
    creds: HTTPAuthorizationCredentials | None = Depends(_bearer_optional),
) -> UserProfile | None:
    """Returns the user if a valid Bearer is present, else None. No error if missing."""
    if creds is None or not creds.credentials:
        return None
    try:
        return _profile_from_token(creds.credentials)
    except HTTPException:
        return None  # silently drop invalid token; treat as anonymous

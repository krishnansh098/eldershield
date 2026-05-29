"""
JWT issuance/verification + OTP hashing + password hashing.

- OTPs are short-lived numeric codes, hashed with HMAC-SHA256 keyed on the JWT secret.
- Passwords use bcrypt via passlib (industry standard, slow on purpose).
- JWT payload carries the user's id, plus phone OR email depending on auth path.
"""

from __future__ import annotations

import hashlib
import hmac
import secrets
from datetime import datetime, timezone

import jwt
from passlib.context import CryptContext

from .config import get_settings

# bcrypt with the default cost factor (12 rounds). Tuning higher slows registration
# and login. 12 is the right balance for an MVP/beta.
_pwd_context = CryptContext(schemes=["bcrypt"], deprecated="auto")


# -------- OTP --------

def hash_otp(otp: str) -> str:
    s = get_settings()
    return hmac.new(s.jwt_secret.encode(), otp.encode(), hashlib.sha256).hexdigest()


def verify_otp_hash(otp: str, expected_hash: str) -> bool:
    return hmac.compare_digest(hash_otp(otp), expected_hash)


def generate_otp() -> str:
    """6-digit numeric OTP. Use `secrets` for CSPRNG."""
    return f"{secrets.randbelow(1_000_000):06d}"


# -------- Passwords (bcrypt) --------

def hash_password(plain: str) -> str:
    return _pwd_context.hash(plain)


def verify_password(plain: str, hashed: str | None) -> bool:
    """Constant-time compare. Returns False for any null/blank hash."""
    if not hashed:
        return False
    try:
        return _pwd_context.verify(plain, hashed)
    except Exception:  # noqa: BLE001 — malformed hash → not a match
        return False


# -------- Password reset tokens --------

def generate_reset_token() -> str:
    """32-byte (~43-char) URL-safe random token."""
    return secrets.token_urlsafe(32)


# -------- JWT --------

def create_access_token(*, user_id: str, phone: str | None = None, email: str | None = None) -> str:
    s = get_settings()
    now = datetime.now(tz=timezone.utc)
    payload: dict = {
        "sub": user_id,
        "iat": int(now.timestamp()),
        "exp": int(now.timestamp()) + s.jwt_ttl_seconds,
    }
    if phone:
        payload["phone"] = phone
    if email:
        payload["email"] = email
    return jwt.encode(payload, s.jwt_secret, algorithm=s.jwt_algorithm)


def decode_access_token(token: str) -> dict:
    """Returns the JWT payload, or raises jwt.PyJWTError on failure."""
    s = get_settings()
    return jwt.decode(token, s.jwt_secret, algorithms=[s.jwt_algorithm])

"""
Auth API Router — two paths share the same user table:
- Phone-OTP: /auth/request-otp, /auth/verify-otp     (existing)
- Email/password: /auth/register, /auth/login,
                  /auth/password-reset, /auth/password-reset/confirm

Common:
- GET   /auth/me        (Bearer required)
- PATCH /auth/me        (update display name)
"""

from __future__ import annotations

import logging
import time
import uuid

from fastapi import APIRouter, Depends, HTTPException, status

from ..core.config import get_settings
from ..core.security import (
    create_access_token,
    generate_reset_token,
    hash_password,
    verify_password,
)
from ..dependencies.auth import get_current_user
from ..models.database import PasswordResetModel, UserModel
from ..schemas.auth import (
    AuthResponse,
    LoginRequest,
    PasswordResetConfirmRequest,
    PasswordResetRequest,
    RegisterRequest,
    RequestOtpRequest,
    RequestOtpResponse,
    UpdateProfileRequest,
    UserProfile,
    VerifyOtpRequest,
)
from ..services.auth import OtpStatus, get_otp_service

router = APIRouter()
logger = logging.getLogger(__name__)

PASSWORD_RESET_TTL_SECONDS = 30 * 60


def _profile_for(user_row: dict) -> UserProfile:
    return UserProfile(
        user_id=user_row["id"],
        phone=user_row.get("phone"),
        email=user_row.get("email"),
        name=user_row.get("display_name") or user_row.get("name"),
    )


# -------- Phone-OTP path --------

@router.post("/auth/request-otp", response_model=RequestOtpResponse)
async def request_otp(request: RequestOtpRequest) -> RequestOtpResponse:
    status_, expires_in, cooldown = await get_otp_service().request_otp(request.phone)
    if status_ == OtpStatus.COOLDOWN:
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail=f"Please wait {cooldown}s before requesting another code.",
        )
    return RequestOtpResponse(ok=True, expires_in_seconds=expires_in, cooldown_seconds=cooldown)


@router.post("/auth/verify-otp", response_model=AuthResponse)
async def verify_otp(request: VerifyOtpRequest) -> AuthResponse:
    result = await get_otp_service().verify_otp(request.phone, request.otp)
    if result == OtpStatus.INVALID:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="That code isn't right. Try again.")
    if result == OtpStatus.EXPIRED:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="That code has expired. Request a new one.")
    if result == OtpStatus.LOCKED:
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail="Too many wrong attempts. Request a new code in a few minutes.",
        )

    user_id = _find_or_create_phone_user(request.phone)
    user_row = UserModel.get_user(user_id) or {"id": user_id, "phone": request.phone}
    token = create_access_token(user_id=user_id, phone=request.phone)
    return AuthResponse(access_token=token, user=_profile_for(user_row))


# -------- Email/password path --------

@router.post("/auth/register", response_model=AuthResponse, status_code=status.HTTP_201_CREATED)
async def register(request: RegisterRequest) -> AuthResponse:
    existing = UserModel.get_by_email(request.email)
    if existing:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="An account already exists for this email. Try signing in instead.",
        )
    user_id = str(uuid.uuid4())
    created = UserModel.create_email_user(
        user_id=user_id,
        email=request.email,
        password_hash=hash_password(request.password),
        display_name=request.name,
    )
    if not created:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Account creation failed (email may have just been taken).",
        )
    token = create_access_token(user_id=user_id, email=request.email)
    profile = UserProfile(user_id=user_id, email=request.email, name=request.name)
    return AuthResponse(access_token=token, user=profile)


@router.post("/auth/login", response_model=AuthResponse)
async def login(request: LoginRequest) -> AuthResponse:
    user = UserModel.get_by_email(request.email)
    # Constant-ish-time response: always do a hash verify, even on missing user,
    # to avoid leaking which emails are registered.
    if not verify_password(request.password, user.get("password_hash") if user else None):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Wrong email or password.",
        )
    assert user is not None  # narrowed by verify_password above
    token = create_access_token(user_id=user["id"], email=user["email"])
    return AuthResponse(access_token=token, user=_profile_for(user))


@router.post("/auth/password-reset")
async def password_reset(request: PasswordResetRequest) -> dict:
    """Always returns 200 — we don't leak whether an account exists."""
    user = UserModel.get_by_email(request.email)
    if user is not None:
        token = generate_reset_token()
        expires_at = int(time.time()) + PASSWORD_RESET_TTL_SECONDS
        PasswordResetModel.create(token, user["id"], expires_at)
        # Mock email delivery: log the token. Real impl swaps this for SendGrid/Resend.
        if get_settings().otp_log_in_dev:
            logger.warning(
                "=== DEV PASSWORD RESET token for %s: %s (valid %ds) ===",
                request.email, token, PASSWORD_RESET_TTL_SECONDS,
            )
    return {"ok": True, "expires_in_seconds": PASSWORD_RESET_TTL_SECONDS}


@router.post("/auth/password-reset/confirm", response_model=AuthResponse)
async def password_reset_confirm(request: PasswordResetConfirmRequest) -> AuthResponse:
    user_id = PasswordResetModel.consume(request.token, int(time.time()))
    if not user_id:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="This reset link is invalid or has expired. Please request a new one.",
        )
    UserModel.update_password_hash(user_id, hash_password(request.password))
    user = UserModel.get_user(user_id)
    assert user is not None
    token = create_access_token(user_id=user_id, email=user.get("email"), phone=user.get("phone"))
    return AuthResponse(access_token=token, user=_profile_for(user))


# -------- Profile --------

@router.get("/auth/me", response_model=UserProfile)
async def me(current: UserProfile = Depends(get_current_user)) -> UserProfile:
    # Always re-read the row so the response carries fresh display_name / email_verified.
    row = UserModel.get_user(current.user_id)
    return _profile_for(row) if row else current


@router.patch("/auth/me", response_model=UserProfile)
async def update_me(
    request: UpdateProfileRequest,
    current: UserProfile = Depends(get_current_user),
) -> UserProfile:
    if request.name is not None:
        UserModel.update_profile(current.user_id, request.name.strip() or None)
    row = UserModel.get_user(current.user_id)
    return _profile_for(row) if row else current


# -------- Internals --------

def _find_or_create_phone_user(phone: str) -> str:
    existing = UserModel.get_by_phone(phone)
    if existing:
        return existing["id"]
    user_id = str(uuid.uuid4())
    UserModel.save_user(user_id=user_id, phone=phone)
    return user_id

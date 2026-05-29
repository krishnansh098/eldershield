"""Pydantic schemas for the auth API (phone-OTP + email/password)."""

from __future__ import annotations

import re

from pydantic import BaseModel, EmailStr, Field, field_validator

_PHONE_RE = re.compile(r"^\+?[0-9]{8,15}$")
_PASSWORD_MIN = 8


# -------- Phone-OTP path (existing) --------

class RequestOtpRequest(BaseModel):
    phone: str = Field(min_length=8, max_length=20)

    @field_validator("phone")
    @classmethod
    def _normalize(cls, v: str) -> str:
        digits = re.sub(r"\D", "", v)
        if not (8 <= len(digits) <= 15):
            raise ValueError("Phone must be 8-15 digits.")
        if len(digits) == 10:
            digits = "91" + digits
        return "+" + digits


class RequestOtpResponse(BaseModel):
    ok: bool = True
    expires_in_seconds: int
    cooldown_seconds: int


class VerifyOtpRequest(BaseModel):
    phone: str
    otp: str = Field(min_length=4, max_length=8)

    @field_validator("phone")
    @classmethod
    def _normalize_phone(cls, v: str) -> str:
        digits = re.sub(r"\D", "", v)
        if len(digits) == 10:
            digits = "91" + digits
        return "+" + digits

    @field_validator("otp")
    @classmethod
    def _normalize_otp(cls, v: str) -> str:
        digits = re.sub(r"\D", "", v)
        if len(digits) < 4:
            raise ValueError("OTP must contain digits.")
        return digits


# -------- Profile --------

class UserProfile(BaseModel):
    user_id: str
    phone: str | None = None
    email: str | None = None
    name: str | None = None


class UpdateProfileRequest(BaseModel):
    name: str | None = Field(default=None, max_length=80)


# -------- Email/password path (new) --------

class RegisterRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=_PASSWORD_MIN, max_length=128)
    name: str | None = Field(default=None, max_length=80)

    @field_validator("email")
    @classmethod
    def _normalize_email(cls, v: str) -> str:
        return v.strip().lower()


class LoginRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=1, max_length=128)

    @field_validator("email")
    @classmethod
    def _normalize_email(cls, v: str) -> str:
        return v.strip().lower()


class PasswordResetRequest(BaseModel):
    email: EmailStr

    @field_validator("email")
    @classmethod
    def _normalize_email(cls, v: str) -> str:
        return v.strip().lower()


class PasswordResetConfirmRequest(BaseModel):
    token: str = Field(min_length=10, max_length=128)
    password: str = Field(min_length=_PASSWORD_MIN, max_length=128)


# -------- Unified token-bearing response --------

class AuthResponse(BaseModel):
    access_token: str
    token_type: str = "Bearer"
    user: UserProfile


# Backwards compatibility for the existing /auth/verify-otp callers.
VerifyOtpResponse = AuthResponse

"""
Centralized configuration. All env vars and tunables live here.
12-factor: nothing hard-coded, sensible local defaults, no secrets in repo.
"""

from functools import lru_cache
from typing import Literal

from pydantic import Field
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )

    # General
    env: Literal["dev", "staging", "prod"] = "dev"
    log_level: str = "INFO"

    # API
    cors_origins: list[str] = Field(default_factory=lambda: ["*"])

    # AI
    llm_provider: Literal["null", "gemini", "openai"] = "null"
    gemini_api_key: str | None = None
    gemini_model: str = "gemini-2.0-flash"
    openai_api_key: str | None = None
    openai_model: str = "gpt-4o-mini"
    llm_timeout_seconds: float = 8.0

    # Risk fusion thresholds (confidence-band → SUSPICIOUS gate)
    safe_confidence_floor: float = 0.85
    scam_confidence_floor: float = 0.75

    # URL check
    # Get a key at https://console.cloud.google.com/apis/api/safebrowsing.googleapis.com
    # If unset, URL check falls back to heuristics only.
    safe_browsing_api_key: str | None = None

    # Auth
    jwt_secret: str = "dev-only-change-me-in-prod-please-please-please"
    jwt_algorithm: str = "HS256"
    jwt_ttl_seconds: int = 60 * 60 * 24 * 7   # 7 days
    otp_ttl_seconds: int = 300                 # 5 minutes
    otp_max_attempts: int = 5
    otp_resend_cooldown_seconds: int = 60
    # In dev, the OTP is printed to the backend log so you can read it without an SMS gateway.
    # In prod, set this to false and wire an SMS provider in services/auth/otp_service.py.
    otp_log_in_dev: bool = True


@lru_cache
def get_settings() -> Settings:
    return Settings()

"""
OTP issuance + verification.

MVP storage: in-process dict with per-phone state. Single-worker process only —
moving to multi-worker requires Redis or a DB-backed store. The interface is
intentionally narrow so swapping the backing store is one file change.

Production SMS delivery: this module just produces the OTP and logs it. Wire an
SMS provider (MSG91 / Twilio / KaleyraIO) inside `_deliver_otp` and flip
`settings.otp_log_in_dev` off.
"""

from __future__ import annotations

import asyncio
import logging
from dataclasses import dataclass
from enum import Enum
from time import monotonic

from ...core.config import Settings, get_settings
from ...core.security import generate_otp, hash_otp, verify_otp_hash

logger = logging.getLogger(__name__)


class OtpStatus(str, Enum):
    OK = "ok"
    COOLDOWN = "cooldown"
    INVALID = "invalid"
    EXPIRED = "expired"
    LOCKED = "locked"


@dataclass
class _OtpRecord:
    otp_hash: str
    expires_at: float          # monotonic seconds
    attempts_remaining: int


class OtpService:
    def __init__(self, settings: Settings | None = None):
        self._settings = settings or get_settings()
        self._store: dict[str, _OtpRecord] = {}
        # Cooldowns live separately from OTP records so they survive consumption.
        # Prevents an attacker from spam-requesting OTPs to a victim's phone.
        self._next_request_at: dict[str, float] = {}
        self._lock = asyncio.Lock()

    async def request_otp(self, phone: str) -> tuple[OtpStatus, int, int]:
        """Returns (status, expires_in, cooldown). On COOLDOWN, expires_in is 0."""
        async with self._lock:
            now = monotonic()
            next_allowed = self._next_request_at.get(phone, 0.0)
            if next_allowed > now:
                return OtpStatus.COOLDOWN, 0, int(next_allowed - now)

            otp = generate_otp()
            self._store[phone] = _OtpRecord(
                otp_hash=hash_otp(otp),
                expires_at=now + self._settings.otp_ttl_seconds,
                attempts_remaining=self._settings.otp_max_attempts,
            )
            self._next_request_at[phone] = now + self._settings.otp_resend_cooldown_seconds

        await self._deliver_otp(phone, otp)
        return OtpStatus.OK, self._settings.otp_ttl_seconds, self._settings.otp_resend_cooldown_seconds

    async def verify_otp(self, phone: str, otp: str) -> OtpStatus:
        async with self._lock:
            record = self._store.get(phone)
            if record is None:
                return OtpStatus.INVALID
            now = monotonic()
            if record.expires_at < now:
                self._store.pop(phone, None)
                return OtpStatus.EXPIRED
            if record.attempts_remaining <= 0:
                return OtpStatus.LOCKED
            if not verify_otp_hash(otp, record.otp_hash):
                record.attempts_remaining -= 1
                if record.attempts_remaining <= 0:
                    # Keep the record so subsequent attempts return LOCKED instead of INVALID.
                    return OtpStatus.LOCKED
                return OtpStatus.INVALID
            # Success — consume.
            self._store.pop(phone, None)
            return OtpStatus.OK

    async def _deliver_otp(self, phone: str, otp: str) -> None:
        if self._settings.otp_log_in_dev:
            # Visible in the backend stdout / log file. Read it during development.
            logger.warning("=== DEV OTP for %s: %s (valid %ss) ===", phone, otp, self._settings.otp_ttl_seconds)
        # In prod, plug in your SMS provider here. Example:
        #   await sms_client.send(to=phone, body=f"Your ElderShield code is {otp}")


_singleton: OtpService | None = None


def get_otp_service() -> OtpService:
    global _singleton
    if _singleton is None:
        _singleton = OtpService()
    return _singleton

"""
Elder ↔ guardian pairing via 6-digit codes.

Flow:
  1. Elder calls `generate(elder_user_id)` → gets a 6-digit code (TTL 10 min).
  2. Elder shows the code to the prospective guardian in person / on a call.
  3. Guardian calls `redeem(code, guardian_user_id)` → creates an active GuardianLink.

Codes are single-use. Pure-numeric 6 digits keep them easy to read aloud for
elderly users, with enough entropy (1M space) given the 10-min TTL + rate limit
to make brute force infeasible in practice.
"""

from __future__ import annotations

import secrets
import time
from dataclasses import dataclass
from enum import Enum

from ...models.database import GuardianLinkModel, PairCodeModel


class RedeemResult(str, Enum):
    OK = "ok"
    INVALID = "invalid"
    EXPIRED = "expired"
    USED = "used"
    SELF_LINK = "self_link"


@dataclass
class GeneratedCode:
    code: str
    expires_at_epoch: int   # absolute, seconds since epoch
    ttl_seconds: int


class PairingService:
    CODE_TTL_SECONDS = 10 * 60

    def generate(self, elder_user_id: str) -> GeneratedCode:
        code = self._random_code()
        expires_at = int(time.time()) + self.CODE_TTL_SECONDS
        PairCodeModel.save(code, elder_user_id, expires_at)
        return GeneratedCode(code=code, expires_at_epoch=expires_at, ttl_seconds=self.CODE_TTL_SECONDS)

    def redeem(self, code: str, guardian_user_id: str) -> tuple[RedeemResult, str | None]:
        """
        Returns (status, elder_user_id_on_ok).
        """
        cleaned = "".join(c for c in code if c.isdigit())
        if len(cleaned) != 6:
            return RedeemResult.INVALID, None
        result = PairCodeModel.consume(cleaned, int(time.time()))
        if result is None:
            return RedeemResult.INVALID, None
        if result.get("status") == "used":
            return RedeemResult.USED, None
        if result.get("status") == "expired":
            return RedeemResult.EXPIRED, None
        elder_id = result.get("elder_user_id")
        if elder_id == guardian_user_id:
            # You can't be your own guardian. Roll back the consumption by not
            # creating the link; the code is now marked used either way (single-use is fine).
            return RedeemResult.SELF_LINK, None
        PairCodeModel.attach_redeemer(cleaned, guardian_user_id)
        GuardianLinkModel.create(elder_user_id=elder_id, guardian_user_id=guardian_user_id)
        return RedeemResult.OK, elder_id

    @staticmethod
    def _random_code() -> str:
        return f"{secrets.randbelow(1_000_000):06d}"


_singleton: PairingService | None = None


def get_pairing_service() -> PairingService:
    global _singleton
    if _singleton is None:
        _singleton = PairingService()
    return _singleton

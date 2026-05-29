"""
Google Safe Browsing v4 client.

Optional: when no API key is configured, we use a `NullSafeBrowsing` that
always returns "unknown" — the heuristics layer carries the verdict alone.

Free tier limits (10k requests/day) are plenty for MVP. Get a key at
https://console.cloud.google.com/apis/api/safebrowsing.googleapis.com
"""

from __future__ import annotations

import abc
import logging
from dataclasses import dataclass, field

import httpx

from ...core.config import Settings, get_settings

logger = logging.getLogger(__name__)


@dataclass
class SafeBrowsingResult:
    matched: bool = False
    threat_types: list[str] = field(default_factory=list)  # MALWARE, SOCIAL_ENGINEERING, etc.


class SafeBrowsing(abc.ABC):
    @abc.abstractmethod
    async def check(self, url: str) -> SafeBrowsingResult: ...


class NullSafeBrowsing(SafeBrowsing):
    async def check(self, url: str) -> SafeBrowsingResult:
        return SafeBrowsingResult(matched=False)


class GoogleSafeBrowsing(SafeBrowsing):
    _ENDPOINT = "https://safebrowsing.googleapis.com/v4/threatMatches:find"

    def __init__(self, api_key: str, timeout: float = 4.0):
        self._api_key = api_key
        self._timeout = timeout

    async def check(self, url: str) -> SafeBrowsingResult:
        payload = {
            "client": {"clientId": "eldershield", "clientVersion": "0.1.0"},
            "threatInfo": {
                "threatTypes": [
                    "MALWARE",
                    "SOCIAL_ENGINEERING",
                    "UNWANTED_SOFTWARE",
                    "POTENTIALLY_HARMFUL_APPLICATION",
                ],
                "platformTypes": ["ANY_PLATFORM"],
                "threatEntryTypes": ["URL"],
                "threatEntries": [{"url": url}],
            },
        }
        try:
            async with httpx.AsyncClient(timeout=self._timeout) as client:
                response = await client.post(
                    self._ENDPOINT,
                    params={"key": self._api_key},
                    json=payload,
                )
                response.raise_for_status()
                data = response.json()
        except Exception:  # noqa: BLE001 — graceful degradation, never fail the whole check
            logger.exception("Safe Browsing call failed")
            return SafeBrowsingResult(matched=False)

        matches = data.get("matches") or []
        if not matches:
            return SafeBrowsingResult(matched=False)
        threat_types = sorted({m.get("threatType", "") for m in matches if m.get("threatType")})
        return SafeBrowsingResult(matched=True, threat_types=threat_types)


def get_safe_browsing(settings: Settings | None = None) -> SafeBrowsing:
    s = settings or get_settings()
    if s.safe_browsing_api_key:
        return GoogleSafeBrowsing(s.safe_browsing_api_key)
    return NullSafeBrowsing()

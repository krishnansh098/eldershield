"""
Main URL-check entry point. Combines parser + heuristics + Safe Browsing
into a single `UrlRisk` consumed by the router and the Reasoner.
"""

from __future__ import annotations

import logging
from dataclasses import dataclass, field
from typing import Literal

from ...core.config import Settings, get_settings
from ..sender_verify.registry import KNOWN_BANK_DOMAINS
from .heuristics import Signal, evaluate
from .parser import ParsedUrl, parse_url
from .safe_browsing import SafeBrowsing, get_safe_browsing

logger = logging.getLogger(__name__)

Verdict = Literal["safe", "suspicious", "dangerous", "unknown"]


@dataclass
class UrlRisk:
    url: str
    verdict: Verdict
    reasons: list[str] = field(default_factory=list)
    safe_action: str = ""
    matched_org: str | None = None
    threat_types: list[str] = field(default_factory=list)  # from Safe Browsing


_VERDICT_RANK = {"safe": 0, "unknown": 0, "suspicious": 1, "dangerous": 2}


def _highest(*verdicts: Verdict) -> Verdict:
    """Return the worst of the supplied verdicts."""
    return max(verdicts, key=lambda v: _VERDICT_RANK[v])


class UrlChecker:
    def __init__(self, sb: SafeBrowsing | None = None, settings: Settings | None = None):
        self._settings = settings or get_settings()
        self._sb = sb or get_safe_browsing(self._settings)

    async def check(self, raw: str) -> UrlRisk:
        parsed = parse_url(raw)
        if parsed is None:
            return UrlRisk(
                url=raw or "",
                verdict="unknown",
                reasons=["This doesn't look like a web address."],
                safe_action="Make sure you've pasted the full link.",
            )

        signals: list[Signal] = evaluate(parsed)
        sb_result = await self._sb.check(parsed.normalized)

        # Verdict fusion: max(heuristic severities, safe-browsing match)
        heuristic_verdict: Verdict = "safe"
        for s in signals:
            if _VERDICT_RANK[s.severity] > _VERDICT_RANK[heuristic_verdict]:
                heuristic_verdict = s.severity

        sb_verdict: Verdict = "dangerous" if sb_result.matched else "safe"
        final = _highest(heuristic_verdict, sb_verdict)

        # If the host IS a verified known-good domain (and we have zero negative signals
        # and Safe Browsing is clean), surface that as a reassurance.
        matched_org = _matched_known_org(parsed)
        reasons = [s.reason for s in signals]
        if sb_result.matched:
            reasons.append("Google's safe-browsing list flagged this address as dangerous.")
        if matched_org and final == "safe":
            reasons.insert(0, f"This is the real {matched_org} website.")

        return UrlRisk(
            url=parsed.normalized,
            verdict=final,
            reasons=reasons,
            safe_action=_safe_action_for(final, parsed),
            matched_org=matched_org,
            threat_types=sb_result.threat_types,
        )


def _matched_known_org(parsed: ParsedUrl) -> str | None:
    host = parsed.host
    if host in KNOWN_BANK_DOMAINS:
        return KNOWN_BANK_DOMAINS[host]
    for known, org in KNOWN_BANK_DOMAINS.items():
        if host.endswith("." + known):
            return org
    return None


def _safe_action_for(verdict: Verdict, parsed: ParsedUrl) -> str:
    if verdict == "dangerous":
        return "Do not open this link. Delete the message it came from."
    if verdict == "suspicious":
        return ("If unsure, open the company's app or type their website yourself in your browser. "
                "Don't click the link in the message.")
    if verdict == "safe":
        return "This link looks safe to open. Still, never share OTPs or passwords on any website."
    return "Make sure you've pasted the full link."


_singleton: UrlChecker | None = None


def get_url_checker() -> UrlChecker:
    global _singleton
    if _singleton is None:
        _singleton = UrlChecker()
    return _singleton


async def verify_url(raw: str) -> UrlRisk:
    """Module-level convenience for callers that don't want the singleton."""
    return await get_url_checker().check(raw)

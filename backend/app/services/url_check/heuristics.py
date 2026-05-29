"""
Deterministic, fast, offline URL heuristics.

Each rule emits a `Signal` with a severity tier ("safe" | "suspicious" | "dangerous")
plus a plain-language reason for the user. The verifier merges these with the
Safe Browsing verdict.
"""

from __future__ import annotations

from dataclasses import dataclass
from typing import Literal

from ..sender_verify.confusables import find_lookalike
from ..sender_verify.registry import KNOWN_BANK_DOMAINS
from .parser import ParsedUrl

Severity = Literal["safe", "suspicious", "dangerous"]


@dataclass(frozen=True)
class Signal:
    severity: Severity
    reason: str


# URL shorteners — scammers love these because they hide the real destination.
_SHORTENERS: frozenset[str] = frozenset({
    "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "buff.ly",
    "rebrand.ly", "shorturl.at", "cutt.ly", "rb.gy", "ow.ly",
    "tiny.cc", "soo.gd", "lnkd.in", "fb.me", "wa.me",
})

# TLDs with disproportionate scam usage (cheap registration, weak abuse handling).
_SUSPICIOUS_TLDS: frozenset[str] = frozenset({
    "tk", "ml", "ga", "cf", "gq",        # Freenom
    "top", "xyz", "click", "loan",
    "country", "stream", "download", "men",
    "win", "bid", "kim", "review", "party",
})


def evaluate(parsed: ParsedUrl) -> list[Signal]:
    """Run every heuristic and return all emitted signals (may be empty)."""
    signals: list[Signal] = []

    # 1. Plain IP address as host — legit sites virtually never do this.
    if parsed.is_ip_literal:
        signals.append(Signal("dangerous", "This link points to a raw IP address. Real websites never do this."))

    # 2. URL shortener.
    if parsed.host in _SHORTENERS:
        signals.append(Signal("suspicious", "This link is shortened — you can't tell where it really goes until you click."))

    # 3. HTTP (not HTTPS), only if the user explicitly typed it. Auto-prepended
    # http:// for bare domains isn't worth flagging — the elder didn't choose it.
    if parsed.scheme == "http" and parsed.scheme_explicit:
        signals.append(Signal("suspicious", "This link uses HTTP (not the safer HTTPS). Be extra careful."))

    # 4. Suspicious TLD.
    tld = parsed.host.rsplit(".", 1)[-1]
    if tld in _SUSPICIOUS_TLDS:
        signals.append(Signal("suspicious", f"The website ending '.{tld}' is often used by scammers."))

    # 5. Punycode (IDN homograph attack).
    if "xn--" in parsed.host:
        signals.append(Signal("dangerous", "This web address uses hidden foreign characters to look like a real site."))

    # 6. Lookalike to a known bank/brand (re-uses confusables from sender_verify).
    if parsed.host not in KNOWN_BANK_DOMAINS and not _matches_known_subdomain(parsed.host):
        # Compare just the registrable-ish portion (everything before the TLD).
        # Cheap: use the full host. Levenshtein is small here.
        look = find_lookalike(parsed.host, KNOWN_BANK_DOMAINS)
        if look is not None:
            matched_key, org, _ = look
            signals.append(Signal(
                "dangerous",
                f"This link pretends to be {org} — the real address is '{matched_key}', not '{parsed.host}'.",
            ))

    # 7. Excessive subdomains used to mask a deceptive label (e.g. sbi.secure.update.example.com).
    if parsed.host.count(".") >= 4:
        signals.append(Signal("suspicious", "This web address has many parts joined together, which is a common trick."))

    # 8. Bank/brand keyword in subdomain but real domain elsewhere
    # (e.g. sbi-login.malicious.com — "sbi" appears but it's NOT an sbi.* domain).
    for known_domain, org in KNOWN_BANK_DOMAINS.items():
        brand = known_domain.split(".")[0]   # "sbi", "hdfcbank", etc.
        if len(brand) < 3:
            continue
        if brand in parsed.host and not _is_under_known_domain(parsed.host):
            signals.append(Signal(
                "dangerous",
                f"This address mentions {org} but isn't really their website.",
            ))
            break

    return signals


def _matches_known_subdomain(host: str) -> bool:
    for known in KNOWN_BANK_DOMAINS:
        if host == known or host.endswith("." + known):
            return True
    return False


def _is_under_known_domain(host: str) -> bool:
    return _matches_known_subdomain(host)

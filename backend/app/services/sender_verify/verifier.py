"""
Main entry point for sender verification.

`verify_sender(raw_sender)` returns a SenderRisk with a verdict, signals,
and (optionally) the matched known org. The Reasoner consumes this to
adjust the final risk band and the user-facing reasoning.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from typing import Literal

from .confusables import find_lookalike
from .parser import ParsedSender, parse_sender
from .registry import (
    FREE_EMAIL_DOMAINS,
    IMPERSONATION_KEYWORDS,
    KNOWN_BANK_DOMAINS,
    KNOWN_SMS_SENDER_IDS,
)

Verdict = Literal[
    "verified",
    "unknown",
    "lookalike",
    "freemail_impersonator",
    "untrusted_mobile",
]


@dataclass
class SenderRisk:
    sender_type: str            # "phone" | "sms_sender_id" | "email" | "unknown" | "none"
    verdict: Verdict | Literal["none"]
    signals: list[str] = field(default_factory=list)
    known_org: str | None = None
    matched_against: str | None = None  # for lookalikes, what they tried to imitate


def verify_sender(raw_sender: str | None) -> SenderRisk:
    parsed = parse_sender(raw_sender)
    if parsed is None:
        return SenderRisk(sender_type="none", verdict="none")

    if parsed.sender_type == "email":
        return _verify_email(parsed)
    if parsed.sender_type == "sms_sender_id":
        return _verify_sms_sender_id(parsed)
    if parsed.sender_type == "phone":
        return _verify_phone(parsed)
    return SenderRisk(
        sender_type="unknown",
        verdict="unknown",
        signals=["This sender doesn't match a phone, SMS sender ID, or email format."],
    )


# ---------- Email ----------

def _verify_email(parsed: ParsedSender) -> SenderRisk:
    local, _, domain = parsed.normalized.partition("@")

    # Exact known-good domain (or subdomain of one)
    known_match = _match_known_domain(domain)
    if known_match is not None:
        org = KNOWN_BANK_DOMAINS[known_match]
        return SenderRisk(
            sender_type="email",
            verdict="verified",
            known_org=org,
            signals=[f"This email is from a verified {org} domain."],
        )

    # Freemail impersonation: gmail/yahoo/etc with a bank-like local-part
    if domain in FREE_EMAIL_DOMAINS:
        impersonated = _impersonation_in_local(local)
        if impersonated:
            return SenderRisk(
                sender_type="email",
                verdict="freemail_impersonator",
                matched_against=impersonated,
                signals=[
                    f"This is a free email account pretending to be from {impersonated.upper()}.",
                    "Real banks and companies never email from gmail or yahoo addresses.",
                ],
            )
        return SenderRisk(
            sender_type="email",
            verdict="unknown",
            signals=["This is a free webmail account — fine for personal mail, not for a bank."],
        )

    # Lookalike domain (typosquat)
    look = find_lookalike(domain, KNOWN_BANK_DOMAINS)
    if look is not None:
        matched_key, org, _ = look
        return SenderRisk(
            sender_type="email",
            verdict="lookalike",
            known_org=org,
            matched_against=matched_key,
            signals=[
                f"This email pretends to be {org} but the address is fake — close to '{matched_key}' but not the real one.",
            ],
        )

    return SenderRisk(
        sender_type="email",
        verdict="unknown",
        signals=["This email isn't from a domain we recognize."],
    )


def _match_known_domain(domain: str) -> str | None:
    domain = domain.lower()
    if domain in KNOWN_BANK_DOMAINS:
        return domain
    for known in KNOWN_BANK_DOMAINS:
        if domain.endswith("." + known):
            return known
    return None


def _impersonation_in_local(local: str) -> str | None:
    """Return the first impersonation keyword found in the local-part, or None."""
    lower = local.lower()
    for kw in IMPERSONATION_KEYWORDS:
        if kw in lower:
            return kw
    return None


# ---------- SMS sender ID ----------

def _verify_sms_sender_id(parsed: ParsedSender) -> SenderRisk:
    sid = parsed.normalized
    if sid in KNOWN_SMS_SENDER_IDS:
        org = KNOWN_SMS_SENDER_IDS[sid]
        return SenderRisk(
            sender_type="sms_sender_id",
            verdict="verified",
            known_org=org,
            signals=[f"This SMS is from a verified {org} sender ID."],
        )

    look = find_lookalike(sid, KNOWN_SMS_SENDER_IDS)
    if look is not None:
        matched_key, org, _ = look
        return SenderRisk(
            sender_type="sms_sender_id",
            verdict="lookalike",
            known_org=org,
            matched_against=matched_key,
            signals=[
                f"This sender ID looks like {org} but isn't the real one — close to '{matched_key}'.",
            ],
        )

    return SenderRisk(
        sender_type="sms_sender_id",
        verdict="unknown",
        signals=["This SMS sender ID isn't one we recognize."],
    )


# ---------- Phone ----------

def _verify_phone(parsed: ParsedSender) -> SenderRisk:
    digits = parsed.normalized
    # Indian mobile: 10 digits, starts 6-9. Or international with +91.
    looks_indian_mobile = (len(digits) == 10 and digits[0] in "6789") or (
        len(digits) == 12 and digits.startswith("91") and digits[2] in "6789"
    )
    if looks_indian_mobile:
        return SenderRisk(
            sender_type="phone",
            verdict="untrusted_mobile",
            signals=[
                "This is a personal mobile number. Real banks send SMS from short sender IDs (like 'VM-HDFCBK'), not from mobile numbers.",
            ],
        )
    return SenderRisk(
        sender_type="phone",
        verdict="unknown",
        signals=["This phone number isn't one we recognize."],
    )

"""
Detect what kind of "sender" the user pasted: phone, SMS sender ID, email, or unknown.

Indian SMS senders follow a DLT (Distributed Ledger Telecom) convention:
two-letter operator/header prefix + dash + 6-char alphanumeric body, e.g.
"VM-HDFCBK", "AD-SBIBNK". Real bank/OTP traffic comes from these IDs, never
from a random 10-digit mobile number.
"""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import Literal

SenderType = Literal["phone", "sms_sender_id", "email", "unknown"]

# DLT 6-char header: e.g. "VM-HDFCBK", "AX-SBIBNK"
_DLT_RE = re.compile(r"^[A-Za-z]{2}-([A-Za-z0-9]{6})$")
# Bare alphanumeric short code 3-11 chars (some carriers strip the prefix)
_SHORTCODE_RE = re.compile(r"^[A-Za-z][A-Za-z0-9]{2,10}$")
# Email — light validation, not a full RFC parser
_EMAIL_RE = re.compile(r"^[\w.+\-]+@([\w\-]+\.)+[A-Za-z]{2,}$")
# Phone — 10-15 digits, allow + and separators
_PHONE_RE = re.compile(r"^\+?[\d\s\-()]{8,18}$")


@dataclass(frozen=True)
class ParsedSender:
    raw: str
    normalized: str
    sender_type: SenderType


def parse_sender(raw: str | None) -> ParsedSender | None:
    """Return a ParsedSender, or None if input is empty/blank."""
    if not raw or not raw.strip():
        return None
    cleaned = raw.strip()

    if _EMAIL_RE.match(cleaned):
        return ParsedSender(raw=cleaned, normalized=cleaned.lower(), sender_type="email")

    # DLT-format alphanumeric SMS sender ID
    m = _DLT_RE.match(cleaned)
    if m:
        return ParsedSender(raw=cleaned, normalized=m.group(1).upper(), sender_type="sms_sender_id")

    if _SHORTCODE_RE.match(cleaned):
        return ParsedSender(raw=cleaned, normalized=cleaned.upper(), sender_type="sms_sender_id")

    if _PHONE_RE.match(cleaned):
        digits = re.sub(r"\D", "", cleaned)
        return ParsedSender(raw=cleaned, normalized=digits, sender_type="phone")

    return ParsedSender(raw=cleaned, normalized=cleaned, sender_type="unknown")

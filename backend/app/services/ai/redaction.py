"""
PII redaction applied BEFORE sending the message to any external LLM.

Goal: strip the highest-risk identifiers (OTPs, card numbers, account numbers,
email addresses, phone numbers) so they never leave our infrastructure.
Trade-off: redaction reduces some classifier signal — acceptable because the
local ML model already classified on the raw text.
"""

import re

_REDACTORS: list[tuple[re.Pattern[str], str]] = [
    # 4-8 digit OTP-shaped tokens flanked by non-digits or string boundaries
    (re.compile(r"(?<!\d)(\d{4,8})(?!\d)"), "[REDACTED-NUMBER]"),
    # 13-19 digit card numbers (with optional spaces/dashes)
    (re.compile(r"\b(?:\d[ -]*?){13,19}\b"), "[REDACTED-CARD]"),
    # Emails
    (re.compile(r"\b[\w._%+-]+@[\w.-]+\.[A-Za-z]{2,}\b"), "[REDACTED-EMAIL]"),
    # Phone numbers (loose; tuned for IN/US patterns)
    (re.compile(r"\+?\d[\d\s\-()]{7,}\d"), "[REDACTED-PHONE]"),
    # UPI handles (handle@bank)
    (re.compile(r"\b[\w.\-]{2,}@(?:ybl|paytm|okhdfcbank|okicici|oksbi|okaxis|upi)\b"), "[REDACTED-UPI]"),
]


def redact(text: str) -> str:
    """Apply all redactions in order. Idempotent — safe to call twice."""
    out = text
    for pattern, replacement in _REDACTORS:
        out = pattern.sub(replacement, out)
    return out

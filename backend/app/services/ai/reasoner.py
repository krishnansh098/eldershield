"""
The Reasoner fuses three signals into one verdict:

    1. TF-IDF / Multinomial NB classifier  (fast, deterministic, weak on novel scams)
    2. Sender verification                 (DLT IDs, lookalikes, freemail impersonators)
    3. LLM reasoning                       (Gemini or OpenAI, structured JSON output)

Then a small set of safety rules combine them. The most important one: LLM and sender
signals can escalate risk but can't talk us down from a SCAM verdict the classifier gave us.
"""

from __future__ import annotations

import asyncio
import logging
from dataclasses import dataclass

from ...core.config import Settings, get_settings
from ...models.ai_model import predict_message
from ..sender_verify import SenderRisk, verify_sender
from .llm_provider import LlmProvider, get_llm_provider
from .redaction import redact

logger = logging.getLogger(__name__)


@dataclass
class FusedResult:
    classification: str  # SAFE | SUSPICIOUS | SCAM
    confidence: float
    reasons: list[str]
    safe_action: str
    sender_risk: SenderRisk | None = None


class Reasoner:
    def __init__(self, llm: LlmProvider | None = None, settings: Settings | None = None):
        self._settings = settings or get_settings()
        self._llm = llm or get_llm_provider(self._settings)

    async def analyze(self, text: str, sender: str | None = None) -> FusedResult:
        # Classifier is sync sklearn; push it off the event loop.
        ml_label, ml_confidence = await asyncio.to_thread(predict_message, text)

        sender_risk = verify_sender(sender)

        # Confidence-banded pre-label so we still get a 3-band result even with NullProvider.
        pre_label = _confidence_band(
            ml_label,
            ml_confidence,
            safe_floor=self._settings.safe_confidence_floor,
            scam_floor=self._settings.scam_confidence_floor,
        )

        # Outbound LLM payload is redacted: OTPs, card numbers, emails, phone numbers stripped.
        reasoning = await self._llm.explain(
            redacted_text=redact(text),
            classification=pre_label,
            confidence=ml_confidence,
        )

        final_label = pre_label
        if reasoning.manipulation_detected and final_label == "SAFE":
            final_label = "SUSPICIOUS"
        final_label = _apply_sender_signal(
            final_label,
            sender_risk,
            classifier_label=ml_label,
            has_bank_intent=_has_bank_intent(text),
        )

        # Sender signals are deterministic, so they read first.
        merged_reasons = list(sender_risk.signals) + list(reasoning.reasons)
        safe_action = _safe_action_for(final_label, sender_risk, fallback=reasoning.safe_action)

        return FusedResult(
            classification=final_label,
            confidence=ml_confidence,
            reasons=merged_reasons,
            safe_action=safe_action,
            sender_risk=sender_risk,
        )


def _confidence_band(label: str, confidence: float, *, safe_floor: float, scam_floor: float) -> str:
    """Push low-confidence verdicts toward SUSPICIOUS so we don't trust shaky predictions."""
    if label == "SCAM":
        return "SCAM" if confidence >= scam_floor else "SUSPICIOUS"
    if label == "SAFE":
        return "SAFE" if confidence >= safe_floor else "SUSPICIOUS"
    return "SUSPICIOUS"


_BANK_INTENT_KEYWORDS: frozenset[str] = frozenset({
    "otp", "bank", "account", "kyc", "atm", "card", "credit", "debit",
    "transfer", "transaction", "loan", "balance", "ifsc", "neft", "rtgs",
    "upi", "wallet", "deposit", "withdraw", "branch", "verify",
    "sbi", "hdfc", "icici", "axis", "kotak", "pnb", "canara", "paytm",
    "phonepe", "gpay", "amazon", "flipkart", "aadhaar", "aadhar",
})


def _has_bank_intent(text: str) -> bool:
    lower = text.lower()
    return any(kw in lower for kw in _BANK_INTENT_KEYWORDS)


def _apply_sender_signal(
    label: str,
    sender_risk: SenderRisk,
    classifier_label: str,
    has_bank_intent: bool,
) -> str:
    v = sender_risk.verdict

    # Impersonation is always a red flag, regardless of message content.
    if v in ("lookalike", "freemail_impersonator"):
        if label == "SAFE":
            return "SUSPICIOUS"
        if label == "SUSPICIOUS":
            return "SCAM"
        return label

    # Real banks don't text from personal mobile numbers — but only flag this
    # when the message is actually trying to act like a bank.
    if v == "untrusted_mobile" and has_bank_intent:
        if label == "SAFE":
            return "SUSPICIOUS"
        if label == "SUSPICIOUS":
            return "SCAM"
        return label

    # If the classifier said SAFE and we only banded down because of low confidence,
    # a verified known-good sender is enough independent evidence to restore SAFE.
    if v == "verified" and classifier_label == "SAFE" and label == "SUSPICIOUS":
        return "SAFE"

    return label


def _safe_action_for(label: str, sender_risk: SenderRisk, fallback: str) -> str:
    if sender_risk.verdict == "lookalike":
        return (
            "Do not click any links or call any numbers in this message. "
            "Open the official app or website yourself to check your account."
        )
    if sender_risk.verdict == "freemail_impersonator":
        return (
            "This is not from the real company. Delete it. "
            "If unsure, call the company using a number from their official website."
        )
    if sender_risk.verdict == "untrusted_mobile" and label in ("SUSPICIOUS", "SCAM"):
        return (
            "Real banks never SMS from personal mobile numbers. "
            "Do not reply or share any OTP. If unsure, call your bank using the number on your card."
        )
    return fallback or "No action needed."

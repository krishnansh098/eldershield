"""
Pydantic v2 schemas for the detection API.

Stable response contract consumed by the Android app:
    {
      "message_id": int,
      "classification": "SAFE" | "SUSPICIOUS" | "SCAM",
      "confidence": float,
      "text": str,
      "reasons": [str, ...],
      "safe_action": str,
      "alerts_sent": [str, ...],
      "sender_verdict": {                 # null when no sender was provided
        "type": str,                       # "email" | "sms_sender_id" | "phone" | "unknown" | "none"
        "verdict": str,                    # "verified" | "unknown" | "lookalike" | "freemail_impersonator" | "untrusted_mobile" | "none"
        "known_org": str | null,
        "matched_against": str | null,
        "signals": [str, ...]
      } | null
    }
"""

from typing import Literal

from pydantic import BaseModel, Field

Classification = Literal["SAFE", "SUSPICIOUS", "SCAM"]


class DetectRequest(BaseModel):
    text: str = Field(min_length=1, max_length=4000)
    user_id: str | None = None
    sender: str | None = Field(default=None, max_length=320)


class SenderVerdict(BaseModel):
    type: str
    verdict: str
    known_org: str | None = None
    matched_against: str | None = None
    signals: list[str] = Field(default_factory=list)


class DetectResponse(BaseModel):
    message_id: int
    classification: Classification
    confidence: float = Field(ge=0.0, le=1.0)
    text: str
    reasons: list[str] = Field(default_factory=list)
    safe_action: str = ""
    alerts_sent: list[str] = Field(default_factory=list)
    sender_verdict: SenderVerdict | None = None

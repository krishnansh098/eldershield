"""
Detection API Router

POST /api/v1/detect       — classify + reason about a message
GET  /api/v1/history      — recent classifications
POST /api/v1/train        — admin: retrain the local classifier
GET  /api/v1/stats        — aggregate stats
"""

from typing import Any

from fastapi import APIRouter, BackgroundTasks, Depends, HTTPException

from ..dependencies.auth import get_current_user_optional
from ..models.ai_model import initialize_model
from ..models.database import MessageModel, UserModel
from ..schemas.auth import UserProfile
from ..schemas.detection import DetectRequest, DetectResponse, SenderVerdict
from ..services.ai.reasoner import Reasoner
from ..services.guardian import get_alert_dispatcher
from ..services.notification_service import send_alert

router = APIRouter()

# Singleton reasoner — wires the configured LLM provider on first import.
_reasoner = Reasoner()


@router.post("/detect", response_model=DetectResponse)
async def detect_scam(
    request: DetectRequest,
    background_tasks: BackgroundTasks,
    current: UserProfile | None = Depends(get_current_user_optional),
) -> DetectResponse:
    """Classify a message and return reasons + a safe next action.

    If the caller is authenticated, the JWT subject identifies the elder for
    purposes of linking the message to their account AND fanning out alerts to
    their linked guardians on dangerous results.
    """
    try:
        fused = await _reasoner.analyze(request.text, sender=request.sender)

        # JWT subject takes precedence over body-supplied user_id (which is the
        # legacy pre-auth path, kept for un-authed clients/curl tests).
        effective_user_id = current.user_id if current else request.user_id

        message_id = MessageModel.save_message(
            text=request.text,
            classification=fused.classification,
            confidence=fused.confidence,
            user_id=effective_user_id,
        )

        alerts_sent: list[str] = []
        if fused.classification == "SCAM":
            background_tasks.add_task(
                send_alert,
                message_id=message_id,
                alert_type="scam_alert",
                recipient=effective_user_id or "user",
                message_text=request.text,
                classification=fused.classification,
            )
            alerts_sent.append("user")

            # Guardian fan-out — only for authenticated elders.
            if current is not None:
                sender_org = fused.sender_risk.known_org if fused.sender_risk else None
                background_tasks.add_task(
                    _dispatch_guardian_alerts,
                    elder_user_id=current.user_id,
                    message_id=message_id,
                    classification=fused.classification,
                    message_text=request.text,
                    sender_org=sender_org,
                    alerts_sent=alerts_sent,
                )

            # Legacy email-guardian path (kept for backward compat with the original UserModel column).
            if effective_user_id:
                user_info = UserModel.get_user(effective_user_id)
                if user_info and user_info.get("guardian_email"):
                    background_tasks.add_task(
                        send_alert,
                        message_id=message_id,
                        alert_type="guardian_scam_alert",
                        recipient=user_info["guardian_email"],
                        message_text=request.text,
                        classification=fused.classification,
                    )
                    alerts_sent.append("guardian_email")

        sender_verdict: SenderVerdict | None = None
        if fused.sender_risk and fused.sender_risk.verdict != "none":
            sender_verdict = SenderVerdict(
                type=fused.sender_risk.sender_type,
                verdict=fused.sender_risk.verdict,
                known_org=fused.sender_risk.known_org,
                matched_against=fused.sender_risk.matched_against,
                signals=fused.sender_risk.signals,
            )

        return DetectResponse(
            message_id=message_id,
            classification=fused.classification,
            confidence=fused.confidence,
            text=request.text,
            reasons=fused.reasons,
            safe_action=fused.safe_action,
            alerts_sent=alerts_sent,
            sender_verdict=sender_verdict,
        )

    except HTTPException:
        raise
    except Exception as e:  # noqa: BLE001 — convert to clean 500
        raise HTTPException(status_code=500, detail=f"Classification failed: {e}") from e


def _dispatch_guardian_alerts(
    *,
    elder_user_id: str,
    message_id: int,
    classification: str,
    message_text: str,
    sender_org: str | None,
    alerts_sent: list[str],
) -> None:
    """Background-task wrapper that fans out to all linked guardians."""
    count = get_alert_dispatcher().dispatch_scam(
        elder_user_id=elder_user_id,
        message_id=message_id,
        classification=classification,
        message_text=message_text,
        sender_org=sender_org,
    )
    if count > 0:
        # alerts_sent is mutated on the response object before background tasks run,
        # so this append is informational for logs only — the response went out
        # before the fan-out completed.
        alerts_sent.append(f"guardians_{count}")


@router.get("/history")
async def get_message_history(user_id: str | None = None, limit: int = 50) -> dict[str, Any]:
    """Recent classifications for a user (or globally)."""
    try:
        messages = MessageModel.get_messages(user_id=user_id, limit=limit)
        return {"messages": messages, "total": len(messages)}
    except Exception as e:  # noqa: BLE001
        raise HTTPException(status_code=500, detail=f"Failed to retrieve history: {e}") from e


@router.post("/train")
async def train_model_endpoint() -> dict[str, str]:
    """Retrain the local TF-IDF / Naive Bayes classifier."""
    try:
        initialize_model()
        return {"message": "Model training completed successfully"}
    except Exception as e:  # noqa: BLE001
        raise HTTPException(status_code=500, detail=f"Training failed: {e}") from e


@router.get("/stats")
async def get_stats() -> dict[str, Any]:
    """Aggregate stats over saved classifications."""
    try:
        all_messages = MessageModel.get_messages(limit=10000)
        total = len(all_messages)

        safe = sum(1 for m in all_messages if m["classification"] == "SAFE")
        suspicious = sum(1 for m in all_messages if m["classification"] == "SUSPICIOUS")
        scam = sum(1 for m in all_messages if m["classification"] == "SCAM")

        def pct(n: int) -> float:
            return (n / total * 100) if total else 0.0

        return {
            "total_messages": total,
            "safe_messages": safe,
            "suspicious_messages": suspicious,
            "scam_messages": scam,
            "safe_percentage": pct(safe),
            "suspicious_percentage": pct(suspicious),
            "scam_percentage": pct(scam),
        }
    except Exception as e:  # noqa: BLE001
        raise HTTPException(status_code=500, detail=f"Failed to get stats: {e}") from e

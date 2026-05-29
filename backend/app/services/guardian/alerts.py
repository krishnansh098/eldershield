"""
Fans dangerous detections out to an elder's linked guardians.

Two paths: in-app feed (a row in guardian_alerts so the guardian's polling
sees it) and best-effort multi-channel notification (console/email/sms via
the Notifier abstraction). One channel failing never blocks another.
Summaries are PII-redacted before they leave the elder's account.
"""

from __future__ import annotations

import asyncio
import logging
import time

from ...models.database import GuardianAlertModel, GuardianLinkModel, UserModel
from ..ai.redaction import redact
from ..notify import NotifyTarget, get_notifier

logger = logging.getLogger(__name__)


class GuardianAlertDispatcher:
    def dispatch_scam(
        self,
        *,
        elder_user_id: str,
        message_id: int | None,
        classification: str,
        message_text: str,
        sender_org: str | None = None,
    ) -> int:
        """Create in-app alerts + kick off out-of-band notifications. Returns the in-app count."""
        guardians = GuardianLinkModel.list_guardians_for_elder(elder_user_id)
        if not guardians:
            return 0

        elder = UserModel.get_user(elder_user_id) or {}
        elder_phone = elder.get("phone")
        elder_label = (
            elder.get("display_name") or elder.get("name") or elder.get("email")
            or elder_phone or "Linked elder"
        )
        summary = self._build_summary(classification, message_text, sender_org)
        now = int(time.time())

        count = 0
        notify_targets: list[NotifyTarget] = []
        for g in guardians:
            try:
                GuardianAlertModel.create(
                    elder_user_id=elder_user_id,
                    guardian_user_id=g["guardian_user_id"],
                    message_id=message_id,
                    alert_kind="scam_message",
                    severity=classification,
                    summary=summary,
                    elder_phone=elder_phone,
                    created_at=now,
                )
                count += 1
                guardian_row = UserModel.get_user(g["guardian_user_id"]) or {}
                notify_targets.append(NotifyTarget(
                    user_id=g["guardian_user_id"],
                    email=guardian_row.get("email"),
                    phone=guardian_row.get("phone"),
                ))
            except Exception:  # noqa: BLE001
                logger.exception("Failed to dispatch alert to guardian %s", g.get("guardian_user_id"))

        # Out-of-band fan-out is fire-and-forget; if it fails the in-app row still stands.
        if notify_targets:
            try:
                asyncio.get_running_loop().create_task(
                    self._notify(notify_targets, elder_label, summary, classification)
                )
            except RuntimeError:
                # No running loop (e.g. unit tests).
                asyncio.run(self._notify(notify_targets, elder_label, summary, classification))
        return count

    @staticmethod
    async def _notify(targets: list[NotifyTarget], elder_label: str, summary: str, severity: str) -> None:
        title = f"ElderShield: {severity.title()} alert from {elder_label}"
        await get_notifier().dispatch(
            targets,
            kind="guardian_alert",
            title=title,
            body=summary,
            meta={"severity": severity},
        )

    @staticmethod
    def _build_summary(classification: str, message_text: str, sender_org: str | None) -> str:
        # Keep the summary terse and redacted — guardians get a glance, not the full message body.
        redacted = redact(message_text or "")
        if len(redacted) > 240:
            redacted = redacted[:237].rstrip() + "..."
        if sender_org:
            return f"{classification.title()} message claiming to be from {sender_org}: \"{redacted}\""
        return f"{classification.title()} message: \"{redacted}\""


_singleton: GuardianAlertDispatcher | None = None


def get_alert_dispatcher() -> GuardianAlertDispatcher:
    global _singleton
    if _singleton is None:
        _singleton = GuardianAlertDispatcher()
    return _singleton

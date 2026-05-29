"""
Notifier abstraction — fans an event out via email, SMS, and console depending on
what's configured. For beta the email + SMS channels are mock implementations that
log; replace with SendGrid/Resend/Twilio/MSG91 clients by env-driven config.

The Guardian alert dispatcher calls `get_notifier().dispatch(...)` after creating
the DB row. Failures in any single channel are logged and swallowed — one bad
provider never blocks another from delivering.
"""

from __future__ import annotations

import abc
import logging
from dataclasses import dataclass, field
from typing import Iterable

from ...core.config import get_settings

logger = logging.getLogger(__name__)


@dataclass(frozen=True)
class NotifyTarget:
    """Where to send a notification. Any of email/phone/user_id may be set."""
    user_id: str | None = None
    email: str | None = None
    phone: str | None = None


class NotificationDispatcher(abc.ABC):
    """One channel (email, SMS, console, future push). Implementations are async-safe."""

    name: str = "?"

    @abc.abstractmethod
    async def deliver(self, target: NotifyTarget, kind: str, title: str, body: str, meta: dict) -> bool:
        """Return True on success, False on failure (logged separately)."""


class ConsoleDispatcher(NotificationDispatcher):
    name = "console"

    async def deliver(self, target: NotifyTarget, kind: str, title: str, body: str, meta: dict) -> bool:
        logger.warning(
            "=== NOTIFY [%s] target=%s kind=%s | %s :: %s | meta=%s ===",
            self.name, target, kind, title, body, meta,
        )
        return True


class EmailDispatcher(NotificationDispatcher):
    """Mock email dispatcher. Swap to SendGrid/Resend/SMTP via env config later."""
    name = "email"

    async def deliver(self, target: NotifyTarget, kind: str, title: str, body: str, meta: dict) -> bool:
        if not target.email:
            return False
        logger.info("[mock email -> %s] %s :: %s", target.email, title, body)
        # TODO: wire SendGrid/Resend here when settings.notify_email_provider == "sendgrid"
        return True


class SmsDispatcher(NotificationDispatcher):
    """Mock SMS dispatcher. Swap to Twilio/MSG91 via env config later."""
    name = "sms"

    async def deliver(self, target: NotifyTarget, kind: str, title: str, body: str, meta: dict) -> bool:
        if not target.phone:
            return False
        logger.info("[mock sms -> %s] %s :: %s", target.phone, title, body)
        # TODO: wire Twilio/MSG91 here when settings.notify_sms_provider == "twilio"
        return True


@dataclass
class Notifier:
    dispatchers: list[NotificationDispatcher] = field(default_factory=list)

    async def dispatch(
        self,
        targets: Iterable[NotifyTarget],
        *,
        kind: str,
        title: str,
        body: str,
        meta: dict | None = None,
    ) -> int:
        """Fan-out to every channel for every target. Returns count of successful deliveries."""
        meta = meta or {}
        ok = 0
        for target in targets:
            for d in self.dispatchers:
                try:
                    if await d.deliver(target, kind, title, body, meta):
                        ok += 1
                except Exception:  # noqa: BLE001 — one failure must not block others
                    logger.exception("notify dispatcher %s failed", d.name)
        return ok


_singleton: Notifier | None = None


def get_notifier() -> Notifier:
    global _singleton
    if _singleton is None:
        s = get_settings()
        dispatchers: list[NotificationDispatcher] = [ConsoleDispatcher()]
        # When real providers are wired, gate them on env vars; for now we always
        # include the mocks so the architecture is exercised in beta.
        dispatchers.append(EmailDispatcher())
        dispatchers.append(SmsDispatcher())
        _ = s  # reserved for future env-driven dispatcher selection
        _singleton = Notifier(dispatchers=dispatchers)
    return _singleton

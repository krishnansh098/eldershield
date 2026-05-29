"""Pydantic v2 schemas for the guardian API."""

from __future__ import annotations

from pydantic import BaseModel, Field


class PairCodeResponse(BaseModel):
    code: str = Field(min_length=6, max_length=6)
    expires_at_epoch: int
    ttl_seconds: int


class RedeemRequest(BaseModel):
    code: str = Field(min_length=4, max_length=10)


class RedeemResponse(BaseModel):
    ok: bool
    elder_user_id: str | None = None
    elder_phone: str | None = None


class LinkedPersonDto(BaseModel):
    link_id: int
    user_id: str
    phone: str | None = None
    name: str | None = None
    since: str


class LinkedListResponse(BaseModel):
    items: list[LinkedPersonDto]


class GuardianAlertDto(BaseModel):
    id: int
    elder_user_id: str
    elder_phone: str | None = None
    message_id: int | None = None
    alert_kind: str
    severity: str
    summary: str
    created_at: int      # unix epoch seconds
    acked_at: int | None = None


class AlertsResponse(BaseModel):
    items: list[GuardianAlertDto]

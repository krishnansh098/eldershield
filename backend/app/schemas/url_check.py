"""Pydantic v2 schemas for the URL-check API."""

from __future__ import annotations

from typing import Literal

from pydantic import BaseModel, Field

UrlVerdict = Literal["safe", "suspicious", "dangerous", "unknown"]


class UrlCheckRequest(BaseModel):
    url: str = Field(min_length=3, max_length=2048)


class UrlCheckResponse(BaseModel):
    url: str
    verdict: UrlVerdict
    reasons: list[str] = Field(default_factory=list)
    safe_action: str = ""
    matched_org: str | None = None
    threat_types: list[str] = Field(default_factory=list)

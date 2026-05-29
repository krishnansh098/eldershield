"""
URL-check router. Public endpoint (auth-optional for now, like /detect).
"""

from __future__ import annotations

from fastapi import APIRouter, HTTPException

from ..schemas.url_check import UrlCheckRequest, UrlCheckResponse
from ..services.url_check import verify_url

router = APIRouter()


@router.post("/check-url", response_model=UrlCheckResponse)
async def check_url(request: UrlCheckRequest) -> UrlCheckResponse:
    try:
        risk = await verify_url(request.url)
    except Exception as e:  # noqa: BLE001
        raise HTTPException(status_code=500, detail=f"URL check failed: {e}") from e
    return UrlCheckResponse(
        url=risk.url,
        verdict=risk.verdict,
        reasons=risk.reasons,
        safe_action=risk.safe_action,
        matched_org=risk.matched_org,
        threat_types=risk.threat_types,
    )

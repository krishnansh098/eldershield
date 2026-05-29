"""
Guardian API Router — all endpoints require auth.

POST   /api/v1/guardian/pair-code           — elder generates a 6-digit code
POST   /api/v1/guardian/redeem              — guardian redeems a code, link created
GET    /api/v1/guardian/my-guardians        — elder's active guardian list
GET    /api/v1/guardian/protecting          — guardian's list of elders they protect
DELETE /api/v1/guardian/links/{link_id}     — revoke a link (either side)
GET    /api/v1/guardian/alerts?since_epoch= — guardian's alert feed (polled by app)
POST   /api/v1/guardian/alerts/{id}/ack     — acknowledge an alert
"""

from __future__ import annotations

import time

from fastapi import APIRouter, Depends, HTTPException, status

from ..dependencies.auth import get_current_user
from ..models.database import (
    GuardianAlertModel,
    GuardianLinkModel,
    UserModel,
)
from ..schemas.auth import UserProfile
from ..schemas.guardian import (
    AlertsResponse,
    GuardianAlertDto,
    LinkedListResponse,
    LinkedPersonDto,
    PairCodeResponse,
    RedeemRequest,
    RedeemResponse,
)
from ..services.guardian import get_pairing_service

router = APIRouter(prefix="/guardian")


@router.post("/pair-code", response_model=PairCodeResponse)
def generate_pair_code(current: UserProfile = Depends(get_current_user)) -> PairCodeResponse:
    code = get_pairing_service().generate(elder_user_id=current.user_id)
    return PairCodeResponse(
        code=code.code,
        expires_at_epoch=code.expires_at_epoch,
        ttl_seconds=code.ttl_seconds,
    )


@router.post("/redeem", response_model=RedeemResponse)
def redeem_pair_code(
    request: RedeemRequest,
    current: UserProfile = Depends(get_current_user),
) -> RedeemResponse:
    from ..services.guardian.pairing import RedeemResult
    result, elder_id = get_pairing_service().redeem(request.code, current.user_id)
    if result == RedeemResult.OK:
        elder = UserModel.get_user(elder_id) if elder_id else None
        return RedeemResponse(
            ok=True,
            elder_user_id=elder_id,
            elder_phone=elder.get("phone") if elder else None,
        )
    detail = {
        RedeemResult.INVALID: "That code isn't right.",
        RedeemResult.EXPIRED: "That code has expired. Ask for a new one.",
        RedeemResult.USED:    "That code has already been used.",
        RedeemResult.SELF_LINK: "You can't be your own guardian.",
    }[result]
    raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=detail)


@router.get("/my-guardians", response_model=LinkedListResponse)
def list_my_guardians(current: UserProfile = Depends(get_current_user)) -> LinkedListResponse:
    rows = GuardianLinkModel.list_guardians_for_elder(current.user_id)
    return LinkedListResponse(items=[
        LinkedPersonDto(link_id=r["link_id"], user_id=r["guardian_user_id"], phone=r["phone"], name=r["name"], since=r["since"])
        for r in rows
    ])


@router.get("/protecting", response_model=LinkedListResponse)
def list_protecting(current: UserProfile = Depends(get_current_user)) -> LinkedListResponse:
    rows = GuardianLinkModel.list_elders_for_guardian(current.user_id)
    return LinkedListResponse(items=[
        LinkedPersonDto(link_id=r["link_id"], user_id=r["elder_user_id"], phone=r["phone"], name=r["name"], since=r["since"])
        for r in rows
    ])


@router.delete("/links/{link_id}")
def revoke_link(link_id: int, current: UserProfile = Depends(get_current_user)):
    ok = GuardianLinkModel.revoke(link_id, by_user_id=current.user_id)
    if not ok:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Link not found or already revoked.")
    return {"ok": True}


@router.get("/alerts", response_model=AlertsResponse)
def list_alerts(
    since_epoch: int = 0,
    current: UserProfile = Depends(get_current_user),
) -> AlertsResponse:
    rows = GuardianAlertModel.list_for_guardian(current.user_id, since_epoch=since_epoch)
    return AlertsResponse(items=[GuardianAlertDto(**r) for r in rows])


@router.post("/alerts/{alert_id}/ack")
def ack_alert(alert_id: int, current: UserProfile = Depends(get_current_user)):
    ok = GuardianAlertModel.acknowledge(alert_id, current.user_id, int(time.time()))
    if not ok:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Alert not found or already acknowledged.")
    return {"ok": True}

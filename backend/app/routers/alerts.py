"""
Alerts API Router
Endpoints for managing alerts and notifications
"""

from fastapi import APIRouter, HTTPException
from pydantic import BaseModel
from typing import List, Dict, Any

from ..models.database import AlertModel, UserModel

router = APIRouter()

class AlertHistoryResponse(BaseModel):
    alerts: List[Dict[str, Any]]
    total: int

class UserRegistrationRequest(BaseModel):
    user_id: str
    name: str = None
    email: str = None
    phone: str = None
    guardian_email: str = None

@router.get("/history", response_model=AlertHistoryResponse)
async def get_alert_history(user_id: str = None, limit: int = 50):
    """
    Get alert history for a user
    """
    try:
        alerts = AlertModel.get_alerts(user_id=user_id, limit=limit)
        return AlertHistoryResponse(
            alerts=alerts,
            total=len(alerts)
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Failed to retrieve alerts: {str(e)}")

@router.post("/register-user")
async def register_user(request: UserRegistrationRequest):
    """
    Register or update user information for alerts
    """
    try:
        UserModel.save_user(
            user_id=request.user_id,
            name=request.name,
            email=request.email,
            phone=request.phone,
            guardian_email=request.guardian_email
        )
        return {"message": "User registered successfully"}
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Registration failed: {str(e)}")

@router.get("/user/{user_id}")
async def get_user_info(user_id: str):
    """
    Get user information
    """
    try:
        user = UserModel.get_user(user_id)
        if not user:
            raise HTTPException(status_code=404, detail="User not found")
        return user
    except HTTPException:
        raise
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Failed to get user info: {str(e)}")

@router.get("/alert-stats")
async def get_alert_stats():
    """
    Get alert statistics
    """
    try:
        # Get all alerts
        all_alerts = AlertModel.get_alerts(limit=10000)
        total_alerts = len(all_alerts)

        # Count alert types
        scam_alerts = sum(1 for a in all_alerts if 'scam' in a['alert_type'])
        suspicious_alerts = sum(1 for a in all_alerts if 'suspicious' in a['alert_type'])
        guardian_alerts = sum(1 for a in all_alerts if 'guardian' in a['alert_type'])

        return {
            "total_alerts": total_alerts,
            "scam_alerts": scam_alerts,
            "suspicious_alerts": suspicious_alerts,
            "guardian_alerts": guardian_alerts,
            "user_alerts": total_alerts - guardian_alerts
        }
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Failed to get alert stats: {str(e)}")
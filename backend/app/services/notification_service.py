"""
Notification Service
Handles sending alerts to users and guardians
Currently simulated - prints to console
"""

import logging
from typing import Dict, Any

# Configure logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

def send_alert(
    message_id: int,
    alert_type: str,
    recipient: str,
    message_text: str,
    classification: str
):
    """
    Send an alert notification
    Currently simulated - logs the alert
    """
    try:
        alert_message = f"""
        🚨 SCAM DETECTION ALERT 🚨

        Alert Type: {alert_type.upper()}
        Classification: {classification}
        Recipient: {recipient}

        Original Message:
        "{message_text}"

        Message ID: {message_id}

        Please review this message carefully!
        """

        # In a real implementation, this would:
        # - Send SMS via Twilio
        # - Send email via SendGrid
        # - Send push notification via Firebase
        # - Call a webhook

        logger.info(f"ALERT SENT: {alert_message}")

        # Simulate sending delay
        import time
        time.sleep(0.1)  # Small delay to simulate network call

        print(f"[SIMULATED ALERT] Sent {alert_type} to {recipient}")
        print(f"Message: {message_text[:100]}...")
        print(f"Classification: {classification}")

    except Exception as e:
        logger.error(f"Failed to send alert: {str(e)}")
        # In production, you might want to retry or queue failed alerts

def send_user_alert(message_id: int, message_text: str, classification: str, user_id: str):
    """
    Send alert to the user
    """
    send_alert(
        message_id=message_id,
        alert_type=f"{classification.lower()}_alert",
        recipient=user_id,
        message_text=message_text,
        classification=classification
    )

def send_guardian_alert(message_id: int, message_text: str, classification: str, guardian_email: str):
    """
    Send alert to the user's guardian
    """
    send_alert(
        message_id=message_id,
        alert_type=f"guardian_{classification.lower()}_alert",
        recipient=guardian_email,
        message_text=message_text,
        classification=classification
    )

def send_batch_alerts(alerts: list):
    """
    Send multiple alerts in batch
    """
    for alert in alerts:
        send_alert(**alert)
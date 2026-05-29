"""
Utility functions for the Scam Detection System
"""

import re
from typing import List, Dict, Any

def clean_text(text: str) -> str:
    """Clean and normalize text"""
    # Remove extra whitespace
    text = ' '.join(text.split())
    # Remove multiple spaces
    text = re.sub(r'\s+', ' ', text)
    return text.strip()

def validate_phone_number(phone: str) -> bool:
    """Validate phone number format"""
    # Basic validation - can be enhanced
    pattern = re.compile(r'^\+?[\d\s\-\(\)]{10,}$')
    return bool(pattern.match(phone))

def validate_email(email: str) -> bool:
    """Validate email format"""
    pattern = re.compile(r'^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$')
    return bool(pattern.match(email))

def format_timestamp(timestamp: str) -> str:
    """Format timestamp for display"""
    # Assuming timestamp is in ISO format
    try:
        from datetime import datetime
        dt = datetime.fromisoformat(timestamp.replace('Z', '+00:00'))
        return dt.strftime('%Y-%m-%d %H:%M:%S')
    except:
        return timestamp

def calculate_confidence_score(probabilities: Dict[str, float], prediction: str) -> float:
    """Calculate confidence score from model probabilities"""
    return probabilities.get(prediction, 0.0)

def paginate_results(results: List[Dict[str, Any]], page: int = 1, per_page: int = 50) -> Dict[str, Any]:
    """Paginate results"""
    total = len(results)
    start = (page - 1) * per_page
    end = start + per_page

    return {
        "results": results[start:end],
        "total": total,
        "page": page,
        "per_page": per_page,
        "total_pages": (total + per_page - 1) // per_page
    }
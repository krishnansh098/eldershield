# Scam Detection System - Backend

AI-powered SMS scam detection system built with FastAPI and machine learning.

## Features

- **Message Classification**: Classify SMS messages as SAFE, SUSPICIOUS, or SCAM
- **AI Model**: TF-IDF + Naive Bayes classifier trained on SMS Spam Collection dataset
- **Alert System**: Automated alerts to users and guardians for suspicious messages
- **Database**: SQLite for data persistence
- **REST API**: FastAPI-based RESTful API
- **Scalable Architecture**: Modular design for easy extension

## Tech Stack

- **Backend**: FastAPI (Python)
- **AI/ML**: scikit-learn (TF-IDF + Naive Bayes)
- **Database**: SQLite
- **Deployment**: Uvicorn ASGI server

## Project Structure

```
backend/
├── app/
│   ├── __init__.py
│   ├── main.py              # FastAPI application
│   ├── models/
│   │   ├── __init__.py
│   │   ├── ai_model.py      # ML model for scam detection
│   │   └── database.py      # SQLite database models
│   ├── routers/
│   │   ├── __init__.py
│   │   ├── detection.py     # Detection API endpoints
│   │   └── alerts.py        # Alert management endpoints
│   ├── services/
│   │   ├── __init__.py
│   │   └── notification_service.py  # Alert notifications
│   └── utils/
│       ├── __init__.py
│       └── helpers.py       # Utility functions
├── requirements.txt
└── README.md
```

## Installation

1. **Clone the repository**
   ```bash
   cd scam_detection_system/backend
   ```

2. **Create virtual environment**
   ```bash
   python -m venv venv
   source venv/bin/activate  # On Windows: venv\Scripts\activate
   ```

3. **Install dependencies**
   ```bash
   pip install -r requirements.txt
   ```

4. **Initialize the AI model**
   The model will be automatically trained on first run using the SMS Spam Collection dataset.

## Usage

### Start the Server

```bash
uvicorn app.main:app --reload
```

The API will be available at `http://localhost:8000`

### API Endpoints

#### Detection
- `POST /api/v1/detect` - Classify a message
- `GET /api/v1/history` - Get message history
- `POST /api/v1/train` - Retrain the model
- `GET /api/v1/stats` - Get system statistics

#### Alerts
- `GET /api/v1/alerts/history` - Get alert history
- `POST /api/v1/alerts/register-user` - Register user for alerts
- `GET /api/v1/alerts/user/{user_id}` - Get user info
- `GET /api/v1/alerts/alert-stats` - Get alert statistics

### Example API Usage

```python
import requests

# Classify a message
response = requests.post("http://localhost:8000/api/v1/detect", json={
    "text": "URGENT: Your account has been compromised! Click here to secure it.",
    "user_id": "user123"
})

print(response.json())
# {
#   "message_id": 1,
#   "classification": "SCAM",
#   "confidence": 0.95,
#   "text": "URGENT: Your account has been compromised! Click here to secure it.",
#   "alerts_sent": ["user", "guardian"]
# }
```

## Model Training

The AI model is trained on the SMS Spam Collection dataset. On first run, it will:

1. Load the dataset from `../data/SMSSpamCollection`
2. Preprocess the text data
3. Train TF-IDF vectorizer + Naive Bayes classifier
4. Save the trained model to `scam_detection_model.pkl`

To retrain the model, call the `/api/v1/train` endpoint.

## Database

The system uses SQLite with the following tables:

- `messages` - Classified messages
- `alerts` - Sent alerts
- `users` - User information for notifications

Database file: `scam_detection.db`

## Notifications

Currently simulated - alerts are logged to console. In production, integrate with:

- Twilio (SMS)
- SendGrid (Email)
- Firebase (Push notifications)

## Development

### Running Tests

```bash
pytest
```

### Code Formatting

```bash
black .
isort .
```

### API Documentation

Visit `http://localhost:8000/docs` for interactive API documentation (Swagger UI).

## Production Deployment

1. Set environment variables
2. Use a production ASGI server (e.g., Gunicorn + Uvicorn)
3. Configure database connection
4. Set up monitoring and logging
5. Implement proper authentication/authorization

## License

MIT License
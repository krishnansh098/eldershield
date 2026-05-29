"""FastAPI app entry point. Wires the routers and bootstraps the DB + ML model."""

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from .models.ai_model import initialize_model
from .models.database import init_db
from .routers import alerts
from .routers import auth as auth_router
from .routers import detection
from .routers import guardian as guardian_router
from .routers import url_check as url_check_router

app = FastAPI(
    title="ElderShield API",
    description="Scam detection and family guardian alerts for elderly users.",
    version="0.1.0",
)

# CORS is wide open in dev. Lock it down behind a settings flag before prod.
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(auth_router.router, prefix="/api/v1", tags=["auth"])
app.include_router(detection.router, prefix="/api/v1", tags=["detection"])
app.include_router(url_check_router.router, prefix="/api/v1", tags=["url"])
app.include_router(guardian_router.router, prefix="/api/v1", tags=["guardian"])
app.include_router(alerts.router, prefix="/api/v1", tags=["alerts"])


@app.on_event("startup")
async def startup_event():
    init_db()
    initialize_model()


@app.get("/")
async def root():
    return {"name": "ElderShield API", "status": "running"}


@app.get("/health")
async def health_check():
    return {"status": "healthy"}

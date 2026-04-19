import uuid

from fastapi import FastAPI, HTTPException, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.core.config import settings
from app.core.response import fail
from app.db import Base, SessionLocal, engine, ensure_legacy_schema
from app.routers import admin, auth, booking, chat, dashboard, emergency, family, health, message, review, service, staff, trace, user
from app.seed import seed_if_needed


app = FastAPI(title=settings.app_name, debug=settings.debug)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.middleware("http")
async def trace_middleware(request: Request, call_next):
    request.state.trace_id = str(uuid.uuid4())
    return await call_next(request)


@app.exception_handler(HTTPException)
async def http_exception_handler(request: Request, exc: HTTPException):
    trace_id = getattr(request.state, "trace_id", None)
    return JSONResponse(status_code=exc.status_code, content=fail(code=exc.status_code, message=str(exc.detail), trace_id=trace_id))


@app.exception_handler(Exception)
async def unhandled_exception_handler(request: Request, exc: Exception):
    trace_id = getattr(request.state, "trace_id", None)
    return JSONResponse(status_code=500, content=fail(code=500, message="Internal Server Error", trace_id=trace_id))


@app.on_event("startup")
def on_startup():
    Base.metadata.create_all(bind=engine)
    ensure_legacy_schema()
    with SessionLocal() as db:
        seed_if_needed(db)


app.include_router(auth.router)
app.include_router(user.router)
app.include_router(service.router)
app.include_router(booking.router)
app.include_router(health.router)
app.include_router(dashboard.router)
app.include_router(message.router)
app.include_router(emergency.router)
app.include_router(family.router)
app.include_router(chat.router)
app.include_router(staff.router)
app.include_router(trace.router)
app.include_router(review.router)
app.include_router(admin.router)

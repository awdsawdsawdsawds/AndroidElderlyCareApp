from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import Booking, HealthRecord, Message, Service, User


router = APIRouter(prefix=f"{settings.api_prefix}/dashboard", tags=["dashboard"])


@router.get("/home")
def home(
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    greeting = f"{user.name}，上午好，今天也要按时测量血压哦。"
    latest_health = db.scalar(select(HealthRecord).where(HealthRecord.elder_id == user.id).order_by(HealthRecord.id.desc()))
    health_summary = None
    if latest_health is not None:
        health_summary = {
            "date": latest_health.date,
            "bloodPressure": f"{latest_health.blood_pressure_high}/{latest_health.blood_pressure_low}"
            if latest_health.blood_pressure_high and latest_health.blood_pressure_low
            else None,
            "heartRate": latest_health.heart_rate,
            "level": latest_health.level,
        }

    pending_booking = db.scalar(
        select(Booking).where(Booking.user_id == user.id).where(Booking.status != "canceled").order_by(Booking.id.desc())
    )
    booking_card = None
    if pending_booking is not None:
        booking_card = {
            "serviceName": pending_booking.service.name if pending_booking.service_id else None,
            "scheduleTime": pending_booking.schedule_time,
            "status": pending_booking.status,
        }

    latest_message = db.scalar(select(Message).where(Message.user_id == user.id).order_by(Message.id.desc()))
    message_card = None
    if latest_message is not None:
        message_card = {"title": latest_message.title, "content": latest_message.content, "isRead": latest_message.is_read}

    data = {
        "greeting": greeting,
        "todayHealth": health_summary,
        "pendingBooking": booking_card,
        "latestMessage": message_card,
        "quickServices": [
            {"id": s.id, "name": s.name, "price": s.price} for s in db.scalars(select(Service).order_by(Service.id.asc()).limit(3)).all()
        ],
    }
    return ok(data=data, trace_id=trace_id)

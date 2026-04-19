from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import ok
from app.db import get_db
from app.deps import get_trace_id, require_role
from app.models import Booking, EmergencySos, FamilyBinding, HealthRecord, User


router = APIRouter(prefix=f"{settings.api_prefix}/family", tags=["family"])


@router.get("/dashboard")
def dashboard(
    db: Session = Depends(get_db),
    family_user: User = Depends(require_role("family")),
    trace_id: str | None = Depends(get_trace_id),
):
    elder_id = db.scalar(select(FamilyBinding.elder_user_id).where(FamilyBinding.family_user_id == family_user.id))
    if elder_id is None:
        return ok(data={"elder": None, "bookings": [], "health": [], "sos": []}, trace_id=trace_id)

    bookings = db.scalars(select(Booking).where(Booking.user_id == elder_id).order_by(Booking.id.desc()).limit(10)).all()
    health = db.scalars(select(HealthRecord).where(HealthRecord.elder_id == elder_id).order_by(HealthRecord.id.desc()).limit(10)).all()
    sos = db.scalars(select(EmergencySos).where(EmergencySos.elder_id == elder_id).order_by(EmergencySos.id.desc()).limit(10)).all()

    data = {
        "elder": {"elderId": elder_id, "name": db.get(User, elder_id).name if db.get(User, elder_id) is not None else "老人"},
        "bookings": [
            {"bookingId": b.id, "serviceName": b.service.name, "scheduleTime": b.schedule_time, "status": b.status} for b in bookings
        ],
        "health": [
            {"recordId": r.id, "date": r.date, "level": r.level, "alertFlag": r.alert_flag} for r in health
        ],
        "sos": [{"sosId": r.id, "locationText": r.location_text, "status": r.status, "createdAt": r.created_at.isoformat()} for r in sos],
    }
    return ok(data=data, trace_id=trace_id)

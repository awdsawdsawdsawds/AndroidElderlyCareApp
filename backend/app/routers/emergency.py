from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import EmergencySos, FamilyBinding, Message, User
from app.schemas import SosRequest


router = APIRouter(prefix=f"{settings.api_prefix}/emergency", tags=["emergency"])


@router.post("/sos")
def sos(
    payload: SosRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    elder_id = user.id
    record = EmergencySos(
        elder_id=elder_id,
        location_text=payload.locationText,
        health_summary=payload.healthSummary,
        status="created",
    )
    db.add(record)
    db.flush()

    db.add(
        Message(
            user_id=user.id,
            type="sos",
            title="紧急求助提醒",
            content="已触发一键求助，请尽快查看",
            is_read=False,
            target_role=user.role,
        )
    )

    db.commit()
    data = {
        "sosId": record.id,
        "locationText": record.location_text,
        "contactTargets": payload.contactTargets,
        "healthSummary": record.health_summary,
        "status": record.status,
        "createdAt": record.created_at.isoformat(),
    }
    return ok(data=data, message="求助已触发", trace_id=trace_id)


@router.get("/history")
def history(
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    elder_id = user.id
    if user.role == "family":
        elder_id = db.scalar(select(FamilyBinding.elder_user_id).where(FamilyBinding.family_user_id == user.id))
        if elder_id is None:
            return ok(data=[], trace_id=trace_id)

    rows = db.scalars(select(EmergencySos).where(EmergencySos.elder_id == elder_id).order_by(EmergencySos.id.desc())).all()
    data = [
        {
            "sosId": r.id,
            "locationText": r.location_text,
            "contactTargets": [],
            "healthSummary": r.health_summary,
            "status": r.status,
            "createdAt": r.created_at.isoformat(),
        }
        for r in rows
    ]
    return ok(data=data, trace_id=trace_id)

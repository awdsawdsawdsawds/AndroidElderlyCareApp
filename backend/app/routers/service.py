from fastapi import APIRouter, Depends, Query
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import Service, StaffProfile, User


router = APIRouter(prefix=settings.api_prefix, tags=["service"])


@router.get("/services")
def list_services(
    category: str | None = Query(default=None),
    keyword: str | None = Query(default=None),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    stmt = select(Service)
    if category:
        stmt = stmt.where(Service.category == category)
    if keyword:
        stmt = stmt.where(Service.name.contains(keyword))
    services = db.scalars(stmt).all()
    data = [
        {
            "id": s.id,
            "name": s.name,
            "category": s.category,
            "price": s.price,
            "desc": s.desc,
            "duration": s.duration,
            "status": s.status,
            "rating": s.rating,
            "distance": s.distance,
        }
        for s in services
    ]
    return ok(data=data, trace_id=trace_id)


@router.get("/services/{service_id}")
def service_detail(
    service_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    s = db.get(Service, service_id)
    if s is None:
        return ok(data=None, message="NOT_FOUND", trace_id=trace_id)
    data = {
        "id": s.id,
        "name": s.name,
        "category": s.category,
        "price": s.price,
        "desc": s.desc,
        "duration": s.duration,
        "status": s.status,
        "rating": s.rating,
        "distance": s.distance,
        "availableSlots": ["2025-05-21 09:30", "2025-05-21 14:00"],
    }
    return ok(data=data, trace_id=trace_id)


@router.get("/staffs")
def list_staffs(
    serviceType: str | None = Query(default=None),
    minScore: float | None = Query(default=None),
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    stmt = select(StaffProfile)
    if minScore is not None:
        stmt = stmt.where(StaffProfile.score >= minScore)
    staffs = db.scalars(stmt).all()
    data = []
    for sp in staffs:
        if not sp.approved:
            continue
        tags = [t.strip() for t in sp.tags.split(",") if t.strip()]
        if serviceType and serviceType not in tags:
            continue
        data.append(
            {
                "staffId": sp.user_id,
                "name": sp.user.name,
                "score": sp.score,
                "distance": sp.distance,
                "serviceCount": sp.service_count,
                "tags": tags,
            }
        )
    return ok(data=data, trace_id=trace_id)

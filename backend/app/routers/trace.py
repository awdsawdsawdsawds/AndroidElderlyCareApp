import json

from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import Trace, User


router = APIRouter(prefix=f"{settings.api_prefix}/traces", tags=["trace"])


@router.get("")
def list_traces(
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    rows = db.scalars(select(Trace).order_by(Trace.id.desc())).all()
    data = [
        {
            "traceId": t.id,
            "staffName": t.staff_name,
            "serviceContent": t.service_content,
            "serviceDuration": t.service_duration,
            "photoList": json.loads(t.photo_list or "[]"),
            "reviewScore": t.review_score,
        }
        for t in rows
    ]
    return ok(data=data, trace_id=trace_id)


@router.get("/{trace_id_value}")
def trace_detail(
    trace_id_value: int,
    db: Session = Depends(get_db),
    _: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    t = db.get(Trace, trace_id_value)
    if t is None:
        return ok(data=None, message="NOT_FOUND", trace_id=trace_id)
    data = {
        "traceId": t.id,
        "staffName": t.staff_name,
        "serviceContent": t.service_content,
        "serviceDuration": t.service_duration,
        "photoList": json.loads(t.photo_list or "[]"),
        "reviewScore": t.review_score,
    }
    return ok(data=data, trace_id=trace_id)

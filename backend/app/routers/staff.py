from fastapi import APIRouter, Depends
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import ok
from app.db import get_db
from app.deps import get_trace_id, require_role
from app.models import Booking, ChatMessage, Message, User


router = APIRouter(prefix=f"{settings.api_prefix}/staff", tags=["staff"])


@router.get("/dashboard")
def dashboard(
    db: Session = Depends(get_db),
    staff_user: User = Depends(require_role("staff")),
    trace_id: str | None = Depends(get_trace_id),
):
    total_task_count = db.scalar(
        select(func.count()).select_from(Booking).where(
            ((Booking.staff_id == staff_user.id) & (Booking.status != "canceled")) |
            ((Booking.staff_id.is_(None)) & (Booking.status == "created"))
        )
    ) or 0
    pending_task_count = db.scalar(
        select(func.count()).select_from(Booking).where(
            Booking.status == "created",
            ((Booking.staff_id == staff_user.id) | (Booking.staff_id.is_(None)))
        )
    ) or 0
    staff_message_count = db.scalar(select(func.count()).select_from(Message).where(Message.user_id == staff_user.id)) or 0
    latest_chat = db.scalar(select(ChatMessage).where(ChatMessage.staff_id == staff_user.id).order_by(ChatMessage.id.desc()))

    data = {
        "totalTaskCount": total_task_count,
        "pendingTaskCount": pending_task_count,
        "messageCount": staff_message_count,
        "latestChat": latest_chat.content if latest_chat is not None else "当前暂无新的家属沟通消息",
    }
    return ok(data=data, trace_id=trace_id)


@router.get("/tasks")
def tasks(
    db: Session = Depends(get_db),
    staff_user: User = Depends(require_role("staff")),
    trace_id: str | None = Depends(get_trace_id),
):
    rows = db.scalars(
        select(Booking).where(
            ((Booking.staff_id == staff_user.id) & (Booking.status != "canceled")) |
            ((Booking.staff_id.is_(None)) & (Booking.status == "created"))
        ).order_by(Booking.id.desc())
    ).all()
    user_ids = {row.user_id for row in rows}
    users = {
        user.id: user
        for user in db.scalars(select(User).where(User.id.in_(user_ids))).all()
    } if user_ids else {}

    data = [
        {
            "bookingId": row.id,
            "serviceName": row.service.name,
            "scheduleTime": row.schedule_time,
            "address": row.address,
            "status": row.status,
            "elderName": users.get(row.user_id).name if users.get(row.user_id) is not None else "老人用户",
        }
        for row in rows
    ]
    return ok(data=data, trace_id=trace_id)

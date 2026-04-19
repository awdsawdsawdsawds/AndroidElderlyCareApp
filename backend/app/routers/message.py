from fastapi import APIRouter, Depends, Query
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import fail, ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import Message, User


router = APIRouter(prefix=f"{settings.api_prefix}/messages", tags=["message"])


@router.get("")
def list_messages(
    type: str | None = Query(default=None),
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    stmt = select(Message).where(Message.user_id == user.id)
    if type:
        stmt = stmt.where(Message.type == type)
    rows = db.scalars(stmt.order_by(Message.id.desc())).all()
    data = [
        {
            "messageId": m.id,
            "type": m.type,
            "title": m.title,
            "content": m.content,
            "isRead": m.is_read,
            "createdAt": m.created_at.isoformat(),
            "targetRole": m.target_role,
        }
        for m in rows
    ]
    return ok(data=data, trace_id=trace_id)


@router.post("/{message_id}/read")
def mark_read(
    message_id: int,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    message = db.get(Message, message_id)
    if message is None or message.user_id != user.id:
        return fail(4001, "消息不存在", trace_id)
    message.is_read = True
    db.commit()
    return ok(data={"messageId": message.id, "isRead": True}, message="已读", trace_id=trace_id)

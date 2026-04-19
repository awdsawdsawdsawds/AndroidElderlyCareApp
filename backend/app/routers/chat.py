from fastapi import APIRouter, Depends
from sqlalchemy import and_, or_, select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import fail, ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import ChatMessage, User
from app.schemas import ChatSendRequest


router = APIRouter(prefix=f"{settings.api_prefix}/chats", tags=["chat"])


@router.get("")
def list_chats(
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    if user.role == "family":
        stmt = select(ChatMessage).where(ChatMessage.family_id == user.id)
    elif user.role == "staff":
        stmt = select(ChatMessage).where(ChatMessage.staff_id == user.id)
    else:
        return ok(data=[], trace_id=trace_id)

    rows = db.scalars(stmt.order_by(ChatMessage.id.asc())).all()
    data = [
        {"chatId": m.id, "senderRole": m.sender_role, "content": m.content, "createdAt": m.created_at.isoformat()} for m in rows
    ]
    return ok(data=data, trace_id=trace_id)


@router.post("/send")
def send(
    payload: ChatSendRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    if user.role != "family":
        return fail(5001, "只有家属可以发起沟通", trace_id)

    staff = db.scalar(select(User).where(and_(User.account == payload.staffAccount, User.role == "staff")))
    if staff is None:
        return fail(5002, "服务人员不存在", trace_id)

    msg = ChatMessage(family_id=user.id, staff_id=staff.id, sender_role="family", content=payload.content)
    db.add(msg)
    db.commit()
    return ok(data={"chatId": msg.id}, message="发送成功", trace_id=trace_id)

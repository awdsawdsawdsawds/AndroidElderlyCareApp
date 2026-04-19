from fastapi import APIRouter, Depends
from sqlalchemy import and_, func, select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import fail, ok
from app.db import get_db
from app.deps import get_trace_id, require_role
from app.models import Message, Service, StaffProfile, User
from app.schemas import AdminServiceCreateRequest, AdminServiceUpdateRequest


router = APIRouter(prefix=f"{settings.api_prefix}/admin", tags=["admin"])


@router.get("/dashboard")
def admin_dashboard(
    db: Session = Depends(get_db),
    admin_user: User = Depends(require_role("admin")),
    trace_id: str | None = Depends(get_trace_id),
):
    pending_staff_count = db.scalar(select(func.count()).select_from(StaffProfile).where(StaffProfile.approved.is_(False))) or 0
    service_count = db.scalar(select(func.count()).select_from(Service)) or 0
    admin_message_count = db.scalar(select(func.count()).select_from(Message).where(Message.user_id == admin_user.id)) or 0
    return ok(
        data={
            "pendingStaffCount": pending_staff_count,
            "serviceCount": service_count,
            "adminMessageCount": admin_message_count,
        },
        trace_id=trace_id,
    )


@router.get("/pending-staffs")
def pending_staffs(
    db: Session = Depends(get_db),
    _: User = Depends(require_role("admin")),
    trace_id: str | None = Depends(get_trace_id),
):
    rows = db.scalars(
        select(StaffProfile).where(StaffProfile.approved.is_(False)).order_by(StaffProfile.id.asc())
    ).all()
    data = [
        {
            "staffId": row.user_id,
            "name": row.user.name if row.user is not None else "待审核服务人员",
            "tags": row.tags,
            "score": row.score,
        }
        for row in rows
    ]
    return ok(data=data, trace_id=trace_id)


@router.post("/staff/{staff_id}/approve")
def approve_staff(
    staff_id: int,
    db: Session = Depends(get_db),
    _: User = Depends(require_role("admin")),
    trace_id: str | None = Depends(get_trace_id),
):
    staff = db.get(User, staff_id)
    if staff is None or staff.role != "staff":
        return fail(7001, "服务人员不存在", trace_id)
    profile = db.scalar(select(StaffProfile).where(StaffProfile.user_id == staff.id))
    if profile is None:
        profile = StaffProfile(user_id=staff.id, approved=True)
        db.add(profile)
    else:
        profile.approved = True
    db.commit()
    return ok(data={"staffId": staff.id, "approved": True}, message="审核通过", trace_id=trace_id)


@router.post("/services")
def create_service(
    payload: AdminServiceCreateRequest,
    db: Session = Depends(get_db),
    _: User = Depends(require_role("admin")),
    trace_id: str | None = Depends(get_trace_id),
):
    service = Service(
        name=payload.name,
        category=payload.category,
        price=payload.price,
        desc=payload.desc,
        duration=payload.duration,
        status="active",
        rating=4.8,
        distance=1.0,
    )
    db.add(service)
    db.commit()
    return ok(data={"id": service.id}, message="创建成功", trace_id=trace_id)


@router.put("/services/{service_id}")
def update_service(
    service_id: int,
    payload: AdminServiceUpdateRequest,
    db: Session = Depends(get_db),
    _: User = Depends(require_role("admin")),
    trace_id: str | None = Depends(get_trace_id),
):
    service = db.get(Service, service_id)
    if service is None:
        return fail(7002, "服务不存在", trace_id)

    if payload.name is not None:
        service.name = payload.name
    if payload.category is not None:
        service.category = payload.category
    if payload.price is not None:
        service.price = payload.price
    if payload.desc is not None:
        service.desc = payload.desc
    if payload.duration is not None:
        service.duration = payload.duration
    if payload.status is not None:
        service.status = payload.status

    db.commit()
    return ok(data={"id": service.id}, message="更新成功", trace_id=trace_id)

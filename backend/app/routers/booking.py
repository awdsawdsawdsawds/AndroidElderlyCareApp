import random
from datetime import datetime

from fastapi import APIRouter, Depends, Query
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import fail, ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id, require_role
from app.models import Booking, FamilyBinding, Message, Service, StaffProfile, User
from app.schemas import BookingCreateRequest, BookingUpdateRequest


router = APIRouter(prefix=f"{settings.api_prefix}/bookings", tags=["booking"])


def _booking_no() -> str:
    day = datetime.now().strftime("%Y%m%d")
    tail = "".join([str(random.randint(0, 9)) for _ in range(5)])
    return f"BK{day}{tail}"


def _timeline(status: str) -> list[dict]:
    base = [{"status": "created", "time": "now"}]
    if status in {"accepted", "in_service", "completed"}:
        base.append({"status": "accepted", "time": "now"})
    if status in {"in_service", "completed"}:
        base.append({"status": "in_service", "time": "now"})
    if status == "completed":
        base.append({"status": "completed", "time": "now"})
    if status == "canceled":
        base.append({"status": "canceled", "time": "now"})
    return base


@router.post("")
def create_booking(
    payload: BookingCreateRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    service = db.get(Service, payload.serviceId)
    if service is None:
        return fail(3001, "服务不存在", trace_id)

    booking_user_id = user.id
    elder_id = user.id if user.role == "elder" else None
    if user.role == "family":
        bind_elder_id = db.scalar(select(FamilyBinding.elder_user_id).where(FamilyBinding.family_user_id == user.id))
        if bind_elder_id is None:
            return fail(3005, "请先绑定老人账号", trace_id)
        booking_user_id = bind_elder_id
        elder_id = bind_elder_id

    booking = Booking(
        booking_no=_booking_no(),
        user_id=booking_user_id,
        elder_id=elder_id,
        staff_id=None,
        service_id=service.id,
        schedule_time=payload.scheduleTime,
        address=payload.address,
        remark=payload.remark,
        status="created",
    )
    db.add(booking)
    db.flush()

    db.add(
        Message(
            user_id=booking_user_id,
            type="booking",
            title="预约成功通知",
            content=f"您预约的{service.name}服务已提交成功",
            is_read=False,
            target_role="elder" if user.role == "family" else user.role,
        )
    )
    db.commit()

    data = {"bookingId": booking.id, "bookingNo": booking.booking_no, "status": booking.status}
    return ok(data=data, message="预约创建成功", trace_id=trace_id)


@router.put("/{booking_id}")
def update_booking(
    booking_id: int,
    payload: BookingUpdateRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    booking = db.get(Booking, booking_id)
    if booking is None or booking.user_id != user.id:
        return fail(3002, "订单不存在", trace_id)

    if payload.scheduleTime is not None:
        booking.schedule_time = payload.scheduleTime
    if payload.address is not None:
        booking.address = payload.address
    if payload.remark is not None:
        booking.remark = payload.remark

    db.commit()
    return ok(data={"bookingId": booking.id, "status": booking.status}, message="修改成功", trace_id=trace_id)


@router.get("")
def list_bookings(
    status: str | None = Query(default=None),
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    stmt = select(Booking).where(Booking.user_id == user.id)
    if status:
        stmt = stmt.where(Booking.status == status)
    rows = db.scalars(stmt.order_by(Booking.id.desc())).all()
    data = [
        {
            "bookingId": b.id,
            "bookingNo": b.booking_no,
            "serviceName": b.service.name,
            "scheduleTime": b.schedule_time,
            "address": b.address,
            "remark": b.remark,
            "status": b.status,
        }
        for b in rows
    ]
    return ok(data=data, trace_id=trace_id)


@router.get("/{booking_id}")
def booking_detail(
    booking_id: int,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    booking = db.get(Booking, booking_id)
    if booking is None or booking.user_id != user.id:
        return fail(3002, "订单不存在", trace_id)

    staff_info = None
    if booking.status != "canceled" and booking.staff is not None:
        staff_profile = db.scalar(select(StaffProfile).where(StaffProfile.user_id == booking.staff_id))
        staff_info = {
            "name": booking.staff.name,
            "score": staff_profile.score if staff_profile is not None else 4.9,
        }
    data = {
        "bookingId": booking.id,
        "bookingNo": booking.booking_no,
        "serviceName": booking.service.name,
        "scheduleTime": booking.schedule_time,
        "address": booking.address,
        "remark": booking.remark,
        "status": booking.status,
        "statusTimeline": _timeline(booking.status),
        "staffInfo": staff_info,
    }
    return ok(data=data, trace_id=trace_id)


@router.post("/{booking_id}/cancel")
def cancel_booking(
    booking_id: int,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    booking = db.get(Booking, booking_id)
    if booking is None or booking.user_id != user.id:
        return fail(3002, "订单不存在", trace_id)

    booking.status = "canceled"
    db.commit()
    return ok(data={"bookingId": booking.id, "status": booking.status}, message="已取消", trace_id=trace_id)


def _staff_booking_action(
    booking_id: int,
    target_status: str,
    allowed_current_status: set[str],
    action_label: str,
    db: Session,
    staff_user: User,
    trace_id: str | None,
):
    booking = db.get(Booking, booking_id)
    if booking is None:
        return fail(3002, "订单不存在", trace_id)
    if booking.staff_id not in {None, staff_user.id}:
        return fail(3003, "该订单已分配给其他服务人员", trace_id)
    if booking.status not in allowed_current_status:
        return fail(3004, f"当前状态不支持{action_label}", trace_id)

    booking.staff_id = staff_user.id
    booking.status = target_status
    db.add(
        Message(
            user_id=booking.user_id,
            type="booking",
            title=f"服务{action_label}通知",
            content=f"{staff_user.name}已{action_label}您的{booking.service.name}服务",
            is_read=False,
            target_role="elder",
        )
    )
    db.commit()
    return ok(data={"bookingId": booking.id, "status": booking.status, "staffId": booking.staff_id}, message=f"{action_label}成功", trace_id=trace_id)


@router.post("/{booking_id}/accept")
def accept_booking(
    booking_id: int,
    db: Session = Depends(get_db),
    staff_user: User = Depends(require_role("staff")),
    trace_id: str | None = Depends(get_trace_id),
):
    return _staff_booking_action(
        booking_id=booking_id,
        target_status="accepted",
        allowed_current_status={"created"},
        action_label="接单",
        db=db,
        staff_user=staff_user,
        trace_id=trace_id,
    )


@router.post("/{booking_id}/start")
def start_booking_service(
    booking_id: int,
    db: Session = Depends(get_db),
    staff_user: User = Depends(require_role("staff")),
    trace_id: str | None = Depends(get_trace_id),
):
    return _staff_booking_action(
        booking_id=booking_id,
        target_status="in_service",
        allowed_current_status={"accepted"},
        action_label="开始服务",
        db=db,
        staff_user=staff_user,
        trace_id=trace_id,
    )


@router.post("/{booking_id}/complete")
def complete_booking_service(
    booking_id: int,
    db: Session = Depends(get_db),
    staff_user: User = Depends(require_role("staff")),
    trace_id: str | None = Depends(get_trace_id),
):
    return _staff_booking_action(
        booking_id=booking_id,
        target_status="completed",
        allowed_current_status={"in_service"},
        action_label="完成服务",
        db=db,
        staff_user=staff_user,
        trace_id=trace_id,
    )

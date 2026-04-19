from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import fail, ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import Booking, Review, Trace, User
from app.schemas import ReviewCreateRequest


router = APIRouter(prefix=f"{settings.api_prefix}/reviews", tags=["review"])


@router.post("")
def create_review(
    payload: ReviewCreateRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    booking = db.get(Booking, payload.bookingId)
    if booking is None or booking.user_id != user.id:
        return fail(6001, "订单不存在", trace_id)

    exists = db.scalar(select(Review.id).where(Review.booking_id == booking.id))
    if exists is not None:
        return fail(6002, "已评价", trace_id)

    review = Review(booking_id=booking.id, score=payload.score, comment=payload.comment)
    db.add(review)
    booking.status = "completed"

    trace = db.scalar(select(Trace).where(Trace.booking_id == booking.id))
    if trace is None:
        staff_name = booking.staff.name if booking.staff is not None else "王护理"
        trace = Trace(
            booking_id=booking.id,
            staff_name=staff_name,
            service_content=f"{booking.service.name} + 记录",
            service_duration=booking.service.duration,
            photo_list="[]",
            review_score=float(payload.score),
        )
        db.add(trace)
    else:
        trace.review_score = float(payload.score)

    db.commit()
    return ok(data={"reviewId": review.id, "traceId": trace.id}, message="评价成功", trace_id=trace_id)

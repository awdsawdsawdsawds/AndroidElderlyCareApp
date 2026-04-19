from fastapi import APIRouter, Depends
from sqlalchemy import and_, select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import fail, ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id, require_role
from app.models import FamilyBinding, User
from app.schemas import BindFamilyRequest, UserFontScaleUpdateRequest


router = APIRouter(prefix=f"{settings.api_prefix}/user", tags=["user"])


@router.get("/profile")
def profile(
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    data = {
        "name": user.name,
        "age": 76 if user.role == "elder" else None,
        "address": "幸福社区 3 栋 2 单元" if user.role == "elder" else None,
        "emergencyContactName": "李华",
        "emergencyContactPhone": "13900001111",
        "fontScale": user.font_scale,
    }
    return ok(data=data, message="OK", trace_id=trace_id)


@router.post("/font-scale")
def update_font_scale(
    payload: UserFontScaleUpdateRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    user.font_scale = payload.fontScale
    db.commit()
    return ok(data={"fontScale": user.font_scale}, message="保存成功", trace_id=trace_id)


@router.post("/bind-family")
def bind_family(
    payload: BindFamilyRequest,
    db: Session = Depends(get_db),
    family_user: User = Depends(require_role("family")),
    trace_id: str | None = Depends(get_trace_id),
):
    elder = db.scalar(select(User).where(and_(User.account == payload.elderAccount, User.role == "elder")))
    if elder is None:
        return fail(2001, "老人账号不存在", trace_id)

    exists = db.scalar(
        select(FamilyBinding.id).where(
            and_(FamilyBinding.family_user_id == family_user.id, FamilyBinding.elder_user_id == elder.id)
        )
    )
    if exists is None:
        db.add(FamilyBinding(family_user_id=family_user.id, elder_user_id=elder.id))
        db.commit()

    bind_ids = [row.elder_user_id for row in db.scalars(select(FamilyBinding).where(FamilyBinding.family_user_id == family_user.id)).all()]
    return ok(data={"bindElderIdList": bind_ids}, message="绑定成功", trace_id=trace_id)

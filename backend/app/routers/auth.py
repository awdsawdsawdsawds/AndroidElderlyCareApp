import uuid

from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import fail, ok
from app.core.security import create_token, verify_password
from app.db import get_db
from app.deps import get_trace_id
from app.models import FamilyBinding, User
from app.schemas import FaceLoginRequest, LoginRequest


router = APIRouter(prefix=f"{settings.api_prefix}/auth", tags=["auth"])


@router.post("/login")
def login(payload: LoginRequest, db: Session = Depends(get_db), trace_id: str | None = Depends(get_trace_id)):
    user = db.scalar(select(User).where(User.account == payload.account))
    if user is None:
        return fail(1001, "账号不存在", trace_id)

    if payload.role and payload.role != user.role:
        return fail(1002, "账号与角色不匹配", trace_id)

    if payload.loginMethod == "code":
        if payload.credential != "123456":
            return fail(1003, "验证码错误", trace_id)
    elif payload.loginMethod == "password":
        if not user.password_hash or not payload.credential or not verify_password(payload.credential, user.password_hash):
            return fail(1004, "密码错误", trace_id)
    elif payload.loginMethod == "face":
        pass
    else:
        return fail(1000, "不支持的登录方式", trace_id)

    access_token = create_token(user.account, user.role, settings.access_token_expire_minutes)
    refresh_token = create_token(user.account, user.role, settings.refresh_token_expire_minutes)

    bind_elder_ids: list[int] = []
    if user.role == "family":
        bind_elder_ids = [row.elder_user_id for row in db.scalars(select(FamilyBinding).where(FamilyBinding.family_user_id == user.id)).all()]

    user_data = {
        "userId": user.id,
        "name": user.name,
        "role": user.role,
        "phone": user.phone,
        "token": access_token,
        "fontScale": user.font_scale,
        "avatar": user.avatar,
        "bindElderIdList": bind_elder_ids,
    }
    return ok(
        data={"user": user_data, "accessToken": access_token, "refreshToken": refresh_token, "trace": str(uuid.uuid4())},
        message="登录成功",
        trace_id=trace_id,
    )


@router.post("/face-login")
def face_login(payload: FaceLoginRequest, db: Session = Depends(get_db), trace_id: str | None = Depends(get_trace_id)):
    user = db.scalar(select(User).where(User.account == payload.account))
    if user is None:
        return fail(1001, "账号不存在", trace_id)
    if user.role != payload.role:
        return fail(1002, "账号与角色不匹配", trace_id)

    access_token = create_token(user.account, user.role, settings.access_token_expire_minutes)
    refresh_token = create_token(user.account, user.role, settings.refresh_token_expire_minutes)
    return ok(
        data={"user": {"userId": user.id, "name": user.name, "role": user.role, "token": access_token}, "accessToken": access_token, "refreshToken": refresh_token},
        message="人脸登录演示成功",
        trace_id=trace_id,
    )

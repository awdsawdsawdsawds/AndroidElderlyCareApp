from datetime import datetime

from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.response import ok
from app.db import get_db
from app.deps import get_current_user, get_trace_id
from app.models import HealthRecord, HealthThreshold, Message, User
from app.schemas import HealthRecordCreateRequest, HealthThresholdRequest


router = APIRouter(prefix=f"{settings.api_prefix}/health", tags=["health"])


def _evaluate(
    record: HealthRecordCreateRequest,
    threshold: HealthThreshold,
) -> tuple[str, bool]:
    alert = False
    level = "正常"

    if record.bloodPressureHigh is not None and record.bloodPressureHigh > threshold.bp_high_max:
        alert = True
        level = "偏高"
    if record.bloodPressureLow is not None and record.bloodPressureLow > threshold.bp_low_max:
        alert = True
        level = "偏高"
    if record.heartRate is not None and record.heartRate > threshold.hr_max:
        alert = True
        level = "异常"
    if record.bloodSugar is not None and record.bloodSugar > threshold.sugar_max:
        alert = True
        level = "异常"
    return level, alert


@router.post("/records")
def create_record(
    payload: HealthRecordCreateRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    elder_id = user.id
    threshold = db.scalar(select(HealthThreshold).where(HealthThreshold.elder_id == elder_id))
    if threshold is None:
        threshold = HealthThreshold(elder_id=elder_id)
        db.add(threshold)
        db.flush()

    level, alert = _evaluate(payload, threshold)
    record = HealthRecord(
        elder_id=elder_id,
        date=payload.date,
        blood_pressure_high=payload.bloodPressureHigh,
        blood_pressure_low=payload.bloodPressureLow,
        heart_rate=payload.heartRate,
        blood_sugar=payload.bloodSugar,
        level=level,
        alert_flag=alert,
    )
    db.add(record)
    db.flush()

    if alert:
        db.add(
            Message(
                user_id=elder_id,
                type="health",
                title="健康预警",
                content=f"{payload.date} 指标异常：{level}",
                is_read=False,
                target_role=user.role,
            )
        )

    db.commit()
    data = {"recordId": record.id, "level": record.level, "alertFlag": record.alert_flag}
    return ok(data=data, message="上报成功", trace_id=trace_id)


@router.get("/records")
def list_records(
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    rows = db.scalars(select(HealthRecord).where(HealthRecord.elder_id == user.id).order_by(HealthRecord.id.desc())).all()
    data = [
        {
            "recordId": r.id,
            "date": r.date,
            "bloodPressureHigh": r.blood_pressure_high,
            "bloodPressureLow": r.blood_pressure_low,
            "heartRate": r.heart_rate,
            "bloodSugar": r.blood_sugar,
            "level": r.level,
            "alertFlag": r.alert_flag,
        }
        for r in rows
    ]
    return ok(data=data, trace_id=trace_id)


@router.post("/thresholds")
def set_thresholds(
    payload: HealthThresholdRequest,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    elder_id = user.id
    threshold = db.scalar(select(HealthThreshold).where(HealthThreshold.elder_id == elder_id))
    if threshold is None:
        threshold = HealthThreshold(elder_id=elder_id)
        db.add(threshold)

    threshold.bp_high_max = payload.bpHighMax
    threshold.bp_low_max = payload.bpLowMax
    threshold.sugar_max = payload.sugarMax
    threshold.hr_max = payload.hrMax

    db.commit()
    return ok(data={"elderId": elder_id}, message="保存成功", trace_id=trace_id)


@router.post("/sync-mock")
def sync_mock(
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
    trace_id: str | None = Depends(get_trace_id),
):
    today = datetime.now().strftime("%Y-%m-%d")
    payload = HealthRecordCreateRequest(date=today, bloodPressureHigh=132, bloodPressureLow=85, heartRate=79, bloodSugar=None)
    threshold = db.scalar(select(HealthThreshold).where(HealthThreshold.elder_id == user.id))
    if threshold is None:
        threshold = HealthThreshold(elder_id=user.id)
        db.add(threshold)
        db.flush()

    level, alert = _evaluate(payload, threshold)
    record = HealthRecord(
        elder_id=user.id,
        date=payload.date,
        blood_pressure_high=payload.bloodPressureHigh,
        blood_pressure_low=payload.bloodPressureLow,
        heart_rate=payload.heartRate,
        blood_sugar=payload.bloodSugar,
        level=level,
        alert_flag=alert,
    )
    db.add(record)
    db.commit()
    return ok(data={"recordId": record.id}, message="模拟同步成功", trace_id=trace_id)

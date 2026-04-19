from sqlalchemy import select
from sqlalchemy.orm import Session

from app.core.security import hash_password
from app.models import Booking, ChatMessage, EmergencySos, FamilyBinding, HealthRecord, HealthThreshold, Message, Service, StaffProfile, User


def seed_if_needed(db: Session) -> None:
    elder = db.scalar(select(User).where(User.account == "13800138000"))
    family = db.scalar(select(User).where(User.account == "13900001111"))
    staff = db.scalar(select(User).where(User.account == "13788886666"))
    pending_staff = db.scalar(select(User).where(User.account == "13777775555"))
    admin = db.scalar(select(User).where(User.account == "admin001"))

    if elder is None:
        elder = User(
            account="13800138000",
            name="张奶奶",
            role="elder",
            phone="13800138000",
            password_hash=hash_password("888888"),
            font_scale=1.0,
        )
        db.add(elder)
    if family is None:
        family = User(
            account="13900001111",
            name="李华",
            role="family",
            phone="13900001111",
            password_hash=hash_password("888888"),
            font_scale=1.0,
        )
        db.add(family)
    if staff is None:
        staff = User(
            account="13788886666",
            name="王护理",
            role="staff",
            phone="13788886666",
            password_hash=hash_password("888888"),
            font_scale=1.0,
        )
        db.add(staff)
    if admin is None:
        admin = User(
            account="admin001",
            name="管理员",
            role="admin",
            phone=None,
            password_hash=hash_password("admin123"),
            font_scale=1.0,
        )
        db.add(admin)
    if pending_staff is None:
        pending_staff = User(
            account="13777775555",
            name="赵护理",
            role="staff",
            phone="13777775555",
            password_hash=hash_password("888888"),
            font_scale=1.0,
        )
        db.add(pending_staff)

    db.flush()

    binding = db.scalar(
        select(FamilyBinding).where(
            FamilyBinding.family_user_id == family.id,
            FamilyBinding.elder_user_id == elder.id,
        )
    )
    if binding is None:
        db.add(FamilyBinding(family_user_id=family.id, elder_user_id=elder.id))

    existing_services = {service.name: service for service in db.scalars(select(Service)).all()}
    for payload in [
        {"name": "助餐配送", "category": "生活照料", "price": 18.0, "desc": "午餐配送到家，适合行动不便老人", "duration": "30min", "rating": 4.8, "distance": 1.5},
        {"name": "上门助洁", "category": "生活照料", "price": 88.0, "desc": "两小时居家清洁服务", "duration": "120min", "rating": 4.9, "distance": 1.2},
        {"name": "康复陪护", "category": "健康护理", "price": 120.0, "desc": "陪同散步、康复训练与基础照护", "duration": "60min", "rating": 4.7, "distance": 2.0},
        {"name": "精神慰藉陪聊", "category": "精神慰藉", "price": 66.0, "desc": "上门陪聊与心理疏导", "duration": "60min", "rating": 4.8, "distance": 2.3},
    ]:
        if payload["name"] not in existing_services:
            db.add(Service(**payload))

    db.flush()

    staff_profile = db.scalar(select(StaffProfile).where(StaffProfile.user_id == staff.id))
    if staff_profile is None:
        db.add(
            StaffProfile(
                user_id=staff.id,
                score=4.9,
                distance=1.2,
                service_count=286,
                tags="护理,助洁",
                approved=True,
            )
        )
    else:
        staff_profile.approved = True

    pending_staff_profile = db.scalar(select(StaffProfile).where(StaffProfile.user_id == pending_staff.id))
    if pending_staff_profile is None:
        db.add(
            StaffProfile(
                user_id=pending_staff.id,
                score=4.7,
                distance=2.6,
                service_count=58,
                tags="助洁,陪护",
                approved=False,
            )
        )
    else:
        pending_staff_profile.approved = False

    threshold = db.scalar(select(HealthThreshold).where(HealthThreshold.elder_id == elder.id))
    if threshold is None:
        db.add(HealthThreshold(elder_id=elder.id, bp_high_max=140, bp_low_max=90, sugar_max=7.8, hr_max=100))

    if db.scalar(select(HealthRecord.id).where(HealthRecord.elder_id == elder.id).limit(1)) is None:
        db.add_all(
            [
                HealthRecord(elder_id=elder.id, date="2025-05-18", blood_pressure_high=132, blood_pressure_low=85, heart_rate=79, blood_sugar=None, level="正常偏高", alert_flag=False),
                HealthRecord(elder_id=elder.id, date="2025-05-19", blood_pressure_high=None, blood_pressure_low=None, heart_rate=None, blood_sugar=6.2, level="正常", alert_flag=False),
                HealthRecord(elder_id=elder.id, date="2025-05-20", blood_pressure_high=128, blood_pressure_low=82, heart_rate=76, blood_sugar=None, level="稳定", alert_flag=False),
            ]
        )

    service_map = {service.name: service for service in db.scalars(select(Service)).all()}
    bookings = db.scalars(select(Booking).where(Booking.user_id == elder.id)).all()
    if not bookings and "上门助洁" in service_map and "康复陪护" in service_map:
        db.add_all(
            [
                Booking(
                    booking_no="BK20260521001",
                    user_id=elder.id,
                    elder_id=elder.id,
                    staff_id=None,
                    service_id=service_map["上门助洁"].id,
                    schedule_time="2025-05-21 09:30",
                    address="幸福社区 3 栋 2 单元",
                    remark="麻烦提前 10 分钟电话联系我",
                    status="created",
                ),
                Booking(
                    booking_no="BK20260521002",
                    user_id=elder.id,
                    elder_id=elder.id,
                    staff_id=staff.id,
                    service_id=service_map["康复陪护"].id,
                    schedule_time="2025-05-21 14:00",
                    address="幸福社区 5 栋 1 单元",
                    remark="下午陪护训练",
                    status="accepted",
                ),
            ]
        )
    else:
        for booking in bookings:
            if booking.staff_id is None and booking.status in {"accepted", "in_service", "completed"}:
                booking.staff_id = staff.id

    if db.scalar(select(Message.id).where(Message.user_id == elder.id).limit(1)) is None:
        db.add_all(
            [
                Message(user_id=elder.id, type="booking", title="预约成功通知", content="您预约的上门助洁服务已提交成功", is_read=False, target_role="elder"),
                Message(user_id=elder.id, type="health", title="健康提醒", content="今日尚未录入血压，请及时测量", is_read=False, target_role="elder"),
                Message(user_id=elder.id, type="sos", title="紧急求助提醒", content="张奶奶已触发一键求助，请尽快查看", is_read=False, target_role="elder"),
            ]
        )

    if db.scalar(select(Message.id).where(Message.user_id == admin.id).limit(1)) is None:
        db.add_all(
            [
                Message(user_id=admin.id, type="admin", title="平台运营提示", content="当前已接入前端真实后端联调。", is_read=False, target_role="admin"),
                Message(user_id=admin.id, type="admin", title="服务审核提醒", content="服务人员资料已进入待审核队列。", is_read=False, target_role="admin"),
            ]
        )

    if db.scalar(select(Message.id).where(Message.user_id == staff.id).limit(1)) is None:
        db.add_all(
            [
                Message(user_id=staff.id, type="task", title="新任务提醒", content="您有 1 个待处理上门服务任务。", is_read=False, target_role="staff"),
                Message(user_id=staff.id, type="chat", title="家属沟通提醒", content="家属发送了新的服务沟通消息。", is_read=False, target_role="staff"),
            ]
        )

    if db.scalar(select(EmergencySos.id).where(EmergencySos.elder_id == elder.id).limit(1)) is None:
        db.add(
            EmergencySos(
                elder_id=elder.id,
                location_text="幸福社区 3 栋 2 单元",
                health_summary="曾有头晕情况，家属已响应",
                status="家属已响应",
            )
        )

    if db.scalar(select(ChatMessage.id).where(ChatMessage.staff_id == staff.id).limit(1)) is None:
        db.add(
            ChatMessage(
                family_id=family.id,
                staff_id=staff.id,
                sender_role="family",
                content="麻烦提前 10 分钟电话联系我。",
            )
        )

    db.commit()

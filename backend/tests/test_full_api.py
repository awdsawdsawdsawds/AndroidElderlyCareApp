import sys
from datetime import datetime
from pathlib import Path

import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from tests.config import url


SESSION = requests.Session()


def assert_true(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)


def request_json(method: str, path: str, token: str | None = None, expect_code: int = 0, **kwargs) -> dict:
    headers = kwargs.pop("headers", {})
    if token:
        headers["Authorization"] = f"Bearer {token}"

    response = SESSION.request(method, url(path), headers=headers, timeout=10, **kwargs)
    try:
        body = response.json()
    except Exception as exc:
        raise RuntimeError(f"{method} {path} returned non-JSON response: {response.status_code} {response.text}") from exc

    code = body.get("code")
    if code != expect_code:
        raise RuntimeError(
            f"{method} {path} failed, expected code {expect_code}, got {code}, body={body}"
        )
    return body


def api(method: str, path: str, token: str | None = None, **kwargs):
    return request_json(method, path, token=token, **kwargs).get("data")


def login(account: str, login_method: str, credential: str | None, role: str):
    data = api(
        "POST",
        "/auth/login",
        json={
            "account": account,
            "loginMethod": login_method,
            "credential": credential,
            "role": role,
        },
    )
    user = data["user"]
    return data["accessToken"], user


def face_login(account: str, role: str):
    data = api("POST", "/auth/face-login", json={"account": account, "role": role})
    return data["accessToken"], data["user"]


def log_step(name: str) -> None:
    print(f"[OK] {name}")


def main() -> None:
    elder_token, elder_user = login("13800138000", "code", "123456", "elder")
    family_token, family_user = login("13900001111", "password", "888888", "family")
    staff_token, staff_user = login("13788886666", "password", "888888", "staff")
    admin_token, admin_user = login("admin001", "password", "admin123", "admin")
    log_step("auth.login")

    face_token, face_user = face_login("13800138000", "elder")
    assert_true(face_user["role"] == "elder", "face login should return elder role")
    assert_true(face_token, "face login should return token")
    log_step("auth.face-login")

    profile = api("GET", "/user/profile", token=elder_token)
    assert_true(profile["name"] == elder_user["name"], "profile should match elder name")
    assert_true(profile["emergencyContactPhone"] == "13900001111", "profile should contain emergency contact")

    updated_font_scale = api("POST", "/user/font-scale", token=elder_token, json={"fontScale": 1.15})
    assert_true(updated_font_scale["fontScale"] == 1.15, "font scale should be persisted")

    refreshed_profile = api("GET", "/user/profile", token=elder_token)
    assert_true(refreshed_profile["fontScale"] == 1.15, "profile should reflect updated font scale")
    log_step("user.profile")

    bind_result = api("POST", "/user/bind-family", token=family_token, json={"elderAccount": "13800138000"})
    assert_true(elder_user["userId"] in bind_result["bindElderIdList"], "family should bind elder account")
    log_step("user.bind-family")

    family_booking = api(
        "POST",
        "/bookings",
        token=family_token,
        json={
            "serviceId": 1,
            "scheduleTime": "2026-04-18 16:00",
            "address": "幸福社区 3 栋 2 单元",
            "remark": "由家属代老人预约",
        },
    )
    assert_true(family_booking["status"] == "created", "family should create booking for bound elder")

    family_dashboard_after_booking = api("GET", "/family/dashboard", token=family_token)
    assert_true(len(family_dashboard_after_booking["bookings"]) >= 1, "family dashboard should show elder bookings")
    log_step("family.booking")

    dashboard = api("GET", "/dashboard/home", token=elder_token)
    assert_true("greeting" in dashboard, "dashboard should contain greeting")
    assert_true(len(dashboard["quickServices"]) >= 1, "dashboard should contain quick services")
    log_step("dashboard.home")

    services = api("GET", "/services", token=elder_token)
    assert_true(len(services) >= 3, "services should contain seeded items")
    service_id = services[0]["id"]

    services_by_category = api("GET", "/services?category=生活照料", token=elder_token)
    assert_true(all(item["category"] == "生活照料" for item in services_by_category), "category filter should work")

    services_by_keyword = api("GET", "/services?keyword=助洁", token=elder_token)
    assert_true(any("助洁" in item["name"] for item in services_by_keyword), "keyword filter should work")

    service_detail = api("GET", f"/services/{service_id}", token=elder_token)
    assert_true(len(service_detail["availableSlots"]) >= 1, "service detail should contain available slots")

    missing_service_body = request_json("GET", "/services/999999", token=elder_token)
    assert_true(missing_service_body["data"] is None, "missing service should return null data")
    log_step("services")

    staffs = api("GET", "/staffs", token=elder_token)
    assert_true(any(item["staffId"] == staff_user["userId"] for item in staffs), "staff list should contain seeded staff")

    staffs_by_type = api("GET", "/staffs?serviceType=助洁", token=elder_token)
    assert_true(all("助洁" in item["tags"] for item in staffs_by_type), "staff serviceType filter should work")

    staffs_by_score = api("GET", "/staffs?minScore=4.8", token=elder_token)
    assert_true(all(item["score"] >= 4.8 for item in staffs_by_score), "staff minScore filter should work")
    log_step("staffs")

    booking = api(
        "POST",
        "/bookings",
        token=elder_token,
        json={
            "serviceId": service_id,
            "scheduleTime": "2026-04-19 09:30",
            "address": "幸福社区 3 栋 2 单元",
            "remark": "Please call 10 minutes earlier",
        },
    )
    booking_id = booking["bookingId"]

    booking_list = api("GET", "/bookings", token=elder_token)
    assert_true(any(item["bookingId"] == booking_id for item in booking_list), "booking list should contain new booking")

    created_bookings = api("GET", "/bookings?status=created", token=elder_token)
    assert_true(any(item["bookingId"] == booking_id for item in created_bookings), "booking status filter should work")

    booking_detail = api("GET", f"/bookings/{booking_id}", token=elder_token)
    assert_true(booking_detail["status"] == "created", "new booking should be created")

    updated_booking = api(
        "PUT",
        f"/bookings/{booking_id}",
        token=elder_token,
        json={"remark": "Updated remark", "address": "幸福社区 5 栋 1 单元"},
    )
    assert_true(updated_booking["bookingId"] == booking_id, "update booking should return current booking")

    cancel_booking = api(
        "POST",
        "/bookings",
        token=elder_token,
        json={
            "serviceId": service_id,
            "scheduleTime": "2026-04-20 14:00",
            "address": "幸福社区 8 栋 1 单元",
            "remark": "Cancel case",
        },
    )
    cancel_booking_id = cancel_booking["bookingId"]

    canceled = api("POST", f"/bookings/{cancel_booking_id}/cancel", token=elder_token)
    assert_true(canceled["status"] == "canceled", "cancel booking should set canceled status")

    canceled_list = api("GET", "/bookings?status=canceled", token=elder_token)
    assert_true(any(item["bookingId"] == cancel_booking_id for item in canceled_list), "canceled booking should be queryable")
    log_step("bookings")

    threshold = api(
        "POST",
        "/health/thresholds",
        token=elder_token,
        json={"bpHighMax": 120, "bpLowMax": 80, "sugarMax": 6.0, "hrMax": 75},
    )
    assert_true(threshold["elderId"] == elder_user["userId"], "threshold should save for elder")

    today = datetime.now().strftime("%Y-%m-%d")
    record = api(
        "POST",
        "/health/records",
        token=elder_token,
        json={
            "date": today,
            "bloodPressureHigh": 128,
            "bloodPressureLow": 82,
            "heartRate": 88,
            "bloodSugar": 6.8,
        },
    )
    assert_true(record["alertFlag"] is True, "health record should trigger alert")

    sync_record = api("POST", "/health/sync-mock", token=elder_token)
    assert_true(sync_record["recordId"], "sync mock should create record")

    records = api("GET", "/health/records", token=elder_token)
    assert_true(any(item["recordId"] == record["recordId"] for item in records), "record list should contain uploaded record")
    log_step("health")

    messages = api("GET", "/messages", token=elder_token)
    assert_true(len(messages) >= 1, "elder messages should not be empty")

    health_messages = api("GET", "/messages?type=health", token=elder_token)
    assert_true(any(item["messageId"] for item in health_messages), "health message filter should return alert message")

    unread_message = next((item for item in messages if not item["isRead"]), messages[0])
    marked_message = api("POST", f"/messages/{unread_message['messageId']}/read", token=elder_token)
    assert_true(marked_message["isRead"] is True, "mark read should update message")
    log_step("messages")

    sos = api(
        "POST",
        "/emergency/sos",
        token=elder_token,
        json={
            "locationText": "幸福社区 3 栋 2 单元",
            "healthSummary": "Dizzy and need help",
            "contactTargets": ["family", "community"],
        },
    )
    assert_true(sos["status"] == "created", "sos should be created")

    elder_sos_history = api("GET", "/emergency/history", token=elder_token)
    assert_true(any(item["sosId"] == sos["sosId"] for item in elder_sos_history), "elder sos history should contain new sos")

    family_sos_history = api("GET", "/emergency/history", token=family_token)
    assert_true(any(item["sosId"] == sos["sosId"] for item in family_sos_history), "family sos history should contain bound elder sos")
    log_step("emergency")

    family_dashboard = api("GET", "/family/dashboard", token=family_token)
    assert_true(family_dashboard["elder"]["elderId"] == elder_user["userId"], "family dashboard should return bound elder")
    assert_true(isinstance(family_dashboard["bookings"], list), "family dashboard should contain bookings")
    log_step("family.dashboard")

    sent_chat = api(
        "POST",
        "/chats/send",
        token=family_token,
        json={"staffAccount": "13788886666", "content": "Please arrive 10 minutes earlier"},
    )
    assert_true(sent_chat["chatId"], "chat send should return chat id")

    family_chats = api("GET", "/chats", token=family_token)
    assert_true(any(item["chatId"] == sent_chat["chatId"] for item in family_chats), "family chats should contain sent chat")

    staff_chats = api("GET", "/chats", token=staff_token)
    assert_true(any(item["chatId"] == sent_chat["chatId"] for item in staff_chats), "staff chats should contain family chat")

    staff_dashboard = api("GET", "/staff/dashboard", token=staff_token)
    assert_true(staff_dashboard["totalTaskCount"] >= 1, "staff dashboard should return task count")

    staff_tasks = api("GET", "/staff/tasks", token=staff_token)
    assert_true(any(item["bookingId"] == booking_id for item in staff_tasks), "staff tasks should include created booking")

    accepted_booking = api("POST", f"/bookings/{booking_id}/accept", token=staff_token)
    assert_true(accepted_booking["status"] == "accepted", "staff should accept booking")

    started_booking = api("POST", f"/bookings/{booking_id}/start", token=staff_token)
    assert_true(started_booking["status"] == "in_service", "staff should start service")

    completed_booking = api("POST", f"/bookings/{booking_id}/complete", token=staff_token)
    assert_true(completed_booking["status"] == "completed", "staff should complete service")

    updated_booking_detail = api("GET", f"/bookings/{booking_id}", token=elder_token)
    assert_true(updated_booking_detail["status"] == "completed", "elder booking detail should reflect completed status")
    assert_true(updated_booking_detail["staffInfo"]["name"] == "王护理", "booking detail should contain assigned staff info")
    log_step("chats")

    approved = api("POST", f"/admin/staff/{staff_user['userId']}/approve", token=admin_token)
    assert_true(approved["approved"] is True, "admin should approve staff")

    new_service = api(
        "POST",
        "/admin/services",
        token=admin_token,
        json={
            "name": "精神慰藉陪聊",
            "category": "精神慰藉",
            "price": 66.0,
            "desc": "上门陪聊与心理疏导",
            "duration": "60min",
        },
    )
    assert_true(new_service["id"], "admin create service should return service id")

    updated_service = api(
        "PUT",
        f"/admin/services/{new_service['id']}",
        token=admin_token,
        json={"price": 68.0, "status": "inactive"},
    )
    assert_true(updated_service["id"] == new_service["id"], "admin update service should return service id")

    updated_service_detail = api("GET", f"/services/{new_service['id']}", token=elder_token)
    assert_true(updated_service_detail["status"] == "inactive", "service update should be visible from service detail")

    admin_dashboard = api("GET", "/admin/dashboard", token=admin_token)
    assert_true(admin_dashboard["serviceCount"] >= 1, "admin dashboard should return service count")
    assert_true(admin_dashboard["adminMessageCount"] >= 1, "admin dashboard should return admin message count")
    log_step("admin")

    review = api(
        "POST",
        "/reviews",
        token=elder_token,
        json={"bookingId": booking_id, "score": 5, "comment": "Great service"},
    )
    assert_true(review["traceId"], "review should create or update trace")

    traces = api("GET", "/traces", token=elder_token)
    assert_true(any(item["traceId"] == review["traceId"] for item in traces), "trace list should contain review trace")

    trace_detail = api("GET", f"/traces/{review['traceId']}", token=elder_token)
    assert_true(trace_detail["reviewScore"] == 5.0, "trace detail should contain review score")
    log_step("reviews_and_traces")

    print("ALL IMPLEMENTED API ENDPOINTS PASSED")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(str(exc))
        sys.exit(1)

import sys
from pathlib import Path
from datetime import datetime

import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from tests.config import url


def api(method: str, path: str, token: str | None = None, **kwargs):
    headers = kwargs.pop("headers", {})
    if token:
        headers["Authorization"] = f"Bearer {token}"
    resp = requests.request(method, url(path), headers=headers, timeout=10, **kwargs)
    try:
        body = resp.json()
    except Exception:
        raise RuntimeError(f"{method} {path} 非 JSON 响应: {resp.status_code} {resp.text}")
    if body.get("code") != 0:
        raise RuntimeError(f"{method} {path} 失败: {body}")
    return body.get("data")


def login(account: str, method: str, credential: str | None, role: str | None = None):
    data = api(
        "POST",
        "/auth/login",
        json={"account": account, "loginMethod": method, "credential": credential, "role": role},
    )
    token = data["accessToken"]
    return token, data["user"]


def main():
    elder_token, elder_user = login("13800138000", "code", "123456", "elder")
    api("GET", "/dashboard/home", token=elder_token)

    services = api("GET", "/services", token=elder_token)
    assert isinstance(services, list) and len(services) > 0
    service_id = services[0]["id"]
    api("GET", f"/services/{service_id}", token=elder_token)
    api("GET", "/staffs", token=elder_token)

    booking = api(
        "POST",
        "/bookings",
        token=elder_token,
        json={
            "serviceId": service_id,
            "scheduleTime": "2025-05-21 09:30",
            "address": "幸福社区 3 栋 2 单元",
            "remark": "麻烦提前 10 分钟电话联系我",
        },
    )
    booking_id = booking["bookingId"]

    api("GET", "/bookings", token=elder_token)
    api("GET", f"/bookings/{booking_id}", token=elder_token)
    api("PUT", f"/bookings/{booking_id}", token=elder_token, json={"remark": "已更新备注"})

    today = datetime.now().strftime("%Y-%m-%d")
    api(
        "POST",
        "/health/records",
        token=elder_token,
        json={"date": today, "bloodPressureHigh": 128, "bloodPressureLow": 82, "heartRate": 76},
    )
    api("POST", "/health/thresholds", token=elder_token, json={"bpHighMax": 140, "bpLowMax": 90, "sugarMax": 7.8, "hrMax": 100})
    api("POST", "/health/sync-mock", token=elder_token)
    api("GET", "/health/records", token=elder_token)

    messages = api("GET", "/messages", token=elder_token)
    if messages:
        api("POST", f"/messages/{messages[0]['messageId']}/read", token=elder_token)

    api(
        "POST",
        "/emergency/sos",
        token=elder_token,
        json={"locationText": "幸福社区 3 栋 2 单元", "healthSummary": "头晕，需要帮助", "contactTargets": ["family", "community"]},
    )
    api("GET", "/emergency/history", token=elder_token)

    family_token, family_user = login("13900001111", "password", "888888", "family")
    api("POST", "/user/bind-family", token=family_token, json={"elderAccount": "13800138000"})
    api("GET", "/family/dashboard", token=family_token)
    api("POST", "/chats/send", token=family_token, json={"staffAccount": "13788886666", "content": "麻烦提前 10 分钟电话联系我"})
    api("GET", "/chats", token=family_token)

    admin_token, admin_user = login("admin001", "password", "admin123", "admin")
    api("POST", "/admin/staff/3/approve", token=admin_token)
    new_service = api("POST", "/admin/services", token=admin_token, json={"name": "精神慰藉陪聊", "category": "精神慰藉", "price": 66.0, "desc": "上门陪聊与心理疏导", "duration": "60min"})
    api("PUT", f"/admin/services/{new_service['id']}", token=admin_token, json={"price": 68.0})

    review = api("POST", "/reviews", token=elder_token, json={"bookingId": booking_id, "score": 5, "comment": "服务很好"})
    api("GET", "/traces", token=elder_token)
    api("GET", f"/traces/{review['traceId']}", token=elder_token)

    print("ALL OK")


if __name__ == "__main__":
    try:
        main()
    except Exception as e:
        print(str(e))
        sys.exit(1)

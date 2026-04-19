from typing import Any


def ok(data: Any = None, message: str = "OK", trace_id: str | None = None) -> dict[str, Any]:
    return {"code": 0, "message": message, "data": data, "traceId": trace_id}


def fail(code: int, message: str, trace_id: str | None = None, data: Any = None) -> dict[str, Any]:
    return {"code": code, "message": message, "data": data, "traceId": trace_id}

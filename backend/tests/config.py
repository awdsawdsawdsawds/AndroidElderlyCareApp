import os


BASE_URL = os.getenv("ELDERCARE_BASE_URL", "http://127.0.0.1:8000")
API_PREFIX = os.getenv("ELDERCARE_API_PREFIX", "/api")


def url(path: str) -> str:
    if not path.startswith("/"):
        path = "/" + path
    return BASE_URL.rstrip("/") + API_PREFIX + path


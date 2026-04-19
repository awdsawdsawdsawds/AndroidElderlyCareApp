from sqlalchemy import create_engine, inspect, text
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker

from app.core.config import settings


class Base(DeclarativeBase):
    pass


def _engine_kwargs() -> dict:
    if settings.database_url.startswith("sqlite:///"):
        return {"connect_args": {"check_same_thread": False}}
    return {}


engine = create_engine(settings.database_url, future=True, **_engine_kwargs())
SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False, future=True)


def ensure_legacy_schema() -> None:
    inspector = inspect(engine)
    if "bookings" not in inspector.get_table_names():
        return

    columns = {column["name"] for column in inspector.get_columns("bookings")}
    if "staff_id" in columns:
        return

    with engine.begin() as connection:
        connection.execute(text("ALTER TABLE bookings ADD COLUMN staff_id INTEGER"))


def get_db() -> Session:
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

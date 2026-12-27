"""Site owner / admin management APIs: config editing, monitoring, roles."""

from __future__ import annotations

import os
import platform
import resource
import shutil
import sqlite3
import time
from collections import Counter
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Any

from fastapi import APIRouter, Body, Depends, HTTPException
from sqlalchemy import distinct, func
from sqlalchemy.orm import Session

from auth import require_user_id
from database import DATA_DIR, get_auth_db, get_stats_db
from models.stats import VisitLog
from models.user import User
from schemas.admin import ConfigUpdateResponse, RoleUpdateRequest
from services import config_store
from services.project_config import sync_projects_from_config
from services.roles import ADMIN_ROLES, ASSIGNABLE_ROLES, ROLE_ADMIN, ROLE_OWNER, ROLE_USER

router = APIRouter(prefix="/api/admin", tags=["admin"])

_STARTED_AT = datetime.now(timezone.utc)


def _require_role(
    user_id: int,
    db: Session,
    allowed_roles: set[str],
    forbidden_detail: str,
) -> User:
    user = db.query(User).filter(User.id == user_id).first()
    if user is None:
        raise HTTPException(status_code=401, detail="Not authenticated")
    if user.role not in allowed_roles:
        raise HTTPException(status_code=403, detail=forbidden_detail)
    return user


def require_admin(
    user_id: int = Depends(require_user_id),
    db: Session = Depends(get_auth_db),
) -> User:
    return _require_role(user_id, db, ADMIN_ROLES, "Admin access required")


def require_owner(
    user_id: int = Depends(require_user_id),
    db: Session = Depends(get_auth_db),
) -> User:
    return _require_role(user_id, db, {ROLE_OWNER}, "Owner access required")


# ── Config management ──────────────────────────────────────────


def _require_config_key(key: str) -> None:
    if not config_store.has_config(key):
        raise HTTPException(status_code=404, detail="Unknown config")


def _config_entry(key: str) -> dict:
    filename = config_store.config_filename(key)
    return {
        "key": key,
        "filename": filename,
        "overridden": config_store.is_overridden(filename),
        "data": config_store.get_config(key),
    }


@router.get("/config")
def list_config(admin: User = Depends(require_admin)):
    return {"configs": [_config_entry(key) for key in config_store.list_config_keys()]}


@router.get("/config/{key}", response_model=ConfigUpdateResponse)
def get_config_item(key: str, admin: User = Depends(require_admin)):
    _require_config_key(key)
    return _config_entry(key)


@router.put("/config/{key}", response_model=ConfigUpdateResponse)
def update_config_item(
    key: str,
    payload: Any = Body(...),
    admin: User = Depends(require_admin),
):
    _require_config_key(key)
    try:
        config_store.save_config(key, payload)
    except config_store.ConfigValidationError as exc:
        raise HTTPException(status_code=400, detail=str(exc))
    if key == "projects":
        sync_projects_from_config()
    return _config_entry(key)


@router.post("/config/{key}/reset", response_model=ConfigUpdateResponse)
def reset_config_item(key: str, admin: User = Depends(require_admin)):
    _require_config_key(key)
    config_store.reset_config(key)
    if key == "projects":
        sync_projects_from_config()
    return _config_entry(key)


# ── Monitoring ─────────────────────────────────────────────────


def _book_count(db_path: Path) -> int:
    if not db_path.is_file():
        return 0
    try:
        conn = sqlite3.connect(f"file:{db_path}?mode=ro", uri=True)
        try:
            row = conn.execute(
                "SELECT name FROM sqlite_master WHERE type='table' AND name='books'"
            ).fetchone()
            if not row:
                return 0
            return int(conn.execute("SELECT COUNT(*) FROM books").fetchone()[0])
        finally:
            conn.close()
    except sqlite3.Error:
        return 0


def _file_size(path: Path) -> int:
    try:
        return path.stat().st_size
    except OSError:
        return 0


def _user_rows(auth_db: Session) -> list[dict]:
    data_dir = Path(DATA_DIR)
    users = auth_db.query(User).order_by(User.id.asc()).all()
    rows = []
    for user in users:
        db_path = data_dir / f"{user.uuid}.db"
        rows.append(
            {
                "id": user.id,
                "username": user.username,
                "role": user.role,
                "created_at": user.created_at.isoformat() if user.created_at else None,
                "db_exists": db_path.is_file(),
                "db_size": _file_size(db_path),
                "book_count": _book_count(db_path),
            }
        )
    return rows


def _traffic_snapshot(stats_db: Session) -> dict:
    now = datetime.now()
    today_start = now.replace(hour=0, minute=0, second=0, microsecond=0)
    week_start = today_start - timedelta(days=6)
    total = stats_db.query(func.count(VisitLog.id)).scalar() or 0
    today = (
        stats_db.query(func.count(VisitLog.id))
        .filter(VisitLog.timestamp >= today_start)
        .scalar()
        or 0
    )
    last_7_days = (
        stats_db.query(func.count(VisitLog.id))
        .filter(VisitLog.timestamp >= week_start)
        .scalar()
        or 0
    )
    unique_total = (
        stats_db.query(func.count(distinct(VisitLog.ip))).scalar() or 0
    )
    unique_today = (
        stats_db.query(func.count(distinct(VisitLog.ip)))
        .filter(VisitLog.timestamp >= today_start)
        .scalar()
        or 0
    )

    days = [today_start.date() - timedelta(days=offset) for offset in range(13, -1, -1)]
    since = datetime.combine(days[0], datetime.min.time())
    recent_rows = (
        stats_db.query(VisitLog.timestamp)
        .filter(VisitLog.timestamp >= since)
        .all()
    )
    counts = Counter(
        row[0].date() for row in recent_rows if row[0] is not None
    )
    daily = [
        {"date": day.isoformat(), "count": counts.get(day, 0)} for day in days
    ]

    top_paths = (
        stats_db.query(VisitLog.path, func.count(VisitLog.id).label("count"))
        .group_by(VisitLog.path)
        .order_by(func.count(VisitLog.id).desc())
        .limit(8)
        .all()
    )
    recent = (
        stats_db.query(VisitLog)
        .order_by(VisitLog.timestamp.desc(), VisitLog.id.desc())
        .limit(20)
        .all()
    )
    return {
        "total_visits": total,
        "today_visits": today,
        "last_7_days_visits": last_7_days,
        "unique_visitors": unique_total,
        "unique_visitors_today": unique_today,
        "daily": daily,
        "top_paths": [
            {"path": path or "/", "count": count} for path, count in top_paths
        ],
        "recent": [
            {
                "ip": visit.ip,
                "path": visit.path,
                "timestamp": visit.timestamp.isoformat() if visit.timestamp else None,
            }
            for visit in recent
        ],
    }


def _storage_snapshot() -> dict:
    data_dir = Path(DATA_DIR)
    files = []
    total_size = 0
    if data_dir.is_dir():
        try:
            for rooted, _dirs, names in os.walk(data_dir):
                for name in names:
                    path = Path(rooted) / name
                    try:
                        size = path.stat().st_size
                    except OSError:
                        continue
                    total_size += size
                    if name.endswith(".db"):
                        files.append(
                            {
                                "name": str(path.relative_to(data_dir)),
                                "size": size,
                            }
                        )
        except OSError:
            pass
    files.sort(key=lambda item: item["size"], reverse=True)
    usage_root = data_dir if data_dir.exists() else Path("/")
    disk = shutil.disk_usage(usage_root)
    return {
        "data_dir": str(data_dir),
        "data_dir_size": total_size,
        "databases": files,
        "disk_total": disk.total,
        "disk_used": disk.used,
        "disk_free": disk.free,
    }


def _system_snapshot() -> dict:
    try:
        load = list(os.getloadavg())
    except (OSError, AttributeError):
        load = [0.0, 0.0, 0.0]
    rss_kb = resource.getrusage(resource.RUSAGE_SELF).ru_maxrss
    return {
        "started_at": _STARTED_AT.isoformat(),
        "uptime_seconds": int((datetime.now(timezone.utc) - _STARTED_AT).total_seconds()),
        "server_time": datetime.now().isoformat(),
        "python_version": platform.python_version(),
        "platform": platform.platform(),
        "load_average": load,
        "memory_rss": rss_kb * 1024,
    }


@router.get("/overview")
def admin_overview(
    admin: User = Depends(require_admin),
    stats_db: Session = Depends(get_stats_db),
    auth_db: Session = Depends(get_auth_db),
):
    users = _user_rows(auth_db)
    all_user_books = sum(user["book_count"] for user in users)
    demo_path = Path(DATA_DIR) / "demo.db"
    demo_books = _book_count(demo_path)
    return {
        "traffic": _traffic_snapshot(stats_db),
        "library": {
            "total_users": len(users),
            "total_admins": sum(1 for user in users if user["role"] in ADMIN_ROLES),
            "total_user_books": all_user_books,
            "demo_books": demo_books,
            "total_books": all_user_books + demo_books,
            "users": users,
        },
        "storage": _storage_snapshot(),
        "system": _system_snapshot(),
    }


# ── Role management (owner only) ───────────────────────────────


@router.get("/users")
def list_admin_users(
    admin: User = Depends(require_admin),
    auth_db: Session = Depends(get_auth_db),
):
    return {"users": _user_rows(auth_db)}


@router.put("/users/{user_id}/role")
def update_user_role(
    user_id: int,
    data: RoleUpdateRequest,
    owner: User = Depends(require_owner),
    auth_db: Session = Depends(get_auth_db),
):
    role = data.role.strip()
    if role not in ASSIGNABLE_ROLES:
        raise HTTPException(status_code=400, detail="Role must be admin or user")
    target = auth_db.query(User).filter(User.id == user_id).first()
    if target is None:
        raise HTTPException(status_code=404, detail="User not found")
    if target.role == ROLE_OWNER:
        raise HTTPException(status_code=400, detail="Cannot change owner role")
    target.role = role
    auth_db.commit()
    auth_db.refresh(target)
    return {"id": target.id, "username": target.username, "role": target.role}

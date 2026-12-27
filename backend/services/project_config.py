"""Synchronize the effective projects config into applications.db."""

from __future__ import annotations

import sqlite3

from services.config_store import get_config


def sync_projects_from_config(db_path: str | None = None) -> int:
    if db_path is None:
        from database import APPS_DB_PATH

        db_path = APPS_DB_PATH

    projects = get_config("projects")
    conn = sqlite3.connect(db_path)
    try:
        conn.execute(
            "CREATE TABLE IF NOT EXISTS applications ("
            "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            "name TEXT NOT NULL, "
            "description TEXT, "
            "url TEXT, "
            "icon_url TEXT, "
            "sort_order INTEGER DEFAULT 0, "
            "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
            "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
        )
        cur = conn.cursor()
        cur.execute("SELECT id, name FROM applications")
        existing = {row[1]: row[0] for row in cur.fetchall()}
        configured = set()
        for project in projects:
            name = project["name"]
            configured.add(name)
            values = (
                project.get("description", ""),
                project.get("url", ""),
                project.get("icon_url", ""),
                project.get("sort_order", 0),
            )
            if name in existing:
                cur.execute(
                    "UPDATE applications SET description=?, url=?, icon_url=?, sort_order=? "
                    "WHERE id=?",
                    (*values, existing[name]),
                )
            else:
                cur.execute(
                    "INSERT INTO applications "
                    "(name, description, url, icon_url, sort_order, created_at, updated_at) "
                    "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                    (name, *values),
                )
        for name, app_id in existing.items():
            if name not in configured:
                cur.execute("DELETE FROM applications WHERE id=?", (app_id,))
        conn.commit()
    finally:
        conn.close()
    return len(projects)

"""Admin auth, config editing, monitoring and role tests."""

import json

import pytest

from auth import create_access_token
from database import get_auth_db
from main import app
from models.stats import VisitLog
from models.user import User


def _make_user(db, username="alice", role="user", uuid=None):
    user = User(
        username=username,
        password_hash="x",
        uuid=uuid or f"uuid-{username}",
        role=role,
    )
    db.add(user)
    db.flush()
    return user


def _headers(user):
    token = create_access_token({"sub": str(user.id), "uuid": user.uuid})
    return {"Authorization": f"Bearer {token}"}


@pytest.fixture
def auth_client(client, db):
    app.dependency_overrides[get_auth_db] = lambda: db
    return client


class TestAdminAccess:
    def test_guest_gets_401(self, guest):
        assert guest.get("/api/admin/config").status_code == 401
        assert guest.get("/api/admin/overview").status_code == 401
        assert guest.put("/api/admin/config/purchase_stores", json={}).status_code == 401

    def test_regular_user_gets_403(self, auth_client, db):
        user = _make_user(db)
        headers = _headers(user)

        assert auth_client.get("/api/admin/config", headers=headers).status_code == 403
        assert auth_client.get("/api/admin/overview", headers=headers).status_code == 403

    @pytest.mark.parametrize("role", ["owner", "admin"])
    def test_owner_and_admin_can_read(self, auth_client, db, role):
        user = _make_user(db, username=f"site-{role}", role=role)
        resp = auth_client.get("/api/admin/config", headers=_headers(user))
        assert resp.status_code == 200
        keys = {item["key"] for item in resp.json()["configs"]}
        assert {"purchase_stores", "backgrounds", "nations", "dynasties",
                "book_field_options", "projects"} <= keys


class TestAdminConfig:
    def test_update_purchase_stores_hot_reloads_and_persists(self, auth_client, db, monkeypatch, tmp_path):
        monkeypatch.setenv("DATA_DIR", str(tmp_path))
        admin = _make_user(db, username="owner", role="admin")
        headers = _headers(admin)

        resp = auth_client.put(
            "/api/admin/config/purchase_stores",
            json={"purchase_stores": ["甲店", "乙店"]},
            headers=headers,
        )
        assert resp.status_code == 200
        body = resp.json()
        assert body["overridden"] is True
        assert body["data"]["purchase_stores"] == ["甲店", "乙店"]
        assert (tmp_path / "config" / "purchase_stores.json").is_file()

        public = auth_client.get("/api/config/purchase-stores")
        assert public.json()["purchase_stores"] == ["甲店", "乙店"]

        reset = auth_client.post("/api/admin/config/purchase_stores/reset", headers=headers)
        assert reset.status_code == 200
        assert reset.json()["overridden"] is False
        assert len(auth_client.get("/api/config/purchase-stores").json()["purchase_stores"]) > 2

    def test_invalid_config_is_rejected_without_overwriting(self, auth_client, db, monkeypatch, tmp_path):
        monkeypatch.setenv("DATA_DIR", str(tmp_path))
        admin = _make_user(db, username="owner2", role="owner")
        headers = _headers(admin)

        resp = auth_client.put(
            "/api/admin/config/purchase_stores",
            json={"purchase_stores": ["甲店", "甲店"]},
            headers=headers,
        )
        assert resp.status_code == 400
        assert "重复" in resp.json()["detail"]
        assert not (tmp_path / "config" / "purchase_stores.json").exists()

    def test_background_update_validates_default_and_reloads(self, auth_client, db, monkeypatch, tmp_path):
        monkeypatch.setenv("DATA_DIR", str(tmp_path))
        admin = _make_user(db, username="owner3", role="admin")
        headers = _headers(admin)
        payload = {
            "default": "custom",
            "backgrounds": [
                {"id": "custom", "name": "自定义", "url": "https://example.com/bg.jpg"}
            ],
        }
        resp = auth_client.put(
            "/api/admin/config/backgrounds", json=payload, headers=headers
        )
        assert resp.status_code == 200
        assert auth_client.get("/api/backgrounds").json()["default_id"] == "custom"

        bad = auth_client.put(
            "/api/admin/config/backgrounds",
            json={**payload, "default": "missing"},
            headers=headers,
        )
        assert bad.status_code == 400

    def test_book_options_are_public_and_editable(self, auth_client, db, monkeypatch, tmp_path):
        monkeypatch.setenv("DATA_DIR", str(tmp_path))
        admin = _make_user(db, username="owner4", role="admin")
        default = auth_client.get("/api/config/book-options")
        assert default.status_code == 200
        assert "精装" in default.json()["binding_types"]

        payload = {
            "binding_types": ["精装"],
            "paper_types": ["胶版纸"],
            "languages": ["中文"],
            "compose_types": ["横排", "竖排"],
        }
        resp = auth_client.put(
            "/api/admin/config/book_field_options", json=payload, headers=_headers(admin)
        )
        assert resp.status_code == 200
        assert auth_client.get("/api/config/book-options").json() == payload

    def test_unknown_config_key_404(self, auth_client, db):
        admin = _make_user(db, username="owner5", role="admin")
        resp = auth_client.put(
            "/api/admin/config/not_real", json={}, headers=_headers(admin)
        )
        assert resp.status_code == 404

    def test_updating_projects_triggers_sync(self, auth_client, db, monkeypatch, tmp_path):
        monkeypatch.setenv("DATA_DIR", str(tmp_path))
        admin = _make_user(db, username="owner6", role="admin")
        called = []

        import routers.admin as admin_router

        monkeypatch.setattr(
            admin_router, "sync_projects_from_config", lambda: called.append(True) or 1
        )
        payload = [
            {
                "name": "测试项目",
                "description": "d",
                "url": "/x",
                "icon_url": "/i.png",
                "sort_order": 3,
            }
        ]
        resp = auth_client.put(
            "/api/admin/config/projects", json=payload, headers=_headers(admin)
        )
        assert resp.status_code == 200
        assert called == [True]


class TestAdminMonitoring:
    def test_overview_returns_traffic_library_storage_system(self, auth_client, db):
        admin = _make_user(db, username="monitor-owner", role="owner")
        _make_user(db, username="member", role="user")
        db.add(VisitLog(ip="1.2.3.4", path="/my-library/books"))
        db.add(VisitLog(ip="1.2.3.4", path="/my-library/authors"))
        db.add(VisitLog(ip="5.6.7.8", path="/my-library/books"))
        db.flush()

        resp = auth_client.get("/api/admin/overview", headers=_headers(admin))
        assert resp.status_code == 200
        data = resp.json()

        traffic = data["traffic"]
        assert traffic["total_visits"] == 3
        assert traffic["unique_visitors"] == 2
        assert len(traffic["daily"]) == 14
        assert sum(day["count"] for day in traffic["daily"]) == 3
        assert traffic["top_paths"][0] == {"path": "/my-library/books", "count": 2}
        assert len(traffic["recent"]) == 3

        library = data["library"]
        assert library["total_users"] == 2
        assert library["total_admins"] == 1
        assert len(library["users"]) == 2

        assert "disk_free" in data["storage"]
        assert "uptime_seconds" in data["system"]
        assert data["system"]["python_version"]


class TestAdminRoles:
    def test_owner_can_promote_and_demote_admin(self, auth_client, db):
        owner = _make_user(db, username="owner-role", role="owner")
        member = _make_user(db, username="member-role", role="user")

        resp = auth_client.put(
            f"/api/admin/users/{member.id}/role",
            json={"role": "admin"},
            headers=_headers(owner),
        )
        assert resp.status_code == 200
        assert resp.json()["role"] == "admin"

        resp = auth_client.put(
            f"/api/admin/users/{member.id}/role",
            json={"role": "user"},
            headers=_headers(owner),
        )
        assert resp.status_code == 200
        assert resp.json()["role"] == "user"

    def test_admin_cannot_change_roles(self, auth_client, db):
        admin = _make_user(db, username="admin-role", role="admin")
        member = _make_user(db, username="member-role-2", role="user")
        resp = auth_client.put(
            f"/api/admin/users/{member.id}/role",
            json={"role": "admin"},
            headers=_headers(admin),
        )
        assert resp.status_code == 403

    def test_owner_role_itself_is_protected(self, auth_client, db):
        owner = _make_user(db, username="owner-protected", role="owner")
        resp = auth_client.put(
            f"/api/admin/users/{owner.id}/role",
            json={"role": "user"},
            headers=_headers(owner),
        )
        assert resp.status_code == 400

    def test_invalid_role_rejected(self, auth_client, db):
        owner = _make_user(db, username="owner-invalid", role="owner")
        member = _make_user(db, username="member-invalid", role="user")
        resp = auth_client.put(
            f"/api/admin/users/{member.id}/role",
            json={"role": "owner"},
            headers=_headers(owner),
        )
        assert resp.status_code == 400


def test_project_sync_upserts_and_deletes(tmp_path, monkeypatch):
    from services import config_store, project_config

    monkeypatch.setenv("DATA_DIR", str(tmp_path))
    config_store.save_config(
        "projects",
        [
            {"name": "Keep", "description": "new", "url": "/keep", "icon_url": "", "sort_order": 1},
            {"name": "Add", "description": "", "url": "/add", "icon_url": "", "sort_order": 2},
        ],
    )
    db_path = tmp_path / "applications.db"
    import sqlite3

    conn = sqlite3.connect(db_path)
    conn.execute(
        "CREATE TABLE applications (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, "
        "description TEXT, url TEXT, icon_url TEXT, sort_order INTEGER DEFAULT 0, "
        "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
    )
    conn.execute("INSERT INTO applications (name, url, sort_order) VALUES ('Keep', '/old', 0)")
    conn.execute("INSERT INTO applications (name, url, sort_order) VALUES ('Drop', '/drop', 0)")
    conn.commit()
    conn.close()

    assert project_config.sync_projects_from_config(str(db_path)) == 2

    conn = sqlite3.connect(db_path)
    rows = {row[0]: (row[1], row[2]) for row in conn.execute("SELECT name, url, sort_order FROM applications")}
    conn.close()
    assert rows == {"Keep": ("/keep", 1), "Add": ("/add", 2)}

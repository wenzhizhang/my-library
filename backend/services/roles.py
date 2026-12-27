"""User role helpers and owner bootstrap."""

from __future__ import annotations

import os

from sqlalchemy.orm import Session

from models.user import User

ROLE_OWNER = "owner"
ROLE_ADMIN = "admin"
ROLE_USER = "user"
ADMIN_ROLES = {ROLE_OWNER, ROLE_ADMIN}
ASSIGNABLE_ROLES = {ROLE_ADMIN, ROLE_USER}


def ensure_owner_role(db: Session) -> User | None:
    """Guarantee an owner exists.

    ``SITE_OWNER_USERNAME`` names the site owner explicitly. When it is unset,
    the earliest registered account owns the site (typical single-owner deploy).
    """
    owner = db.query(User).filter(User.role == ROLE_OWNER).first()
    if owner is not None:
        return owner
    configured = os.environ.get("SITE_OWNER_USERNAME", "").strip()
    if configured:
        candidate = db.query(User).filter(User.username == configured).first()
    else:
        candidate = db.query(User).order_by(User.id.asc()).first()
    if candidate is None:
        return None
    candidate.role = ROLE_OWNER
    db.commit()
    db.refresh(candidate)
    return candidate

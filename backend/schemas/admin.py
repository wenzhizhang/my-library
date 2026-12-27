from typing import Any

from pydantic import BaseModel


class RoleUpdateRequest(BaseModel):
    role: str


class ConfigUpdateResponse(BaseModel):
    key: str
    filename: str
    overridden: bool
    data: Any

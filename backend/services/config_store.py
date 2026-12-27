"""Effective runtime configuration with writable overrides under DATA_DIR.

The JSON files in ``backend/config`` are the defaults baked into the image.
Admin edits are written atomically to ``$DATA_DIR/config/<name>.json`` and take
precedence, so they survive container recreation via the data volume without
needing a writable mount over the source config directory.
"""

from __future__ import annotations

import json
import os
import tempfile
from pathlib import Path
from typing import Any, Callable

SOURCE_CONFIG_DIR = Path(__file__).resolve().parent.parent / "config"


class ConfigValidationError(ValueError):
    """Raised when a submitted config payload does not match its schema."""


def _runtime_dir() -> Path:
    return Path(os.environ.get("DATA_DIR", "/app/data")) / "config"


def _source_path(filename: str) -> Path:
    return SOURCE_CONFIG_DIR / filename


def _runtime_path(filename: str) -> Path:
    return _runtime_dir() / filename


def effective_path(filename: str) -> Path:
    override = _runtime_path(filename)
    if override.is_file():
        return override
    return _source_path(filename)


def is_overridden(filename: str) -> bool:
    return _runtime_path(filename).is_file()


def read_json(filename: str) -> Any:
    with open(effective_path(filename), "r", encoding="utf-8") as f:
        return json.load(f)


def _require_list(payload: Any, key: str) -> list[str]:
    if not isinstance(payload, dict):
        raise ConfigValidationError("配置必须是 JSON 对象")
    values = payload.get(key)
    if not isinstance(values, list):
        raise ConfigValidationError(f"字段 {key} 必须是字符串数组")
    result: list[str] = []
    seen: set[str] = set()
    for item in values:
        if not isinstance(item, str):
            raise ConfigValidationError(f"字段 {key} 只能包含字符串")
        text = item.strip()
        if not text:
            raise ConfigValidationError(f"字段 {key} 不能包含空值")
        if text in seen:
            raise ConfigValidationError(f"字段 {key} 包含重复项：{text}")
        seen.add(text)
        result.append(text)
    if not result:
        raise ConfigValidationError(f"字段 {key} 至少需要一项")
    return result


def _validate_purchase_stores(payload: Any) -> dict:
    return {"purchase_stores": _require_list(payload, "purchase_stores")}


def _validate_nations(payload: Any) -> dict:
    nations = _require_list(payload, "nations")
    if "无" not in nations:
        nations.append("无")
    return {"nations": nations}


def _validate_dynasties(payload: Any) -> dict:
    return {"dynasties": _require_list(payload, "dynasties")}


def _validate_book_field_options(payload: Any) -> dict:
    return {
        "binding_types": _require_list(payload, "binding_types"),
        "paper_types": _require_list(payload, "paper_types"),
        "languages": _require_list(payload, "languages"),
        "compose_types": _require_list(payload, "compose_types"),
    }


def _validate_backgrounds(payload: Any) -> dict:
    if not isinstance(payload, dict):
        raise ConfigValidationError("配置必须是 JSON 对象")
    raw_items = payload.get("backgrounds")
    if not isinstance(raw_items, list) or not raw_items:
        raise ConfigValidationError("backgrounds 至少需要一项")
    items: list[dict] = []
    ids: set[str] = set()
    for raw in raw_items:
        if not isinstance(raw, dict):
            raise ConfigValidationError("背景项必须是对象")
        bg_id = str(raw.get("id", "")).strip()
        name = str(raw.get("name", "")).strip()
        url = str(raw.get("url", "")).strip()
        if not bg_id or not name:
            raise ConfigValidationError("背景项的 id 和 name 不能为空")
        if bg_id in ids:
            raise ConfigValidationError(f"背景 id 重复：{bg_id}")
        if not (url.startswith("http://") or url.startswith("https://")):
            raise ConfigValidationError(f"背景 {bg_id} 的 url 必须以 http:// 或 https:// 开头")
        ids.add(bg_id)
        items.append({"id": bg_id, "name": name, "url": url})
    default = str(payload.get("default", "")).strip()
    if default not in ids:
        raise ConfigValidationError("default 必须是现有背景 id 之一")
    return {"default": default, "backgrounds": items}


def _validate_projects(payload: Any) -> list[dict]:
    if not isinstance(payload, list) or not payload:
        raise ConfigValidationError("项目配置必须是非空数组")
    result: list[dict] = []
    names: set[str] = set()
    for raw in payload:
        if not isinstance(raw, dict):
            raise ConfigValidationError("项目项必须是对象")
        name = str(raw.get("name", "")).strip()
        if not name:
            raise ConfigValidationError("项目 name 不能为空")
        if name in names:
            raise ConfigValidationError(f"项目名称重复：{name}")
        names.add(name)
        sort_order = raw.get("sort_order", 0)
        if isinstance(sort_order, bool) or not isinstance(sort_order, int):
            try:
                sort_order = int(sort_order)
            except (TypeError, ValueError):
                raise ConfigValidationError(f"项目 {name} 的 sort_order 必须是整数")
        result.append(
            {
                "name": name,
                "description": str(raw.get("description", "") or ""),
                "url": str(raw.get("url", "") or ""),
                "icon_url": str(raw.get("icon_url", "") or ""),
                "sort_order": sort_order,
            }
        )
    return result


CONFIG_SPECS: dict[str, dict[str, Any]] = {
    "purchase_stores": {
        "filename": "purchase_stores.json",
        "validate": _validate_purchase_stores,
    },
    "backgrounds": {
        "filename": "backgrounds.json",
        "validate": _validate_backgrounds,
    },
    "nations": {
        "filename": "nations.json",
        "validate": _validate_nations,
    },
    "dynasties": {
        "filename": "dynasties.json",
        "validate": _validate_dynasties,
    },
    "book_field_options": {
        "filename": "book_field_options.json",
        "validate": _validate_book_field_options,
    },
    "projects": {
        "filename": "projects.json",
        "validate": _validate_projects,
    },
}


def _spec(key: str) -> dict[str, Any]:
    try:
        return CONFIG_SPECS[key]
    except KeyError:
        raise KeyError(f"Unknown config key: {key}")


def list_config_keys() -> list[str]:
    return list(CONFIG_SPECS)


def has_config(key: str) -> bool:
    return key in CONFIG_SPECS


def config_filename(key: str) -> str:
    return _spec(key)["filename"]


def get_config(key: str) -> Any:
    spec = _spec(key)
    return read_json(spec["filename"])


def save_config(key: str, payload: Any) -> Any:
    spec = _spec(key)
    validate: Callable[[Any], Any] = spec["validate"]
    normalized = validate(payload)
    target = _runtime_path(spec["filename"])
    target.parent.mkdir(parents=True, exist_ok=True)
    fd, tmp_name = tempfile.mkstemp(
        prefix=f".{spec['filename']}.", suffix=".tmp", dir=str(target.parent)
    )
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as f:
            json.dump(normalized, f, ensure_ascii=False, indent=2)
            f.write("\n")
            f.flush()
            os.fsync(f.fileno())
        os.replace(tmp_name, target)
    except BaseException:
        try:
            os.unlink(tmp_name)
        except OSError:
            pass
        raise
    return normalized


def reset_config(key: str) -> Any:
    spec = _spec(key)
    target = _runtime_path(spec["filename"])
    try:
        target.unlink()
    except FileNotFoundError:
        pass
    return get_config(key)


def get_nations() -> list[str]:
    return list(get_config("nations")["nations"])


def get_dynasties() -> list[str]:
    return list(get_config("dynasties")["dynasties"])


def get_book_field_options() -> dict[str, list[str]]:
    return get_config("book_field_options")

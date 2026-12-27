"""Config values served from JSON files for hot-reload (no rebuild needed)."""

from fastapi import APIRouter

from services import config_store

router = APIRouter(prefix="/api/config", tags=["config"])


@router.get("/purchase-stores")
def get_purchase_stores():
    """Return purchase store options — reloaded on every request."""
    data = config_store.get_config("purchase_stores")
    return {"purchase_stores": data.get("purchase_stores", [])}


@router.get("/book-options")
def get_book_field_options():
    """Return binding/paper/language/compose option lists."""
    return config_store.get_book_field_options()

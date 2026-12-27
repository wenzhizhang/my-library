"""Canonical book metadata fields, source authority and merging rules."""

from __future__ import annotations

import re
from dataclasses import dataclass, field
from datetime import date
from typing import Any

# Fields the draft card and the book form understand.  Keep them in sync with
# ``BookCreation`` / ``IsbnLookupResponse``.
CANONICAL_FIELDS = (
    "isbn",
    "title_cn",
    "title",
    "author_names",
    "publisher_name",
    "publish_date",
    "pages",
    "price",
    "binding_type",
    "translator",
    "language",
    "summary",
    "introduction",
    "catalog",
    "thumb_image",
    "douban_score",
    "tags",
)

CORE_FIELDS = (
    "isbn",
    "title_cn",
    "author_names",
    "publisher_name",
    "publish_date",
    "price",
    "thumb_image",
)

# Per-field authority.  Anything not listed prefers Douban, then Dangdang,
# then the foreign fallbacks.
AUTHORITY: dict[str, tuple[str, ...]] = {
    "price": ("dangdang", "douban", "foreign"),
    "binding_type": ("douban", "dangdang", "foreign"),
    "pages": ("douban", "dangdang", "foreign"),
    "isbn": ("douban", "dangdang", "foreign"),
}
DEFAULT_AUTHORITY = ("douban", "dangdang", "foreign")

_PRICE_RE = re.compile(r"\d+(?:\.\d+)?")
_INT_RE = re.compile(r"\d+")
_DATE_RE = re.compile(
    r"(\d{4})(?:\s*[-/年.]\s*(\d{1,2})(?:\s*[-/月.]\s*(\d{1,2})\s*日?)?)?"
)
_EN_MONTH_NAMES = {
    "jan": 1,
    "feb": 2,
    "mar": 3,
    "apr": 4,
    "may": 5,
    "jun": 6,
    "jul": 7,
    "aug": 8,
    "sep": 9,
    "oct": 10,
    "nov": 11,
    "dec": 12,
}
_EN_MONTH_DAY_YEAR_RE = re.compile(
    r"^([A-Za-z]{3,9})\.?\s+(\d{1,2})(?:st|nd|rd|th)?,?\s+(\d{4})$"
)
_EN_DAY_MONTH_YEAR_RE = re.compile(
    r"^(\d{1,2})\s+([A-Za-z]{3,9})\.?,?\s+(\d{4})$"
)
_EN_MONTH_YEAR_RE = re.compile(r"^([A-Za-z]{3,9})\.?,?\s+(\d{4})$")


@dataclass
class SourceResult:
    source: str
    fields: dict[str, Any]
    link: str = ""


@dataclass
class MergedMetadata:
    fields: dict[str, Any] = field(default_factory=dict)
    sources: dict[str, str] = field(default_factory=dict)
    missing: list[str] = field(default_factory=list)
    conflicts: dict[str, dict[str, Any]] = field(default_factory=dict)
    source: str = ""
    link: str = ""
    extra: dict[str, Any] = field(default_factory=dict)

    def to_dict(self) -> dict[str, Any]:
        return {
            "fields": self.fields,
            "sources": self.sources,
            "missing": self.missing,
            "conflicts": self.conflicts,
            "source": self.source,
            "link": self.link,
            "extra": self.extra,
        }


def is_empty(value: Any) -> bool:
    if value is None:
        return True
    if isinstance(value, str):
        return not value.strip()
    if isinstance(value, (list, tuple, dict, set)):
        return not value
    return False


def clean_text(value: Any) -> str:
    if value is None:
        return ""
    return re.sub(r"\s+", " ", str(value)).strip()


def parse_price(value: Any) -> float | None:
    if isinstance(value, (int, float)):
        return float(value) if value else None
    match = _PRICE_RE.search(clean_text(value))
    return float(match.group()) if match else None


def parse_int(value: Any) -> int | None:
    if isinstance(value, int):
        return value or None
    match = _INT_RE.search(clean_text(value))
    return int(match.group()) if match else None


def _month_number(name: str) -> int | None:
    return _EN_MONTH_NAMES.get(name.strip(".").lower()[:3])


def _valid_date(year: int, month: int, day: int) -> date | None:
    try:
        return date(year, month, day)
    except ValueError:
        return None


def _parse_date(value: Any, *, clamp: bool) -> date | None:
    text = clean_text(value)
    if not text:
        return None

    match = _EN_MONTH_DAY_YEAR_RE.match(text)
    if match:
        month = _month_number(match.group(1))
        if month is not None:
            return _valid_date(int(match.group(3)), month, int(match.group(2)))

    match = _EN_DAY_MONTH_YEAR_RE.match(text)
    if match:
        month = _month_number(match.group(2))
        if month is not None:
            return _valid_date(int(match.group(3)), month, int(match.group(1)))

    match = _EN_MONTH_YEAR_RE.match(text)
    if match:
        month = _month_number(match.group(1))
        if month is not None:
            return _valid_date(int(match.group(2)), month, 1)

    match = _DATE_RE.search(text)
    if not match:
        return None
    year = int(match.group(1))
    month = int(match.group(2) or 1)
    day = int(match.group(3) or 1)
    if clamp:
        month = max(1, min(12, month))
        day = max(1, min(28, day))
    return _valid_date(year, month, day)


def parse_publish_date(value: Any) -> date | None:
    """Parse common metadata date formats into a date.

    Handles ``1982``, ``1982-03``, ``1982-3-1``, ``1982/03/01``,
    ``1982年3月1日``, ISO datetimes and English month forms such as
    ``Sep 6, 2018`` or ``September 2018``. Numeric month/day values keep the
    legacy clamping behavior for existing callers such as assistant edits.
    """
    return _parse_date(value, clamp=True)


def normalize_publish_date(value: Any) -> str:
    """Return an ISO ``YYYY-MM-DD`` date, or an empty string if unparseable."""
    parsed = _parse_date(value, clamp=False)
    return parsed.isoformat() if parsed else ""


def normalize_date_field(fields: dict) -> None:
    """Normalize ``publish_date`` in a metadata field map in place.

    Cleanup also covers cached entries written before dates were normalized.
    """
    if "publish_date" not in fields or is_empty(fields["publish_date"]):
        return
    normalized = normalize_publish_date(fields["publish_date"])
    if normalized:
        fields["publish_date"] = normalized
    else:
        fields.pop("publish_date", None)


def _normalized(value: Any) -> Any:
    if isinstance(value, (list, tuple)):
        return tuple(sorted(clean_text(item).casefold() for item in value if clean_text(item)))
    if isinstance(value, (int, float)):
        return round(float(value), 2)
    return clean_text(value).casefold()


def _candidate_value(value: Any) -> Any:
    if isinstance(value, (int, float)) and not isinstance(value, bool):
        return value
    if isinstance(value, (list, tuple)):
        return [clean_text(item) for item in value if clean_text(item)]
    return clean_text(value)


def merge_results(results: list[SourceResult]) -> MergedMetadata:
    """Merge per-source field maps using the authority table.

    The first non-empty value in the authority order wins.  If another source
    disagrees, the field is recorded in ``conflicts`` but never overwritten.
    """
    merged = MergedMetadata()
    by_source = {result.source: result for result in results if result}

    for name in CANONICAL_FIELDS:
        order = AUTHORITY.get(name, DEFAULT_AUTHORITY)
        candidates: dict[str, Any] = {}
        for result in results:
            value = _candidate_value(result.fields.get(name))
            if not is_empty(value):
                candidates[result.source] = value

        chosen_source = ""
        chosen_value = None
        for source in order:
            if source in candidates:
                chosen_source = source
                chosen_value = candidates[source]
                break
        if chosen_value is None and candidates:
            chosen_source = next(iter(candidates))
            chosen_value = candidates[chosen_source]

        if name == "publish_date" and not is_empty(chosen_value):
            chosen_value = normalize_publish_date(chosen_value)
        if is_empty(chosen_value):
            merged.missing.append(name)
            continue
        merged.fields[name] = chosen_value
        merged.sources[name] = chosen_source

        if name == "thumb_image":
            # Different sources return different cover files for the same
            # edition; that is not a metadata conflict worth flagging.
            distinct = set()
        elif name == "publish_date":
            # "1982" and "1982-03-01" agree on the year; treat as one value.
            distinct = {clean_text(value)[:4] for value in candidates.values()}
        else:
            distinct = {_normalized(value) for value in candidates.values()}
        if len(distinct) > 1:
            merged.conflicts[name] = {
                source: (value[:160] if isinstance(value, str) else value)
                for source, value in candidates.items()
            }

    for result in results:
        for name, value in (result.fields or {}).items():
            if name in CANONICAL_FIELDS or is_empty(value):
                continue
            merged.extra.setdefault(name, _candidate_value(value))

    if results:
        counts: dict[str, int] = {}
        for source in merged.sources.values():
            counts[source] = counts.get(source, 0) + 1
        merged.source = max(counts, key=counts.get) if counts else results[0].source
        for result in results:
            if result.link:
                merged.link = result.link
                break
    return merged


def promote_summary(fields: dict, sources: dict | None = None) -> None:
    """Treat a source ``summary`` as the book introduction.

    ``Book.summary`` is reserved for the RAG-generated summary; source
    descriptions must never land there.
    """
    summary = clean_text(fields.get("summary"))
    if not summary:
        fields.pop("summary", None)
        return
    if not clean_text(fields.get("introduction")):
        fields["introduction"] = summary
    fields.pop("summary", None)
    if sources is not None:
        if "summary" in sources and "introduction" not in sources:
            sources["introduction"] = sources["summary"]
        sources.pop("summary", None)

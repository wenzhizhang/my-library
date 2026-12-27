"""Author Pydantic schemas.  Nation/dynasty values loaded from config files."""

from typing import Optional, List

from pydantic import BaseModel, ConfigDict, field_validator

from services.config_store import get_dynasties, get_nations


class BookSimple(BaseModel):
    id: int
    title: str
    title_cn: Optional[str] = None
    thumb_image: Optional[str] = None
    isbn: Optional[str] = None
    authors: Optional[List[str]] = None

    model_config = ConfigDict(from_attributes=True)

    @field_validator("authors", mode="before")
    @classmethod
    def extract_author_names(cls, v):
        if v is None:
            return None
        return [str(a) for a in v]


class AuthorBase(BaseModel):
    id: int

    model_config = ConfigDict(from_attributes=True)


class AuthorCreation(BaseModel):
    name: str
    name_cn: str
    nation: str = "无"
    dynasty: Optional[str] = None
    intro: Optional[str] = None
    photo: Optional[str] = None

    @field_validator("nation", mode="before")
    @classmethod
    def validate_nation(cls, v):
        if v is None or v == "":
            return "无"
        nations = get_nations()
        if v not in nations:
            raise ValueError(f"Invalid nation '{v}'. Must be one of: {', '.join(nations)}")
        return v

    @field_validator("dynasty", mode="before")
    @classmethod
    def validate_dynasty(cls, v):
        if v is None or v == "":
            return None
        dynasties = get_dynasties()
        if v not in dynasties:
            raise ValueError(f"Invalid dynasty '{v}'. Must be one of: {', '.join(dynasties)}")
        return v


class AuthorUpdate(BaseModel):
    name: Optional[str] = None
    name_cn: Optional[str] = None
    nation: Optional[str] = None
    dynasty: Optional[str] = None
    intro: Optional[str] = None
    photo: Optional[str] = None

    @field_validator("nation", mode="before")
    @classmethod
    def validate_nation(cls, v):
        # nation is NOT NULL, so both null and blank mean "no nation" -> the NATIONS sentinel.
        if v is None or v == "":
            return "无"
        nations = get_nations()
        if v not in nations:
            raise ValueError(f"Invalid nation '{v}'. Must be one of: {', '.join(nations)}")
        return v

    @field_validator("dynasty", mode="before")
    @classmethod
    def validate_dynasty(cls, v):
        if v is None or v == "":
            return None
        dynasties = get_dynasties()
        if v not in dynasties:
            raise ValueError(f"Invalid dynasty '{v}'. Must be one of: {', '.join(dynasties)}")
        return v


class AuthorResponse(BaseModel):
    id: int
    name: str
    name_cn: Optional[str] = None
    nation: Optional[str] = None
    dynasty: Optional[str] = None
    intro: Optional[str] = None
    photo: Optional[str] = None
    weight: int = 0
    books: Optional[list[BookSimple]] = None

    model_config = ConfigDict(from_attributes=True)

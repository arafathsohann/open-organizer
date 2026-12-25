"""Open Organizer's optional self-hosted server. Single user or household: one API key."""
import json
import os
import secrets
import sqlite3
from pathlib import Path
from typing import Literal

import httpx
from fastapi import Depends, FastAPI, Header, HTTPException
from pydantic import BaseModel, Field

API_KEY = os.environ.get("OO_API_KEY", "")
if len(API_KEY) < 16:
    raise RuntimeError("Set OO_API_KEY to a random string of at least 16 characters")
DATA = Path(os.environ.get("OO_DATA", "data"))
TRANSLATE_URL = os.environ.get("OO_TRANSLATE_URL", "http://libretranslate:5000")
MAX_FEEDBACK = 100_000

DATA.mkdir(parents=True, exist_ok=True)
with sqlite3.connect(DATA / "feedback.db") as _db:
    _db.execute("CREATE TABLE IF NOT EXISTS feedback (sender TEXT, text TEXT, folder TEXT, UNIQUE(sender, text))")

app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None)


def require_key(x_api_key: str = Header("")):
    if not secrets.compare_digest(x_api_key.encode(), API_KEY.encode()):
        raise HTTPException(401, "Wrong API key")


class Feedback(BaseModel):
    sender: str = Field(max_length=64)
    text: str = Field(max_length=2000)
    folder: Literal["PERSONAL", "TRANSACTIONS", "PROMOTIONS", "SPAM"]


class Translation(BaseModel):
    text: str = Field(min_length=1, max_length=5000)
    target: str = Field(pattern=r"^[a-z]{2,3}(-[A-Za-z]{2,4})?$")


@app.get("/health")
def health():
    return {"ok": True}


@app.get("/model", dependencies=[Depends(require_key)])
def model():
    path = DATA / "model.json"
    if not path.exists():
        return {"version": 1, "docs": {}, "words": {}, "senders": {}}
    return json.loads(path.read_text(encoding="utf-8"))


@app.post("/feedback", dependencies=[Depends(require_key)])
def feedback(item: Feedback):
    with sqlite3.connect(DATA / "feedback.db") as db:
        if db.execute("SELECT COUNT(*) FROM feedback").fetchone()[0] >= MAX_FEEDBACK:
            raise HTTPException(507, "Feedback store is full")
        db.execute("INSERT OR REPLACE INTO feedback VALUES (?, ?, ?)", (item.sender, item.text, item.folder))
    return {"ok": True}


@app.post("/translate", dependencies=[Depends(require_key)])
def translate(item: Translation):
    try:
        response = httpx.post(
            f"{TRANSLATE_URL}/translate",
            json={"q": item.text, "source": "auto", "target": item.target, "format": "text"},
            timeout=15,
        )
        response.raise_for_status()
        return {"text": response.json()["translatedText"]}
    except (httpx.HTTPError, KeyError, ValueError) as error:
        raise HTTPException(502, "Translation failed. Is the language installed?") from error

import os
import tempfile

os.environ["OO_API_KEY"] = "test-key-0123456789"
os.environ["OO_DATA"] = tempfile.mkdtemp()

from fastapi.testclient import TestClient

import server
from model import build, tokens

client = TestClient(server.app)
KEY = {"X-API-Key": "test-key-0123456789"}


def test_key_is_required():
    assert client.get("/health").status_code == 200
    assert client.get("/model").status_code == 401
    assert client.get("/model", headers=KEY).json()["senders"] == {}


def test_feedback_is_validated():
    good = {"sender": "SHOP", "text": "big sale", "folder": "PROMOTIONS"}
    assert client.post("/feedback", json=good, headers=KEY).status_code == 200
    assert client.post("/feedback", json=good | {"folder": "NOPE"}, headers=KEY).status_code == 422


def test_tokens_keep_bangla_and_mask_numbers():
    assert tokens("বিশেষ অফার 50% http://x.y") == {"বিশেষ", "অফার", "numtoken", "urltoken"}


def test_phone_numbers_are_never_shared():
    rows = [("+8801712345678", "hello there", "SPAM")] * 3 + [("SHOP", "big sale", "PROMOTIONS")] * 3
    assert build(rows)["senders"] == {"SHOP": "PROMOTIONS"}

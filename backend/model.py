"""Builds the sorting lists the app downloads."""
import re
import unicodedata
from collections import Counter, defaultdict

FOLDERS = ("PERSONAL", "TRANSACTIONS", "PROMOTIONS", "SPAM")
_LINK = re.compile(r"(?:https?://|www\.)\S+", re.IGNORECASE)
_PHONE = re.compile(r"\+?[0-9 ()-]{7,}")


def tokens(text):
    """Must stay in step with Tokenizer in SmartClassifier.kt."""
    text = _LINK.sub(" urltoken ", text).lower()
    text = "".join(c if unicodedata.category(c)[0] in "LMN" else " " for c in text)
    words = ("numtoken" if any(unicodedata.category(c)[0] == "N" for c in w) else w for w in text.split())
    return {w for w in words if len(w) > 1}


def build(rows, fixed_senders=None, max_words=20000, min_count=2, min_votes=3, agreement=0.8):
    """rows: (sender, text, folder). fixed_senders: {sender: folder} that you curated."""
    docs, words, votes = Counter(), defaultdict(Counter), defaultdict(Counter)
    for sender, text, folder in rows:
        if folder not in FOLDERS:
            continue
        docs[folder] += 1
        for word in tokens(text):
            words[word][folder] += 1
        # business names only: phone numbers belong to people and are never shared
        if sender and not _PHONE.fullmatch(sender):
            votes[sender][folder] += 1

    senders = {}
    for sender, counts in votes.items():
        folder, count = counts.most_common(1)[0]
        if count >= min_votes and count / sum(counts.values()) >= agreement:
            senders[sender] = folder
    senders.update(fixed_senders or {})

    # rare words are dropped, which also removes most personal names
    common = sorted((w for w, c in words.items() if sum(c.values()) >= min_count),
                    key=lambda w: (-sum(words[w].values()), w))[:max_words]
    return {"version": 1, "docs": dict(docs), "words": {w: dict(words[w]) for w in common}, "senders": senders}

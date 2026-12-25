"""Rebuild data/model.json from your own labelled data.

    python train.py --csv my_labels.csv --uci SMSSpamCollection --senders senders.csv

Feedback sent by the app is included automatically. Look at it first (--show),
because anyone who has your API key can send any label.
"""
import argparse
import csv
import json
import os
import sqlite3
from pathlib import Path

from model import build

DATA = Path(os.environ.get("OO_DATA", "data"))


def feedback_rows():
    database = DATA / "feedback.db"
    if not database.exists():
        return []
    with sqlite3.connect(database) as db:
        return db.execute("SELECT sender, text, folder FROM feedback").fetchall()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--csv", action="append", default=[], help="columns: folder,sender,text (with a header row)")
    parser.add_argument("--uci", help="UCI SMS Spam Collection file (label<TAB>text)")
    parser.add_argument("--senders", help="columns: sender,folder (with a header row)")
    parser.add_argument("--show", action="store_true", help="print collected feedback and stop")
    args = parser.parse_args()

    rows = feedback_rows()
    if args.show:
        for row in rows:
            print(*row, sep="\t")
        return
    for path in args.csv:
        with open(path, encoding="utf-8-sig", newline="") as file:
            rows += [(r.get("sender", "").upper(), r["text"], r["folder"].upper()) for r in csv.DictReader(file)]
    if args.uci:
        with open(args.uci, encoding="utf-8") as file:
            for line in file:
                label, _, text = line.rstrip("\n").partition("\t")
                rows.append(("", text, "SPAM" if label == "spam" else "PERSONAL"))
    senders = {}
    if args.senders:
        with open(args.senders, encoding="utf-8-sig", newline="") as file:
            senders = {r["sender"].upper(): r["folder"].upper() for r in csv.DictReader(file)}

    model = build(rows, senders)
    DATA.mkdir(parents=True, exist_ok=True)
    (DATA / "model.json").write_text(json.dumps(model, ensure_ascii=False), encoding="utf-8")
    print(f"{len(rows)} messages, {len(model['words'])} words, {len(model['senders'])} senders")


if __name__ == "__main__":
    main()

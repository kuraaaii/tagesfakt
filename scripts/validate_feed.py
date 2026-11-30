"""Prüft facts/feed.json auf Format, Längen und Doppelungen.

Aufruf: python3 scripts/validate_feed.py
Beendet sich mit Code 1 und einer Fehlerliste, wenn etwas nicht passt.
"""
import datetime
import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
FEED = ROOT / "facts" / "feed.json"
BUNDLED = ROOT / "app" / "src" / "main" / "assets" / "facts.json"

REQUIRED = ["date", "category", "fact", "lead", "widget", "text", "points", "sources"]
FORBIDDEN_CHARS = "⁰¹²³⁴⁵⁶⁷⁸⁹→≈—"


def main() -> int:
    errors = []
    feed = json.loads(FEED.read_text(encoding="utf-8"))
    bundled = json.loads(BUNDLED.read_text(encoding="utf-8"))

    seen_dates = set()
    seen_facts = {f["fact"].strip().lower() for f in bundled["facts"]}

    for i, f in enumerate(feed.get("facts", [])):
        where = f"#{i} ({f.get('date', '?')})"
        missing = [k for k in REQUIRED if not f.get(k)]
        if missing:
            errors.append(f"{where}: fehlende Felder {missing}")
            continue
        try:
            date = datetime.date.fromisoformat(f["date"])
        except ValueError:
            errors.append(f"{where}: ungültiges Datum")
            continue
        if date in seen_dates:
            errors.append(f"{where}: Datum doppelt")
        seen_dates.add(date)

        key = f["fact"].strip().lower()
        if key in seen_facts:
            errors.append(f"{where}: Fakt gibt es schon")
        seen_facts.add(key)

        if len(f["widget"]) > 65:
            errors.append(f"{where}: widget zu lang ({len(f['widget'])} Zeichen)")
        if len(f.get("widgetSub", "")) > 65:
            errors.append(f"{where}: widgetSub zu lang")
        if not (2 <= len(f["points"]) <= 5):
            errors.append(f"{where}: 2 bis 5 Stichpunkte erwartet")
        if len(f["sources"]) < 2:
            errors.append(f"{where}: mindestens 2 Quellen nötig")
        for s in f["sources"]:
            if not s.get("title") or not str(s.get("url", "")).startswith("https://"):
                errors.append(f"{where}: Quelle ohne Titel oder https-URL")

        text = json.dumps(f, ensure_ascii=False)
        bad = sorted({c for c in text if c in FORBIDDEN_CHARS})
        if bad:
            errors.append(f"{where}: nicht erlaubte Zeichen {bad}")

    dates = sorted(seen_dates)
    if dates != sorted(dates):
        errors.append("Einträge nicht nach Datum sortiert")

    if errors:
        print("Fehler in facts/feed.json:")
        for e in errors:
            print(" -", e)
        return 1
    last = dates[-1].isoformat() if dates else "keine"
    print(f"OK: {len(dates)} Fakten im Feed, letzter Tag: {last}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

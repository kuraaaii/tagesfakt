# Leitfaden für neue Fakten

Diese Datei steuert die wöchentliche Fakten-Automatik. Wer neue Fakten schreibt (Mensch oder Claude),
hält sich an diese Regeln. Änderst du hier etwas, gilt das ab dem nächsten Lauf.

## Ziel

Echtes „Ball Knowledge“: Fakten, bei denen man im Gespräch kurz innehält und „Moment, echt?“ sagt.
Wer die App ein Jahr benutzt, soll in Gesprächen über fast alles etwas Überraschendes beitragen können.

## Was ein guter Fakt ist

- **Überraschend, aber wahr.** Er widerspricht der Intuition oder verbindet zwei Dinge, die man nicht verbunden hätte.
- **Erklärbar.** Hinter dem Fakt steckt ein Mechanismus oder eine Geschichte, nicht nur eine Zahl.
- **Belegt.** Mindestens 2 Quellen, davon wenn möglich eine Primärquelle (Studie, Behörde, Museum, Uni).
- **Nicht ausgelutscht.** Keine Klassiker, die jeder schon kennt (Honig verdirbt nicht, Goldfisch-Gedächtnis,
  Chinesische Mauer aus dem All usw.). Auch keine bekannten Mythen als „Fakt“.
- **Aktuell und ehrlich.** Ist etwas umstritten oder nur eine Schätzung, steht das im Text.

## Themen-Mix (pro Woche mit 7 Fakten ungefähr)

- **2–3 × Biologie**, davon mindestens 1 × **Molekularbiologie, Zellbiologie, Biochemie oder Physiologie**
  (der Nutzer studiert Biowissenschaften: hier darf es tiefer gehen, z. B. Proteine, Enzyme, Genetik,
  Mikrobiologie, Immunsystem, Evolution auf Molekülebene)
- **4–5 × alles andere**, möglichst abwechselnd: Physik, Chemie, Weltall, Erde und Geologie, Geschichte,
  Mathe, Technik, Sprache, Psychologie, Wirtschaft, Kurioses
- Nie zwei Fakten aus derselben Kategorie an aufeinanderfolgenden Tagen.

## Format (ein Eintrag in `facts/feed.json`)

```json
{
  "date": "2026-12-13",
  "category": "Molekularbiologie",
  "fact": "Überschrift in der App, ein Satz.",
  "lead": "Ein Satz, der die wichtigste Zahl oder den Kern nennt.",
  "widget": "Kurzfassung fürs Widget, höchstens 60 Zeichen.",
  "widgetSub": "Zusatzzeile fürs große Widget, höchstens 60 Zeichen.",
  "text": "4–5 Sätze Erklärung: Was ist der Mechanismus, woher weiß man das?",
  "points": ["2–4 Stichpunkte mit weiteren überraschenden Details"],
  "sources": [
    { "title": "Titel der Seite oder Studie", "site": "Name · domain.tld", "url": "https://…" }
  ]
}
```

- Sprache: **Deutsch**, locker, aber präzise. Keine Gedankenstriche als Satzzeichen, keine Emojis.
- Keine hochgestellten Zeichen (⁶⁷), keine Pfeile (→), kein ≈: Die App-Schrift hat diese Zeichen nicht.
  Große Zahlen ausschreiben („eine Zahl mit 68 Stellen“, „rund 435 Billiarden“).
- Kategorie: ein Wort, z. B. Biologie, Molekularbiologie, Physiologie, Physik, Weltall, Geschichte, Mathe.

## Quellen-Regeln

- Jede URL muss **wirklich aufgerufen** und auf den Inhalt geprüft werden. Keine URL aus dem Gedächtnis.
- Jede Zahl im Text muss sich in mindestens einer der Quellen wiederfinden.
- Bevorzugt: Studien (DOI- oder Verlagslink), Unis, Museen, NASA/ESA, Max-Planck, Behörden, Britannica,
  gute Wissenschaftsmagazine. Wikipedia nur zusätzlich, nie als einzige Quelle.

## Keine Doppelungen

Vor dem Schreiben alle bisherigen Fakten lesen (`facts/feed.json` und `app/src/main/assets/facts.json`).
Kein Thema doppelt, auch nicht in anderer Formulierung.

# Tagesfakt

Jeden Tag ein interessanter Fakt: mit ausführlicher Erklärung, Stichpunkten und Quellen,
im Dark Mode und mit einem Homescreen-Widget, das nur den gekürzten Fakt zeigt.

- **App:** Kotlin + Jetpack Compose
- **Widget:** Jetpack Glance in drei Größen (2×2, 4×2, 4×1), Update kurz nach Mitternacht
- **Inhalte:** `app/src/main/assets/facts.json`, offline, kein Server nötig
- **Android 8.0 oder neuer** (minSdk 26)

## Bauen und aufs Handy bringen

1. **Android Studio** installieren (https://developer.android.com/studio).
2. *File → Open* und diesen Ordner (`Tagesfakt`) auswählen. Beim ersten Öffnen lädt
   Android Studio Gradle und alle Bibliotheken herunter, das dauert ein paar Minuten.
   Falls es anbietet, das Android Gradle Plugin zu aktualisieren: kannst du machen, musst du aber nicht.
3. Am Handy die **Entwickleroptionen** aktivieren (*Einstellungen → Über das Telefon →
   7× auf „Build-Nummer“ tippen*) und dort **USB-Debugging** einschalten.
4. Handy per USB anschließen, oben in Android Studio das Gerät auswählen und auf ▶ **Run** klicken.

**Für flüssige Animationen** besser die Release-Version bauen. Debug-Builds sind bei Compose
spürbar langsamer:

- *Build → Select Build Variant…* → bei `app` **release** wählen, dann ▶ Run.
- Oder als APK: *Build → Generate App Bundles or APKs → Generate APKs*, die Datei liegt dann unter
  `app/build/outputs/apk/release/app-release.apk` und lässt sich direkt aufs Handy kopieren und installieren.

Die Release-Version ist mit dem Debug-Schlüssel signiert. Für den Eigengebrauch reicht das,
für den Play Store bräuchtest du einen eigenen Schlüssel (siehe `app/build.gradle.kts`).

## Widget hinzufügen

Lange auf den Homescreen drücken → **Widgets** → **Tagesfakt** → aufs Homescreen ziehen.
Die Größe kannst du danach frei ändern, das Layout passt sich an. Ein Tipp aufs Widget öffnet die App.

## Eigene Fakten hinzufügen

Alles steht in `app/src/main/assets/facts.json`:

- `startDate`: An diesem Tag kommt der erste Fakt, am nächsten Tag der zweite usw.
  Sind alle durch, geht es wieder von vorn los. Neue Fakten also einfach **hinten anhängen**,
  dann bleibt die bisherige Reihenfolge gleich.
- Pro Fakt:

| Feld | Wofür |
|---|---|
| `category` | Kategorie-Chip, z. B. „Biologie“ |
| `fact` | Die Überschrift in der App |
| `lead` | Ein Satz unter der Überschrift |
| `widget` | Gekürzte Fassung fürs Widget, am besten unter 60 Zeichen |
| `widgetSub` | Zusatzzeile fürs große Widget (optional) |
| `text` | Die ausführliche Erklärung |
| `points` | Stichpunkte |
| `sources` | Quellen mit `title`, `site` und `url` |

Die App zeigt heute plus bis zu 6 Tage davor (aber nie vor `startDate`).

## Wo was liegt

```
app/src/main/java/de/tagesfakt/app/
├── MainActivity.kt          App-Start, Tageswechsel
├── TagesfaktApp.kt          plant das nächtliche Widget-Update
├── data/Facts.kt            Datenmodell + Laden der facts.json
├── ui/Theme.kt              Farben, Schriften, Animationskurven
├── ui/FactScreen.kt         der Screen mit allen Animationen
└── widget/
    ├── FactWidget.kt        Widget-Layouts (klein, mittel, schmal)
    └── MidnightUpdater.kt   Update kurz nach Mitternacht
```

## Schriften

Inter und Space Grotesk, beide unter der SIL Open Font License 1.1
(Lizenztexte in `third_party/fonts/`).

## APK automatisch über GitHub

Jeder Push mit Code-Änderungen baut über GitHub Actions eine neue APK.
Download: **Releases → „Tagesfakt (neueste Version)“ → `tagesfakt.apk`**
(https://github.com/kuraaaii/tagesfakt/releases/latest).
Neue Versionen lassen sich einfach über die alte installieren.
Der Schlüssel in `signing/` ist absichtlich öffentlich und nur fürs Sideloading gedacht, nicht für den Play Store.

## Fakten-Automatik

- Eine wöchentliche Claude-Aufgabe recherchiert neue Fakten nach `facts/GUIDE.md`
  und hängt sie an `facts/feed.json` an (jeweils fest einem Datum zugeordnet).
- Die App lädt den Feed beim Öffnen und nachts von GitHub und speichert ihn fürs Offline-Lesen.
- Hat der Feed für einen Tag nichts, springen die mitgelieferten Fakten ein.
- `python3 scripts/validate_feed.py` prüft den Feed (läuft auch automatisch bei jedem Push).

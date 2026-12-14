# Koordinatorinnen-Rückmeldung – Korrekturen nach Livegang, 14.12.2026

**Wichtig:** Diese Änderungen betreffen die laufende Münzverwaltung.
Keine privaten Namen, Schülernummern oder Buchungsdetails in GitHub.
Bereits gemeldete Fehlbuchungen werden nicht automatisch verändert.

## Ursachen und Änderungen

### 1. Klasse 9b nach 9B

Die bisherige manuelle Schüler-Korrektur verwendete
`ClassNames.normalize(...)`, das den Buchstaben immer in Kleinbuchstaben
schrieb. Die Eingabe `9B` wurde also wieder zu `9b` und vom API als
`Keine Änderungen` abgewiesen.

Der manuelle Korrekturpfad bewahrt künftig die ausdrücklich gewünschte
Groß-/Kleinschreibung (`normalizeForCorrection`), entfernt aber optional
eine Null vor der Jahrgangsnummer (z. B. `09B` → `9B`).
Klassenraster, Zertifikats-ZIP, Stornoliste und Münzlisten-PDF lesen
Klassen **ohne Unterscheidung der Buchstabengröße**, damit bereits
bestehende `9b`-Einträge nicht aus der Klasse herausfallen.
Namen, Münzen, Praktika und die stabile Schüler-ID bleiben unverändert.

### 2. Stornieren falsch vergebener Münzen

Ein neuer, deutlich sichtbarer Abschnitt auf der Startseite
**Falsch vergebene Münzen stornieren** listet bei Auswahl der
falsch ausgewählten Veranstaltung sämtliche Buchungen auf – auch bei
abgeschlossenen Veranstaltungen, mit optionalem Klassenfilter.
Die Benutzerin markiert nur die unberechtigten Personen, gibt eine
Begründung ein und bestätigt die Stornierung.

Die bestehende API `POST /api/coin-grants/revoke` setzt
`excluded=true`, `revoked_at`, `revoked_by` und `revoke_reason`.
Eine reale Buchung wird niemals ungefragt oder dauerhaft gelöscht.
Summen und neu erzeugte Zertifikate ignorieren stornierte Buchungen.
Frühere Zertifikate werden zur Neuversionierung markiert.

Die separate Aktion „Veranstaltung löschen“ bleibt bewusst auf
Veranstaltungen ohne Buchungen beschränkt.

### 3. Münzliste für die ganze Klasse

Ein neuer, eigenständiger Abschnitt auf der Startseite verlinkt auf
`GET /api/roster/class/{className}/report.pdf`. Der Bericht enthält
**alle** Schülerinnen und Schüler, auch mit 0 Münzen oder ohne
Zertifikatsanspruch. Er zeigt die tatsächlich gutgeschriebenen
Veranstaltungen, Praktika und die errechnete Münzsumme pro Person.
Er ist nicht mit der Zertifikats-ZIP-Funktion zu verwechseln.

### 4. Einführungsjahr 2026/27 und Jahrgang 10/Ü11

Die bestätigte XLSX-Tabelle enthält **zwei widersprüchliche Angaben**:
- Tabelle1!J22 Pflichtzahl Gesamt für 10 Ü11: **18**
- Tabelle1!J25–J27 Zertifikatsstufen 10 Ü11: **118 / 125 / 132**
- Tabelle1!H22:I22 Pflichtzahl 10 BR/S1: **18,5**, Stufe 1 **18**.

Da die Schule für das Einführungsjahr 2026/27 ausdrücklich keine
fiktiven Vorjahresmünzen voraussetzen möchte, gilt nur für die
**Status- und Zertifikatsberechnung 10 Ü11 im Schuljahr 2026/27**
die Startjahrsregel **18 / 25 / 32** statt **118 / 125 / 132**.
Beispiel: bei 10 Münzen fehlen **8** statt 108.

Die ursprünglichen kumulativen Regeln für spätere Schuljahre und
alle anderen Kombinationen bleiben unverändert; die Einführungsregel
ist durch `asOf` (01.08.2026 bis 31.07.2027) begrenzt.
Eine schulfachliche Prüfung der Startjahrsregel für die anderen
Jahrgänge/Kurse wird empfohlen, bevor dort Anspruchsschwellen
verändert werden.

## Produktives Deployment: gesonderter Auftrag erforderlich

- GitHub-Änderungen sind keine Installation auf dem Schulserver.
- Vor der Aktualisierung der 446 bestehenden Schülerdatensätze
  **aktuellen** PostgreSQL-Custom-Dump sowie Münz-, Praktikums- und
  Audit-Snapshots sichern und `pg_restore --list` überprüfen.
- Isolierte Integrationstests mit fiktiven Schülernamen, mit
  9b → 9B, Storno für 6 Personen über zwei Klassen, PDF-Münzliste
  für alle (einschließlich ohne Zertifikat) und Zertifikatsregel 10 Ü11.
- Vorher/Nachher-Zahlen und Gesamtmünzen vergleichen.
- Port 443/Cerberos, private ODT-Vorlage und Volumes nicht verändern.
- Kein `docker compose down -v`, kein Datenbank-Restore als Test.
- Fehlerhafte Buchungen realer Schülerinnen und Schüler dürfen
  **nur durch berechtigte Mitarbeitende** anhand des schulinternen
  Nachweises storniert werden.

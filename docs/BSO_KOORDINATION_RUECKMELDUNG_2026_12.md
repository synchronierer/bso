# BSO-Koordinationsrückmeldung – Korrekturen (Dezember 2026)

Quelle: handschriftliche Notizen „BSO-Münzen“ (einseitiges Scan-PDF)
und weitergeleitete Bedienungsrückmeldungen. **Keine echten Schülernamen
oder Schülernummern in diesem öffentlichen Repository.**

## Umgesetzt im Feature-Branch

1. **Schüler korrigieren:** In der Hauptansicht unter „Vorhandene
   Schülerdaten korrigieren“ können Vorname, Nachname und Klasse bearbeitet
   werden. Die Datenbank-ID `students.id` und `student_id` werden nicht
   geändert. Münzen und Praktika bleiben dieser ID zugeordnet. Änderungen
   werden mit Benutzer und vorherigen/nachherigen Werten protokolliert.
   Klassengeschichte wird taggenau geführt. Bei Änderung an bereits
   zertifizierten Personen wird eine erneute Zertifikatsprüfung verlangt.
   `09B` und `9b` werden bei neuen Eingaben und Imports zu `9b`.

2. **Fehlbuchungen korrigieren:** Im Klassenraster die betreffende
   Veranstaltung und Klasse wählen, dann „Fehlbuchungen … prüfen / stornieren“.
   Nur die falschen Buchungen markieren, Begründung angeben und ausdrücklich
   bestätigen. Die Daten bleiben als stornierte Buchung mit Benutzer,
   Zeitpunkt und Grund in `coin_grants` und `audit_events` erhalten.
   `excluded=true` entfernt sie aus aktiven Münzständen,
   `revoked_at` kennzeichnet sie eindeutig. Gleiches Ereignis darf danach
   korrekt erneut verbucht werden (Partial-Unique-Index für aktive Buchungen).
   Betroffene Zertifikate verlangen eine neue Version. **Keine harte Löschung
   von historischen Münzdatensätzen**.

3. **Veranstaltungen alphabetisch sortieren** (deutsche Sortierung) im
   Klassenraster und bei Einzelvergaben. Die bestehende Suche bleibt.
   Neue Veranstaltungstitel und Korrekturtitel haben ein deutlich breiteres
   Eingabefeld.

4. **Veranstaltungen korrigieren oder archivieren:** Rechtschreibfehler
   können auch bei bereits vergebenen Münzen korrigiert werden. Wenn Buchungen
   bestehen, kann die Veranstaltung aus neuen Buchungslisten ausgeblendet
   werden (`ABGESCHLOSSEN`), ohne historische Münzen zu verlieren. Die
   Veranstaltung bleibt im Änderungsmenü für eine mögliche Reaktivierung.
   Dauerhaftes Löschen ist nur ohne Buchungen möglich.

5. **Betriebsdaten:** Betriebekürzel und vollständiger Betriebsname lassen
   sich direkt in der Praktikumsübersicht anlegen, bearbeiten oder aus dem
   Katalog entfernen. Der Katalog ist getrennt von bereits gespeicherten
   Praktikumsbuchungen: historische Texte werden nicht verändert.
   Import von UTF-8 und älteren Excel-CSV-Dateien in Windows-1252 erhält
   Umlaute und `ß`. Excel-XLSX ist weiterhin verfügbar. **Bereits als
   Fragezeichen abgespeicherte Zeichen können nicht automatisch rekonstruiert
   werden** und müssen im Katalog manuell korrigiert werden.

6. **Druckbarer Münzstand pro Klasse:** Im Klassenraster gibt es einen
   vertraulichen PDF-Klassenbericht mit den Namen, einer Aufstellung der
   tatsächlich anrechenbaren Veranstaltungen/Praktika und dem aktuellen
   Gesamtstand pro Person. Unicode-fähige PDF-Schrift, Mehrseitenumbruch
   und `Cache-Control: no-store`. Keine stornierte Münzbuchung zählt mit.

7. **Zertifikate nach Korrektur:** Neue Zertifikatsversionen setzen den
   Prüfstatus wieder auf `AKTUELL`; alte Versionen bleiben unverändert.

## Migration & Risiken

- V16 fügt `coin_grants.revoked_at`, `revoked_by` und
  `revoke_reason` hinzu und ersetzt die globale Schüler/Event-UNIQUE-
  Bedingung durch einen partiellen Unique-Index für nicht-stornierte Buchungen.
- Bei vorhandenen Echtdaten unbedingt vor Deployment `pg_dump -Fc`
  sichern und `pg_restore --list` überprüfen.
- Auf dem Schulserver nicht mit realen Namen/Schülern testen.
- Vor der Freigabe den Test der sechs versehentlich gutgeschriebenen Münzen
  mit fiktiven Konten nachstellen: gezielte Stornierung und Neubuchung,
  Münzstand prüfen, Stornierung im Audit nachvollziehen.
- PDF-Münzstand mit deutschen Umlauten, vielen Veranstaltungen und
  Seitenumbruch prüfen.
- Bestehende geprüfte 2026/27-Münzgrenzen bleiben unverändert.
- Aktuell weiterhin **DEMO – NICHT PRODUKTIV** bis zu den gesonderten Freigaben.

Die GitHub-Änderungen installieren sich **nicht selbst**. Auf dem Server
ist vor einem neuen Docker-Build eine Datenbanksicherung erforderlich.
Port 443/Cerberos niemals ändern; keine Volumes löschen.

# Einzelberatungen – fachliche Erweiterung, 18.12.2026

Auslöser: Die BSO-Koordination benötigt einzelne Beratungen, die anders als
Veranstaltungen von derselben Person an verschiedenen Tagen wiederholt
wahrgenommen werden können.

## Buchungsarten (feste Münzwerte, serverseitig)

| Typcode | Anzeige | Münzen |
|---|---|---:|
| `SCHOOL_OFFICE` | Berufsberatung Schulsprechstunde | 0,5 |
| `AGENCY` | Berufsberatung in der Agentur | 1 |
| `JOBFUX` | Beratung Jobfux | 1 |

Das Datum des tatsächlich durchgeführten Gesprächs ist verpflichtend.
Zukünftige Termine sind nicht buchbar. Mehrfache Beratung derselben Art an
**verschiedenen Tagen** ist erlaubt. Die identische Kombination
Schüler + Beratungsart + Datum darf nur einmal aktiv sein; diese
Absicherung erfolgt in PostgreSQL (partieller Unique-Index).
Unterschiedliche Beratungsarten am selben Tag sind zulässig.

## Bedienung

Startseite → **Beratungen** → Schüler, Beratungsart und Gesprächsdatum
auswählen → endgültig verbuchen. Die bestehenden Beratungsbuchungen der
ausgewählten Person stehen darunter. Fehlbuchungen können einzeln mit
Begründung storniert werden. Historische Datensätze bleiben erhalten.
Es werden keine Beratungsinhalte, Notizen oder besonderen persönlichen
Informationen erfasst.

## Münzstände und Nachweise

- Aktive Beratungsbuchungen erhöhen die Münzsumme der aktuell offenen
  Schulbesuchsepisode und des relevanten Münzblocks.
- Zertifikatsprüfung berücksichtigt Buchungen bis zum gewählten Stichtag.
- Neue ODT-/PDF-Zertifikate listen die Beratung als
  **Beratung** mit Datum, Art und Münzen auf; bereits archivierte
  Zertifikatsversionen bleiben unverändert.
- Klassen-Münzlisten-PDF enthält Beratungstermine und Einzelmünzen.
- Storno senkt den gültigen Stand und markiert ausgestellte Zertifikate
  zur erneuten Prüfung.
- Bestehende Veranstaltungsmünzen, Praktika und Zertifikatsgrenzen
  werden weder migriert noch verändert.

## Bereitstellung – Achtung Produktivbetrieb

Neue Datenbankmigration: `V17__individual_consultations.sql`.
Die Migration **legt ausschließlich eine neue Tabelle und Indizes an**,
ohne Schüler oder bisherige Buchungen umzuschreiben.

Vor Installation:
1. Aktuellen PostgreSQL-Custom-Dump, Einzelmünzen, Praktika,
   Zertifikate und Audit-Snapshots sichern; `pg_restore --list`.
2. Im isolierten PostgreSQL-Testcontainer eine Kopie des Bestands
   wiederherstellen und Flyway V17 migrationsgetreu prüfen.
3. Isoliert mit fiktiven Schülern testen:
   - jede der drei Arten mit festem Münzwert;
   - gleiche Art an zwei verschiedenen Tagen;
   - Doppelbuchung gleichen Datums wird abgewiesen;
   - zukünftige Gespräche werden abgewiesen;
   - Storno mit Begründung und danach neuer korrekter Eintrag;
   - Klassen-PDF enthält Datum, Text und Münzen;
   - Zertifikatsprüfung und erzeugtes ODT/PDF beziehen Beratungen
     korrekt ein, einschließlich Neuversion nach Storno;
   - frühere Buchungen bleiben unverändert.
4. Visuelle Prüfung der ODT-/PDF-Ausgaben einschließlich mehrerer
   Beratungstermine und Seitenumbrüche.
5. Rollen, Anmeldung, CSRF, Live-Flag und Berechtigungen prüfen.
6. Erst bei bestandenen Tests und mit geplantem Wartungsfenster
   Produktivdeployment, dann gesonderter Datenabgleich mit Snapshot.

Port 443 und Cerberos dürfen nicht geändert werden.
Keine personenbezogenen Schülerdaten in GitHub/öffentliche Logs.
Keine Volumes löschen, kein ungeprüfter Restore und keine automatischen
Korrekturen realer Datensätze.

Bei der Erstinstallation muss der Bestand der Tabelle `consultations`
**0** betragen und der gesamte bisherige Münzbestand **unverändert**
bleiben. Ein echter Eintrag erhöht die Summe erst nach der
abschließenden Bestätigung durch eine berechtigte Person.

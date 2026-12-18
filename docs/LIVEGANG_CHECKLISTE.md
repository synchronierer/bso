# BSO – kontrollierter Livegang (Stand 11.12.2026)

**Ausgangslage:** Technische Tests und Wiederherstellungsprobe erfolgreich.
Letzter in Betrieb genommener Stand vor dieser Vorbereitung: `ca9b559`,
Datenbank Flyway V16. Neue Freigabe-UI-Umschaltung wird erst nach Backup,
CI und Abnahme über eine **serverseitige** Einstellung aktiviert.

## Freigabepunkte (vor der Aktivierung dokumentieren)

- [ ] Fachliche Freigabe durch BSO-Koordination: Münzregeln,
  Praktikums- und Stornoprozesse, Klassen- und Zertifikatsausgaben
- [ ] Schul-IT bestätigt HTTPS/Nginx, Benutzerrechte, Berechtigungsumfang
  von Lehrkräften, geschützte Backups, Notfallkontakt und Wiederanlauf
- [ ] Datenschutzverantwortliche bestätigen Zugriff auf Schülerdaten,
  erforderliche Rollen, Aufbewahrung, Löschung, Protokollierung
- [ ] Zuständige Schulleitung/Betriebsverantwortliche gibt den Echtbetrieb
  und die Abschaltung der Demo-Kennzeichnung ausdrücklich frei

Eine Äußerung in einem Chat ersetzt **nicht** die gesondert erforderlichen
IT- und Datenschutzfreigaben. Falls eine Freigabe fehlt, Demo-Modus
beibehalten und konkrete fehlende Nachweise berichten.

## Funktionsweise

`BSO_LIVE_MODE` steht standardmäßig auf `false`. Damit zeigt
`GET /api/health` die Werte `live: false` und
`mode: "DEMO – NICHT PRODUKTIV"`. Hauptseite, Anmeldung,
Import und Klassenraster zeigen die bisherigen Demo-Warnungen.

Erst mit `BSO_LIVE_MODE=true` in der **privaten** `/opt/bso/.env`
und einem Neustart von `web` meldet `/api/health` die Werte
`live: true`, `mode: "PRODUKTIV"`. Die Oberfläche zeigt dann
statt der Demo-Warnungen Hinweise zum vertraulichen Schulbetrieb.
Diese Einstellung **ändert keine Berechtigungen, Datenbankschema- oder
Münzregeln** und ersetzt keine Datenschutzfreigabe. Die private
`.env` gehört niemals in Git.

## Bereitstellung durch Schul-IT/Codex

1. **Schreibzugriffe koordinieren**; verantwortliche Personen über
   kurze Wartung informieren, gegen parallele Buchungen absichern.
2. Aktuellen Stand, Commit, DB-Version, Nutzer/Rollen und private
   ODT-Vorlage mit schreibgeschütztem Mount prüfen.
3. Vor jeder Änderung PostgreSQL-Custom-Dump, Münz-Snapshots,
   Einzelbuchungen, Praktika und Audit sichern; `pg_restore --list`
   kontrollieren. Dateirechte auf Sicherung: Verzeichnis 700, Dateien 600.
4. Feature-Branch mit `git pull --ff-only` aktualisieren (keine
   uncommitted Änderungen überschreiben), GitHub-CI und `mvn verify`
   bestätigen.
5. Compose prüfen: `docker compose config --quiet`; Port 443 /
   Cerberos nicht verändern. BSO bleibt auf Loopback-Port 8081 und
   wird nur über den freigegebenen HTTPS-Proxy Port 8443 erreichbar.
6. Erst **nach allen Freigaben** in der privaten `.env`
   `BSO_LIVE_MODE=true` setzen, nicht in Repository-Konfiguration.
   `docker compose up -d --build`; auf gesunde Container prüfen.
7. `GET https://172.26.33.19:8443/api/health` muss `status: ok`
   und `live: true` liefern. Anmeldung, Startseite, Import und
   Klassenraster prüfen: keine Demo-Warnungen, echte Schulbetriebshinweise.
8. Test der Berechtigungen und freigegebenen Benutzer mit
   ausschließlich **fiktiven Datensätzen in einer isolierten Umgebung**.
   Kein Schreiben in produktive Schüler- oder Münzbuchungen für Tests.
   PDF/ODT und Rollenrechte mit Test- und Datenschutzverantwortlichen prüfen.
9. Produktionszahlen gegen die unmittelbare Sicherung vergleichen:
   Schüler, Münzen, Praktika, Buchungen und Stornierungen. Diskrepanz
   ohne autorisierte Änderung = Stop und Untersuchung.

## Sofortmaßnahme bei Problemen

Die Demo-Kennzeichnung kann durch Zurückstellen von
`BSO_LIVE_MODE=false` und `docker compose up -d --no-deps web`
wieder angezeigt werden. **Das deaktiviert nur die Kennzeichnung und
verhindert keine Schreibzugriffe.** Für echte Incident-Eindämmung
müssen die freigegebenen Schul-IT-Verantwortlichen den Zugriff auf
BSO am zuständigen Reverse Proxy einschränken und
Schreibzugriffe kontrolliert stoppen; **Cerberos nicht anfassen**.

Keine erzwungenen Git-Resets, kein `docker compose down -v`,
keine pauschale Datenbank-Rücksetzung. Ein altes Backup enthält nicht
die seither neu eingegebenen Buchungen. Vor Restore erneut sichern;
Restore nur nach dokumentierter Entscheidung und ausschließlich
über geprüfte Notfallverfahren. Im Ernstfall Audit, Logs und Datenstand
beweissicher aufbewahren.

## Abschlussprotokoll

- installierter Commit und CI/Test-Lauf
- dokumentierte Freigaben einschließlich Datum und Zuständigkeit
- Sicherungsort und Prüfung (ohne sensible CSV-Inhalte zu veröffentlichen)
- Gesundheitsstatus und `live`-Modus
- Zugang, Rollen, private Vorlagen und HTTPS-Prüfung
- Münzstand und Datensatzanzahlen vor/nach
- Störungs-/Rollback-Verantwortliche

# Sidequest AI

**Stop scrolling. Start living.** Web-App, die aus Ort, Zeit, Budget, Wetter, Stimmung und Gruppengröße eine
konkrete Sidequest an einem echten Ort in der Nähe erstellt – mit XP, Level, Wochen-Streak und Quest-Historie.

| Teil | Technik | Ordner |
|------|---------|--------|
| Frontend | React + TypeScript, Vite (mobile first, ab 360 px) | `sidequest-frontend/` |
| Backend | Java 21+, Spring Boot 4, REST/JSON unter `/api` | `sidequest_backend/` |
| Datenbank | PostgreSQL 17 (Docker) | `docker-compose.yml` |
| Orte | OpenStreetMap: Overpass-API, Fallback Nominatim (ohne API-Key) | |
| Wetter | Open-Meteo (ohne API-Key) | |
| Quest-Texte | LLM lokal über Ollama (Docker, `/api/chat` mit JSON-Schema) oder über OpenRouter (API-Key) | `docker-compose.yml` |

## Starten

1. **Datenbank und Ollama** (PostgreSQL auf Port **5433**, damit es keinen Konflikt mit einer lokal installierten
   PostgreSQL gibt; Ollama auf Port 11434), dann einmalig das Modell laden (ca. 2 GB):
   ```
   docker compose up -d
   docker exec sidequest-ollama ollama pull llama3.2
   ```
2. **Backend** (http://localhost:8080):
   ```
   cd sidequest_backend
   ./mvnw spring-boot:run
   ```
3. **Frontend** (http://localhost:5173, leitet `/api` an das Backend weiter):
   ```
   cd sidequest-frontend
   npm install
   npm run dev
   ```

### OpenRouter statt Ollama

1. `.env.example` im Projektordner als `.env` kopieren und den API-Key bei `OPENROUTER_API_KEY` eintragen
   (ohne Anführungszeichen; `.env` wird nicht eingecheckt).
2. Optional andere Modelle wählen (IDs von https://openrouter.ai/models): `sidequest.openrouter.model` und
   `sidequest.openrouter.fallback-model` in `sidequest_backend/src/main/resources/application.properties`. Ist das erste
   Modell nicht erreichbar oder überlastet, nimmt OpenRouter automatisch das Fallback-Modell.
3. Backend neu starten. Im Log steht dann `LLM: OpenRouter, Modelle …`. Ollama wird nicht gebraucht, für die Datenbank
   reicht `docker compose up -d db`.

Ohne API-Key wird wie bisher Ollama verwendet.

### Konfiguration (Umgebungsvariablen oder `.env`)

| Variable | Standard |
|----------|----------|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | `jdbc:postgresql://localhost:5433/sidequest`, `sidequest`, `sidequest` |
| `OPENROUTER_API_KEY` | leer (= Ollama verwenden) |
| `OPENROUTER_MODEL` | `nvidia/nemotron-3.5-super-vl:free` |
| `OPENROUTER_FALLBACK_MODEL` | `google/gemma-4-31b-it:free` |
| `OLLAMA_URL` | `http://localhost:11434` |
| `OLLAMA_MODEL` | `llama3.2` |
| `GENERATION_TIMEOUT` | `90` (Sekunden für das LLM inkl. Wiederholungen) |
| `JWT_SECRET` | Entwicklungswert – für echten Betrieb ändern (mind. 32 Zeichen) |

Weitere Werte stehen in
`sidequest_backend/src/main/resources/application.properties`.

## Tests

```
cd sidequest_backend && ./mvnw test      # H2 in-memory, externe Dienste werden simuliert
cd sidequest-frontend && npm run lint && npm run build
```

## Ablauf der Quest-Generierung (US-04)

1. Wetter von Open-Meteo (Temperatur, Regen, Sonnenuntergang).
2. Suchradius aus dem schnellsten Verkehrsmittel (zu Fuß 2 km, Fahrrad 5 km, Öffis/Auto 15 km; bei 30 Min halbiert).
3. Echte Orte passend zu den Interessen; geschlossene Orte (laut Öffnungszeiten), in dieser Suche schon
   vorgeschlagene Orte und Orte mit „Ort war geschlossen“ (30 Tage) werden aussortiert. Höchstens 12 Orte gehen an das LLM
   (kürzerer Prompt, schnellere Antwort).
4. Das LLM bekommt Angaben, Wetter, Lieblingskategorien und Ortsliste und muss JSON liefern. Das Backend prüft jede
   Antwort (Ort aus der Liste, Zeit/Budget, drinnen/draußen, Längen) und fragt bei Fehlern bis zu zweimal nach;
   nach 90 Sekunden wird abgebrochen. Zu lange Texte werden an einer Wortgrenze gekürzt, „Schritt 1:“-Nummerierungen entfernt.
5. XP berechnet immer das Backend: 150/300/450 je Schwierigkeit, +50 ab 2 Personen.

## REST-API

| Methode | Pfad | Zweck |
|---------|------|-------|
| POST | `/api/auth/register`, `/api/auth/login` | Konto, Token (7 Tage) |
| GET | `/api/users/me` | eigene Daten und Präferenzen |
| PUT | `/api/users/me/preferences` | Interessen, Verkehrsmittel, Budget |
| GET | `/api/users/me/profile` | Level, XP, Statistiken |
| GET | `/api/weather?lat=&lon=` | aktuelles Wetter |
| GET | `/api/geocode?q=` | Ort → Koordinaten |
| POST | `/api/quests/generate` | neue Quest (Formulardaten oder `{ "searchId": … }` für „Andere Quest“) |
| POST | `/api/quests/{id}/reject` | ablehnen mit optionalem Grund |
| POST | `/api/quests/{id}/start`, `/cancel`, `/complete` | Quest durchführen |
| PATCH | `/api/quests/{id}/steps/{nr}` | Schritt abhaken |
| GET | `/api/quests/active` | aktive Quest (+ Hinweis bei automatischem Ende nach 24 h) |
| GET | `/api/quests/history?status=&page=` | Historie, 20 pro Seite |
| GET | `/api/quests/{id}` | Detailansicht |

## Hinweis zur Geschwindigkeit

Ollama läuft im Docker-Container nur auf der CPU. Mit `llama3.2` (3B) dauert eine Quest auf einem Laptop
(i7-11390H) etwa **35–55 Sekunden**. Das ursprünglich geplante Limit von 20 Sekunden ist nur mit GPU erreichbar,
deshalb ist es über `GENERATION_TIMEOUT` einstellbar (Standard 90 s). Kleinere Modelle (`llama3.2:1b`,
`qwen2.5:1.5b`) wurden getestet: Sie sind nicht schneller oder liefern unbrauchbare Texte.

# CareerAI — Student Career Assistant

CareerAI is a responsive React website served by a Java Spring Boot API. The API extracts text from PDF resumes with PDFBox, runs a heuristic ATS readability check, identifies skills, suggests role paths, and can call Gemini for resume coaching and mock interview feedback.

## Run the full site locally with Docker

Requirements: Docker Desktop.

```bash
docker build -t careerai .
docker run --rm -p 8080:8080 -e GEMINI_API_KEY=your-key -e GOOGLE_CLIENT_ID=your-client-id careerai
```

Open `http://localhost:8080`. Gemini and Google sign-in are optional; the demo dashboard and PDF analysis run without those keys.

## Run frontend and API separately

Requirements: Java 17+, Maven 3.9+, Node 20+.

1. Start the API: `cd backend && mvn spring-boot:run` (port 8080).
2. Copy `frontend/.env.example` to `frontend/.env`.
3. Start the website: `cd frontend && npm ci && npm run dev` (port 5173).
4. Optional matcher baseline: `cd ml-service && pip install -r requirements.txt && uvicorn app:app --reload --port 8001`.

## Render deployment

The root `Dockerfile` builds the React app and Spring Boot API into one service. Connect this GitHub repository to Render as a Docker Web Service, using the root `Dockerfile` and the `free` compute plan for a demo. Add `GOOGLE_CLIENT_ID` and `GEMINI_API_KEY` in Render's environment settings if you want those integrations. The frontend and API share one origin, so the website can analyze PDFs without a separate API URL.

## Website features

- Landing page with demo mode and Google sign-in flow.
- PDF upload (up to 8 MB), text extraction, skills detection, ATS-style structure checks, a score, role suggestions, and an editable plain-text resume draft.
- Gemini resume improvement and mock-interview feedback when a Gemini key is configured.
- Role explorer, skill gaps, editable learning roadmap, interview practice, profile/settings, and local browser persistence.

## API

- `GET /api/health`
- `POST /api/auth/google` JSON `{ "credential": "<Google ID token>" }`
- `POST /api/resumes/analyze` multipart field `file` (PDF)
- `POST /api/ai/generate` JSON `{ "prompt": "..." }`

## Current limits

The ATS score is a heuristic, not an employer ATS score or hiring prediction. The Java API uses a small built-in skills/role sample; the Python TF-IDF matcher is a standalone baseline and is not called by the website yet. Resume output may contain placeholders; check all content before using it. The browser stores the current draft and demo analysis locally. The API does not persist user profiles, resumes, or analysis history, so PostgreSQL is not yet wired into application behavior. Google and Gemini require your own keys; do not commit them. Free Render web services can sleep when idle and use an ephemeral filesystem; this is a demo deployment, not production storage.

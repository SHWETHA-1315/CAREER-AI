# CareerAI — Student Career Assistant

A responsive career-planning website with a React frontend, Java Spring Boot API, PDFBox resume extraction, Google Identity sign-in verification, optional Gemini coaching, PostgreSQL connection settings, and a separate Python/scikit-learn job-role matcher baseline.

## What works in this starter

- Landing page with demo mode and Google sign-in flow.
- PDF upload (up to 8 MB), readable-text extraction, skills detection, ATS-style section checks, score, role suggestions, and a plain-text resume draft.
- Resume editor with download; Gemini rewrite is only requested when the user clicks the Gemini button.
- Role-match explorer, skill chips, editable learning roadmap, mock-interview question practice, profile/settings, local browser persistence.
- Backend Google ID token validation checks issuer, audience, expiry, and verified email.
- Backend Gemini text-generation endpoint; API key remains on the backend.
- Python TF-IDF matching service with a small example role library.

## Run locally

Requirements: Java 17+, Maven 3.9+, Node 20+, Python 3.10+. PostgreSQL is optional for this prototype; database connection properties are prepared, but analysis history/profile persistence is not yet implemented.

1. Copy `frontend/.env.example` to `frontend/.env`. For Google sign-in, set `VITE_GOOGLE_CLIENT_ID`.
2. Copy `.env.example` to your shell environment or configure equivalent backend variables: `GOOGLE_CLIENT_ID`, `GEMINI_API_KEY`, and optionally `GEMINI_MODEL`.
3. Add `http://localhost:5173` as an authorized JavaScript origin for the Google OAuth web client. Use the same client ID in frontend and backend.
4. Start the Java API: `cd backend && mvn spring-boot:run` (port 8080).
5. Start the website: `cd frontend && npm install && npm run dev` (port 5173).
6. Optional standalone matcher: `cd ml-service && pip install -r requirements.txt && uvicorn app:app --reload --port 8001`.

Without OAuth or Gemini credentials, use **Explore the demo**. Resume upload analysis requires the Spring Boot API. Gemini enhancements require a valid API key and supported model access.

## API

- `GET /api/health`
- `POST /api/auth/google` JSON `{ "credential": "<Google ID token>" }`
- `POST /api/resumes/analyze` multipart field `file` (PDF)
- `POST /api/ai/generate` JSON `{ "prompt": "..." }`
- Optional matcher `GET http://localhost:8001/health`, `POST http://localhost:8001/match` JSON `{ "resume_text": "...", "top_k": 3 }`

## Notes and limits

The ATS score is a transparent heuristic, not an employer ATS score or hiring prediction. The Java endpoint uses a small built-in skills and role sample. The Python matcher is a separate baseline and is not called by the website API yet; replace its sample roles with licensed, current job descriptions before using it for real recommendations. Resume drafts preserve extracted source notes and may include placeholders; the app will not invent missing qualifications or measurements. The browser stores the current demo profile, analysis, and draft in local storage. The API does not retain uploaded PDFs or analysis history. Add authenticated server sessions, database persistence, production CORS, rate limits, retention controls, and a privacy review before deployment.

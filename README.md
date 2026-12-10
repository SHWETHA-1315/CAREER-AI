# CareerAI

CareerAI is a React and Spring Boot career workspace. Students sign in with Google, upload their own text-based PDF resume, review ATS structure checks and detected skills, compare those skills with role requirements, edit or generate an ATS-readable resume draft, practise interview answers with AI feedback, and track a personalized learning roadmap.

## Run locally

Requirements: Docker Desktop. Set the environment variables shown in `.env.example` before running sign-in and AI features.

```bash
docker build -t careerai .
docker run --rm -p 8080:8080 \
  -e GOOGLE_CLIENT_ID=your-google-web-client-id \
  -e GEMINI_API_KEY=your-gemini-api-key \
  careerai
```

Open `http://localhost:8080`. The web client and Java API share one origin. A local H2 database is used when no PostgreSQL connection is configured; it is intended for local development only.

## Deploy on Render

The repository includes `render.yaml` for a Docker web service and PostgreSQL database. The Blueprint connects the database to the service using Render's database reference. The current Blueprint uses free plans; Render's free PostgreSQL databases expire after 30 days, so upgrade the database before storing data you need to keep long term.

Add these service environment variables in Render:

- `GOOGLE_CLIENT_ID`: OAuth web client ID. Add the deployed Render domain to the authorized JavaScript origins in Google Cloud.
- `GEMINI_API_KEY`: Gemini API key for resume rewriting, mock interview feedback, and roadmap generation.
- `GEMINI_MODEL`: optional; defaults to `gemini-3.5-flash-lite`.
- `DATABASE_URL`: PostgreSQL connection URL. The Blueprint sets this from the linked Render database.
- `SPRING_DATASOURCE_USERNAME`: database username.
- `SPRING_DATASOURCE_PASSWORD`: database password.
- `SPRING_DATASOURCE_DRIVER`: `org.postgresql.Driver`.

Keep secrets in Render environment settings; do not commit them. PostgreSQL is required for persistent profiles, resume reports, and roadmap progress. Without a database URL the service falls back to in-memory H2, and data will be lost when the process restarts.

## Features

- Google identity verification on sign-in and authenticated API requests.
- PDFBox extraction for text-based PDF resumes, with an ATS readability score and section suggestions.
- Resume skill extraction and skills-to-role fit estimates from a built-in role requirements catalog.
- Editable extracted resume text, optional Gemini-powered ATS rewrite, and plain-text download.
- Gemini-powered interview answer feedback and six-step learning roadmap generation.
- PostgreSQL-backed profile, latest resume report/draft, and roadmap completion state.
- Responsive dashboard with no seeded demo account, example resume, or fake student data.

## API

- `GET /api/health`
- `GET /api/config`
- `POST /api/auth/google`
- `GET /api/profile` (Google ID token required)
- `POST /api/resumes/analyze` (multipart field `file`, Google ID token required)
- `PUT /api/resumes/draft` (Google ID token required)
- `PUT /api/roadmap` (Google ID token required)
- `POST /api/ai/generate` (Google ID token required)

## Notes

Resume scores and role-fit percentages are transparent heuristics based on extracted text and the bundled role catalog. They are guidance, not employer ATS scores, job listings, or hiring predictions. Scanned image-only PDFs need OCR and are not supported by this version. Gemini features require the key above; Google sign-in requires an OAuth web client ID.

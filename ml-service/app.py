from fastapi import FastAPI
from pydantic import BaseModel, Field
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

app = FastAPI(title="CareerAI Role Matcher", version="1.0.0")

# Small transparent baseline dataset; replace with licensed, current job descriptions for production.
ROLES = [
    {"title": "Java Backend Developer", "text": "Java Spring Boot REST API PostgreSQL SQL JUnit microservices Git backend"},
    {"title": "Full Stack Developer", "text": "Java React JavaScript HTML CSS REST API SQL frontend backend Git"},
    {"title": "Software Engineer Intern", "text": "programming Java Python algorithms data structures testing Git SQL"},
    {"title": "Machine Learning Intern", "text": "Python machine learning scikit-learn data analysis statistics model evaluation"},
]
VECTORIZER = TfidfVectorizer(ngram_range=(1, 2), stop_words="english")
MATRIX = VECTORIZER.fit_transform([r["text"] for r in ROLES])

class MatchRequest(BaseModel):
    resume_text: str = Field(min_length=10, max_length=30000)
    top_k: int = Field(default=3, ge=1, le=4)

@app.get("/health")
def health(): return {"status": "ok", "model": "tfidf-cosine-baseline"}

@app.post("/match")
def match(payload: MatchRequest):
    query = VECTORIZER.transform([payload.resume_text])
    scores = cosine_similarity(query, MATRIX)[0]
    ranked = sorted(zip(ROLES, scores), key=lambda pair: pair[1], reverse=True)[:payload.top_k]
    return {"matches": [{"role": role["title"], "score": round(float(score) * 100), "method": "TF-IDF cosine similarity"} for role, score in ranked]}

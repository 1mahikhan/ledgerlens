import os
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Annotated

import joblib
from fastapi import FastAPI
from pydantic import BaseModel, Field

MAX_DESCRIPTIONS = 1000
MAX_LENGTH = 500

HERE = Path(__file__).parent


class PredictRequest(BaseModel):
    descriptions: list[Annotated[str, Field(max_length=MAX_LENGTH)]] = Field(min_length=1, max_length=MAX_DESCRIPTIONS)


class Prediction(BaseModel):
    category: str
    confidence: float


class PredictResponse(BaseModel):
    predictions: list[Prediction]


# the model is loaded once at startup, not on every request
@asynccontextmanager
async def lifespan(app):
    model_path = Path(os.environ.get("MODEL_PATH", HERE / "model" / "model.joblib"))
    if not model_path.exists():
        raise RuntimeError(f"{model_path} not found, run train.py first")
    app.state.model = joblib.load(model_path)
    yield


app = FastAPI(title="LedgerLens classifier", lifespan=lifespan)


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/predict")
def predict(request: PredictRequest) -> PredictResponse:
    model = app.state.model
    probabilities = model.predict_proba(request.descriptions)

    predictions = []
    for row in probabilities:
        best = row.argmax()
        predictions.append(Prediction(category=model.classes_[best], confidence=round(float(row[best]), 4)))
    return PredictResponse(predictions=predictions)

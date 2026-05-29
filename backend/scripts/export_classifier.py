"""
Export the trained sklearn pipeline (TfidfVectorizer + MultinomialNB) to JSON
so the Android app can run identical predictions on-device.

Output structure (~250-400 KB JSON for the default 5000-feature vocab):
{
  "vocab":           {ngram: index, ...},   # 1- and 2-grams
  "idf":             [float, ...],          # one entry per vocab index
  "feature_log_prob":[[float, ...], ...],   # shape (n_classes, n_features)
  "class_log_prior": [float, ...],          # one entry per class
  "classes":         ["safe", "scam"]
}

Run from `backend/` with the venv active:
    python scripts/export_classifier.py
"""

from __future__ import annotations

import json
import pickle
import sys
from pathlib import Path

MODEL_PATH = Path("scam_detection_model.pkl")
OUTPUT_PATH = Path("../mobile/app/src/main/assets/model/classifier.json")


def main() -> int:
    if not MODEL_PATH.exists():
        print(f"FAIL: model not found at {MODEL_PATH.resolve()}", file=sys.stderr)
        return 1

    with MODEL_PATH.open("rb") as f:
        pipeline = pickle.load(f)

    tfidf = pipeline.named_steps["tfidf"]
    nb = pipeline.named_steps["classifier"]

    vocab = {str(k): int(v) for k, v in tfidf.vocabulary_.items()}
    payload = {
        "vocab": vocab,
        "idf": [float(x) for x in tfidf.idf_],
        "feature_log_prob": [[float(x) for x in row] for row in nb.feature_log_prob_],
        "class_log_prior": [float(x) for x in nb.class_log_prior_],
        "classes": [str(c).upper() for c in nb.classes_],  # SAFE / SCAM
    }

    OUTPUT_PATH.parent.mkdir(parents=True, exist_ok=True)
    with OUTPUT_PATH.open("w", encoding="utf-8") as out:
        json.dump(payload, out, separators=(",", ":"))

    size_kb = OUTPUT_PATH.stat().st_size / 1024
    print(
        f"OK: vocab={len(vocab)}  classes={payload['classes']}  "
        f"file={OUTPUT_PATH.resolve()}  size={size_kb:.1f} KB"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())

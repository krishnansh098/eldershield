"""
Sanity-check the exported `classifier.json` by re-implementing in pure Python
the same TF-IDF + Multinomial NB scoring the Kotlin `OnDeviceClassifier` does,
loading the SAME JSON the Android app loads, and comparing every test
prediction head-to-head with the sklearn pipeline.

Run from `backend/` with the venv active:
    python scripts/verify_export.py
"""

from __future__ import annotations

import json
import math
import pickle
import re
import sys
from pathlib import Path

try:
    from nltk.corpus import stopwords
    NLTK_STOPWORDS = set(stopwords.words("english"))
except Exception:
    # Hardcoded NLTK English stopwords (179 words) — matches the Kotlin set.
    NLTK_STOPWORDS = {
        "i","me","my","myself","we","our","ours","ourselves","you","your","yours",
        "yourself","yourselves","he","him","his","himself","she","her","hers","herself",
        "it","its","itself","they","them","their","theirs","themselves","what","which",
        "who","whom","this","that","these","those","am","is","are","was","were","be",
        "been","being","have","has","had","having","do","does","did","doing","a","an",
        "the","and","but","if","or","because","as","until","while","of","at","by","for",
        "with","about","against","between","into","through","during","before","after",
        "above","below","to","from","up","down","in","out","on","off","over","under",
        "again","further","then","once","here","there","when","where","why","how","all",
        "any","both","each","few","more","most","other","some","such","no","nor","not",
        "only","own","same","so","than","too","very","s","t","can","will","just","don",
        "should","now","d","ll","m","o","re","ve","y","ain","aren","couldn","didn",
        "doesn","hadn","hasn","haven","isn","ma","mightn","mustn","needn","shan",
        "shouldn","wasn","weren","won","wouldn",
    }

JSON_PATH = Path("../mobile/app/src/main/assets/model/classifier.json")
PKL_PATH = Path("scam_detection_model.pkl")

TESTS = [
    "Hi mom picking you up at 6pm tomorrow",
    "URGENT Your bank account is blocked share your OTP now",
    "Free iPhone winner claim now click link",
    "Lunch on Saturday?",
    "Dear customer your OTP for transaction is 123456 do not share",
    "Congratulations you have won a free gift card",
    "Meeting moved to 4pm please confirm",
    "Click here to verify your KYC details immediately",
]


def preprocess(text: str) -> str:
    """Mirror the server-side and Kotlin preprocessing exactly."""
    text = text.lower()
    text = re.sub(r"[^a-z\s]", " ", text)
    words = [w for w in text.split() if w and w not in NLTK_STOPWORDS]
    return " ".join(words)


def score_with_json(text: str, m: dict) -> tuple[str, float]:
    vocab: dict[str, int] = m["vocab"]
    idf: list[float] = m["idf"]
    feature_log_prob: list[list[float]] = m["feature_log_prob"]
    class_log_prior: list[float] = m["class_log_prior"]
    classes: list[str] = m["classes"]

    pre = preprocess(text)
    tokens = [t for t in pre.split() if len(t) >= 2]
    tf: dict[int, int] = {}
    for t in tokens:
        idx = vocab.get(t)
        if idx is not None:
            tf[idx] = tf.get(idx, 0) + 1
    for i in range(len(tokens) - 1):
        bg = tokens[i] + " " + tokens[i + 1]
        idx = vocab.get(bg)
        if idx is not None:
            tf[idx] = tf.get(idx, 0) + 1

    if not tf:
        # Fall back to prior
        probs = _softmax(class_log_prior)
        i = max(range(len(probs)), key=lambda k: probs[k])
        return classes[i], probs[i]

    tfidf = {idx: count * idf[idx] for idx, count in tf.items()}
    norm = math.sqrt(sum(v * v for v in tfidf.values()))
    if norm > 0:
        tfidf = {idx: v / norm for idx, v in tfidf.items()}

    scores = list(class_log_prior)
    for idx, value in tfidf.items():
        for c in range(len(scores)):
            scores[c] += feature_log_prob[c][idx] * value
    probs = _softmax(scores)
    i = max(range(len(probs)), key=lambda k: probs[k])
    return classes[i], probs[i]


def _softmax(scores: list[float]) -> list[float]:
    mx = max(scores)
    exps = [math.exp(s - mx) for s in scores]
    s = sum(exps)
    return [e / s for e in exps]


def main() -> int:
    with JSON_PATH.open() as f:
        m = json.load(f)
    with PKL_PATH.open("rb") as f:
        pipeline = pickle.load(f)

    sklearn_labels = [str(c).upper() for c in pipeline.classes_]

    print(f"{'TEXT (trimmed)':40} | {'sklearn':>10} | {'json':>10} | {'match':>6}")
    print("-" * 78)
    matches = 0
    for t in TESTS:
        # sklearn pipeline expects pre-processed text (the existing ai_model does this manually)
        pre = preprocess(t)
        sk_label = str(pipeline.predict([pre])[0]).upper()
        sk_confs = pipeline.predict_proba([pre])[0]
        sk_conf = float(sk_confs[list(pipeline.classes_).index(pipeline.predict([pre])[0])])

        js_label, js_conf = score_with_json(t, m)
        ok = sk_label == js_label and abs(sk_conf - js_conf) < 1e-3
        matches += int(ok)
        trimmed = (t[:38] + "..") if len(t) > 40 else t
        print(f"{trimmed:40} | {sk_label:>4} {sk_conf:.3f} | {js_label:>4} {js_conf:.3f} | {'OK' if ok else 'MISS':>6}")

    print()
    print(f"{matches}/{len(TESTS)} match between sklearn pipeline and exported JSON.")
    return 0 if matches == len(TESTS) else 1


if __name__ == "__main__":
    sys.exit(main())

from fastapi import FastAPI
from pydantic import BaseModel
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.naive_bayes import MultinomialNB

app = FastAPI()

# Dummy training (replace with your trained model later)
data = pd.read_csv("SMSSpamCollection", sep="\t", names=["label","message"])
data['label_num'] = data.label.map({'ham': 0, 'spam': 1})

vectorizer = TfidfVectorizer()
X = vectorizer.fit_transform(data['message'])

model = MultinomialNB()
model.fit(X, data['label_num'])

class Message(BaseModel):
    text: str

@app.post("/predict")
def predict(msg: Message):
    vec = vectorizer.transform([msg.text])
    pred = model.predict(vec)[0]

    if pred == 1:
        return {"result": "SCAM"}
    else:
        return {"result": "SAFE"}
"""
AI Model for Scam Detection
TF-IDF Vectorizer + Naive Bayes Classifier
Trained on SMS Spam Collection dataset
"""

import os
import pickle
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.naive_bayes import MultinomialNB
from sklearn.pipeline import Pipeline
from sklearn.model_selection import train_test_split
from sklearn.metrics import classification_report
import re
import nltk
from nltk.corpus import stopwords
from typing import Tuple, Dict, Any

MODEL_PATH = "scam_detection_model.pkl"
DATASET_PATH = "c:/Users/Dell/OneDrive/Documents/scam_detection_system/data/SMSSpamCollection"  # Absolute path to dataset

class ScamDetectionModel:
    """AI Model for detecting scam messages using TF-IDF and Naive Bayes"""

    def __init__(self):
        self.model = None
        self.vectorizer = None
        self.is_trained = False
        self._download_nltk_data()

    def _download_nltk_data(self):
        """Download NLTK stopwords if not already downloaded"""
        try:
            nltk.data.find('corpora/stopwords')
        except LookupError:
            nltk.download('stopwords', quiet=True)

    def preprocess_text(self, text: str) -> str:
        """Preprocess text for better classification"""
        # Convert to lowercase
        text = text.lower()

        # Remove special characters and numbers
        text = re.sub(r'[^a-zA-Z\s]', '', text)

        # Remove stopwords
        stop_words = set(stopwords.words('english'))
        words = text.split()
        words = [word for word in words if word not in stop_words]

        # Remove extra whitespace
        text = ' '.join(words)

        return text.strip()

    def load_dataset(self) -> pd.DataFrame:
        """Load and preprocess the SMS Spam Collection dataset"""
        try:
            # Read the dataset (tab-separated)
            df = pd.read_csv(DATASET_PATH, sep='\t', header=None,
                           names=['label', 'text'])

            # Convert labels: ham -> safe, spam -> scam
            df['label'] = df['label'].map({'ham': 'safe', 'spam': 'scam'})

            # Preprocess text
            df['processed_text'] = df['text'].apply(self.preprocess_text)

            return df

        except FileNotFoundError:
            print(f"Dataset not found at {DATASET_PATH}")
            # Create a small sample dataset for testing
            sample_data = {
                'label': ['safe', 'safe', 'scam', 'scam', 'safe'],
                'text': [
                    'Hello, how are you?',
                    'Meeting at 3 PM tomorrow',
                    'URGENT: Your account has been compromised!',
                    'Win a free iPhone now!',
                    'Thanks for your help'
                ]
            }
            df = pd.DataFrame(sample_data)
            df['processed_text'] = df['text'].apply(self.preprocess_text)
            return df

    def train_model(self) -> Dict[str, Any]:
        """Train the TF-IDF + Naive Bayes model"""
        print("Loading dataset...")
        df = self.load_dataset()

        # Split data
        X_train, X_test, y_train, y_test = train_test_split(
            df['processed_text'], df['label'],
            test_size=0.2, random_state=42, stratify=df['label']
        )

        # Create pipeline
        self.model = Pipeline([
            ('tfidf', TfidfVectorizer(max_features=5000, ngram_range=(1, 2))),
            ('classifier', MultinomialNB())
        ])

        print("Training model...")
        self.model.fit(X_train, y_train)

        # Evaluate
        y_pred = self.model.predict(X_test)
        report = classification_report(y_test, y_pred, output_dict=True)

        self.is_trained = True

        # Save model
        self.save_model()

        return {
            'accuracy': report['accuracy'],
            'precision_safe': report['safe']['precision'],
            'recall_safe': report['safe']['recall'],
            'precision_scam': report['scam']['precision'],
            'recall_scam': report['scam']['recall']
        }

    def predict(self, text: str) -> Tuple[str, float]:
        """Predict classification for a message"""
        if not self.is_trained:
            self.load_model()

        if not self.is_trained:
            raise ValueError("Model not trained and no saved model found")

        # Preprocess text
        processed_text = self.preprocess_text(text)

        # Get prediction and probabilities
        prediction = self.model.predict([processed_text])[0]
        probabilities = self.model.predict_proba([processed_text])[0]

        # Get confidence (probability of predicted class)
        class_index = list(self.model.classes_).index(prediction)
        confidence = probabilities[class_index]

        # Convert to SAFE/SCAM labels
        if prediction == 'scam':
            final_label = 'SCAM'
        else:
            final_label = 'SAFE'

        return final_label, confidence

    def save_model(self):
        """Save trained model to disk"""
        if self.model:
            with open(MODEL_PATH, 'wb') as f:
                pickle.dump(self.model, f)
            print(f"Model saved to {MODEL_PATH}")

    def load_model(self) -> bool:
        """Load trained model from disk"""
        try:
            with open(MODEL_PATH, 'rb') as f:
                self.model = pickle.load(f)
            self.is_trained = True
            print(f"Model loaded from {MODEL_PATH}")
            return True
        except FileNotFoundError:
            print(f"No saved model found at {MODEL_PATH}")
            return False

# Global model instance
scam_model = ScamDetectionModel()

def train_model() -> Dict[str, Any]:
    """Train the AI model and return performance metrics"""
    print("Training new model...")
    metrics = scam_model.train_model()
    print("Model training completed:")
    print(f"Accuracy: {metrics['accuracy']:.3f}")
    print(f"Safe Precision: {metrics['precision_safe']:.3f}")
    print(f"Scam Precision: {metrics['precision_scam']:.3f}")
    return metrics

def predict_message(text: str) -> Tuple[str, float]:
    """Predict if a message is SAFE or SCAM and return probability score"""
    return scam_model.predict(text)

def initialize_model():
    """Initialize the scam detection model (load or train)"""
    if not scam_model.load_model():
        print("No saved model found, training new model...")
        train_model()

def classify_message(text: str) -> Tuple[str, float]:
    """Legacy function for backward compatibility"""
    return scam_model.predict(text)
import pandas as pd
from sklearn.model_selection import train_test_split
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.naive_bayes import MultinomialNB
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score
# Load dataset
data = pd.read_csv("SMSSpamCollection", sep='\t', names=["label","message"])

# Convert labels
data["label"] = data["label"].map({"ham":0,"spam":1})

# Split data
X_train, X_test, y_train, y_test = train_test_split(
    data["message"], data["label"], test_size=0.2
)

# Convert text to numbers
from sklearn.feature_extraction.text import TfidfVectorizer

vectorizer = TfidfVectorizer()
from sklearn.model_selection import train_test_split
from sklearn.feature_extraction.text import CountVectorizer
from sklearn.naive_bayes import MultinomialNB

# Load dataset (make sure file exists)
data = pd.read_csv("SMSSpamCollection", sep="\t", names=["label", "message"])

# Convert labels to numbers
data['label_num'] = data.label.map({'ham': 0, 'spam': 1})

# Split data
X_train, X_test, y_train, y_test = train_test_split(
    data['message'], data['label_num'], test_size=0.2
)

# Convert text to numbers
vectorizer = CountVectorizer()
X_train_vec = vectorizer.fit_transform(X_train)

# Train model
model = MultinomialNB()
model.fit(X_train_vec, y_train)

# --- TEST INPUT ---
def check_message(msg):
    msg_vec = vectorizer.transform([msg])
    prediction = model.predict(msg_vec)[0]

    if prediction == 1:
        print("🚨 SCAM DETECTED!")
        send_alert(msg)
    else:
        print("✅ SAFE MESSAGE")

# --- GUARDIAN ALERT (SIMULATION) ---
def send_alert(msg):
    print("📩 ALERT SENT TO GUARDIAN")
    print("Message:", msg)

# Test messages
print("\n--- Testing ---\n")

check_message("Congratulations! You won ₹50000. Click this link now!")
check_message("Hey bro, let's meet tomorrow.")

X_train_vec = vectorizer.fit_transform(X_train)
X_test_vec = vectorizer.transform(X_test)

# Train model
model = LogisticRegression()
model.fit(X_train_vec, y_train)

# Predict
predictions = model.predict(X_test_vec)

# Accuracy
accuracy = accuracy_score(y_test, predictions)

print("Model Accuracy:", accuracy)

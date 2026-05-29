"""
Seed registry of known-good senders for the top Indian banks, wallets,
delivery services, and government services.

This is intentionally small and curated, not exhaustive. The fusion layer
treats "not in registry" as "unknown" — neutral by itself, suspicious when
combined with financial/urgency language.

Sources of truth (re-validate periodically):
- RBI bank list, TRAI DLT sender-ID published mappings, official .in domains
"""

from __future__ import annotations

# DLT 6-char SMS sender IDs (the part after the operator prefix, e.g. "VM-").
# Keys are uppercase, values are human-readable org names shown to the user.
KNOWN_SMS_SENDER_IDS: dict[str, str] = {
    # SBI
    "SBIBNK": "State Bank of India",
    "SBIINB": "State Bank of India",
    "SBIPSG": "State Bank of India",
    "SBICRD": "SBI Cards",
    "SBIATM": "State Bank of India",
    "SBIOTP": "State Bank of India",
    # HDFC
    "HDFCBK": "HDFC Bank",
    "HDFCBN": "HDFC Bank",
    # ICICI
    "ICICIB": "ICICI Bank",
    "ICICIT": "ICICI Bank",
    # Axis
    "AXISBK": "Axis Bank",
    "AXISBN": "Axis Bank",
    # Kotak
    "KOTAKB": "Kotak Mahindra Bank",
    # Yes Bank
    "YESBNK": "Yes Bank",
    # PNB / Canara / BoB
    "PNBSMS": "Punjab National Bank",
    "CANBNK": "Canara Bank",
    "BOBSMS": "Bank of Baroda",
    "BOIIND": "Bank of India",
    "UNIONB": "Union Bank of India",
    "IDBIBN": "IDBI Bank",
    # IndusInd, RBL, Federal
    "INDUSI": "IndusInd Bank",
    "RBLBNK": "RBL Bank",
    "FEDBNK": "Federal Bank",
    # Wallets / fintech
    "PAYTMB": "Paytm",
    "PAYTMG": "Paytm",
    "PHONPE": "PhonePe",
    "GPAYIN": "Google Pay",
    "AMAZIN": "Amazon",
    "AMZNIN": "Amazon",
    "FLPKRT": "Flipkart",
    "MYNTRA": "Myntra",
    "ZMTORD": "Zomato",
    "SWGGRY": "Swiggy",
    # Telecom
    "AIRTEL": "Airtel",
    "JIOIND": "Jio",
    "VIIN4G": "Vi (Vodafone Idea)",
    # Govt
    "UIDAII": "UIDAI (Aadhaar)",
    "INDPST": "India Post",
    "EPFOHO": "EPFO",
    "ITDEPT": "Income Tax Department",
    "BHRTGS": "Bharat Gas",
    # Logistics
    "BLUDRT": "Blue Dart",
    "DELHIV": "Delhivery",
    "DTDCEX": "DTDC",
}

# Verified email domains for major orgs. Subdomains of these are considered safe.
KNOWN_BANK_DOMAINS: dict[str, str] = {
    "sbi.co.in": "State Bank of India",
    "onlinesbi.sbi": "State Bank of India",
    "sbicard.com": "SBI Cards",
    "hdfcbank.com": "HDFC Bank",
    "hdfcbank.net": "HDFC Bank",
    "icicibank.com": "ICICI Bank",
    "axisbank.com": "Axis Bank",
    "kotak.com": "Kotak Mahindra Bank",
    "yesbank.in": "Yes Bank",
    "pnbindia.in": "Punjab National Bank",
    "canarabank.com": "Canara Bank",
    "bankofbaroda.in": "Bank of Baroda",
    "bankofindia.co.in": "Bank of India",
    "unionbankofindia.co.in": "Union Bank of India",
    "idbibank.co.in": "IDBI Bank",
    "indusind.com": "IndusInd Bank",
    "rblbank.com": "RBL Bank",
    "federalbank.co.in": "Federal Bank",
    "paytm.com": "Paytm",
    "phonepe.com": "PhonePe",
    "amazon.in": "Amazon",
    "amazon.com": "Amazon",
    "flipkart.com": "Flipkart",
    "myntra.com": "Myntra",
    "zomato.com": "Zomato",
    "swiggy.in": "Swiggy",
    "airtel.in": "Airtel",
    "airtel.com": "Airtel",
    "jio.com": "Jio",
    "uidai.gov.in": "UIDAI (Aadhaar)",
    "indiapost.gov.in": "India Post",
    "epfindia.gov.in": "EPFO",
    "incometax.gov.in": "Income Tax Department",
    "bluedart.com": "Blue Dart",
    "delhivery.com": "Delhivery",
    "dtdc.com": "DTDC",
}

# Webmail providers — legitimate for personal use, but suspicious when
# the local-part claims to represent a bank or major org.
FREE_EMAIL_DOMAINS: frozenset[str] = frozenset({
    "gmail.com", "googlemail.com",
    "yahoo.com", "yahoo.co.in", "yahoo.in",
    "outlook.com", "hotmail.com", "live.com", "msn.com",
    "rediffmail.com", "rediff.com",
    "proton.me", "protonmail.com",
    "aol.com", "icloud.com",
    "yandex.com", "yandex.ru",
    "mail.com", "zoho.com", "zohomail.com",
    "fastmail.com", "tutanota.com",
})

# Words in the local-part of a freemail address that suggest impersonation.
IMPERSONATION_KEYWORDS: frozenset[str] = frozenset({
    "sbi", "hdfc", "icici", "axis", "kotak", "yes", "pnb", "canara", "baroda",
    "bob", "boi", "union", "idbi", "indusind", "rbl", "federal",
    "paytm", "phonepe", "gpay", "googlepay",
    "amazon", "amzn", "flipkart", "myntra", "zomato", "swiggy",
    "uidai", "aadhaar", "aadhar", "epfo", "incometax", "indiapost",
    "airtel", "jio", "vodafone",
    "bank", "card", "credit", "debit", "loan", "support", "kyc", "alert",
})

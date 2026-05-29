"""
Homoglyph / lookalike detection.

Two-step compare:
  1. Map each character to a canonical bucket (e.g. "0", "O", "Q" -> "0").
     This lets "SB1BNK" match "SBIBNK" after canonicalization.
  2. Compare canonical forms with Levenshtein distance. Distance 1-2 against a
     known-good ID/domain is a strong lookalike signal.
"""

from __future__ import annotations

# Each tuple is a "confusion class" — characters that look alike and
# get folded to the class's first element.
_CONFUSION_CLASSES: tuple[tuple[str, ...], ...] = (
    ("0", "O", "o", "Q", "D", "Ο", "О", "о"),
    ("1", "l", "I", "i", "|", "Ι", "І", "ı"),
    ("5", "S", "s", "$", "Ѕ"),
    ("8", "B", "В", "ß"),
    ("2", "Z", "z"),
    ("6", "G"),
    ("a", "А", "а", "@"),
    ("e", "Е", "е", "3"),
    ("c", "С", "с"),
    ("p", "Р", "р"),
    ("x", "Х", "х"),
    ("y", "У", "у"),
    ("k", "К", "к"),
    ("h", "Н", "н"),
    ("m", "М", "м"),
    ("t", "Т", "т"),
    ("n", "и", "Й"),
    ("r", "г"),
    ("u", "ц"),
)

_CANONICAL_MAP: dict[str, str] = {}
for cls in _CONFUSION_CLASSES:
    canonical = cls[0]
    for ch in cls:
        _CANONICAL_MAP[ch] = canonical
        _CANONICAL_MAP[ch.upper()] = canonical.upper()
        _CANONICAL_MAP[ch.lower()] = canonical.lower()


def canonicalize(s: str) -> str:
    """Map confusable characters to a canonical form for comparison."""
    return "".join(_CANONICAL_MAP.get(ch, ch) for ch in s).lower()


def levenshtein(a: str, b: str) -> int:
    """Standard Wagner-Fischer edit distance. Small strings — O(len(a)*len(b))."""
    if a == b:
        return 0
    if not a:
        return len(b)
    if not b:
        return len(a)
    prev = list(range(len(b) + 1))
    for i, ca in enumerate(a, start=1):
        curr = [i] + [0] * len(b)
        for j, cb in enumerate(b, start=1):
            cost = 0 if ca == cb else 1
            curr[j] = min(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
        prev = curr
    return prev[-1]


def find_lookalike(
    candidate: str,
    known_goods: dict[str, str],
    max_distance: int = 2,
) -> tuple[str, str, int] | None:
    """
    Compare `candidate` against every key in `known_goods` after canonicalization.

    Returns (matched_key, matched_org, distance) for the best canonical match
    within `max_distance`, or None if no match.

    Callers must have already verified `candidate` is NOT a raw exact registry
    hit before invoking this — so a distance of 0 here means a perfect homoglyph
    attack (e.g. "5BIBNK" canonicalizes identically to "SBIBNK") and IS a lookalike.
    """
    canon_candidate = canonicalize(candidate)
    best: tuple[str, str, int] | None = None
    for key, org in known_goods.items():
        canon_key = canonicalize(key)
        d = levenshtein(canon_candidate, canon_key)
        if d <= max_distance and (best is None or d < best[2]):
            best = (key, org, d)
    return best

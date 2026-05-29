"""
Normalize and parse URLs the user pasted. Tolerates real-world messiness:
missing scheme, trailing punctuation, surrounding whitespace, "go here ->URL".
"""

from __future__ import annotations

import re
from dataclasses import dataclass
from urllib.parse import urlparse

_URL_RE = re.compile(
    r"\b((?:https?://)?(?:[\w-]+\.)+[a-zA-Z]{2,}(?:/[\w\-./?%&=+#~:!,]*)?)",
    re.IGNORECASE,
)


_HOST_RE = re.compile(r"^[a-zA-Z0-9.\-]+$")


@dataclass(frozen=True)
class ParsedUrl:
    raw: str
    normalized: str        # always has a scheme
    scheme: str            # "http" | "https"
    scheme_explicit: bool  # was the scheme in the user's input?
    host: str              # lowercased host
    path: str
    query: str
    is_ip_literal: bool


def extract_first_url(text: str) -> str | None:
    """Return the first URL-shaped substring in `text`, or None."""
    m = _URL_RE.search(text or "")
    if not m:
        return None
    return m.group(1).rstrip(".,;:!?)\"'")


def parse_url(raw: str | None) -> ParsedUrl | None:
    if not raw or not raw.strip():
        return None
    s = raw.strip().rstrip(".,;:!?)\"'")
    scheme_explicit = "://" in s
    normalized = s if scheme_explicit else "http://" + s
    parsed = urlparse(normalized)
    host = (parsed.hostname or "").lower()
    # Validate host shape: must look like a domain (no spaces, has at least one dot, real TLD).
    if not host or not _HOST_RE.match(host) or "." not in host:
        return None
    tld = host.rsplit(".", 1)[-1]
    if not tld.isalpha() or len(tld) < 2:
        # IP literal is OK (we report it as dangerous separately).
        if not _looks_like_ip(host):
            return None
    return ParsedUrl(
        raw=raw,
        normalized=normalized,
        scheme=parsed.scheme.lower() or "http",
        scheme_explicit=scheme_explicit,
        host=host,
        path=parsed.path or "",
        query=parsed.query or "",
        is_ip_literal=_looks_like_ip(host),
    )


def _looks_like_ip(host: str) -> bool:
    # IPv4 only — IPv6 in URLs uses bracket form and is rare in scam links.
    if host.count(".") != 3:
        return False
    return all(p.isdigit() and 0 <= int(p) <= 255 for p in host.split("."))

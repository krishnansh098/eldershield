"""
LLM provider abstraction.

Concrete implementations:
- NullProvider: no LLM — returns empty reasoning. Used when no API key is configured.
- GeminiProvider: Google Gemini.
- OpenAIProvider: OpenAI Chat Completions.

Selection is driven by `Settings.llm_provider`. The router never imports a concrete
provider — it uses `get_llm_provider()` so swapping is a config change, not code.
"""

from __future__ import annotations

import abc
import json
import logging
from dataclasses import dataclass, field
from typing import Any

from ...core.config import Settings, get_settings
from .prompts import SYSTEM_PROMPT, USER_PROMPT_TEMPLATE

logger = logging.getLogger(__name__)


@dataclass
class LlmReasoning:
    reasons: list[str] = field(default_factory=list)
    safe_action: str = ""
    manipulation_detected: bool = False


class LlmProvider(abc.ABC):
    """Stable interface that the reasoner depends on."""

    @abc.abstractmethod
    async def explain(
        self,
        redacted_text: str,
        classification: str,
        confidence: float,
    ) -> LlmReasoning: ...


class NullProvider(LlmProvider):
    """No-op fallback. Used when no LLM API key is configured."""

    async def explain(
        self,
        redacted_text: str,
        classification: str,
        confidence: float,
    ) -> LlmReasoning:
        # Deterministic, jargon-free defaults so the app still ships sensible copy.
        if classification == "SCAM":
            return LlmReasoning(
                reasons=["This message has features common to scams. Treat it with caution."],
                safe_action="Do not click any links and do not reply. Delete the message.",
                manipulation_detected=False,
            )
        if classification == "SUSPICIOUS":
            return LlmReasoning(
                reasons=["Some parts of this message look unusual."],
                safe_action="If unsure, contact the sender through a number you already trust — not the one in the message.",
                manipulation_detected=False,
            )
        return LlmReasoning(
            reasons=[],
            safe_action="This looks like a normal message. No action needed.",
            manipulation_detected=False,
        )


def _parse_llm_json(raw: str) -> LlmReasoning:
    """Tolerate models that wrap JSON in markdown fences or extra prose."""
    cleaned = raw.strip()
    if cleaned.startswith("```"):
        # Strip ```json fences
        cleaned = cleaned.split("```", 2)
        cleaned = cleaned[1] if len(cleaned) > 1 else ""
        cleaned = cleaned.split("\n", 1)[-1] if cleaned.startswith("json") else cleaned
        cleaned = cleaned.strip().rstrip("`").strip()
    try:
        payload: dict[str, Any] = json.loads(cleaned)
    except json.JSONDecodeError:
        logger.warning("LLM returned non-JSON; falling back to empty reasoning")
        return LlmReasoning()
    reasons = payload.get("reasons") or []
    if not isinstance(reasons, list):
        reasons = []
    reasons = [str(r).strip() for r in reasons if str(r).strip()][:4]
    safe_action = str(payload.get("safe_action", "")).strip()
    manipulation = bool(payload.get("manipulation_detected", False))
    return LlmReasoning(reasons=reasons, safe_action=safe_action, manipulation_detected=manipulation)


class GeminiProvider(LlmProvider):
    """Google Gemini implementation. Requires `google-generativeai` and an API key."""

    def __init__(self, api_key: str, model: str, timeout: float):
        # Lazy import so a missing dep doesn't break startup when this provider isn't used.
        import google.generativeai as genai  # type: ignore

        genai.configure(api_key=api_key)
        self._client = genai
        self._model_name = model
        self._timeout = timeout

    async def explain(
        self,
        redacted_text: str,
        classification: str,
        confidence: float,
    ) -> LlmReasoning:
        model = self._client.GenerativeModel(
            model_name=self._model_name,
            system_instruction=SYSTEM_PROMPT,
        )
        prompt = USER_PROMPT_TEMPLATE.format(
            classification=classification,
            confidence=confidence,
            redacted_text=redacted_text,
        )
        try:
            # google-generativeai is sync; offload to thread.
            import asyncio
            response = await asyncio.wait_for(
                asyncio.to_thread(
                    model.generate_content,
                    prompt,
                    generation_config={"response_mime_type": "application/json"},
                ),
                timeout=self._timeout,
            )
            return _parse_llm_json(response.text or "")
        except Exception:  # noqa: BLE001 — bubble up sanitized fallback to caller
            logger.exception("Gemini call failed")
            return LlmReasoning()


class OpenAIProvider(LlmProvider):
    """OpenAI Chat Completions implementation. Requires `openai` SDK."""

    def __init__(self, api_key: str, model: str, timeout: float):
        from openai import AsyncOpenAI  # type: ignore

        self._client = AsyncOpenAI(api_key=api_key, timeout=timeout)
        self._model = model

    async def explain(
        self,
        redacted_text: str,
        classification: str,
        confidence: float,
    ) -> LlmReasoning:
        prompt = USER_PROMPT_TEMPLATE.format(
            classification=classification,
            confidence=confidence,
            redacted_text=redacted_text,
        )
        try:
            response = await self._client.chat.completions.create(
                model=self._model,
                response_format={"type": "json_object"},
                messages=[
                    {"role": "system", "content": SYSTEM_PROMPT},
                    {"role": "user", "content": prompt},
                ],
            )
            content = response.choices[0].message.content or ""
            return _parse_llm_json(content)
        except Exception:  # noqa: BLE001
            logger.exception("OpenAI call failed")
            return LlmReasoning()


def get_llm_provider(settings: Settings | None = None) -> LlmProvider:
    s = settings or get_settings()
    if s.llm_provider == "gemini" and s.gemini_api_key:
        try:
            return GeminiProvider(s.gemini_api_key, s.gemini_model, s.llm_timeout_seconds)
        except ImportError:
            logger.warning("google-generativeai not installed; falling back to NullProvider")
    if s.llm_provider == "openai" and s.openai_api_key:
        try:
            return OpenAIProvider(s.openai_api_key, s.openai_model, s.llm_timeout_seconds)
        except ImportError:
            logger.warning("openai not installed; falling back to NullProvider")
    return NullProvider()

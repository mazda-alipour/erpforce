"""LLM client for the OpenAI-compatible chat completions endpoint configured via AI_BASE_URL/AI_API_KEY."""
import httpx


class LlmError(Exception):
    pass


class LlmClient:
    def __init__(self, base_url: str | None, api_key: str | None, model: str | None):
        self._base_url = base_url
        self._api_key = api_key
        self._model = model

    @property
    def configured(self) -> bool:
        return bool(self._base_url and self._api_key and self._model)

    def chat(self, messages: list[dict], tools: list[dict] | None = None, temperature: float = 0.2) -> dict:
        if not self.configured:
            raise LlmError("AI_BASE_URL, AI_API_KEY and AI_MODEL must be configured in .env for agents")
        headers = {"Authorization": f"Bearer {self._api_key}"}
        body: dict = {"model": self._model, "messages": messages, "temperature": temperature}
        if tools:
            body["tools"] = [{"type": "function", "function": spec} for spec in tools]
        response = httpx.post(
            self._base_url.rstrip("/") + "/chat/completions",
            headers=headers,
            json=body,
            timeout=60.0,
        )
        if response.status_code != 200:
            raise LlmError(f"LLM API returned {response.status_code}: {response.text[:200]}")
        data = response.json()
        try:
            message = data["choices"][0]["message"]
            usage = data.get("usage", {})
            return {
                "message": message,
                "prompt_tokens": usage.get("prompt_tokens", 0),
                "completion_tokens": usage.get("completion_tokens", 0),
            }
        except (KeyError, IndexError) as exc:
            raise LlmError(f"unexpected LLM response shape: {data}") from exc

    def simple_completion(self, system: str, user: str) -> tuple[str, int, int]:
        result = self.chat(
            [{"role": "system", "content": system}, {"role": "user", "content": user}],
            tools=None,
        )
        content = result["message"].get("content") or ""
        return content, result["prompt_tokens"], result["completion_tokens"]

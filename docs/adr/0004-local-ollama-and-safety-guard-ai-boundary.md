# ADR-0004: Local Ollama Inference Behind Backend SafetyGuard

- **Status:** Accepted
- **Date:** 2026-12-30

## Context
Healthcare-related AI conversations and medical report summaries carry privacy risks if patient data is sent to external third-party APIs, as well as clinical safety risks if harmful requests or ungrounded outputs are returned directly.

## Decision
- Route all LLM calls exclusively through `medassist-backend` (`AIService` / `OllamaClient`) to a self-hosted **Ollama** runtime (`llama3.2` default) on an internal network.
- Pass all requests and model responses through `SafetyGuard` to block harmful prompts, enforce non-diagnostic disclaimers, and degrade gracefully to `UNAVAILABLE` / fallback statuses on timeouts or outages.

## Alternatives Considered
- **Direct browser-to-LLM calls:** Rejected because it would expose API keys, bypass `SafetyGuard`, and break audit logging.

## Consequences
- **Positive:** Patient data stays within operator-controlled infrastructure; uniform safety filtering and timeout/error handling.
- **Tradeoffs:** Requires operator-managed compute (CPU/GPU) for Ollama inference latency.

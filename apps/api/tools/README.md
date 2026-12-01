# API Tools

## Overview
Manual live evaluation scripts for the RAG retrieval pipeline and the grounded AI coach, plus the offline synthetic fitness / ML telemetry toolkit. These scripts are never executed by `pytest`.

## Interface
- `evaluate_live_coach.py`: `SYNTHETIC_SCENARIOS`, `run_synthetic_scenarios(session, embedding_provider, llm_provider)`, `run_real_dev_user_case(session, embedding_provider, llm_provider)`, `main()`
- `evaluate_retrieval.py`: `main()`
- `./synthetic_fitness/README.md`: Offline synthetic dataset simulator, 21-feature ML pipeline, target design, XGBoost experiment, and `userdailyactivity` telemetry exporter.

## Invariants
- `[evaluate_live_coach.py:main]`, `[evaluate_retrieval.py:main]` Strictly read-only against the database; neither script persists rows or prints API keys, database URLs, or raw prompts.
- `[evaluate_live_coach.py:run_synthetic_scenarios]` Synthetic `FitnessContext` scenarios are constructed in memory only and explicitly labeled as non-real user data; `run_real_dev_user_case` queries `DEV_USER_ID` through `generate_coaching`.
- `[evaluate_retrieval.py:main]` Evaluates `EVALUATION_QUERIES` and `OFF_TOPIC_PROBE_QUERIES` via `run_retrieval_evaluation` using real Gemini embeddings (`get_embedding_provider()`).

## Side Effects
- `[evaluate_live_coach.py:main]` Opens a read-only `Session(engine)` and makes 2 Gemini embedding batch calls + 6 LLM calls (1 LLM call if `--real-only` is passed).
- `[evaluate_retrieval.py:main]` Opens a read-only `Session(engine)` and makes batched Gemini embedding calls against `GEMINI_API_KEY`.

## Verification
- Run: `pytest` (from `apps/api`)

# RAG Knowledge Base

## Overview
Curated fitness knowledge base and semantic retrieval module (Phases 4C.1, 4C.2, 4C.3A, and M11 / F-18). Provides deterministic paragraph-first chunking, a vendor-neutral `EmbeddingProvider` protocol backed by Google Gemini `batchEmbedContents`, pgvector-compatible SQLModel persistence (`RagDocument`, `RagChunk`), cosine similarity retrieval with a minimum-similarity threshold, a curated WHO/CDC corpus + CLI ingestion script, and retrieval quality evaluation.

> **What does NOT exist here:** the LLM or coaching output — that lives in [`../coach/README.md`](../coach/README.md). No coaching text is generated or faked anywhere in this module.

## Interface
- `constants.py`: `EMBEDDING_DIMENSION` (`1536`), `CHUNK_SIZE` (`1200`), `CHUNK_OVERLAP` (`150`)
- `models.py`: `JSONType`, `EmbeddingType`, `RagDocument`, `RagChunk`
- `chunking.py`: `chunk_text(content, chunk_size=CHUNK_SIZE, overlap=CHUNK_OVERLAP)`
- `providers.py`: `GEMINI_API_BASE`, `EmbeddingProvider` (Protocol), `EmbeddingProviderError`, `EmbeddingProviderTimeout`, `EmbeddingProviderNotConfigured`, `GeminiEmbeddingProvider`, `get_embedding_provider()`
- `corpus.py`: `CorpusDocument`, `CORPUS` (6 curated WHO/CDC documents)
- `ingestion.py`: `main(argv=None)` (`python -m app.modules.rag.ingestion [--database-url URL] [--dry-run]`)
- `evaluation.py`: `CORPUS_TITLES`, `EvaluationQuery`, `EVALUATION_QUERIES`, `OFF_TOPIC_PROBE_QUERIES`, `QueryResult`, `EvaluationReport`, `recall_at_k(expected, retrieved)`, `validate_queries(queries, *, require_corpus_titles=True)`, `run_retrieval_evaluation(db, *, provider, top_k=4, min_similarity=None, queries=None)`
- `schemas.py`: `RetrievalRequest`, `RetrievedChunk`, `RetrievalResponse`, `DocumentInfo`, `IngestionRequest`
- `service.py`: `MAX_TOP_K` (`100`), `ingest_document(db, *, title, source, content, provider, source_url=None, document_metadata=None, chunk_size=CHUNK_SIZE, overlap=CHUNK_OVERLAP)`, `list_documents(db)`, `get_document_info(db, document_id)`, `retrieve_chunks(db, *, query_embedding, top_k=5, source=None, metadata_filters=None, min_similarity=None)`, `retrieve_chunks_for_text(db, *, query_text, provider, top_k=5, source=None, metadata_filters=None, min_similarity=None)`
- `router.py`: `router` (`POST /api/v1/rag/retrieve`, `GET /api/v1/rag/documents`, `POST /api/v1/rag/documents`)

## Invariants
- `[constants.py:EMBEDDING_DIMENSION]` Frozen at `1536` to match Alembic migration `0003`; both `GeminiEmbeddingProvider` (`outputDimensionality=1536`) and `retrieve_chunks` / `ingest_document` validate vector width and finiteness at runtime.
- `[chunking.py:chunk_text]` Pure, deterministic, order-preserving paragraph-first chunking (`chunk_size >= 1`, `0 <= overlap < chunk_size`); identical input always produces identical `chunk_index` values.
- `[service.py:ingest_document]` Idempotent on `(source, title)`: re-ingesting replaces the document's content, metadata, and all `RagChunk` rows (`UniqueConstraint("document_id", "chunk_index")`).
- `[service.py:retrieve_chunks]` Applies `min_similarity` (in `[-1.0, 1.0]`) before `top_k` truncation (`1 <= top_k <= 100`), using pgvector `<=>` SQL on PostgreSQL and pure-Python cosine similarity on SQLite.
- `[providers.py:GeminiEmbeddingProvider]` Sends `GEMINI_API_KEY` only in the `x-goog-api-key` header and never includes credentials in exceptions or logs; raises `EmbeddingProviderNotConfigured` when unset.
- `[router.py:ingest_document_endpoint]` Restricted to administrators via `Depends(require_admin)` (HTTP `403` if not in `ADMIN_USER_IDS`), mapping provider errors to HTTP `503`/`504`/`502` and validation errors to `422`.
- `[evaluation.py:validate_queries]` Asserted at module import time on `EVALUATION_QUERIES` so all expected document titles exist in `CORPUS_TITLES`.

## Side Effects
- `[service.py:ingest_document]` Upserts `RagDocument` rows, deletes/inserts `RagChunk` rows, and commits to the database.
- `[providers.py:GeminiEmbeddingProvider._post]` Performs synchronous `httpx.post` calls to Gemini `batchEmbedContents`.
- `[ingestion.py:main]` Opens a SQLAlchemy engine against `--database-url` or `settings.database_url`, ingests `CORPUS` via Gemini embeddings, and prints progress to stdout/stderr.

## Verification
- Run: `pytest` (from `apps/api`)

---

## Developer Notes & Calibration History

### Architecture
```text
curated knowledge documents (corpus.py; ingestion via CLI or admin API)
        │
        ▼
   chunking.chunk_text          deterministic, paragraph-first
        ▼
   GeminiEmbeddingProvider      REAL provider (4C.2); injectable via EmbeddingProvider
        ▼
   ragdocument + ragchunk       PostgreSQL + pgvector (migration 0003)
        ▼
   service.retrieve_chunks      pgvector <=> on PostgreSQL; pure-Python cosine on SQLite
```

### Retrieval quality evaluation (Phase 4C.3A, 2026-09-06)
- Live run (`gemini-embedding-001` @ 1536 dims, `tools/evaluate_retrieval.py`) against the 6-document corpus yielded **mean Recall@4 = 1.00, hit rate = 1.00 (10/10 queries)** with on-topic similarities `0.60–0.77` and off-topic probes `0.43–0.46`.
- `RAG_SIMILARITY_THRESHOLD` was calibrated from `0.30` to `0.50` to sit mid-band between off-topic and on-topic similarities.
- Note: this is a developer-written 10-query sanity evaluation against a 6-document corpus, not a population-level benchmark; re-run `tools/evaluate_retrieval.py` after any corpus or embedding model change.

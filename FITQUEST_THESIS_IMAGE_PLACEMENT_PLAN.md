# FitQuest Thesis Figure and Image Placement Plan

## Scope and evidence rule

This plan audits the figures already embedded in `FITQUEST_THESIS_REVISED.docx`, the figures and placeholders in `paper/FitQuest_Final_Paper.docx` and its source set, dated Android evidence screenshots, project architecture material, machine-learning outputs, and marketplace assets. The revised thesis remains the placement authority because its headings, paragraphs, captions, and 17 embedded figures were inspected directly.

The figure numbers below preserve the thesis's chapter-based sequence rather than replacing it with a document-wide sequence. Existing source images are not overwritten. A figure is recommended only when it represents verified implementation or clearly labelled conceptual, synthetic, historical, or proposed material.

## A. Figure Inventory

| Figure Number | Proposed Figure Name | Accurate Figure Caption | Chapter | Section/Subsection | Exact insertion location | Image source filename | Source path | Exists? | Status | Priority | Reason for inclusion |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Fig. 1.1 | Fitness-to-coaching concept | Conceptual relationship between walking, H3 territory, game progress, and coaching | 1 | 1.6.2 System Scope | After the paragraph defining the implemented core and before the scope discussion moves to exclusions | `image1.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image1.png` | Yes, embedded | Existing | Must Have | Summarizes the thesis mechanism without claiming health efficacy. |
| Fig. 3.1 | Core system boundary | Implemented FitQuest core system boundary | 3 | 3.2 Implemented System Overview | After the paragraph that identifies Android, FastAPI, PostgreSQL/Supabase, and external AI-provider boundaries | `image2.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image2.png` | Yes, embedded | Existing | Must Have | Establishes the as-built boundary and keeps the marketplace outside the core. |
| Fig. 3.2 | Android structure | Android application component structure | 3 | 3.3.1 Application and Dependency Architecture | After the paragraph introducing presentation, dependency injection, persistence, sensor, network, map, WebSocket, and TTS components | `image3.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image3.png` | Yes, embedded | Existing | Must Have | Explains the mobile architecture more clearly than a component list. |
| Fig. 3.3 | Account-scoped identity flow | Account-scoped authentication and local-data flow | 3 | 3.3.3 Backend Identity and Local Account Scope | After the paragraph describing Supabase session identity, backend UUID mapping, and account-scoped Room data | `image4.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image4.png` | Yes, embedded | Existing | Must Have | Shows the identity boundary and local account isolation. |
| Fig. 3.4 | Run recovery states | Run lifecycle and process-death recovery states | 3 | 3.3.4 Run Lifecycle and Sensors | After the paragraph explaining active/paused/checkpointed/recovered/completed states and the recovery limitation | `image5.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image5.png` | Yes, embedded | Existing | Must Have | Makes recovery behavior and its limitation inspectable. |
| Fig. 3.5 | H3 territory model | Illustrative H3 resolution-10 territory representation | 3 | 3.3.5 Step-to-H3 Accounting | After the paragraph defining H3 resolution 10 and the session-step accounting invariant | `image6.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image6.png` | Yes, embedded | Existing | Must Have | Shows spatial quantization without exposing a private route or implying anonymity. |
| Fig. 3.6 | Local-first replay | Local-first run completion and exact-payload replay sequence | 3 | 3.3.6 Local-First Completion and Foreground Replay | After the save-before-send and exact outbound-payload persistence paragraph | `image7.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image7.png` | Yes, embedded | Existing | Must Have | Captures stable `run_id`, Room persistence, replay ledger, and XP reconciliation. |
| Fig. 3.7 | Backend structure | FastAPI module and persistence structure | 3 | 3.4.1 API and Database Structure | After the paragraph introducing API/WebSocket routing, domain modules, SQLModel/SQLAlchemy, PostgreSQL, and pgvector | `image8.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image8.png` | Yes, embedded | Existing | Must Have | Correctly depicts one modular backend rather than unimplemented microservices. |
| Fig. 3.8 | Territory rules | Territory transition decision logic | 3 | 3.4.2 Run Synchronization and Territory Rules | Immediately after the territory-rule explanation or Table 3.1 discussion | `image9.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image9.png` | Yes, embedded | Existing | Must Have | Visualizes capture, reinforce, steal, defense-holds, and XP outcomes. |
| Fig. 3.9 | Recommendation priority | Deterministic recommendation priority | 3 | 3.5.1 Recommendation Rules | After the paragraph listing the five deterministic branches in priority order | `image10.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image10.png` | Yes, embedded | Existing | Must Have | Shows that rules select the goal before the LLM explains it. |
| Fig. 3.10 | RAG coaching path | Retrieval-augmented coaching pipeline | 3 | 3.5.2 Retrieval-Augmented Explanation | After the paragraph defining 1,536-dimensional embedding, pgvector/HNSW retrieval, top-k 4, and threshold 0.50 | `image11.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image11.png` | Yes, embedded | Existing | Must Have | Accurately represents the implemented deterministic-plus-RAG pipeline. |
| Fig. 3.11 | Live coaching path | Trigger-to-WebSocket-to-TTS live coaching path | 3 | 3.6 Trigger and Push Pipeline | After the paragraph describing trigger coalescing, generation, authenticated socket delivery, live store, and native TTS | `image12.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image12.png` | Yes, embedded | Existing | Must Have | Shows the implemented push path while preserving process-local durability limits. |
| Fig. 3.12 | Bounded marketplace | Bounded NFT marketplace subsystem | 3 | 3.8 Bounded NFT Marketplace Subsystem | After the paragraph distinguishing marketplace source from the Android/FastAPI core | `image13.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image13.png` | Yes, embedded | Existing | Must Have | Prevents marketplace design intent from being mistaken for core integration. |
| Fig. 4.1 | Evidence classification | Evidence-classification method | 4 | 4.2 Evidence Sources and Precedence | After the paragraph describing source precedence and before detailed requirement/architecture methods | `image14.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image14.png` | Yes, embedded | Existing | Recommended | Explains how claims were included, qualified, or excluded. |
| Fig. 4.2 | Synthetic ML method | Synthetic-data and XGBoost evaluation workflow | 4 | 4.11.4 Metrics | After the metric definitions and before verification-method discussion | `image15.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image15.png` | Yes, embedded | Existing | Must Have | Shows temporal split, embargo, validation-only threshold selection, and untouched testing. |
| Fig. 5.2 | Metric comparison | Synthetic XGBoost 3.2.0 validation and test metric comparison | 5 | 5.5.2 Metrics | Immediately after Table 5.2 and its interpretation paragraph | `image16.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image16.png` | Yes, embedded | Existing | Must Have | Visualizes verified synthetic/version-specific metrics with a zero baseline. |
| Fig. 5.3 | Selected feature gains | Selected gain-based XGBoost 3.2.0 feature importance | 5 | 5.5.2 Metrics | After Fig. 5.2 and the paragraph limiting interpretation to preserved values | `image17.png` inside revised DOCX | `FITQUEST_THESIS_REVISED.docx!/word/media/image17.png` | Yes, embedded | Existing | Recommended | Shows only the two verified selected gain values without implying a full distribution. |
| Fig. E.1 | Post-run device evidence | Dated device evidence of a completed run and synchronization result | Appendix E | Dated Verification Records | After the dated run-completion verification record, only if the department requests screenshots | `c1_finish_dialog.png` | `docs/docs/ui/evidence-4d0/c1_finish_dialog.png` | Yes | Existing; redaction required | Optional | Strongest authentic UI screenshot for run completion; must be labelled historical. |
| Fig. E.2 | Coaching degradation | Dated device evidence of graceful AI-coaching failure handling | Appendix E | Dated Verification Records | After the paragraph describing failure handling without fabricated fallback content | `test2-failure.png` | `docs/docs/ui/evidence-4c3b/test2-failure.png` | Yes | Existing; redaction required | Optional | Demonstrates terminal error/retry behavior rather than a permanent spinner or fake advice. |
| Fig. E.3 | Live coaching display | Dated device evidence of a pushed live-coaching message | Appendix E | Dated Verification Records | After the WebSocket delivery verification record | `home_live_push.png` | `docs/docs/ui/evidence-m83b/home_live_push.png` | Yes | Existing; redaction required | Optional | Supports the historical live-push record without claiming current service health. |
| Fig. E.4 | Shared TTS/UI message | Dated device evidence of the live-coaching card used by native text-to-speech | Appendix E | Dated Verification Records | After the TTS framework-level verification record | `m84-tts-live-card.png` | `docs/docs/ui/evidence-m84/m84-tts-live-card.png` | Yes | Existing; redaction required | Optional | Correlates displayed and spoken text; screenshot alone does not prove audible volume. |

## B. Figure-by-Figure Requirements

### Fig. 1.1 — Conceptual relationship between walking, H3 territory, game progress, and coaching

- **Must show:** physical walking/steps, H3 territory attribution, game-state/progression update, and coaching feedback as a bounded conceptual loop.
- **Required labels:** walking/steps, H3 resolution-10 territory, capture/defense/XP, coaching.
- **Must not show:** clinical outcomes, guaranteed motivation, blockchain, Kafka, Redis, or unverified deployment services.
- **Evidence:** thesis scope and audited core behavior.
- **Dimensions:** landscape, approximately 1.9:1; current 1800×930 is suitable.
- **Caption:** “Fig. 1.1: Conceptual relationship between walking, H3 territory, game progress, and coaching.”
- **Disposition:** reuse directly; retain conceptual wording.

### Fig. 3.1 — Implemented FitQuest core system boundary

- **Must show:** Android app; FastAPI modular backend; PostgreSQL/Supabase; external map/auth/AI provider boundaries; bounded marketplace outside the core.
- **Required labels:** account-scoped Android client, REST/WebSocket, FastAPI, SQLModel/SQLAlchemy, PostgreSQL/pgvector where appropriate, Supabase Auth/JWKS, external AI provider.
- **Must not show:** Kafka, Redis in the principal core, independent deployed microservices, H3 resolution 9, or an implemented marketplace bridge.
- **Evidence:** audited baseline source, architecture records, and explicit marketplace boundary.
- **Dimensions:** landscape, approximately 1.9:1; current 1800×930 is suitable.
- **Caption:** “Fig. 3.1: Implemented FitQuest core system boundary.”
- **Disposition:** reuse directly; this supersedes the paper architecture raster.

### Fig. 3.2 — Android application component structure

- **Must show:** Compose/Voyager/Orbit presentation, Koin dependency injection, Room v6, authentication/session, sensors/capture, HTTP, maps, WebSocket, and native TTS.
- **Must not show:** obsolete dev simulators as active architecture, fake local leaderboard authority, or unimplemented cloud components.
- **Evidence:** Android source and audited dependency structure.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.2: Android application component structure.”
- **Disposition:** reuse directly.

### Fig. 3.3 — Account-scoped authentication and local-data flow

- **Must show:** Supabase sign-in/session; encrypted token storage; bearer token; ES256/JWKS validation; internal user UUID; account-scoped Room data and transition cleanup.
- **Must not show:** authentication as proof of physical movement, service-role credentials on-device, or shared unscoped rows.
- **Evidence:** authentication, backend identity, and Room v6 source.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.3: Account-scoped authentication and local-data flow.”
- **Disposition:** reuse directly.

### Fig. 3.4 — Run lifecycle and process-death recovery states

- **Must show:** standby, active, paused, checkpoint, recovered, finished, saved, and synchronized states.
- **Must label:** foreground service/checkpoint behavior and the pre-first-GPS pending-step limitation.
- **Must not show:** guaranteed durable background synchronization or lossless recovery before first GPS attribution.
- **Evidence:** run service, ledger/checkpoint, and recovery source/tests.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.4: Run lifecycle and process-death recovery states.”
- **Disposition:** reuse; verify small limitation text at print size.

### Fig. 3.5 — Illustrative H3 resolution-10 territory representation

- **Must show:** adjacent H3 cells at resolution 10 and step attribution to cells.
- **Must not show:** exact private route coordinates, fixed-radius circles, H3 resolution 9, anonymity, or differential privacy.
- **Evidence:** H3 indexer configuration and thesis privacy qualification.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.5: Illustrative H3 resolution-10 territory representation.”
- **Disposition:** reuse directly.

### Fig. 3.6 — Local-first run completion and exact-payload replay sequence

- **Must show:** finish event, Room save, exact outbound JSON, stable `run_id`, oldest-first foreground replay, backend replay ledger, server XP response, and local reconciliation.
- **Must not show:** fire-and-forget upload, reconstructed payloads, or durable OS background sync.
- **Evidence:** Room v6/run-session ledger and run-sync implementation.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.6: Local-first run completion and exact-payload replay sequence.”
- **Disposition:** reuse directly.

### Fig. 3.7 — FastAPI module and persistence structure

- **Must show:** API/WebSocket routing; user, run, map, quest/achievement, coach/RAG modules; SQLModel/SQLAlchemy; PostgreSQL and pgvector.
- **Must not show:** separate independently deployed microservices, MongoDB, Kafka, or Redis as principal persistence.
- **Evidence:** backend package/module topology and migrations.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.7: FastAPI module and persistence structure.”
- **Disposition:** reuse directly.

### Fig. 3.8 — Territory transition decision logic

- **Must show:** unowned capture +50 XP; own-cell reinforcement +10 XP; rival steal only when submitted steps are strictly greater than defense +100 XP; defense holds for 0 XP.
- **Must not show:** territory health, daily decay, 30-second dwell, 50-metre threshold, or 30-point attack damage.
- **Evidence:** run synchronization service and Table 3.1.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.8: Territory transition decision logic.”
- **Disposition:** reuse; authoritative replacement for the old paper FSM.

### Fig. 3.9 — Deterministic recommendation priority

- **Must show:** `COLD_START`, `LAPSED_PLAYER`, `TERRITORY_AT_RISK`, `CONSISTENT_PERFORMER`, `MAINTAIN` in strict evaluation order.
- **Must label:** the known at-risk reachability limitation.
- **Must not show:** XGBoost ranking as the live recommendation authority or an LLM selecting the goal.
- **Evidence:** recommendation engine and scenario tests.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.9: Deterministic recommendation priority.”
- **Disposition:** reuse directly.

### Fig. 3.10 — Retrieval-augmented coaching pipeline

- **Must show:** fitness context, deterministic goal, query embedding (`gemini-embedding-001`, 1,536 dimensions), pgvector/HNSW cosine retrieval, top-k 4, threshold 0.50, six-document curated corpus, generation provider, blank/length validation, and grounding metadata.
- **Must not show:** TF-IDF, Top-3 ranker, 52-statement knowledge base, factual/medical entailment verifier, or prompt-injection sanitizer.
- **Evidence:** RAG/coach source, migrations, corpus, and dated retrieval verification.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.10: Retrieval-augmented coaching pipeline.”
- **Disposition:** reuse directly; authoritative replacement for old paper coaching flow.

### Fig. 3.11 — Trigger-to-WebSocket-to-TTS live coaching path

- **Must show:** trigger, coalescing/cooldown, generation worker, authenticated WebSocket, Android live store, speech gate/controller, and native Android TTS.
- **Must label:** registrations, queues, caches, cooldowns, and deduplication as process-local/non-durable.
- **Must not show:** Redis-backed durability, horizontal scalability, or guaranteed delivery.
- **Evidence:** push, WebSocket, live-store, and TTS source plus dated device verification.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.11: Trigger-to-WebSocket-to-TTS live coaching path.”
- **Disposition:** reuse directly.

### Fig. 3.12 — Bounded NFT marketplace subsystem

- **Must show:** separate marketplace web/API/contracts, Redis, Pinata/IPFS, payment/subgraph components, and an explicitly absent/dashed bridge to the core.
- **Must not show:** Android wallet integration, FastAPI marketplace endpoints, deployed contracts, verified addresses, or synchronized ownership as achieved facts.
- **Evidence:** marketplace source and `fitquest-nfy-marketplace/PROJECT_UNDERSTANDING.md` as design intent.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 3.12: Bounded NFT marketplace subsystem.”
- **Disposition:** reuse with “not integrated” boundary intact.

### Fig. 4.1 — Evidence-classification method

- **Must show:** claim, source comparison, classification as implemented/historical/proposed/unsupported, qualification, and include/exclude decision.
- **Must not show:** an automated scientific validation or plagiarism-detection workflow.
- **Evidence:** thesis evidence hierarchy and review method.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 4.1: Evidence-classification method.”
- **Disposition:** reuse; current placement under §4.2 is accurate.

### Fig. 4.2 — Synthetic-data and XGBoost evaluation workflow

- **Must show:** seed-42 synthetic generator, 30 users, 180 days, 5,400 rows, 21 features, future three-day target, chronological split, three-day embargo, validation-only threshold selection, untouched test partition, and baseline comparison.
- **Must not show:** random split, real-user data, clinical validation, or test-set threshold tuning.
- **Evidence:** synthetic experiment scripts and 5 November 2026 XGBoost 3.2.0 reproduction record.
- **Dimensions:** landscape, approximately 1.9:1.
- **Caption:** “Fig. 4.2: Synthetic-data and XGBoost evaluation workflow.”
- **Disposition:** reuse directly.

### Fig. 5.2 — Synthetic XGBoost 3.2.0 validation and test metric comparison

- **Must show:** only verified version-3.2.0 validation/test metrics, a zero baseline, direct value labels, patterns, and a legend.
- **Must not show:** historical 3.4.1 values, unsupported confidence intervals, real-user performance, or a dual axis.
- **Evidence:** preserved 3.2.0 reproduction metrics and Table 5.2.
- **Dimensions:** landscape, approximately 1.77:1; current 2297×1301 is suitable.
- **Caption:** “Fig. 5.2: Synthetic XGBoost 3.2.0 validation and test metric comparison.”
- **Disposition:** reuse directly.

### Fig. 5.3 — Selected gain-based XGBoost 3.2.0 feature importance

- **Must show:** `goal_steps=0.397504` and `steps_7d_avg=0.297980` only, explicitly labelled selected values.
- **Must not show:** an inferred “other” category, a complete distribution, or 3.4.1 feature gains.
- **Evidence:** preserved verified 3.2.0 values.
- **Dimensions:** landscape, approximately 2.1:1; current 2232×1061 is suitable.
- **Caption:** “Fig. 5.3: Selected gain-based XGBoost 3.2.0 feature importance.”
- **Disposition:** reuse with the selected/partial limitation.

### Optional appendix screenshots (Figs. E.1–E.4)

- **Must show:** the dated state named by each caption; retain only the minimum UI needed for the evidence claim.
- **Required labels:** capture date, device-test context, historical evidence status, and whether the screenshot demonstrates display state versus framework logs.
- **Must not show:** usernames, device IDs, exact coordinates, sensitive H3 identifiers, notifications containing private data, or a claim of current service health.
- **Evidence:** screenshot plus its adjacent evidence logs/text dump. A screenshot alone is insufficient for TTS audibility or backend internals.
- **Dimensions:** original 1080×2400 portrait; crop only after retaining relevant state and resolution. Place one per page or two with legible text.
- **Captions:** use the inventory captions, prefixed by the exact verification date.
- **Disposition:** reuse only after redaction and departmental approval; do not add to the thesis body by default.

## C. Research Paper Image Audit

The paper sources inspected are `paper/FitQuest_Final_Paper.docx`, `paper/FitQuest_Final_Paper.pdf`, `paper/FitQuest_Final_Paper.tex`, and `paper/figures/`. The DOCX contains one embedded pilot chart; the TeX/PDF source refers to additional figure assets/placeholders. Paper authorship does not make a figure technically current.

| Original figure | Original caption/content | Source image | Suitable for thesis reuse? | Inconsistencies or corrections required | Recommended thesis replacement/location |
|---|---|---|---|---|---|
| Paper architecture figure | Client/cloud architecture with Android/H3, Kafka event bus, Activity/Coaching/Blockchain service boxes, PostgreSQL, Redis, IPFS, and H3 resolution 9 | `paper/figures/image1.png` | No, not as-is | Kafka and Redis are not in the principal core; the backend is modular rather than separately deployed microservices; core H3 is resolution 10; RAG/pgvector and process-local push boundaries differ; marketplace must be separate | Use revised Fig. 3.1 in §3.2, Fig. 3.7 in §3.4.1, and Fig. 3.12 in §3.8. |
| Paper pilot comparison | Active minutes 28.4 vs 17.1, sessions/week 4.6 vs 2.4, motivation 5.1 vs 3.2, retention 82% vs 44% | DOCX embedded image; `paper/figures/image2.png`; cropped duplicate `paper/figures/pilot_chart.png` | No | Values match paper prose, but raw participant data, recruitment/allocation, consent/ethics, instrument, cleaning rules, and analysis code are unavailable. The raster also carries an internal caption that would duplicate a Word caption | Exclude from results. No thesis figure number unless authoritative study evidence is supplied and independently audited. |
| Paper territory FSM | Health 100/30, 10 HP/day decay, 30 HP attack damage, 30-second dwell, and 50-metre threshold | `paper/figures/image3.png` | No | Represents a historical/conceptual mechanic, not the implemented run-sync territory rules | Use revised Fig. 3.8 after the territory-rule discussion in §3.4.2. |
| Paper coaching/recommendation flow | XGBoost Ranker, Top-3 Selection, TF-IDF retrieval, template generation, 52-statement knowledge base | `paper/figures/image4.png` | No | Contradicts deterministic branch priority, Gemini embedding, pgvector/HNSW retrieval, top-k 4, threshold 0.50, six-document corpus, and LLM generation | Use revised Figs. 3.9–3.11 in §§3.5–3.6. |
| Paper contact sheet | Composite review sheet of paper figures | `paper/figures/_contact_sheet.png` | No | Audit aid, low evidentiary value, duplicates other figures | Do not number or insert. |
| Paper feature-importance placeholder | Paper placement for model importance without a matching preserved 3.2.0 full distribution | Placeholder/source context in `paper/FitQuest_Final_Paper.tex` | No direct reuse | A current 3.4.1 output must not be mixed with 3.2.0 results | Use revised Fig. 5.3 only, explicitly limited to two verified selected 3.2.0 gains. |

### Paper-figure conclusion

No old paper raster should replace an existing revised-thesis diagram. The paper architecture, territory, and coaching visuals need a complete redraw rather than relabelling; those redraws already exist as revised thesis figures. The pilot chart must remain excluded unless its study evidence is supplied.

## D. Missing Figures

### D.1 Current-build Android screenshot set

- **Exact figure to create:** a small, redacted set showing sign-in, dashboard, active run with map/H3 overlay, post-run summary, leaderboard, and live coaching in the current build.
- **Purpose:** provide contemporary UI evidence if departmental guidelines require implementation screenshots.
- **Required content:** current build version/date, authentic device capture, no secrets or private location, and a clear link to the feature described.
- **Source material needed:** a fresh device verification run and approved redaction procedure.
- **Creation method:** capture directly on a test device; crop minimally; redact username, exact location, device identifiers, tokens, and sensitive H3 values; preserve the unmodified originals separately.
- **Insertion:** Appendix E after the corresponding dated verification records; do not displace mechanism diagrams in Chapter 3.
- **Caption:** “Dated device evidence of [specific FitQuest feature] in the verified build.”
- **Status:** Needs Creation for any claim of current UI state. Existing September screenshots remain historical alternatives.

### D.2 XGBoost 3.2.0 ROC curve

- **Exact figure to create:** validation and test ROC curves for the preserved XGBoost 3.2.0 reproduction, optionally with baselines.
- **Purpose:** visualize discrimination across thresholds.
- **Required content:** actual labels and per-sample prediction probabilities from the matching 3.2.0 run; zero invented interpolation.
- **Source material needed:** preserved or rerun prediction vectors tied to the same dataset, seed, split, embargo, library version, and model settings.
- **Creation method:** reproducibly rerun the experiment, save prediction/label vectors and environment metadata, then plot with a zero/diagonal reference and accessible labels.
- **Insertion:** §5.5.2 after the metric table and before threshold-specific interpretation; would become Fig. 5.1 and requires renumbering only if created.
- **Caption:** “Synthetic XGBoost 3.2.0 validation and test ROC curves.”
- **Status:** Needs Creation; currently unsupported and correctly omitted.

### D.3 Complete XGBoost 3.2.0 feature-importance distribution

- **Exact figure to create:** complete gain-based importance chart from the matching 3.2.0 model.
- **Purpose:** show the model's full feature-use distribution rather than two selected values.
- **Required content:** complete exported booster importance values and feature-name mapping.
- **Source material needed:** matching 3.2.0 trained model or reproducible rerun output.
- **Creation method:** export all gain values directly from XGBoost 3.2.0, archive JSON/CSV, validate total/context, and render a sorted horizontal chart.
- **Insertion:** §5.5.2 after the ROC/metric figure if available; otherwise replace, not supplement, current selected Fig. 5.3 after evidence is verified.
- **Caption:** “Complete gain-based feature importance for the synthetic XGBoost 3.2.0 model.”
- **Status:** Needs Creation; do not infer from 3.4.1 output.

### D.4 Verified deployment topology

- **Exact figure to create:** deployment topology of Android distribution, Railway/FastAPI, Supabase services, map provider, and AI provider.
- **Purpose:** document an operational deployment only after it is verified.
- **Required content:** verified service boundaries, protocols, configuration source, and security zones; no credentials or internal identifiers.
- **Source material needed:** current deployment records, service variables/configuration review, health checks, revision identifiers, and approval to publish topology.
- **Creation method:** derive from verified deployment inventory and dated health evidence.
- **Insertion:** Appendix E or an operations subsection, not the as-built source architecture section unless deployment is part of the thesis claim.
- **Caption:** “Verified FitQuest deployment topology as of [date].”
- **Status:** Needs Creation and new evidence.

### D.5 Implemented marketplace integration flow

- **Exact figure to create:** Android/FastAPI-to-marketplace wallet, ownership, and skin-use flow.
- **Purpose:** show integration only if it is actually implemented.
- **Required content:** authenticated wallet linking, contract addresses/network, ownership query, asset retrieval, mobile entitlement use, error/revocation paths.
- **Source material needed:** implemented bridge code, deployed contract evidence, integration tests, transaction/ownership proof, and approved asset provenance.
- **Creation method:** generate from verified implementation and integration tests, not from intended architecture.
- **Insertion:** future Chapter 3 revision under §3.8, replacing the absent dashed bridge only after implementation.
- **Caption:** “Implemented FitQuest marketplace integration and ownership-verification flow.”
- **Status:** Needs Creation only after implementation; currently must not appear.

### D.6 Security/privacy/performance evidence visuals

- **Exact figure to create:** only a dated test-results chart or dashboard tied to an authorized security, privacy, load, or compliance exercise.
- **Purpose:** substantiate operational claims.
- **Required content:** method, environment, date, sample/load, pass/fail criteria, and limitations.
- **Source material needed:** authorized test reports and raw outputs.
- **Creation method:** render directly from archived results with traceable calculations.
- **Insertion:** Appendix E or a new evaluation subsection after formal evidence is available.
- **Caption:** specific to the test; never a generic “secure and scalable architecture” caption.
- **Status:** Needs Creation and new evidence; no such visual is currently defensible.

## Existing project images discovered outside the thesis

- **16 authentic dated Android screenshots:**
  - `docs/docs/ui/evidence-4c3b/` — coach success, failure, retry, and personalization states;
  - `docs/docs/ui/evidence-4d0/` — home, active run, foreground/background/lock, completion, hub, and process-death/relaunch states;
  - `docs/docs/ui/evidence-m83b/home_live_push.png` — pushed coaching message;
  - `docs/docs/ui/evidence-m84/m84-tts-live-card.png` — live card correlated with TTS logs.
- **Architecture sources:** `docs/architecture.md`, `FitQuest_AS_BUILT_SRS.md`, and `graphify-out/graph.html`. These are useful source material but contain historical or generated details and should not replace the audited revised diagrams without reconciliation.
- **Marketplace assets:** `fitquest-nfy-marketplace/public/logo.jpeg`, `nft-test.jpeg`, and `skin1.png` through `skin10.png`. These demonstrate asset preparation only, not deployment or integration.
- **Paper figures:** `paper/figures/image1.png` through `image4.png`, `pilot_chart.png`, and `_contact_sheet.png`. None is recommended for direct thesis reuse.

## E. Final Figure Checklist

- [ ] Figure numbers follow first appearance and remain chapter-based (`Fig. 1.1`, `Fig. 3.1` …).
- [ ] Every caption is technically accurate and matches the List of Figures entry.
- [ ] Every figure is explicitly referenced in nearby thesis text before or immediately after placement.
- [ ] Each figure appears after the paragraph that establishes the concept or evidence it depicts.
- [ ] Text and arrow labels remain legible at actual A4 print size.
- [ ] Colour figures remain distinguishable in grayscale; patterns and direct labels are retained for charts.
- [ ] Fonts, stroke weights, caption style, and visual palette are consistent.
- [ ] Alternative text is preserved for all embedded figures.
- [ ] Reused screenshots carry source path, capture date, evidence status, and necessary redaction.
- [ ] Research-paper figures are attributed to the paper source even when redrawn.
- [ ] No pilot, efficacy, retention, motivation, privacy, security, deployment, or operational claim is visualized without primary evidence.
- [ ] No diagram contradicts H3 resolution 10, modular FastAPI architecture, PostgreSQL/pgvector, account scope, exact-payload replay, or current coaching behavior.
- [ ] Kafka/Redis/microservice labels do not appear in the principal core; Redis/IPFS may appear only within the bounded marketplace subsystem.
- [ ] No visual implies that the marketplace is integrated with Android/FastAPI.
- [ ] Synthetic ML figures are labelled synthetic and keep XGBoost 3.2.0 separate from 3.4.1.
- [ ] The ROC curve remains omitted unless matching prediction vectors are produced.
- [ ] Duplicate diagrams and decorative screenshots are excluded.
- [ ] Source images remain unchanged and separate from thesis-export derivatives.
- [ ] Word fields and the List of Figures are updated after any final insertion or renumbering.
- [ ] The final PDF is inspected page-by-page for cropping, orphaned captions, blank pages, and pagination shifts.

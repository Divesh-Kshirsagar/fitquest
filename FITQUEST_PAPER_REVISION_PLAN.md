# FitQuest Paper Revision Plan

**Document type:** Master change document (audit → revision plan). Nothing in this file has been applied.
**Prepared against:** `paper/FitQuest_Paper (1) (1).docx` (current submission draft), `paper/Paper_template.docx` (Grenze Scientific Society), and the current repository at branch `main`.
**No paper file, code file, config, or dependency was modified. No commit was made.** This is the only file created by this revision audit.

**Scope rules applied throughout:**
- The current repository is authoritative for the **core application** (Android client + FastAPI backend + PostgreSQL).
- The **blockchain layer is treated as an independently maintained subsystem** and is *not* removed, *not* declared false, and *not* inspected beyond this repository.
- **Kafka / microservice decomposition are not claimed as running.** They are reclassified as future architecture.
- Each claim is classified `CURRENT` / `MINOR GAP` / `FUTURE` / `EXTERNAL BLOCKCHAIN` / `UNVERIFIED` / `REMOVE`.

> **Note on the repository's own position.** `FitQuest_AS_BUILT_SRS.md:10` states: *"Blockchain, Web3, NFT, IPFS, XGBoost, Kafka, and similar early-paper ideas are **not** part of the current system."* Per the scope rules of this revision, that statement governs the **core repository only**. It does **not** license deleting the blockchain contribution from the paper — it means the paper must stop implying that the core Android/FastAPI repository *contains* the Solidity implementation, and must instead present blockchain as a separate subsystem reached through an integration boundary.

---

## 1. Revision Strategy

### 1.1 The central problem this plan solves

The paper currently describes a system whose *core* (Kafka, three FastAPI microservices, MongoDB, Redis, Node.js, TF-IDF, template generation) does not match the core that exists (single modular FastAPI app, PostgreSQL/Supabase, in-process events, in-process cache, dense-embedding RAG with a live LLM). Simultaneously the paper makes a set of quantitative claims (benchmarks, security audit, ML metrics, pilot study) for which this repository holds either different numbers or no artifact at all.

The revision must fix this **without** discarding the research contribution, and **without** pretending the paper is a description of the repository.

### 1.2 Seven strategy principles

**P1 — Preserve the research contribution and framing.**
The contribution is a *systems-integration* claim: territorial gamification + verifiable ownership + adaptive coaching, composed in one privacy-preserving mobile ecosystem. That framing is sound and survives intact. The three motivating problems (engagement decay, privacy–functionality tension, generic coaching) are unaffected by any factual correction below. **Do not rewrite the motivation, the problem statement, or the contribution list's structure.**

**P2 — Favour the actual FitQuest stack in all "current implementation" prose.**
Android/Kotlin/Compose, FusedLocationProvider, H3, MapLibre+MapTiler, FastAPI, Python, Supabase, PostgreSQL, SQLModel/SQLAlchemy, ES256 JWT verification, step-based turf rules, pgvector + dense embeddings, Gemini/AgentRouter LLM, the existing XGBoost experiment, the existing test suites.

**P3 — Keep blockchain as an independent subsystem behind an explicit boundary.**
The paper should show `FitQuest Core → integration/API boundary → Blockchain Ownership Layer`, present the ownership layer as separately maintained and separately verifiable, and stop implying the core backend hosts the Solidity code. Contract-level claims stay in the paper but are marked as resting on **external artifacts**.

**P4 — Move Kafka and microservice decomposition to future architecture.**
They are real architectural intent with genuine research value (decoupling, independent scaling of event processing). They are not deployed. Describe the *current* backend as a modular FastAPI application and Kafka as the planned evolution.

**P5 — Implement small gaps now; defer only large ones.**
Several paper mechanics (a couple of territory rules, a few API/UI fields, small metric calculations) are small, self-contained, and directly adjacent to existing code. These are listed in §8 and §19 as **MINOR GAP — implementable now**, not exiled to future work.

**P6 — Re-derive every number from evidence, or remove it.**
Numbers are either (a) recomputed from repository artifacts, (b) re-derived from a stated formula, or (c) removed. No number is retained because it looks strong, and none is replaced by an invented one.

**P7 — Stay at research-paper altitude.**
Repository paths and symbols are *evidence for us*, not prose for the manuscript. The paper says "a FastAPI backend with PostgreSQL persistence and modular services"; it does not say "file X, class Y, line Z".

### 1.3 What is explicitly *not* changing

- The title, author block, and abstract's opening framing.
- The three-problem motivation in §I.
- The related-work survey structure (§II.A–E) — only the comparison table's FitQuest row and a small number of factual clauses change.
- The five design goals in §III.A — **except** that goal (2) "immutability" must be re-scoped to the blockchain subsystem rather than asserted of the core.
- The three-tier conceptual contribution and the systems-integration narrative.
- The paper structure I–VII, table/figure numbering scheme, and reference numbering style.
- The future-work *directions* (they are mostly right; they simply need re-ordering so that things already built leave the future list).

---

## 2. Current Paper → Revised Paper Architecture

### 2.1 Side-by-side

| Layer | CURRENT PAPER says | REVISED PAPER should say | Class |
|---|---|---|---|
| Client | Android, Kotlin, Jetpack Compose, MVVM+Repository | **Unchanged** — verified | CURRENT |
| Location | FusedLocationProvider, **10-second** sampling | FusedLocationProvider, **2 s** sampling (`PRIORITY_HIGH_ACCURACY`) | CURRENT |
| Hex grid | H3 **resolution 9** | H3 **resolution 10** (implemented); resolution stated as a configurable design parameter | CURRENT |
| Map render | **Google Maps Compose**, opacity = health | **MapLibre Native + MapTiler**; colours = ownership class, no health channel | CURRENT |
| Event bus | **Apache Kafka** event bus (Tier 3) | In-process trigger engine + WebSocket fan-out; **Kafka = planned evolution** | FUTURE |
| Backend | **Three FastAPI microservices over Kafka** | **One modular FastAPI application** with routers per domain; microservice decomposition = future | CURRENT / FUTURE |
| Event/persistence | PostgreSQL | PostgreSQL (Supabase, pooled) | CURRENT |
| Cache | **Redis, 30 s TTL** | In-process LRU cache, context-fingerprint keyed | CURRENT |
| Auth | **bcrypt(cost 12)**, backend owns credentials, **HS256** | **Supabase Auth** on device; backend **verifies ES256** via JWKS with `aud`/`iss`/`exp`/`sub` enforced. No password material in backend | CURRENT |
| ML | XGBoost **challenge-ranking** | XGBoost **disengagement prediction** (`inactive_next_3d`) — coaching-timing signal; challenge ranking = planned | CURRENT / FUTURE |
| Retrieval | **TF-IDF**, 52 statements, 512 vocab, **top-3** | **Dense embeddings** (1536-d) + **pgvector HNSW cosine**, curated corpus, **top-4**, similarity threshold | CURRENT |
| Generation | **Template-based**; LLM "planned" | **Live LLM** (Gemini 2.5 Flash default; AgentRouter alt) over a grounded prompt, with validation + caching | CURRENT |
| Ownership | Four Solidity contracts on Base Sepolia, "deployed and verified" | **Same contracts, presented as an independently maintained subsystem** behind an integration boundary; claims flagged as requiring external artifacts | EXTERNAL BLOCKCHAIN |
| Metadata | IPFS | IPFS — external subsystem, requires separate verification | EXTERNAL BLOCKCHAIN |
| Marketplace | Next.js/Wagmi/RainbowKit/Elysia/The Graph/Transak monorepo | Marketplace belongs to the **blockchain subsystem's** description; do not present it as part of the core repo | EXTERNAL BLOCKCHAIN |
| Deployment | Nginx + PM2 + **MongoDB Atlas 3-node** | Local/dev deployment; single Render blueprint configured; **MongoDB claim removed entirely** | REMOVE / FUTURE |
| Pilot | n=20 study, retention 82% vs 44% | **Human/external evidence required** — do not assert unless the authors can produce the records | UNVERIFIED |
| Benchmarks | autocannon figures, gas costs, OWASP audit | Removed unless artifacts produced; a lightweight, reproducible benchmark is proposed as an implementable task | UNVERIFIED |

### 2.2 Revised architecture, drawn

```
CURRENT (core repository — authoritative, evidenced)
┌──────────────────────────────────────────────────────────────┐
│ Android client  (Kotlin · Compose · Koin · Orbit MVI · Room) │
│   FusedLocationProvider @2s → on-device H3 res 10 → hex IDs  │
│   MapLibre + MapTiler rendering                              │
└───────────────────────────┬──────────────────────────────────┘
                            │ HTTPS · Bearer JWT (ES256)
┌───────────────────────────▼──────────────────────────────────┐
│ FastAPI application (modular routers, single process)        │
│   runs · map · users · leaderboard · coach · rag · triggers  │
│   Supabase Auth token verification (JWKS, ES256)             │
│   In-process trigger engine + WebSocket coaching fan-out     │
│   In-process fingerprint cache                               │
└───────────┬───────────────────────────────┬──────────────────┘
            │ SQLModel/SQLAlchemy           │ HTTPS
┌───────────▼───────────────┐   ┌───────────▼──────────────────┐
│ PostgreSQL (Supabase)     │   │ Gemini embeddings + LLM      │
│  pgvector HNSW cosine     │   │  (AgentRouter alt provider)  │
└───────────────────────────┘   └──────────────────────────────┘

MINOR GAP (small, implementable now — see §8, §19)
  · territory rule refinements (decay / reinforcement semantics)
  · map legend + ownership-state UI fields
  · small metric/API field additions

FUTURE ARCHITECTURE (major — see §12, §19)
  · Kafka event bus replacing in-process triggers
  · decomposition into independently scalable services
  · horizontal scaling, production deployment, monitoring
  · production LLM/retrieval upgrades, larger real-user training

EXTERNAL BLOCKCHAIN SUBSYSTEM (independently maintained)
┌──────────────────────────────────────────────────────────────┐
│ Blockchain Ownership Layer                                   │
│  TerritoryNFT · TerritoryMarketplace · TerritoryAuction ·    │
│  TerritoryPaymentRouter      (Base L2 · IPFS metadata ·      │
│  marketplace dApp)                                           │
└──────────────────────────────────────────────────────────────┘
        ▲
        │  INTEGRATION BOUNDARY  (ownership API / mint + query)
        │  — contract changes must not force core app changes
        │  — core app changes must not force contract changes
        └───────────────── FitQuest Core (above)
```

### 2.3 The coupling rule to state in the paper

> The core fitness application and the blockchain ownership layer communicate only through a narrow ownership interface (mint request; ownership query). Neither side embeds the other's implementation: the mobile and backend core remain functional with the ownership layer absent, and the contracts can evolve — new tiers, new marketplace mechanics, mainnet migration — without changes to the core application.

This single paragraph (a) removes the contradiction, (b) preserves the blockchain contribution, and (c) is architecturally honest.

---

## 3. Section-by-Section Change Plan

### 3.1 Abstract

**Current claim.** "…territorial gamification using Uber's H3 hexagonal grid (resolution 9), blockchain-based territory ownership via ERC-721 smart contracts deployed on the Base Layer-2 network, and machine-learning-driven coaching using XGBoost and retrieval-augmented generation (RAG), within a single deployed architecture with on-device GPS-to-H3 privacy abstraction (35–60× location ambiguity)… Four Solidity smart contracts were deployed and verified… (94.2% test coverage across 51 Foundry tests, 2.1 s median confirmation latency, $0.004 per transaction). The backend API sustains 13,192 requests/second at p99 latency of 11 ms… a systematic OWASP-based security audit identified and remediated 12 vulnerabilities… XGBoost challenge-recommendation model indicates 72.8% precision at 87.7% recall… A two-week, between-subjects pilot study (n = 20)… (82% fourteen-day retention) relative to a standard step-counting control (44%)."

**Problems.**
1. Six distinct unsupported numerical claims are packed into one paragraph, so a reviewer who falsifies any one of them distrusts the whole paper.
2. "within a single deployed architecture" is contradicted by the repository (local/dev posture; blockchain external).
3. `resolution 9` and `35–60×` are wrong for the implementation.
4. `72.8% / 87.7%` are the wrong metrics for the wrong target.
5. `94.2% / 51 Foundry tests / 2.1 s / $0.004` have no artifact in this repository.
6. The audit and pilot claims have no artifact in this repository.

**Recommended change.** Rebuild the abstract so that every sentence is traceable. Structure it as: (i) framing sentence (keep); (ii) architecture sentence naming what is *implemented*; (iii) one sentence on the implemented privacy mechanism; (iv) one sentence on the blockchain subsystem, explicitly labelled as separately maintained; (v) one sentence on the ML feasibility result with the *correct* numbers; (vi) one sentence on real-user evaluation, phrased so it can be deleted in one edit if the pilot records cannot be produced.

**Exact facts to use (all recomputed from this repository).**
- On-device H3 abstraction at **resolution 10**; cell average area **0.0150 km²**; average cell edge **75.9 m** — a **linear** location-quantisation factor of roughly **15–25×** over consumer GPS precision (derivation in §7).
- ML feasibility: XGBoost predicting 3-day disengagement on **synthetic** data, **510** held-out samples, ROC-AUC **0.913**, precision **0.738**, recall **0.929**, F1 **0.822**, accuracy **0.812** — reported as *pipeline feasibility on synthetic data*, not real-user performance.
- Backend: a **modular FastAPI service over PostgreSQL** with dense-embedding retrieval and a live LLM coach — no performance number in the abstract unless a reproducible benchmark is produced (§12).

**Claims to retain.** The three-problem framing; the systems-integration contribution; the privacy-by-abstraction idea; the existence of a blockchain ownership layer; the existence of ML-coaching feasibility work.

**Claims to remove/rephrase.**
- Remove: `13,192 req/s`, `p99 11 ms`, `12 vulnerabilities`, `94.2% coverage`, `51 Foundry tests`, `2.1 s`, `$0.004`, `35–60×`.
- Replace `resolution 9` → `resolution 10`.
- Replace `challenge-recommendation model … 72.8% precision at 87.7% recall` → disengagement-prediction feasibility with the §5 numbers.
- Rephrase `within a single deployed architecture` → `in a single mobile ecosystem with an independently maintained ownership subsystem`.
- Rephrase the pilot sentence to be explicitly provisional (or delete if records cannot be produced — see §12.5).

**Numbers to update.** All of §17, rows A1–A9.

---

### 3.2 Introduction (§I)

**Current claim.** Three interlocking problems (engagement decay / privacy–functionality / generic coaching); contribution list of six items, including "(2) …35–60× location ambiguity", "(3) four Solidity contracts … 94.2% coverage across 51 Foundry tests", "(4) … 13,192 requests/second at p99 11 ms, with zero remaining vulnerabilities after a systematic OWASP Top-10 audit (12 findings remediated)".

**Problems.** Contributions (2), (3), (4) embed the unsupported numbers directly into the contribution statement — the highest-visibility place in the paper. Contribution (5)'s wording ("gradient-boosted challenge-recommendation model") misnames the target. The closing sentence of paragraph [10] repeats the benchmark and audit claims a third time.

**Recommended change.** Keep the three-problem analysis verbatim (it is the paper's strongest writing and is unaffected by any correction). Rewrite the six contribution items so each states a *contribution*, not a *measurement*; measurements move to §V where they belong and where they can carry a data-provenance note.

**Exact replacement for the contribution list.**
1. *unchanged* — integrated architecture combining H3 territorial gamification, verifiable territory ownership, and context-aware ML coaching.
2. **on-device privacy pipeline** that performs H3 geospatial abstraction before any data leaves the device, at a cell resolution that coarsens position by roughly an order of magnitude relative to GPS precision. *(drop the fixed 35–60× and the word "introducing")*
3. **a territory-ownership subsystem** — ERC-721 territories with marketplace and auction mechanics — maintained as an independent layer reached through a narrow ownership interface, so that it can be deployed, verified, and evolved separately from the core application. *(keep the contract contribution; move coverage/test counts out of the contribution sentence)*
4. **a modular, privacy-preserving backend** providing activity processing, territory state, retrieval-augmented coaching, and authenticated account-scoped data. *(drop the RPS/p99/audit numbers)*
5. **a reproducible feasibility study** of gradient-boosted behavioural prediction as the timing signal for adaptive coaching, evaluated on synthetic data with time-aware splits.
6. **preliminary real-user evidence** — phrased as pending verification, or removed (see §12.5).

**Claims to retain.** Everything in paragraphs [8] and [9] — the three problems and their citations. The systems-integration framing and the "integrated ecosystem rather than a feature-augmented step counter" sentence.

**Claims to remove/rephrase.** The final sentence of [10] (benchmark + audit restatement) — delete. `resolution 9` in [5]/[10] → `resolution 10`. `deployed and verified on the Base Sepolia testnet` in [10] → `maintained as an independently deployed ownership layer` (the "verified on Base Sepolia" claim survives only with external artifacts; see §9).

**Numbers to update.** None live in §I after this change — that is the point.

---

### 3.3 Related Work (§II)

**Current claim.** §II.A gamification survey; §II.B blockchain for digital ownership (Base as L2, ERC-721, ERC-2981 royalties, Checks-Effects-Interactions); §II.C privacy-preserving location ("H3 at resolution 9, where each cell covers approximately 0.1 km² with a 174 m average edge length, introducing 35–60× more location uncertainty than raw consumer GPS precision"; "[23] shows resolution-9 H3 cells reduce re-identification probability below 0.5% for single-day trajectories"); §II.D ML coaching ("directly informing our planned LLM integration"); §II.E comparative positioning + Table I.

**Problems.**
1. §II.C asserts the paper's own measurement inside a *related-work* section — a category error, and it repeats the flawed derivation.
2. §II.D calls LLM integration "planned" when it is implemented.
3. Table I's FitQuest row claims `H3-abstracted (35–60×)` and `Blockchain (Base L2)` as if both were settled current properties.
4. The novelty claim ("the only system that combines…") is a strong claim resting on a literature search that cannot be verified from the repository — flag for human confirmation, do not delete.

**Recommended change.**
- §II.C: keep the survey of H3 [21], [22] and the re-identification literature [6], [7]. **Move the paper's own geometry and ambiguity numbers out of §II entirely**; related work describes others' results. Retain a neutral sentence that H3's hierarchical cells are a recognised discretisation for privacy-preserving geospatial aggregation [22], [23].
- §II.C: the "[23] … below 0.5%" sentence is an *external* citation. Keep it as a citation of prior work (it is properly attributed), but do not let the paper's own contribution be read as *reproducing* that bound. Add: "we do not reproduce this bound; our contribution is the architectural placement of the abstraction on-device."
- §II.D: change "directly informing our planned LLM integration" → "informing the grounding and safety constraints of our retrieval-augmented coaching pipeline" (it is implemented).
- §II.E / Table I: change the FitQuest row to `H3 hex grid (on-device) · Blockchain ownership (independent layer)` and `H3-abstracted at cell resolution` (no number), and `RAG + LLM (implemented) · gradient-boosted prediction (feasibility)`.

**Claims to retain.** All citations and the comparative analysis. The claim that Pokémon GO/Ingress/Strava retain raw GPS and that STEPN has no territorial component — these are statements about *other* systems and are properly cited.

**Claims to remove/rephrase.** `resolution 9` → `resolution 10` (or remove the number); `approximately 0.1 km² with a 174 m average edge length` → see §7 for corrected geometry; `35–60×` → remove from §II and restate correctly in §III; `planned LLM integration` → `implemented`.

**Numbers to update.** A10, A11 (§17).

---

### 3.4 §III — System Design and Methodology

**Current claim.** §III.A five design goals; §III.B five-tier architecture (Android → H3 → **Kafka** → **FastAPI microservices** → PostgreSQL/Redis/IPFS/Base L2); §III.C territorial engine (res 9, **10-second** GPS, **five lifecycle states**, **τ = 30 s dwell**, **δ = 50 m**, **health H₀ = 100**, **λ = 10 HP/day decay**, **30 HP attack damage**); Eqs. (1) capture score `C = αD + βT`, α = 0.7, β = 0.3, threshold 100; Eq. (2) health decay; Eq. (3) ambiguity `Area/σ_GPS` → 35–60×; §III.D blockchain ownership layer + Table II rarities; §III.E AI coaching pipeline (XGBoost challenge ranking + TF-IDF/template generation).

**Problems.** §III is where the paper is most disconnected from the implementation. §III.B states a five-tier architecture three of whose tiers do not exist as described. §III.C describes a territory model whose constants appear nowhere in the code. Eq. (1), (2), (3) describe mechanics that are not implemented. §III.E describes the inverse of the implemented retrieval stack.

**Recommended change.** Split §III into a **current-design** narrative and an explicitly labelled **target architecture**. Concretely:

- **§III.A Design Goals** — keep (1) privacy by construction; re-scope (2) from "immutability … must persist independently of any centralised server" to *"verifiable ownership: territory ownership should be attributable to a durable, independently maintainable ownership layer"*; keep (3)–(5). Adjust goal (4) "under one cent" → keep as a design goal but attach the cost claim to the blockchain subsystem's own evidence, not to this paper's measurements.
- **§III.B Architecture** — present the **implemented** architecture (client → on-device H3 → modular FastAPI over PostgreSQL, with in-process event handling and WebSocket coaching transport), then a clearly-marked subsection **"Target architecture and planned evolution"** containing the Kafka event bus, service decomposition, and horizontal scaling. This is the single most important structural change in the paper: it converts five false present-tense claims into one honest future-work subsection of genuine research value.
- **§III.C Territorial engine** — describe the **implemented** step-based turf mechanic (capture / reinforce / steal with a step-count defence score), then present the richer dwell/distance/health/decay model as **design space**, with an explicit statement of which parts are implemented. See §8 for the per-mechanic decision table.
- **§III.D Blockchain layer** — keep the section; reframe its opening so it introduces an *independent subsystem* reached through an integration boundary (see §9).
- **§III.E Coaching pipeline** — rewrite around the implemented retrieve-then-generate pipeline (§6). Move the TF-IDF/template description out of the present tense; if retained at all, it belongs in a *design-evolution* sentence.

**Claims to retain.** The privacy-by-construction principle; the H3 choice and its rationale; the conceptual value of territorial lifecycle states; the ownership-layer design; the two-stage coaching pipeline *shape* (predict → generate) which the implementation does have.

**Claims to remove/rephrase.** Kafka present tense; "microservices"; Redis; the specific constants τ = 30 s, δ = 50 m, H₀ = 100, λ = 10, 30 HP, α = 0.7, β = 0.3, threshold 100 **unless** the authors choose to implement them (§8); Eq. (3) (see §7); TF-IDF present tense.

**Numbers to update.** A10–A20 (§17).

---

### 3.5 §IV — Implementation

**Current claim.** §IV.A MVVM, foreground service, **10-second** GPS, h3-android v4.4.0, **resolution 9**, `cellToBoundary()`, colour/opacity coding, **Google Maps Compose**. §IV.B **three FastAPI microservices over Kafka (aiokafka)**, Auth Service with **bcrypt(cost 12)** and JWT issuance, Activity Service, Recommendation Service, **Redis 30 s TTL**. §IV.C contracts + **51 Foundry tests, 94.2% coverage**, Turborepo/Bun/Next.js/Wagmi/RainbowKit/Elysia/The Graph/Transak. §IV.D Nginx/PM2/**MongoDB Atlas 3-node**/Game Bridge/HMAC.

**Problems.** §IV.A is close to correct with four specific errors. §IV.B is contradicted by the repository on every clause. §IV.C belongs to the external subsystem. §IV.D describes a stack that exists nowhere in this project and is internally inconsistent with §III.B of the very same paper.

**Recommended change.**
- **§IV.A** — keep MVVM+Repository, foreground service, h3-android v4.4.0 (exact match, verified). Correct: 10 s → **2 s**; res 9 → **res 10**; Google Maps Compose → **MapLibre Native + MapTiler**; colour/opacity → the actual four-layer scheme (green = locally captured from device state, blue = server-confirmed own territory, red = rival territory, grey = nearby hex grid), **opacity does not encode health**.
- **§IV.B** — rewrite as a single modular FastAPI application: domain routers (runs, map, users, leaderboard, coach, rag, triggers), SQLModel/SQLAlchemy persistence on PostgreSQL, Supabase-issued tokens verified as ES256 against JWKS, in-process trigger engine with cooldowns and dedupe, WebSocket coaching fan-out, in-process fingerprint cache. **No bcrypt, no HS256, no Redis, no Kafka, no MongoDB.** Add one forward-looking sentence pointing to §III.B's target architecture.
- **§IV.C** — move the whole subsection under the blockchain subsystem framing. Keep the contract names and mechanics; move `51 Foundry tests / 94.2%` and all marketplace-stack specifics into a clearly-labelled **external artifact** paragraph.
- **§IV.D** — **delete the MongoDB Atlas sentence and the Node.js/PM2/Nginx specifics.** Replace with a short, honest deployment paragraph: the backend runs as a single Uvicorn process (the repository ships a Render blueprint and a CI pipeline); production topology is future work. Keep the Game Bridge / HMAC description only as part of the blockchain integration boundary, phrased as the ownership interface (§9).

**Claims to retain.** MVVM/Repository; foreground-service requirement; h3-android v4.4.0; the H3-on-device principle; the contract names; the Game Bridge as the *integration boundary* concept.

**Claims to remove/rephrase.** As enumerated above.

**Numbers to update.** A21–A30 (§17).

---

### 3.6 §V — Experimental Evaluation

**Current claim.** §V.A contract performance (2.1 s median, 3.8 s p95, $0.004, 94.2%, Table III). §V.B backend performance (13,192 RPS / p99 11 ms / 3.3 ms; 500 conns → 12,265 RPS / 40.3 ms / p99 73 ms; **MongoDB query benchmarks**; Table IV). §V.C XGBoost (3,200 events, 200 test samples, 72.8 / 87.7 / 48.7 / 0.796 / 72.5; Table V). §V.D RAG (TF-IDF, 52 statements, 512 vocab, 1.0 ms / 1.2 ms / 0.5 ms, faithfulness 0.49). §V.E security audit (12 findings, HS256, Helmet, npm audit, ZAP; Table VI). §V.F pilot (n=20, 11/9, two weeks, U and p values, Cohen's d; Table VII).

**Problems.** This section is the paper's evidentiary core, and in this repository: (a) the ML numbers are for a different target with different values; (b) the backend benchmarks, contract benchmarks, security audit, and pilot have no artifacts; (c) the RAG description does not match the implementation; (d) §V.B references MongoDB while §III.B/§IV.B of the same paper say PostgreSQL — an internal contradiction.

**Recommended change.** Restructure §V around evidence class, and add one explicit provenance sentence at the top of each subsection.

- **§V.A Contract performance** — retain only with external artifacts. Otherwise replace the numeric table with the qualitative contract-safety properties that are *design facts* (re-entrancy protection via Checks-Effects-Interactions, anti-snipe boundary logic, royalty enforcement). Mark the performance table `EXTERNAL — requires separate artifact`.
- **§V.B Backend performance** — **remove the entire numeric block and Table IV.** No load-test artifact exists, and the project's own as-built record states none was run. Replace with a short *evaluation methodology* paragraph describing what a reproducible benchmark would measure, or (better) run the lightweight benchmark proposed in §12.2 and report that.
- **§V.C ML** — replace with the recomputed table from §5. Change the target description from challenge-ranking to disengagement prediction, add the synthetic-data provenance warning verbatim in spirit, and report specificity correctly.
- **§V.D RAG** — replace with the implemented pipeline description and, if a measurement is wanted, report retrieval Recall@k which the repository *does* compute. Remove the faithfulness score (no metric exists) and the latency numbers (no artifact).
- **§V.E Security** — see §11. Remove Table VI unless an audit is actually performed against the current system.
- **§V.F Pilot** — see §12.5. Either produce records or remove.

**Claims to retain.** Table III's qualitative rows (re-entrancy protection verified, anti-snipe boundary verified) *if* external artifacts exist. The Note on data provenance at the top of §V — this is good practice and should be strengthened, not weakened.

**Numbers to update.** A31–A52 and the whole of §5 and §17.

---

### 3.7 §VI — Discussion

**Current claim.** §VI.A component contribution (no formal ablation; claims "confirmed by the dominance of dynamic behavioural features (**rolling acceptance rate**, streak length) in the XGBoost feature-importance analysis"). §VI.B limitations (mentions **TF-IDF/template generation**, **0.49 faithfulness**, **single Node.js process**, **500 concurrent connections**, **PM2 cluster mode**). §VI.C ethics. §VI.D threats to validity (five categories; "backend benchmarks measured on a single local development machine").

**Problems.** §VI.A cites feature-importance values that do not exist in the artifact. §VI.B repeats the TF-IDF, Node.js, and connection-ceiling errors. §VI.D references benchmarks that have no artifact.

**Recommended change.**
- §VI.A: replace the parenthetical with the **actual** top gain-ranked features — `goal_steps` (0.382) and `steps_7d_avg` (0.325) — and adjust the interpretive sentence: the dominant predictors are *recent activity volume*, which supports the general claim that dynamic behavioural signals dominate, while noting that the highly engineered behavioural-ratio features contributed little on this synthetic dataset. That is an honest and still-interesting finding.
- §VI.B: replace the RAG sentence with the implemented stack; delete the Node.js/clustering/500-connection sentence entirely and replace with an accurate statement about single-process local deployment.
- §VI.C: keep. One sentence to adjust — "all movement data were anonymised via H3 abstraction before storage" should be softened to reflect that a viewport bounding box is transmitted (see §7.5).
- §VI.D: replace "backend benchmarks measured on a single local development machine" with the corresponding statement about the *absence* of benchmark evidence if §V.B is removed.

**Claims to retain.** The whole component-contribution argument (it is a *discussion*, appropriately hedged with "the available evidence suggests"). The five-category threats-to-validity structure — this is one of the paper's best features and needs only factual updating.

**Numbers to update.** A53–A58 (§17).

---

### 3.8 §VII — Conclusion and Future Work

**Current claim.** Restates the contribution including `35–60×`, contract deployment with sub-3-second confirmation, "a security-hardened, benchmarked backend API". Future work: (1) six-month RCT n ≥ 120; (2) retrain on real user logs; (3) production LLM with **FAISS-based dense retrieval replacing TF-IDF** + complete mobile–blockchain integration. Longer term: PM2/Kubernetes, federated learning, Base mainnet migration.

**Problems.** The conclusion inherits every corrected number. Future work item (3) describes replacing TF-IDF with dense retrieval — which is **already implemented**; the real remaining work is different (corpus growth, evaluation, production hardening).

**Recommended change.**
- Conclusion: restate contributions without the removed numbers; keep the systems-integration framing; replace `35–60×` with the corrected linear factor or with qualitative phrasing.
- Future work, reordered into four honest tracks:
  1. **Real-user evaluation** — the six-month RCT (n ≥ 120) and pre-registered analysis.
  2. **Real-user ML** — retraining the behavioural predictor on empirical logs; extending it toward the challenge-ranking task the paper originally envisaged.
  3. **Target architecture** — Kafka event bus, service decomposition, horizontal scaling, production deployment and monitoring.
  4. **Ownership subsystem evolution** — completing end-to-end mobile→ownership integration across the interface, ecosystem growth, and mainnet migration.
  Plus: retrieval-corpus growth and evaluation, and additional privacy mechanisms.

**Claims to retain.** The three-problem restatement; the ownership/territory/coaching synthesis; the direction list (reordered, not discarded).

**Numbers to update.** A59–A61.

---

## 4. Claim Classification Table

| Claim | Current Paper | Repository Evidence | Classification | Action |
|---|---|---|---|---|
| Android/Kotlin/Compose client | §IV.A | `apps/app/fitquest/src/main`, 90 Kotlin files, Compose deps | CURRENT | Keep |
| MVVM + Repository layering | §IV.A | UI/state/repository packages | CURRENT | Keep |
| Foreground GPS service | §IV.A | `RunTrackingService.kt`, `foregroundServiceType="location"` | CURRENT | Keep |
| FusedLocationProvider | §III.B | `LocationTrackingManager.kt:20-21` | CURRENT | Keep |
| GPS sampled every 10 s | §III.C, §IV.A | `LocationTrackingManager.kt:25` = 2,000 ms | CURRENT | **Correct to 2 s** |
| H3 resolution 9 | Abstract, §II.C, §III.C, §IV.A | `HexCaptureEngine.kt:136` = 10; `map/service.py:19` = 10 | CURRENT | **Correct to 10** |
| h3-android v4.4.0 | §IV.A | `build.gradle.kts:195` exact match | CURRENT | Keep |
| On-device H3 before transmission | §III.A | capture engine converts locally; sync payload carries hex IDs | CURRENT | Keep |
| Google Maps Compose surface | §IV.A | `build.gradle.kts:201` MapLibre 13.0.2 + MapTiler | CURRENT | **Replace with MapLibre** |
| green=owned, blue=enemy, grey=neutral, opacity=health | §IV.A | `CurrentRunScreen.kt:708-711` — 4 layers, no health | CURRENT | **Replace with actual scheme** |
| Kafka event bus (present) | §III.B, §IV.B | `triggers/engine.py` in-process; repo SRS excludes Kafka | FUTURE | **Move to future architecture** |
| Three FastAPI microservices | §III.B, §IV.B | one FastAPI app, modular routers | CURRENT | **Rephrase: modular monolith; decomposition = future** |
| PostgreSQL persistence | §III.B | `psycopg2-binary`, Supabase | CURRENT | Keep |
| MongoDB Atlas 3-node | §IV.D, §V.B | no MongoDB anywhere; project uses Supabase PostgreSQL | REMOVE | **Delete** |
| Redis 30 s TTL | §III.B, §IV.B | `coach/cache.py` in-process LRU | CURRENT | **Rephrase as in-process cache** |
| In-process trigger engine + cooldowns | not in paper | `triggers/engine.py`, `triggers/ws.py` | CURRENT | **Add** |
| bcrypt(cost 12) / bcrypt(cost 10) | §IV.B, §V.E | no bcrypt/passlib/argon2 anywhere | REMOVE | **Delete** |
| JWT algorithm pinning HS256 | §V.E | `security.py:35` = ES256 only | CURRENT | **Correct to ES256** |
| Backend owns registration/login/passwords | §IV.B | Supabase Auth on device; backend verifies only | CURRENT | **Rephrase: Supabase-issued, backend-verified** |
| ES256 JWKS verification, aud/iss/exp/sub | not in paper | `security.py:74-81` | CURRENT | **Add** |
| Rate limiting 200/15 min, 10/15 min | §V.E | no rate-limit code | UNVERIFIED | Remove or implement |
| Eight Helmet.js headers | §V.E | Python project; `main.py` has only CORS | REMOVE | **Delete** |
| CORS origin restriction | §V.E | `main.py:15` `allow_origins=["*"]` | CURRENT | **Correct: currently allow-all** |
| npm audit / OWASP ZAP | §V.E | no Node project; no scan artifact | REMOVE | **Delete** |
| 12 findings (2/3/4/3) | §V.E, Abstract | no audit artifact | UNVERIFIED | Remove or perform audit |
| alg:none rejected | §V.E | `security.py:77` pinned algorithms + required claims | CURRENT | Keep, re-explain |
| Territory capture/reinforce/steal | §III.C (as health model) | `runs/service.py` +50/+10/+100 XP, `defense_score_steps` | CURRENT | **Describe actual model** |
| τ = 30 s dwell threshold | §III.C | no dwell logic | MINOR GAP | Implement or move to design space |
| δ = 50 m distance threshold | §III.C | no distance logic | MINOR GAP | Implement or move to design space |
| Capture score C = αD + βT, α=.7 β=.3 | §III.C Eq (1) | not implemented | MINOR GAP | Implement or remove |
| Capture threshold C ≥ 100 | §III.C | not implemented | MINOR GAP | Implement or remove |
| Health H₀ = 100 | §III.C Eq (2) | not implemented | MINOR GAP | Implement or remove |
| λ = 10 HP/day decay | §III.C, Fig 2 | not implemented | MINOR GAP | Implement or remove |
| 30 HP attack damage | §III.C, Fig 2 | not implemented | MINOR GAP | Implement or remove |
| Five lifecycle states (FSM) | §III.C, Fig 2 | no state enum; ownership is binary + steps | MINOR GAP | Implement or reframe as design space |
| Eq. (3) `Area/σ_GPS` → 35–60× | §III.C, Abstract, §I, §VII | dimensionally inconsistent; res-10 implementation | CURRENT | **Replace equation + recompute (§7)** |
| Four Solidity contracts | §III.D, §IV.C | outside this repository | EXTERNAL BLOCKCHAIN | Keep with external-artifact flag |
| Base Sepolia deployment | §III.D, Abstract | outside this repository | EXTERNAL BLOCKCHAIN | Keep with external-artifact flag |
| 94.2% coverage / 51 Foundry tests | Abstract, §IV.C, §V.A, Table III | no Foundry/Solidity in repo | EXTERNAL BLOCKCHAIN | Keep only with artifact |
| 2.1 s median / 3.8 s p95 / $0.004 | Abstract, §V.A, Table III | no artifact | EXTERNAL BLOCKCHAIN | Keep only with artifact |
| ERC-721 / ERC-2981 / 5% royalty / rarity tiers | §III.D, Table II | outside this repository | EXTERNAL BLOCKCHAIN | Keep, subsystem-scoped |
| Marketplace dApp stack | §IV.C | outside this repository | EXTERNAL BLOCKCHAIN | Keep, subsystem-scoped |
| IPFS metadata | §III.B, §III.D | outside this repository | EXTERNAL BLOCKCHAIN | Keep, subsystem-scoped |
| Ownership integration boundary | §IV.D (as Game Bridge) | no such endpoint in core repo | FUTURE | **Reframe as the interface concept** |
| XGBoost implemented | §III.E | `tools/synthetic_fitness/`, dev-only | CURRENT | Keep |
| Challenge-ranking target | §III.E, §V.C | target is `inactive_next_3d` | CURRENT | **Correct to disengagement prediction** |
| 3,200 events | §V.C | 5,400 daily rows (30×180) | CURRENT | **Correct to 5,400** |
| 200 test samples | §V.C, Table V | 510 test rows | CURRENT | **Correct to 510** |
| Precision 72.8% | §V.C, Table V | 0.7375 | CURRENT | **Correct to 73.8%** |
| Recall 87.7% | §V.C, Table V | 0.9289 | CURRENT | **Correct to 92.9%** |
| Specificity 48.7% | §V.C, Table V | 0.7085 (newly computed) | CURRENT | **Correct to 70.8%** |
| F1 = 0.796 | §V.C, Table V | 0.8222 | CURRENT | **Correct to 0.822** |
| Accuracy 72.5% | §V.C, Table V | 0.8118 | CURRENT | **Correct to 81.2%** |
| Importance 0.118 / 0.075 | §V.C, §VI.A | 0.3818 (`goal_steps`), 0.3253 (`steps_7d_avg`) | CURRENT | **Correct features and values** |
| TF-IDF retrieval | §III.E, §IV.B, §V.D | dense Gemini embeddings, 1536-d | CURRENT | **Replace with dense retrieval** |
| 52-statement knowledge base | §V.D | 6 curated documents | CURRENT | **Correct to 6 documents** |
| 512-feature vocabulary | §V.D | 1536-dim embeddings | CURRENT | **Replace with embedding dim** |
| Top-3 retrieval | §III.E, §V.D | `coach_top_k = 4` | CURRENT | **Correct to top-4** |
| Template-based generation | §III.E, §V.D | `coach/service.py:117` live LLM call | CURRENT | **Replace with LLM generation** |
| LLM integration "planned" | §II.D, §III.E | implemented, Gemini 2.5 Flash default | CURRENT | **Correct: implemented** |
| Retrieval 1.0 ms / template 0.5 ms | §V.D | no timing artifact | UNVERIFIED | Remove or measure |
| Faithfulness 0.49 | §V.D, §VI.B | no faithfulness metric exists | REMOVE | **Delete** |
| pgvector + HNSW cosine | not in paper | migration 0003, `service.py` | CURRENT | **Add** |
| Similarity threshold | not in paper | `config.py:78` = 0.50 | CURRENT | **Add** |
| 13,192 RPS / p99 11 ms | Abstract, §I, §V.B, Table IV | no load-test artifact | UNVERIFIED | Remove or benchmark |
| 12,265 RPS / 40.3 ms / p99 73 ms | §V.B | no artifact | UNVERIFIED | Remove or benchmark |
| MongoDB query benchmarks | §V.B | no MongoDB | REMOVE | **Delete** |
| Single Node.js process | §VI.B | Python only | REMOVE | **Delete** |
| Nginx / PM2 / TLS | §IV.D | not present | FUTURE | Move to future architecture |
| Pilot n=20, 11/9, 2 weeks | §V.F, Table VII | no data in repository | UNVERIFIED | Human evidence required |
| U = 87.5 / 82.0, p = .003/.006, d = 1.96/1.82 | §V.F | no data | UNVERIFIED | Human evidence required |
| Retention 82% vs 44% | Abstract, Table VII | no data | UNVERIFIED | Human evidence required |
| 8 of 11 / 5 of 11 debrief counts | §V.F | no data | UNVERIFIED | Human evidence required |
| Tests: 417 backend / 332 Android | not in paper | `pytest --collect-only` = 417; 332 `@Test` | CURRENT | **Add** (real, verifiable) |

---

## 5. ML Recalculation

### 5.1 Method note — how these numbers were produced

The repository stores only a **summary JSON** (`tools/synthetic_fitness/output/xgboost_experiment_results.json`); it does **not** persist per-row predictions or labels. The metrics below were therefore **recomputed by re-executing the experiment pipeline in memory** against the on-disk feature CSV and raw dataset CSV, using the pipeline's own functions, and then computing the full confusion matrix — including metrics the JSON never stores.

Reproducibility rests on the pipeline being fully deterministic, which it is by construction: fixed `seed = 42`, `nthread = 1`, fixed 200 boosting rounds, **no early stopping**, no hyperparameter sweep, and the classification threshold selected on validation only and then frozen. Re-execution reproduced every value in the committed JSON **exactly** (e.g. test precision 0.737542, recall 0.928870, accuracy 0.811765, F1 0.822222, ROC-AUC 0.913354), confirming the recomputation is faithful.

> **Standing caveat that must appear in the paper.** The dataset is **synthetic**. The pipeline's own header states its numbers "are NOT evidence of real-user predictive performance and must never be presented as such."

### 5.2 Dataset and task (verified)

| Property | Value | Source |
|---|---|---|
| Data provenance | **Synthetic** — 30 simulated users × 180 days | `generator.py`; `output/synthetic_fitness_dataset.csv` = 5,400 rows |
| Feature artifact | `output/synthetic_fitness_features.csv` = 5,400 rows | on disk |
| Target | `inactive_next_3d` — user inactive on **all** of the next 3 days | `target.py` `TARGET_NAME` |
| Prediction horizon | 3 days | `HORIZON_DAYS = 3` |
| Features | **21** `MODEL_FEATURES`, purely historical (days ≤ D) | `features.py` |
| Model | XGBoost gradient-boosted trees, `binary:logistic` | `experiment.py` |
| Hyperparameters | `max_depth 4`, `eta 0.1`, `subsample 1.0`, `colsample 1.0`, `λ 1.0`, `α 0.0` | JSON `model_params` |
| Rounds | 200, fixed, no early stopping | `NUM_BOOST_ROUND = 200` |
| Seed | 42 | `SEED = 42` |
| Class weighting | none (train prevalence 45.5% is balanced) | JSON |
| Threshold | **0.27**, argmax-F1 over 0.01–0.99 grid **on validation only**, then frozen | recomputed |
| Validation use | never passed to `xgb.train` — structural, not conventional | `fit_model()` |

### 5.3 Time-aware splits with embargo (verified)

| Split | Rows | Positives | Prevalence | Date range |
|---|---|---|---|---|
| Train | 4,110 | 1,870 | 45.50% | ≤ 2025-05-17 |
| *Embargo* | *excluded* | — | — | *2025-05-18 … 2025-05-20 (3 days = horizon)* |
| Validation | 600 | 267 | 44.50% | 2025-05-21 … 2025-06-09 |
| Test | **510** | 239 | 46.86% | 2025-06-10 … 2025-06-26 |

The embargo is asserted programmatically (`_verify_split_integrity`): no training row's 3-day target window may reach into validation. This is a genuine methodological strength and should be stated in the paper — it is the kind of detail that raises confidence in an ML subsection.

### 5.4 XGBoost — full recomputed metrics

**Test set (n = 510), threshold 0.27, confusion matrix TP = 222, FP = 79, TN = 192, FN = 17:**

| Metric | Value | Formula / note |
|---|---|---|
| Precision | **0.737542** | TP/(TP+FP) = 222/301 |
| Recall (TPR) | **0.928870** | TP/(TP+FN) = 222/239 |
| **Specificity (TNR)** | **0.708487** | TN/(TN+FP) = 192/271 — **newly computed** |
| F1 | **0.822222** | 2PR/(P+R) |
| Accuracy | **0.811765** | (TP+TN)/n = 414/510 |
| ROC-AUC | **0.913354** | Mann-Whitney U with midrank ties |
| PR-AUC | **0.908521** | threshold-grouped average precision |
| Brier | **0.118374** | mean squared error of probabilities |
| Balanced accuracy | **0.818679** | (TPR+TNR)/2 — newly computed |
| MCC | **0.646711** | (TP·TN−FP·FN)/√((TP+FP)(TP+FN)(TN+FP)(TN+FN)) — newly computed |
| NPV | **0.918660** | TN/(TN+FN) = 192/209 — newly computed |
| FPR | **0.291513** | FP/(FP+TN) = 79/271 — newly computed |

**Validation set (n = 600), same frozen threshold, TP = 261, FP = 114, TN = 219, FN = 6:**

| Metric | Value |
|---|---|
| Precision | 0.696000 |
| Recall | 0.977528 |
| Specificity | **0.657658** |
| F1 | 0.813084 |
| Accuracy | 0.800000 |
| ROC-AUC | 0.931347 |
| PR-AUC | 0.928060 |
| Brier | 0.100204 |
| MCC | **0.652036** |
| Balanced accuracy | **0.817593** |

### 5.5 Baselines (test set) — the comparison the paper is missing

| Method | ROC-AUC | PR-AUC | Accuracy | Precision | Recall | Specificity | F1 | Brier |
|---|---|---|---|---|---|---|---|---|
| Majority | 0.500 | 0.469 | 0.531 | 0.000 | 0.000 | 1.000 | 0.000 | 0.249 |
| Persistence (`active_today == 0`) | 0.795 | 0.714 | 0.796 | 0.782 | 0.782 | 0.808 | 0.782 | 0.204 |
| **XGBoost** | **0.913** | **0.909** | **0.812** | 0.738 | 0.929 | 0.708 | **0.822** | **0.118** |

**This is the paper's strongest ML result and it is currently absent from the manuscript.** XGBoost exceeds a strong persistence baseline by **+0.118 ROC-AUC** on test, with a validation/test ROC-AUC gap of only **0.018** — the experiment's own pre-registered success criterion (test ROC-AUC ≥ persistence + 0.05) **passes**. Reporting the baseline is what turns "our model scored 0.91" into an actual finding.

Note honestly that persistence has *higher* specificity (0.808 vs 0.708) and precision (0.782 vs 0.738) — XGBoost wins on ranking quality (ROC-AUC, PR-AUC) and on Brier calibration, not on every threshold metric. Saying so strengthens credibility.

### 5.6 Feature importance (gain share, top 10 of 19 reported)

| Rank | Feature | Gain share |
|---|---|---|
| 1 | `goal_steps` | 0.381765 |
| 2 | `steps_7d_avg` | 0.325284 |
| 3 | `hexes_owned` | 0.023068 |
| 4 | `active_minutes_7d_avg` | 0.021173 |
| 5 | `defense_ratio_7d` | 0.020864 |
| 6 | `days_since_active` | 0.020282 |
| 7 | `defense_steps_7d` | 0.019111 |
| 8 | `losses_7d` | 0.018132 |
| 9 | `activity_days_7d` | 0.017446 |
| 10 | `active_minutes_3d_avg` | 0.017309 |

**Interpretation to use in the paper:** two features account for **~71%** of total gain — the user's step goal and their recent activity level. Territorial features (`hexes_owned`, `defense_ratio_7d`, `defense_steps_7d`, `losses_7d`, `captures_7d`, `territory_change_7d`) collectively contribute only a small fraction. This is a **negative result about the territorial features** and should be reported as such: on synthetic data, gamification-derived signals added little beyond raw activity volume. It is a legitimate limitation and a concrete motivation for the future real-user retraining.

### 5.7 Calibration

Test-set reliability by probability bin:

| Bin | n | Mean predicted | Observed rate |
|---|---|---|---|
| [0.0, 0.2) | 189 | 0.029 | 0.053 |
| [0.2, 0.4) | 53 | 0.307 | 0.434 |
| [0.4, 0.6) | 95 | 0.503 | 0.590 |
| [0.6, 0.8) | 44 | 0.679 | 0.568 |
| [0.8, 1.0) | 129 | 0.973 | 0.969 |

The model is well-calibrated in the extremes and under-confident in the mid-range. The conservative threshold (0.27, chosen for F1) is the reason recall is high and precision moderate — worth one sentence, because it explains the precision/recall asymmetry without hand-waving.

### 5.8 How to reframe the ML section (do not discard the motivation)

The paper's theoretical motivation — *adaptive coaching should be driven by predicted user state rather than static rules* — is sound and is **not** what the experiment tests. The honest framing that preserves the motivation:

> The coaching pipeline requires a signal for **when** to intervene. We therefore evaluate, as a feasibility study, a gradient-boosted model that predicts 3-day disengagement from historical behavioural features. On synthetic data with time-aware splits and a validation-frozen threshold, the model substantially outperforms a persistence baseline (ROC-AUC 0.913 vs 0.795, Brier 0.118 vs 0.204). This establishes the pipeline end-to-end; **ranking specific challenges** — the longer-term goal — requires real-user interaction logs and is planned.

Required edits, by location:
- **Abstract** — replace the challenge-recommendation claim.
- **§III.E** — reframe Stage 1 as behavioural-state prediction feeding coaching timing; keep challenge ranking as the planned extension.
- **§V.C** — full replacement with §5.4–5.7 tables.
- **§VI.A** — correct the feature-importance sentence.
- **§VI.B** — add the synthetic-data limitation explicitly and the weak territorial-feature finding.
- **§VII** — future work item 2 becomes "extend behavioural prediction toward challenge ranking on real-user logs".

---

## 6. RAG Revision

### 6.1 CURRENT PAPER CLAIM

> "a knowledge base of expert-curated motivational statements is indexed with **TF-IDF**, the user's context is encoded as a query, the **top-three** most relevant statements are retrieved via cosine similarity, and a **template-based generator** assembles a personalised message; production LLM integration (e.g. LLaMA-3-class models) for neural generation is the **primary planned upgrade**." (§III.E; §IV.B "TF-IDF retrieval pipeline"; §V.D "52-statement knowledge base indexed across a **512-feature vocabulary**: mean retrieval latency **1.0 ms** … **0.5 ms** … token-overlap **faithfulness score of 0.49**")

### 6.2 ACTUAL IMPLEMENTATION (verified)

| Aspect | Implemented | Where |
|---|---|---|
| Embedding model | Google **`gemini-embedding-001`** | `core/config.py:54` |
| Embedding dimension | **1536** | `rag/constants.py:18` (frozen into the schema by migration 0003) |
| Vector store | **pgvector** column on PostgreSQL; **HNSW** index (`vector_cosine_ops`) | `alembic/versions/0003_rag_knowledge_base.py` |
| Fallback | pure-Python cosine on SQLite/test path — same ranking definition | `rag/service.py` |
| Similarity | **cosine** | `rag/service.py` |
| Top-k | **4** | `core/config.py:79` (`coach_top_k`) |
| Similarity threshold | **0.50** | `core/config.py:78` |
| Corpus | **6 curated documents** (WHO/CDC-derived public-health guidance), single chunk each at default chunking | `rag/corpus.py`; `rag/README.md` |
| Chunking | character-based, size 1200 / overlap 150 | `rag/constants.py` |
| LLM provider | **Gemini `gemini-2.5-flash`** default; AgentRouter/`deepseek-v4-flash` alternative | `core/config.py:55-66`, `coach/llm.py` |
| Generation | real LLM call on a grounded prompt (context + retrieved knowledge + safety instructions) | `coach/service.py:117` |
| Validation | response length capped at 4000 chars; prompt constrained against medical advice | `coach/service.py:47`, `coach/prompt.py` |
| Caching | in-process cache keyed by user + **context fingerprint**; only validated responses cached; failures never cached | `coach/cache.py`, `coach/service.py` |
| Retrieval evaluation | **Recall@k** only | `rag/evaluation.py` |

**No TF-IDF, no 52 statements, no 512-feature vocabulary, no top-3, no template generator, no faithfulness metric anywhere in the repository.** The live-coach evaluation tool explicitly declines to convert subjective quality into a score.

### 6.3 RECOMMENDED PAPER DESCRIPTION

Replace §III.E Stage 2, §IV.B's recommendation-service sentence, and §V.D with something at this level:

> **Stage 2 — Retrieval-augmented message generation.** Coaching messages are grounded in a curated corpus of public-health physical-activity guidance. Each corpus document is embedded with a dense sentence-embedding model into a 1536-dimensional vector and stored in PostgreSQL via pgvector, which serves approximate nearest-neighbour search over an HNSW cosine index. At generation time the user's context is encoded as a query, the most similar passages above a similarity floor are retrieved, and the model is instructed to ground its message in that retrieved context. A production language model then generates the message under explicit safety constraints; the prompt directs the model away from medical advice, and responses are length-validated before being returned. Generations are cached per user against a context fingerprint, and only validated responses are cached.

**Future work for this section (genuinely not implemented):** corpus expansion beyond the current small curated set; retrieval-quality evaluation beyond Recall@k; re-ranking; and larger-scale evaluation of coaching faithfulness and safety.

**Explicitly delete:** the TF-IDF description, `52 statements`, `512-feature vocabulary`, `top-three`, `template-based generator`, `1.0 ms`, `1.2 ms`, `0.5 ms`, `faithfulness 0.49`, "planned LLM integration", "FAISS-based dense retrieval replacing TF-IDF" (the dense path already exists).

**Retain:** the two-stage *shape* (predict → generate); the RAG citation [13]; the health-coaching faithfulness/safety citation [26] — re-pointed at the implemented safety constraints rather than a planned upgrade.

---

## 7. H3 / Privacy Revision

### 7.1 Current resolution

- **Client capture:** `HexCaptureEngine.kt:136` — `h3Resolution = 10`
- **Server map:** `map/service.py:19` — `H3_RESOLUTION = 10`, with the comment *"The mobile client captures territory at H3 resolution 10"*
- **Paper says:** resolution 9 (abstract, §II.C, §III.C, §IV.A)

**Action:** the paper must state resolution **10** as the implemented configuration. If the authors prefer to keep 9 as a design target, the paper must say so explicitly and label 10 as what is deployed — but it cannot describe 9 as current.

### 7.2 Current sampling interval

- `LocationTrackingManager.kt:25-26` — `updateIntervalMs = 2_000L`, `minUpdateIntervalMs = 1_000L`, `Priority.PRIORITY_HIGH_ACCURACY`
- The capture engine (`HexCaptureEngine.kt:175`) subscribes with the **default**, i.e. 2 s.
- **Paper says:** 10-second intervals (abstract, §III.C, §IV.A).

**Action:** correct to **2 s** (≈0.5 Hz). This is a straightforward factual correction and, if anything, strengthens the privacy argument (denser sampling means the coarsening does more work) — present it that way rather than as a concession.

### 7.3 Current cell geometry (measured)

Measured in this repository using the same `h3` library version the backend uses (`h3==4.5.0`), sampling 696 cells globally:

| Resolution | Mean cell area | Mean cell edge | Range of edge |
|---|---|---|---|
| **9** | 0.1053 km² | **200.8 m** (library's own `average_hexagon_edge_length`) | measured 164–221 m |
| **10** (implemented) | 0.0150 km² | **75.9 m** | measured 62–84 m |

Verified consistency: mean area matches `(3√3/2)·s²` for the reported mean edge, so these figures are internally coherent.

> **Important discrepancy to resolve in the paper.** The manuscript states res-9 cells have a **174 m** average edge. That figure does **not** match the `h3` library function the implementation itself calls (`map/service.py:50` calls `h3.average_hexagon_edge_length`), which returns **200.8 m** at res 9. The 0.1 km² area figure *is* correct. The authors should either (a) cite H3's published documentation table consistently and state that source, or (b) use the library's value. Do not mix the two.

### 7.4 Mathematical validity of the current metric

Eq. (3) reads:

```
A(g,r) = Area(H3cell(latLngToCell(φ,λ,r))) / σ_GPS
```

**This is dimensionally invalid as a dimensionless ambiguity factor.** Area carries units of m², σ_GPS carries units of m; the quotient therefore carries units of **metres**, not a pure number. Evaluated with the paper's own stated inputs (0.105 km², σ = 3 m) it yields ≈ 3.5 × 10⁴ — roughly three orders of magnitude away from the claimed 35–60×. The equation cannot produce the number attributed to it.

### 7.5 Data handling — the one place the privacy claim needs qualification

The paper's design goal (1) states unconditionally that *"raw GPS coordinates must never leave the device, only H3 cell identifiers are transmitted."* This holds for the **run-sync path** (`POST /api/v1/runs/sync` carries hex IDs and step counts only) and for storage (no latitude/longitude columns in the local database).

It does **not** hold universally: `GET /api/v1/map/viewport` transmits `min_lat`, `min_lng`, `max_lat`, `max_lng` (`FitQuestApi.kt:26-31`; `map/schemas.py:11-14`) — a raw-coordinate bounding box of the user's current map view.

This is a **bounded and defensible** exception (a viewport rectangle is coarser than a trace and is not persisted as a movement history), but the paper must not state an absolute that a reader can falsify from the API surface. Recommended wording:

> Raw GPS coordinates are never stored on the device or transmitted as a movement trace: the capture path performs H3 abstraction on-device and transmits only cell identifiers and step counts. The single exception is the map viewport query, which sends a bounding box for the currently displayed region so that the server can return the relevant hexes; this rectangle is not retained as a location history.

### 7.6 Recommended replacement equation (defensible, dimensionally valid)

The ambiguity introduced by abstraction is a **length ratio**, not an area ratio. Define the linear location-quantisation factor:

```
A(r) = L(r) / σ_GPS                                        (3)
```

where `L(r)` is the mean H3 cell edge length at resolution `r` and `σ_GPS` is the positioning accuracy of the device.

**Step 1 — confirm the formula reproduces the paper's existing number.** With the manuscript's own stated edge length (174 m) and a consumer GPS accuracy range of 3–5 m:

- 174 / 3 = **58.1**
- 174 / 5 = **34.9**

→ **≈ 35–58×**, which is the paper's stated "35–60×". The original number is therefore *recoverable* from a valid formula; only the formula as printed is wrong. **The 35–60× figure need not be abandoned — it needs a correct derivation and an explicit σ range.**

**Step 2 — report the value for the resolution actually implemented.** Using the library value at res 10 (75.9 m) and σ ∈ [3,5] m:

- 75.9 / 3 = **25.3**
- 75.9 / 5 = **15.2**

→ **≈ 15–25×**.

**Recommended presentation.** State the formula, state the σ range, and give a two-row table:

| Resolution | Mean cell edge L(r) | Linear quantisation factor A = L/σ, σ ∈ [3,5] m |
|---|---|---|
| 9 (design alternative) | 200.8 m (lib) / 174 m (H3 table) | 40–67× (lib) / **35–58×** (table) |
| **10 (implemented)** | **75.9 m** | **15–25×** |

### 7.7 If the authors prefer to drop the number entirely — the fallback

If no formulation is settled before submission, **remove only the numerical factor**, keeping the contribution:

> … on-device H3 abstraction at a cell resolution whose linear scale (tens of metres) exceeds consumer GPS precision by more than an order of magnitude, so that a reconstructed trajectory resolves only to the containing cell rather than to a position within it.

**Do not remove the privacy-by-abstraction contribution.** The contribution is architectural — *the abstraction happens on-device, before transmission* — and does not depend on any particular factor. Removing the theory to fix a number would be the wrong trade.

### 7.8 Claims requiring external verification (do not assert from this repository)

- *"[23] … resolution-9 H3 cells reduce re-identification probability below 0.5% for single-day trajectories"* — external citation; keep as a citation of prior work, verify the source text before submission.
- *"making precise location reconstruction from H3 trajectories structurally infeasible [22], [23]"* — a strong claim resting on citations; soften to "substantially constrained" unless the authors can support "structurally infeasible".

---

## 8. Territory Model Revision

The theoretical territory concept is retained. What changes is the *tense*: which mechanics are described as implemented, which as small additions worth building, which as design space.

### 8.1 CURRENT — implemented step-based turf war

| Mechanic | Implemented behaviour | Location |
|---|---|---|
| Capture | Unclaimed hex → owner = user; **+50 XP**; defence score initialised to the steps walked in that hex | `runs/service.py` |
| Reinforce | Own hex → defence score **increases** by steps walked; **+10 XP** | `runs/service.py` |
| Steal | Rival hex → ownership flips **iff** `steps_walked > defense_score_steps`; **+100 XP**; defence score reset to the winner's steps; `times_stolen += 1` | `runs/service.py` |
| State | Ownership is **binary** (owned / not owned) plus a numeric defence score. No lifecycle enum | `map/models.py` |
| Payload | Client sends `hexes_to_steps` (H3 id → steps). No coordinates | `runs/schemas.py` |

**This is a coherent, publishable mechanic in its own right** — a *step-denominated contest for territory*, where ownership is defended by the volume of walking previously invested in a hex. That is a genuinely different design from health-based turf war and should be described as the contribution it is.

### 8.2 MINOR GAP — implementable now, without architectural change

Each of these is a small, local change to existing modules. **None is implemented, and none is proposed here as work to be done by this audit** — they are candidates for the authors to accept or decline.

| Paper mechanic | Current status | Exact location affected | Effort | Paper section | Keep in final paper? |
|---|---|---|---|---|---|
| **Distance threshold δ** | Not implemented | `HexCaptureEngine` (client, accumulates per-hex distance) or `runs/service.py` | Small — the client already has positional fixes per hex; adding a metres-in-hex accumulator is a local addition | §III.C | Yes, if implemented; otherwise design space |
| **Dwell threshold τ** | Not implemented | Same as above | Small — requires timing per hex, which the capture engine can derive from fix timestamps | §III.C, Fig. 2 | Yes, if implemented |
| **Capture score C = αD + βT** | Not implemented | Would generalise the existing capture condition | Small-to-moderate — replaces a step comparison with a weighted score; both inputs become available once δ and τ exist | §III.C, Eq. (1) | Yes, if implemented |
| **Reinforcement semantics** | Implemented as step addition | `runs/service.py` | Already done | §III.C | Yes — describe actual |
| **Territory visual legend** | 4-layer scheme, no legend in-app | `CurrentRunScreen.kt` | Small — UI only | §IV.A | Yes |
| **Ownership-state API field** | Binary + defence score | `map/schemas.py` | Small — an added field | §III.C | Yes |

**Recommendation on the health/decay family:**

| Paper mechanic | Current status | Category | Recommendation |
|---|---|---|---|
| Health `H₀ = 100` | Not implemented | **MINOR GAP** if adopted as a *defence reservoir*; **MAJOR** if adopted literally as HP | Either map it onto the existing defence score (small), or present as design space |
| Decay `λ = 10 HP/day` | Not implemented | **MINOR GAP** — a scheduled decrement on an existing numeric column | Implementable with a small periodic job; genuinely valuable because it creates the revisit incentive the pilot debrief reportedly observed |
| Attack damage 30 HP | Not implemented | **MINOR GAP** — a decrement in the existing steal branch | Small |
| Five lifecycle states (FSM) | Not implemented | **MINOR GAP** — derivable as a *view* over (owner, defence score, last-defended timestamp) rather than new storage | Recommended: present as a derived state model, which is honest and cheap |

> **Key structural insight for the authors.** The existing `defense_score_steps` column is already a *scalar resource that decays in relevance and can be overcome*. The paper's health/decay model is therefore **not a different architecture** — it is the same architecture with the resource reinterpreted and a time term added. That is why these belong in MINOR GAP rather than FUTURE. The one genuinely large decision is whether to keep the resource **step-denominated** (current, and distinctive) or **time-decaying** (paper's model). Recommend: keep step-denomination as the primary mechanic and add *decay* on top, which preserves both the implementation and the paper's theoretical contribution.

### 8.3 MAJOR FUTURE EXTENSIONS

- Seasons and territory reset cycles.
- Cross-user alliance/team territory.
- Anti-cheat and step-plausibility enforcement at scale.
- Territory economy beyond XP (the on-chain ownership linkage).

### 8.4 Exact paper edits for §III.C

- Replace the five-state FSM paragraph with: the implemented step-contest mechanic **plus** a clearly-labelled design-space paragraph introducing dwell/distance/decay as extensions.
- Equations (1) and (2): retain **only** if implemented; otherwise move to a "design space" paragraph and label them as proposed mechanics, not the deployed model. An equation presented as the system's model that the system does not implement is the single most damaging kind of claim in a systems paper.
- Fig. 2 (territory FSM): see §14.2.

---

## 9. Blockchain Revision

**The blockchain section stays.** The task is to re-scope it, not to remove it or to re-derive its internals.

### 9.1 What can remain exactly as written

These are properties of the subsystem as designed and are unaffected by this repository's scope:

- The four contracts and their names (`TerritoryNFT`, `TerritoryMarketplace`, `TerritoryAuction`, `TerritoryPaymentRouter`).
- ERC-721 + ERC-2981 with a 5% royalty; `MINTER_ROLE`-gated minting; IPFS-pinned metadata.
- Marketplace mechanics: fixed-price listings, platform fee, re-entrancy protection; English auction with anti-snipe extension and minimum bid increment; Checks-Effects-Interactions escrow [20].
- ETH→USDC payment routing.
- Rarity distribution and the MYTHIC auction-only rule (Table II).
- The Base L2 rationale [18] in §II.B.

### 9.2 What requires external verification before the claim can stand

Mark these explicitly as resting on artifacts held with the blockchain subsystem. They are **not** contradicted by this repository — they are simply not evidenced *by* it:

| Claim | Where | Required artifact |
|---|---|---|
| Four contracts **deployed and verified on Base Sepolia** | Abstract, §III.D, §IV.C | Deployment addresses + explorer verification links |
| **51 Foundry tests**, **94.2% line coverage** | Abstract, §IV.C, §V.A, Table III | Test suite + coverage report |
| **2.1 s** median / **3.8 s** p95 confirmation | §V.A, Table III | Transaction timing log (n = 50) |
| **$0.004** average gas per mint | Abstract, §V.A, Table III | Gas receipts |
| Re-entrancy and anti-snipe "verified" | Table III | Test names/assertions |

**If the artifacts cannot be produced**, the recommended fallback is to keep the *design* claims (which are sound and citable) and drop the *measurement* claims, exactly as with the backend benchmarks. The paper would then say the ownership layer "is specified and implemented as a separately maintained subsystem; its deployment and performance characteristics are reported elsewhere" — honest, and it costs the paper nothing it can actually support.

### 9.3 How to word the integration boundary

Add a short subsection (or extend §III.D) stating the boundary explicitly:

> **Ownership interface.** The core application does not embed the ownership layer's implementation. It interacts with it through a narrow interface with two responsibilities: requesting that a captured territory be minted as an owned asset, and querying current ownership for display. Everything else — contract internals, token standard details, marketplace and auction mechanics, metadata storage, chain selection — is encapsulated behind that interface. This separation is deliberate: the contracts can be upgraded, extended with new tiers, or migrated to a different network without changes to the mobile or backend core, and the core application degrades gracefully to purely local territory when the ownership layer is unavailable, as it does during offline capture.

This paragraph is the whole fix. It (a) removes the implication that the core repo hosts Solidity, (b) preserves the blockchain contribution, (c) states a real and defensible software-engineering property, and (d) converts "blockchain is missing from the repo" from a weakness into a stated design decision.

### 9.4 Decoupling rules to state (and to honour in the prose)

- Contract changes must not force core-application changes → the paper must not describe core data models in terms of token standards.
- Core changes must not force contract changes → territory mechanics should not be described as requiring contract redeployment.
- Blockchain-specific detail stays in §III.D/§IV.C → do not leak gas, chain IDs, or contract names into the core-architecture sections (§III.B) or the abstract's architecture sentence.

### 9.5 What must not be done

- Do **not** delete the blockchain section because Solidity is absent from this repository.
- Do **not** redesign the blockchain architecture.
- Do **not** invent deployment addresses, transaction hashes, or coverage figures.
- Do **not** inspect or modify the separate blockchain project.

---

## 10. Backend Revision

### 10.1 Final recommended technology description

Use this as the canonical "backend" paragraph, derived entirely from the repository:

> The backend is a single **FastAPI** application written in **Python**, organised into domain modules with dedicated routers for run ingestion, territory/map queries, user profiles, leaderboards, coaching, and retrieval. Persistence uses **PostgreSQL** (hosted on **Supabase**) through **SQLModel/SQLAlchemy** with **Alembic** migrations. Requests are authenticated with access tokens issued by Supabase Auth: the backend verifies each token's signature against the project's published JWKS using **ES256**, and enforces audience, issuer, expiry, and subject claims — no password material or shared secret is held by the backend. Coaching events are dispatched by an in-process trigger engine with per-trigger cooldowns and bounded deduplication, and delivered to the client over a **WebSocket** channel; generated coach responses are memoised in an **in-process cache keyed by a context fingerprint**. Retrieval uses **pgvector** with an **HNSW cosine index** over **dense embeddings**.

### 10.2 Explicit resolutions

| Item | Resolution |
|---|---|
| **FastAPI** | Keep. Accurate. One application, modular. |
| **Python** | Keep. Accurate. |
| **Supabase** | Keep — and name it, since it explains the authentication boundary. |
| **PostgreSQL** | Keep. Accurate. |
| **Authentication** | Rewrite: Supabase issues, backend verifies. Delete "Auth Service handles registration, login, and JWT issuance". |
| **ES256** | Add. Delete HS256 everywhere. |
| **Current event handling** | In-process trigger engine + WebSocket transport. Kafka → future architecture subsection. |
| **Current caching** | In-process fingerprint-keyed cache. Delete Redis. |
| **Current RAG** | Dense embeddings + pgvector + live LLM (§6). |
| **"microservices"** | Replace with "modular application"; put decomposition in future architecture. |
| **Node.js / Express / Helmet / PM2 / Nginx / MongoDB / Redis** | **Delete from all implementation and evaluation prose.** These appear only as text to be removed; they may be mentioned nowhere else. |

### 10.3 Kafka — how to keep the idea without claiming it

Move to §III.B "Target architecture and planned evolution", phrased as:

> The current implementation dispatches coaching and territory events in-process, which is appropriate for a single-node deployment but couples event production to the request lifecycle. As the system scales, event processing is intended to move to a **distributed log** (e.g. Apache Kafka), decoupling location, capture, and coaching-trigger events from the services that consume them and allowing those consumers to be scaled and deployed independently. This target architecture is designed for, but not deployed in, the current system.

This preserves the architectural vision, states the rationale (which is the research-relevant part), and makes a claim that is true.

---

## 11. Security Revision

### 11.1 Implemented — can be honestly reported

| Property | Evidence |
|---|---|
| Asymmetric token verification | `security.py:35` — algorithm pinned to `["ES256"]` |
| No shared secret in the backend | Signature verified against JWKS public keys looked up by `kid` |
| Algorithm-confusion closed | Pinned algorithm list; a token naming a cheaper algorithm cannot be accepted |
| Audience enforced | `EXPECTED_AUDIENCE = "authenticated"` |
| Issuer enforced | `issuer=settings.supabase_jwt_issuer` |
| Expiry and subject required | `options={"require_exp": True, "require_sub": True}` |
| No credential material in backend | No bcrypt/passlib/argon2 anywhere; no password storage |
| Error responses are not oracles | Fixed failure message; tokens never logged |
| Account-scoped data | Requests scoped to the authenticated subject |
| Payload validation | Hex-ID payloads with plausibility validators on daily-activity snapshots |
| Mobile storage hardening | Credential redaction and `.gitignore` rules; recorded in `docs/agent_ledger.md` |
| Test coverage of the above | 417 backend tests including token-verification tests with real ES256 signatures and patched JWKS fetch |

**This is a genuinely strong and honest security story**, and it is better than the current paper's, because every claim is verifiable. The ES256/JWKS design in particular is worth stating in the paper: *asymmetric verification with no server-side secret* is a more interesting architectural decision than "we pinned HS256".

### 11.2 Needs verification before claiming

| Claim | Status |
|---|---|
| Rate limiting | Not implemented. Either implement or remove the claim. |
| CORS restriction | **Currently `allow_origins=["*"]` with `allow_credentials=True`.** The paper claims restriction — the paper and the code currently disagree. The paper must either report allow-all (weak) or the authors implement restriction (small change). **Recommend implementing** — it is a small config change and it makes the existing claim true. |
| Security headers | Not implemented. Helmet is Node-only — the claim is not portable. |

### 11.3 Future hardening

Rate limiting, security headers, secret management, production TLS, penetration testing, dependency-scanning automation, abuse/anti-cheat protection.

### 11.4 The audit table (Table VI)

**Remove Table VI** unless an audit is actually performed against the current system. The existing table describes findings from a Node.js/MongoDB stack (NoSQL operator injection, Helmet headers, npm audit, ZAP) that does not describe this project. Reporting remediation counts for a system that was never audited, against vulnerabilities that do not apply to the stack described, is the highest-risk claim in the manuscript.

**Alternative that preserves the section's value:** replace the findings table with a **security-design** table — property, mechanism, evidence — covering §11.1. This reads as a stronger paper because every row is checkable, and it keeps a "security" subsection without an unsupported audit.

---

## 12. Experimental Evaluation Revision

### 12.1 Experiments for which evidence exists now

| Experiment | Evidence | Action |
|---|---|---|
| Behavioural prediction (XGBoost) | Full artifact + independently reproduced | **Report** with §5 numbers and the baseline comparison |
| Retrieval quality | `Recall@k` implemented in `rag/evaluation.py` | **Report** if a run is captured; otherwise describe the methodology |
| Test suites | 417 backend tests; 332 Android `@Test` across 40 files | **Report** as an engineering-quality indicator |
| Territory rules | Behavioural tests in the suite | **Report** as correctness evidence |

### 12.2 Experiments that can reasonably be run now (lightweight, reproducible)

1. **Backend latency benchmark** — replace the deleted 13,192 RPS table with a *modest, honest, reproducible* measurement: request latency for the health, viewport, leaderboard, and coach endpoints against a local instance, with the environment and method stated. Even a few hundred requests per endpoint supports a real (if unexciting) claim, and unexciting-and-true is correct here.
2. **On-device capture correctness** — a short field protocol measuring hex-assignment stability across a repeated route (how often the same walk yields the same cell sequence). This directly supports the privacy/abstraction claim with a *design-relevant* measurement rather than a throughput number.
3. **Retrieval Recall@k** — run the existing evaluation over a small labelled query set and report Recall@k. This replaces the deleted faithfulness score with a metric that exists.
4. **Ownership-interface integration test** — a documented end-to-end capture→mint flow across the boundary, if the subsystem is available. This is the experiment that would substantiate §9's integration claim.

**Change this from a numbers problem into an evaluation-design problem.** A short, well-described measurement is worth more than an impressive one that cannot be traced.

### 12.3 Unsupported experiments — remove or re-source

| Experiment | Action |
|---|---|
| Contract gas/latency (Table III numbers) | Re-source from blockchain artifacts, or remove the numbers |
| Backend throughput (13,192 / 12,265 RPS, Table IV) | **Remove** — no artifact; project's own SRS records that no load tests exist |
| MongoDB query benchmarks | **Remove** — no MongoDB |
| Security audit (Table VI) | Remove or replace with a design table (§11.4) |
| RAG latency + faithfulness | Remove |
| **Pilot study (Table VII)** | See §12.5 |
| Benchmark "up to 500 concurrent connections" | Remove (and it contradicts the same paper's §VI.B "tested to a ceiling of 500") |

### 12.4 Methodology that needs to be documented

Where experiments are retained, state: the environment, the dataset, the split rule, the threshold-selection rule, the baseline, the metric definitions, and the provenance of the data. The ML experiment already does all of this — **the paper should imitate its own experiment's rigour**. Copying that standard across §V is the single highest-value methodological improvement available.

### 12.5 Pilot study — HUMAN / EXTERNAL EVIDENCE REQUIRED

This repository contains **no** pilot artifacts. Nothing below is contradicted — it is simply unevidenced *here*. Record it in the paper's own terms as pending, or remove it.

| Item requiring external evidence | Value claimed |
|---|---|
| Sample size | n = 20 |
| Group split | FitQuest n = 11 / control n = 9 |
| Duration | two weeks |
| Design | between-subjects, randomised |
| Consent | verbal, institutional guidelines |
| Daily active minutes | 28.4 ± 5.2 vs 17.1 ± 4.8 |
| Sessions per week | 4.6 ± 1.2 vs 2.4 ± 0.9 |
| Motivation (1–7) | 5.1 ± 0.8 vs 3.2 ± 1.0 |
| 14-day retention | 82% vs 44% |
| Statistics | Mann-Whitney U = 87.5 (p = 0.003, d = 1.96); U = 82.0 (p = 0.006, d = 1.82) |
| Debrief counts | 8 of 11; 5 of 11 |
| Ethics approval | institutional review reference |

**If the authors can produce records → keep, and add the ethics approval reference.** If not → remove Table VII, Fig. 4, and every number above, and state the user study as future work. There is no third option: a fabricated or unverifiable user study is the one thing that can end a paper's publication.

**Note on internal consistency if retained:** the debrief reports participants checking "to verify their territories had not decayed or been captured" — but decay is not implemented (§8). If the pilot is retained, this observation describes a *perceived* mechanic and must be worded as participant perception, not as a system behaviour.

---

## 13. Tables To Keep / Modify / Remove / Add

### KEEP (unchanged)
- **Table I** — comparison of territorial fitness and coaching systems. *Keep the table; modify the FitQuest row (below).*

### MODIFY
- **Table I (FitQuest row)** — `H3-abstracted (35–60×)` → `H3-abstracted on-device (cell resolution)`; `Blockchain (Base L2)` → `Blockchain ownership (independent layer)`; `ML + RAG` → `RAG + LLM (implemented) · prediction (feasibility)`. Rationale: the row currently states the paper's own unverified measurements inside a comparison of *other* systems, and claims a coupling the architecture explicitly avoids.
- **Table II (rarity distribution)** — keep as-is, but move it under the blockchain subsystem subsection heading so its scope is unambiguous. Rationale: the content is fine; only its architectural placement is at issue.
- **Table III (blockchain performance)** → **split**. Keep the qualitative rows (`Re-entrancy protection`, `Anti-snipe boundary`) if artifacts exist; move the timing/gas/coverage rows into an explicitly external-artifact table or delete. Rationale: mixing designed properties with unverifiable measurements in one table is what makes the whole table untrustworthy.
- **Table V (XGBoost metrics)** — **replace entirely** with the recomputed table (§5.4), retitled to reflect the real task: *"Gradient-boosted 3-day disengagement prediction: test-set metrics (n = 510, synthetic data)"*. Add a baseline row set (§5.5). Rationale: current values are wrong for a different target.
- **Table VII (pilot outcomes)** — retain only with external evidence; otherwise remove.

### REMOVE
- **Table IV (per-endpoint backend latency)** — no artifact; describes endpoints from a stack (MongoDB-era `/api/territories`, `/api/users/login`) that does not match the implemented API surface. Rationale: unverifiable *and* inconsistent with the paper's own architecture.
- **Table VI (security findings before/after)** — describes an audit of a different stack. Rationale: highest-risk claim, no artifact; replace with a security-design table (§11.4).

### ADD
- **Table: XGBoost vs baselines** (test set, ROC-AUC / PR-AUC / accuracy / precision / recall / specificity / F1 / Brier). Rationale: turns a score into a finding, and is the strongest available ML evidence.
- **Table: H3 cell geometry and linear quantisation factor** by resolution. Rationale: makes the privacy claim reproducible and shows the design space.
- **Table: implemented territory mechanics** (capture / reinforce / steal, with XP and conditions). Rationale: replaces a health model that does not exist with the mechanic that does — and the mechanic is genuinely novel.
- **Table: security design properties** (property / mechanism / evidence). Rationale: substitutes checkable design facts for an unsupported audit.
- **Table: implemented technology stack**, if a compact version is not already implied by §IV. Rationale: gives reviewers a single place to check the paper against the artifact.

**Target count:** four tables removed or replaced, five added → the paper stays within a normal length envelope while every remaining table is defensible.

---

## 14. Figures To Keep / Modify / Replace / Add

### 14.1 Fig. 1 — System architecture: **MODIFY (significant)**

Currently depicts `Android → on-device H3 → Kafka → {Activity, Coaching, Blockchain} microservices → PostgreSQL, Redis/IPFS, Base L2`. Three of those tiers are wrong for the core.

**Required changes:**
- Replace the Kafka tier with the in-process event dispatch + WebSocket transport.
- Replace "three microservices" with one modular backend, and show the **target** architecture (Kafka + decomposition) as a **dashed, clearly-labelled future overlay** — reviewers respond well to a design that shows its own evolution.
- Remove Redis from the persistence tier; show PostgreSQL/Supabase with pgvector.
- **Move the blockchain layer outside the core boundary**, connected by a single labelled edge: `ownership interface`. This is the figure-level expression of §9 and is the most important single change in the paper's visuals.

### 14.2 Fig. 2 — Territory lifecycle FSM: **REPLACE or MODIFY**

Currently shows a five-state FSM (Unclaimed → Capturing → Owned ↔ Decaying → Neutral) with dwell/distance thresholds, 10 HP/day decay, and 30 HP attack damage. **None of these states or constants is implemented.**

- **If the minor gaps in §8.2 are implemented:** keep the FSM and it becomes accurate. This is the cleanest outcome.
- **If not:** replace with a **state diagram of the implemented mechanic** — `Unclaimed --(any steps)--> Owned(user, defence=s)`; `Owned --(own steps)--> Owned(defence += s)`; `Owned --(rival steps > defence)--> Owned(rival)` — and present the richer FSM as a labelled design-space figure, or drop it.

Do not leave a figure whose every label is false for the system described. Figures are read before prose.

### 14.3 Fig. 3 — Coaching pipeline: **MODIFY**

Currently shows Stage 1 XGBoost challenge ranking → Stage 2 TF-IDF retrieval → template generation.

**Required changes:** Stage 1 becomes behavioural-state prediction (`inactive_next_3d`); Stage 2 becomes dense embedding → pgvector HNSW cosine retrieval → grounded LLM generation, with the similarity threshold and top-k shown as parameters. Keep the two-stage structure — it is correct.

### 14.4 Fig. 4 — Pilot chart: **KEEP ONLY WITH EXTERNAL EVIDENCE**

No pilot data exists in this repository. If records are produced, keep. Otherwise remove the figure; a bar chart of uncorroborated results is the most visible possible exposure.

### 14.5 ADD
- **Ownership-interface boundary diagram** — a compact figure showing the core subsystem and the blockchain subsystem with the two-message interface between them. Reinforces §9 and makes the decoupling claim visual.
- **Target-architecture evolution diagram** (optional) — current vs planned, which lets the Kafka/microservice vision be presented as design rather than as a false claim.

### 14.6 Template compliance for figures
- Template requires: **captions centered below figures** ✓ (paper complies).
- Template requires **black-and-white print compatibility** — colour-only encodings (the current green/blue/red ownership scheme, and any colour-coded architecture diagram) must survive greyscale. **Add shape/pattern differentiation to any figure whose meaning is carried by colour.**
- Template requires legible labels at **~9 pt**; axis labels must use words, not symbols or unit ratios.
- Template requires **no screenshots or program output** as figures — replace with block/flow/state diagrams.

---

## 15. Formatting Changes

Measured against `paper/Paper_template.docx` (authoritative reference: the template's *written instructions*, which its own embedded page setup does not fully follow).

| # | Requirement (template) | Paper (measured) | Status | Action |
|---|---|---|---|---|
| 1 | A4 (210 × 297 mm) | 11906 × 16838 twips | PASS | None |
| 2 | Margins: top/bottom 3.25 cm, left 3 cm, right 2.5 cm | top/bottom 1843 (3.25 cm), left 1701 (3.0 cm), right 1417 (2.5 cm) | **PASS** | None — matches the written spec exactly |
| 3 | Header from top 1.27 cm | `w:header="708"` = 1.25 cm | MINOR DEVIATION | Set to 720 twips |
| 4 | Footer from bottom 2.89 cm | `w:footer="708"` = 1.25 cm | **DEVIATION** | Set to 1639 twips |
| 5 | Times New Roman for main text | 266 runs TNR; **5 runs Cardo** (Eq. 2 and figure captions); **3 runs Gungsuh** | **DEVIATION** | Normalise all runs to TNR |
| 6 | Title 20 pt | 20 pt TNR | PASS | None |
| 7 | Author names 10 pt | 10 pt TNR | PASS | None |
| 8 | Affiliations 9 pt | 9 pt TNR italic | PASS | None |
| 9 | Abstract 9 pt | 9 pt TNR italic | PASS | None |
| 10 | Index Terms 9 pt | 9 pt TNR italic | PASS | None |
| 11 | Section headings 10 pt, centered, Roman numerals, small caps | 7 headings, 10 pt, centered, small caps | PASS | None |
| 12 | Section heading spacing 12 pt before / 6 pt after | Not verified per-paragraph | CHECK | Apply 12/6 |
| 13 | **Subheadings 10 pt italic, left justified, lettered** | 24 subheadings at **9 pt** italic | **DEVIATION** | Raise to 10 pt |
| 14 | Subheading spacing 6 pt before / 3 pt after | Not verified | CHECK | Apply 6/3 |
| 15 | Main text single spaced, **no space between paragraphs** | Default 9 pt ✓, but paragraphs carry `after="120"/"160"` and some use `w:line="260"` | **DEVIATION** | Remove inter-paragraph spacing; force single spacing |
| 16 | **No indentation for any paragraph** | Abstract indented (`left=400 right=400`) | **DEVIATION** | Remove indentation |
| 17 | Table captions 8 pt, centered **above** tables | 7 captions, 8 pt, centered | PASS | None |
| 18 | Figure captions 8 pt, centered **below** figures | 5 captions, 8 pt, centered | PASS | **One caption italic, two in Cardo — normalise** |
| 19 | References 9 pt | 30 entries at **8 pt** | **DEVIATION** | Raise to 9 pt |
| 20 | Equations centered, 6 pt before/after, numbered flush right | Present with (1)(2)(3); **Eq. 2 uses Cardo** | PARTIAL | Normalise font; apply 6/6; ensure numbers flush right |
| 21 | Italicise Roman quantity/variable symbols, **not Greek** | Not verified | CHECK | Verify per equation |
| 22 | Define symbols before or immediately after the equation | Eqs. (1)(2) define after ✓; **Eq. (3) states the result before/around the definition** | PARTIAL | Reorder per §7.6 |
| 23 | Use "(1)", not "Eq. (1)" except at sentence start | Not verified | CHECK | Verify |
| 24 | **Do not add page numbers** | No `PAGE` fields found, but `w:pgNumType w:start="1"` present | LIKELY PASS | Confirm in rendered PDF |
| 25 | Define abbreviations at first use, **even after definition in the abstract** | `RAG`, `JWT`, `H3`, `NFT`, `TF-IDF`, `HMAC`, `TLS` appear without expansion at first body use | **DEVIATION** | Expand each at first body use |
| 26 | No abbreviations in the title unless unavoidable | Title contains "H3"? — title is free of abbreviations | PASS | None |
| 27 | Figures/tables positioned at tops/bottoms, not mid-page | Requires rendered inspection | CHECK | Verify in PDF |
| 28 | Do not place figures/tables before first mention | All referenced in text | PASS | None |
| 29 | All figures/tables cited in text | Fig. 1–4 and Table I–VII all cited | PASS | None — **but removed tables require their citations removed too** |
| 30 | High-resolution figures | Not verifiable from XML | CHECK | Verify in Word/PDF |
| 31 | Colour figures B&W-safe in print | Architecture and ownership figures are colour-dependent | **DEVIATION** | Add pattern/shape differentiation |
| 32 | No screenshots/junk images; use diagrams | 4 images present; nature unverified | CHECK | Verify |
| 33 | SI (MKS) or CGS units | Mixed (`km²`, `m`, `HP`, `ms`, `RPS`) | PARTIAL | Prefer SI consistently |
| 34 | **All listed references must be cited in text** | **[30] is never cited** | **FAIL** | Cite or remove [30] |
| 35 | Reference punctuation follows the bracket | Not verified | CHECK | Verify |
| 36 | "Ref. [3]" at sentence start | Not verified | CHECK | Verify |
| 37 | Give all authors' names; "et al." if six or more | Mixed usage | CHECK | Verify against the six-author rule |
| 38 | Footnote numbering | No footnotes present | N/A | None |
| 39 | Acknowledgment section present | Present | PASS | None |

**Highest-priority formatting fixes:** #34 (uncited reference — a stated template rule), #5/#19/#13/#15/#16 (font and spacing deviations), #4 (footer), #31 (print-safe figures).

---

## 16. References

### 16.1 References that remain (all cited and appropriate)

[1]–[29] are all cited in the body at least once. Core supporting references that should remain untouched:

- **Privacy/H3:** [6] de Montjoye re-identification, [7] differential privacy, [21] H3, [22] H3 DGGS, [23] hexagonal discretisation for mHealth.
- **Gamification/territory:** [4], [5], [10], [14], [15], [16].
- **Blockchain:** [11], [12], [17], [18], [19], [20].
- **ML/coaching:** [8], [9], [13], [24], [25], [26].
- **Security/standards:** [29] OWASP API Top 10.
- **Comparators:** [27] Strava, [28] STEPN.
- **Context:** [1], [2], [3].

### 16.2 Unused references

| Ref | Problem | Action |
|---|---|---|
| **[30]** T. Chen and C. Guestrin, "XGBoost: a scalable tree boosting system," KDD 2016 | **Never cited in the body.** Template states explicitly: *"All the listed references must cite in the text."* | **Cite it** in §III.E/§V.C where the model is introduced — this is the obviously correct fix, since the paper uses XGBoost and [30] is its canonical citation. Removing it would be worse. |

### 16.3 References needing verification before submission

These are cited for quantitative or strong claims and should be checked against the source text; **none is replaceable from the repository, and none should be silently substituted**:

| Ref | Claim it supports | Why to check |
|---|---|---|
| [3] Flurry Analytics, "Mobile App Retention Report 2023" | "≈96% of fitness-app users abandon within their first month" | Industry report; verify the figure and that it refers to fitness apps, not apps generally |
| [23] Li et al., hexagonal discretisation for mHealth | "resolution-9 H3 cells reduce re-identification probability below 0.5%" | Specific quantitative privacy claim; verify the stated bound and its conditions |
| [22] Brodsky, H3 DGGS | "precise location reconstruction … structurally infeasible" | The citation supports H3 as a DGGS; it may not support an infeasibility claim |
| [24] Zhang et al., context-aware PA recommendation | Claimed to motivate "our XGBoost architecture" | The paper's actual task is disengagement prediction, not activity recommendation — aligns only loosely; re-word the supporting sentence |
| [26] Sun et al., LLMs as health coaches | "directly informing our planned LLM integration" | Now supports an **implemented** pipeline — update the sentence |
| [16] Cheng et al., long-term retention | Ownership/social competition → retention | Supports a claim the implementation does not yet test; keep as related work only |
| [19] Ante & Fiedler, NFT market structure | Informs the 5% royalty design | Subsystem-scoped now; fine, but confirm it supports the design inference |

### 16.4 Claims needing stronger sources

| Claim | Current support | Recommendation |
|---|---|---|
| "FitQuest is the **only** system that combines…" (§II.E) | No comparative study cited | Soften to "to our knowledge" (already present) **and** add the literature-search scope, or remove "only". Unverifiable from the repository — flag for human confirmation. |
| 35–60× ambiguity | None (self-derived) | Now a stated formula with a stated σ range (§7.6) — no citation needed once derived correctly |
| Test coverage / gas / latency claims | None in this repository | External blockchain artifacts (§9.2) |

### 16.5 New citations likely required

- The **embedding model** and **pgvector/HNSW** approach (§6) — currently uncited.
- The **disengagement-prediction** framing (§5.8) — the ML section's motivation shifts; consider one supporting reference.
- The **ES256/JWKS asymmetric verification** design decision (§11.1) — a standards or security-engineering citation would strengthen it.

Do not invent citations; if a source cannot be identified confidently, leave the text uncited or flag it here.

---

## 17. Exact Numbers To Replace

Single master table. **Every** number below must be changed consistently everywhere it appears — no conflicting values may remain elsewhere in the paper.

| # | Old Paper Value | Correct Value | Source | Section(s) |
|---|---|---|---|---|
| A1 | H3 resolution **9** | **10** | `HexCaptureEngine.kt:136`; `map/service.py:19` | Abstract, II.C, III.C, IV.A |
| A2 | GPS interval **10 s** | **2 s** | `LocationTrackingManager.kt:25` | Abstract, III.C, IV.A |
| A3 | **35–60×** ambiguity | **15–25×** (res 10, σ 3–5 m) — or re-derived per §7.6 | H3 geometry measurement + corrected Eq. (3) | Abstract, I, II.C, III.C, VII |
| A4 | Cell area ≈ **0.1 km²** (res 9) | **0.0150 km²** (res 10) | H3 library | II.C, III.C |
| A5 | Average edge **174 m** (res 9) | **75.9 m** (res 10); if res 9 retained, state the 200.8 m library value | H3 library measurement | II.C, III.C |
| A6 | **13,192** req/s | *remove* | no artifact | Abstract, I, V.B, Table IV |
| A7 | **p99 11 ms** / avg 3.3 ms | *remove* | no artifact | Abstract, I, V.B, Table IV |
| A8 | **12,265** req/s / 40.3 ms / p99 73 ms | *remove* | no artifact | V.B |
| A9 | **500** concurrent connections ceiling | *remove* | no artifact; also self-contradicted by §VI.B | V.B, VI.B |
| A10 | **12** vulnerabilities (2/3/4/3) | *remove* or replace with a security-design table | no audit artifact | Abstract, I, V.E, Table VI |
| A11 | **2.1 s** median / **3.8 s** p95 confirm | external artifact required | not in repository | Abstract, V.A, Table III |
| A12 | **$0.004** gas per mint | external artifact required | not in repository | Abstract, V.A, Table III |
| A13 | **94.2%** coverage / **51** Foundry tests | external artifact required | no Foundry in repository | Abstract, I, IV.C, V.A, Table III |
| A14 | XGBoost **3,200** events | **5,400** rows (30 users × 180 days) | `output/*.csv` | V.C |
| A15 | **200** test samples | **510** | recomputed | V.C, Table V |
| A16 | Precision **72.8%** | **73.75%** | recomputed | Abstract, V.C, Table V |
| A17 | Recall **87.7%** | **92.89%** | recomputed | Abstract, V.C, Table V |
| A18 | Specificity **48.7%** | **70.85%** | recomputed (TN 192 / (TN 192 + FP 79)) | V.C, Table V |
| A19 | F1 **0.796** | **0.8222** | recomputed | V.C, Table V |
| A20 | Accuracy **72.5%** | **81.18%** | recomputed | V.C, Table V |
| A21 | Importance **0.118** | **0.3818** (`goal_steps`) | recomputed | V.C, VI.A |
| A22 | Importance **0.075** | **0.3253** (`steps_7d_avg`) | recomputed | V.C, VI.A |
| A23 | Feature "**rolling acceptance rate**" | `goal_steps` / `steps_7d_avg` — feature does not exist | `features.py` (21 features) | III.E, V.C, VI.A |
| A24 | Feature "**distance to hex centroid**" | does not exist in the feature set | `features.py` | III.E, V.C, VI.A |
| A25 | Knowledge base **52 statements** | **6 curated documents** | `rag/corpus.py` | V.D |
| A26 | **512**-feature vocabulary | **1536**-dimensional embeddings | `rag/constants.py:18` | V.D |
| A27 | Top-**3** retrieval | Top-**4** | `config.py:79` | III.E, V.D |
| A28 | Retrieval **1.0 ms** / p95 1.2 ms | *remove* or measure | no artifact | V.D |
| A29 | Template assembly **0.5 ms** | *remove* | no artifact | V.D |
| A30 | Faithfulness **0.49** | *remove* | no such metric; `evaluation.py` computes Recall@k only | V.D, VI.B |
| A31 | Redis **30 s TTL** | in-process fingerprint cache | `coach/cache.py` | III.B, IV.B |
| A32 | bcrypt cost **12** / **10** | *remove* — no password hashing in backend | no bcrypt anywhere | IV.B, V.E |
| A33 | HS256 | **ES256** | `security.py:35` | V.E |
| A34 | Rate limit **200/15 min**, **10/15 min** | *remove* or implement | not implemented | V.E |
| A35 | **Eight** Helmet headers | *remove* — Node-only | not applicable | V.E |
| A36 | JWT expiry **30 days → 15 min** | not verifiable from repository (Supabase project setting) | — | V.E |
| A37 | τ = **30 s** dwell | not implemented — §8.2 | `runs/service.py` | III.C, Fig. 2 |
| A38 | δ = **50 m** distance | not implemented — §8.2 | `runs/service.py` | III.C, Fig. 2 |
| A39 | α = **0.7**, β = **0.3** | not implemented — §8.2 | no such function | III.C, Eq. (1) |
| A40 | Capture threshold **100** | not implemented | — | III.C, Eq. (1) |
| A41 | H₀ = **100** | not implemented — §8.2 | — | III.C, Eq. (2) |
| A42 | λ = **10 HP/day** | not implemented — §8.2 | — | III.C, Eq. (2), Fig. 2 |
| A43 | **30 HP** attack damage | not implemented — §8.2 | — | III.C, Fig. 2 |
| A44 | Pilot n = **20** (11 / 9) | external evidence required | no data | Abstract, V.F, Table VII |
| A45 | Daily minutes **28.4 ± 5.2** / **17.1 ± 4.8** | external evidence required | no data | V.F, Table VII |
| A46 | Sessions/week **4.6 ± 1.2** / **2.4 ± 0.9** | external evidence required | no data | V.F, Table VII |
| A47 | Motivation **5.1 ± 0.8** / **3.2 ± 1.0** | external evidence required | no data | V.F, Table VII |
| A48 | Retention **82%** / **44%** | external evidence required | no data | Abstract, V.F, Table VII |
| A49 | U = **87.5** (p = .003, d = 1.96); U = **82.0** (p = .006, d = 1.82) | external evidence required | no data | V.F |
| A50 | **8 of 11** / **5 of 11** debrief | external evidence required | no data | V.F |
| A51 | MongoDB latencies **0.93 / 0.81 / 0.68 ms** | *remove* | no MongoDB | V.B |
| A52 | "**single Node.js process**" | *remove* | Python only | VI.B |
| A53 | Tests: *(none stated)* | **417** backend / **332** Android `@Test` | `pytest --collect-only`; `@Test` grep | IV (add) |
| A54 | Model hyperparameters *(none stated)* | depth **4**, eta **0.1**, rounds **200**, seed **42** | JSON `model_params` | V.C (add) |
| A55 | Threshold *(none stated)* | **0.27**, selected on validation only | recomputed | V.C (add) |
| A56 | Baseline comparison *(none stated)* | persistence ROC-AUC **0.795**, Brier **0.204**, accuracy **0.796** | recomputed | V.C (add) |
| A57 | Validation/test gap *(none stated)* | ROC-AUC gap **0.018**; test delta over persistence **+0.118** | recomputed | V.C (add) |

**Cross-check requirement:** after edits, grep the manuscript for `13,192`, `12,265`, `35–60`, `resolution 9`, `10-second`, `TF-IDF`, `52`, `512`, `top-three`, `48.7`, `72.8`, `87.7`, `MongoDB`, `bcrypt`, `HS256`, `Helmet`, `Redis`, `Node.js`, and `Kafka`. Every hit must be either changed or intentionally retained with a documented reason.

---

## 18. Exact Textual Claims That Must Change

**Recommendations only. The DOCX is not modified.**

### 18.1 Abstract

**OLD CLAIM:**
> "…combines territorial gamification using Uber's H3 hexagonal grid (resolution 9), blockchain-based territory ownership via ERC-721 smart contracts deployed on the Base Layer-2 network, and machine-learning-driven coaching using XGBoost and retrieval-augmented generation (RAG), within a single deployed architecture with on-device GPS-to-H3 privacy abstraction (35–60× location ambiguity over raw GPS)."

**RECOMMENDED CLAIM:**
> "…combines territorial gamification over Uber's H3 hexagonal grid, blockchain-based territory ownership implemented as an independently maintained layer, and retrieval-augmented coaching grounded in a curated public-health corpus. Location privacy is protected by construction: GPS coordinates are converted to H3 cells on-device, so transmitted records identify a cell rather than a position."

**OLD CLAIM:**
> "Four Solidity smart contracts were deployed and verified on the Base Sepolia testnet (94.2% test coverage across 51 Foundry tests, 2.1 s median confirmation latency, $0.004 per transaction)."

**RECOMMENDED CLAIM:**
> "Territory ownership is specified as four ERC-721 contracts on a Layer-2 network, maintained as a separate subsystem behind a narrow ownership interface." *(Move coverage/latency/gas to the blockchain subsystem's own reporting, or retain here only with artifacts.)*

**OLD CLAIM:**
> "The backend API sustains 13,192 requests/second at p99 latency of 11 ms with zero errors at up to 500 concurrent connections; a systematic OWASP-based security audit identified and remediated 12 vulnerabilities (2 CRITICAL, 3 HIGH) across all severity levels."

**RECOMMENDED CLAIM:**
> "The backend is a modular service over PostgreSQL with asymmetric token verification: access tokens are validated against published signing keys with no shared secret held server-side, and audience, issuer, expiry, and subject claims are all enforced."

**OLD CLAIM:**
> "A simulation-based feasibility analysis of the XGBoost challenge-recommendation model indicates 72.8% precision at 87.7% recall on synthetic behavioural data, pending real-user validation."

**RECOMMENDED CLAIM:**
> "A feasibility study of gradient-boosted behavioural prediction — forecasting three-day disengagement as a timing signal for coaching — reaches a test ROC-AUC of 0.913 against a persistence baseline of 0.795 on synthetic data, pending real-user validation."

**OLD CLAIM:**
> "A two-week, between-subjects pilot study (n = 20) provides preliminary evidence of improved engagement (82% fourteen-day retention) relative to a standard step-counting control (44%)."

**RECOMMENDED CLAIM (only if records exist):**
> "A two-week between-subjects pilot (n = 20) provides preliminary evidence of improved short-term engagement relative to a step-counting control, with the limitations of sample size and duration noted in §VI."

**RECOMMENDED (if records cannot be produced):** delete the sentence; the abstract remains coherent without it.

### 18.2 Introduction

**OLD:** "FitQuest addresses all three problems through a unified architecture… the blockchain ownership layer is deployed and verified on the Base Sepolia testnet; and the backend API is benchmarked at 13,192 requests/second at p99 11 ms with zero remaining vulnerabilities after a systematic OWASP-based audit."

**RECOMMENDED:** "FitQuest addresses all three problems through a unified architecture in which the ownership layer is maintained as an independent subsystem and the core application — mobile client, backend, and coaching pipeline — remains fully functional without it."

### 18.3 §III.B (architecture)

**OLD:** "Tier 3 is an Apache Kafka event bus that decouples location events, capture events, and coaching triggers. Tier 4 comprises FastAPI microservices for activity processing, AI coaching, and blockchain interaction."

**RECOMMENDED:** "The backend is a modular FastAPI application whose domain services handle activity ingestion, territory state, coaching, and retrieval. Coaching and territory events are currently dispatched in-process and delivered to clients over a WebSocket channel. As the system scales, event handling is designed to move to a distributed log so that these consumers can be scaled independently — a target architecture that is specified here but not yet deployed."

### 18.4 §III.C (territory)

**OLD:** "Each H3 cell exists in one of five lifecycle states… Capturing (cumulative dwell time exceeding τ = 30 s and distance travelled exceeding δ = 50 m within the cell), Owned (health initialised to 100, decaying at 10 HP/day without revisitation)… Running through an enemy-owned hex deals 30 attack damage…"

**RECOMMENDED (if the minor gaps are not implemented):**
> "Territory is contested by walking volume. An unvisited cell is claimed by the first user to record steps in it; the claiming user's step count in that cell becomes its *defence score*. Returning to one's own cell adds to that score, reinforcing it. A rival takes the cell only by recording more steps in it than the defender's score, at which point the score resets to the challenger's count. Ownership is therefore a continuous, step-denominated contest rather than a threshold crossing, and it requires no server-side adjudication beyond comparing two integers."
>
> *(Followed by a clearly labelled design-space paragraph introducing dwell time, distance thresholds, and time-based decay as extensions under consideration.)*

### 18.5 §III.E (coaching)

**OLD:** "a knowledge base of expert-curated motivational statements is indexed with TF-IDF, the user's context is encoded as a query, the top-three most relevant statements are retrieved via cosine similarity, and a template-based generator assembles a personalised message; production LLM integration (e.g. LLaMA-3-class models) for neural generation is the primary planned upgrade."

**RECOMMENDED:** see §6.3.

### 18.6 §IV.A (mobile)

**OLD:** "GPS samples are collected at 10-second intervals and converted on-device to H3 resolution-9 identifiers… Territory boundaries are computed via h3.cellToBoundary() and rendered as colour- and opacity-coded polygons (green = owned, blue = enemy, grey = neutral; opacity encodes health) on a Google Maps Compose surface."

**RECOMMENDED:** "GPS samples are collected at approximately 2-second intervals and converted on-device to H3 resolution-10 identifiers… Territory is rendered on a MapLibre surface with a MapTiler basemap: green for territory captured in the current session from local state, blue for server-confirmed territory owned by the user, red for rival-held territory, and grey outlines for the surrounding hex grid."

### 18.7 §IV.B (backend)

**OLD:** "The backend comprises three Python FastAPI microservices communicating over Apache Kafka (aiokafka). The Auth Service handles registration, login, and JWT issuance with bcrypt(cost = 12) hashing… Redis provides 30-second-TTL caching and pub/sub for real-time capture notifications."

**RECOMMENDED:** "The backend is a single modular FastAPI application. Registration and login are handled by a managed authentication provider on the client; the backend verifies the resulting access tokens asymmetrically against the provider's published signing keys, enforcing audience, issuer, expiry, and subject claims, and holds no password material or shared secret. Retrieval-augmented coaching and an in-process, context-keyed response cache complete the request path."

### 18.8 §V.B (backend performance)

**OLD:** "Under autocannon load testing, the health endpoint sustains 13,192 requests/second at 50 concurrent connections… MongoDB query benchmarks (100 iterations) show all core operations under 2 ms average…"

**RECOMMENDED:** Replace the whole subsection with either (a) a modest, reproducible benchmark the authors actually run (§12.2), or (b) an evaluation-methodology paragraph stating what would be measured and why the current deployment is single-node. **Do not retain the numbers.**

### 18.9 §V.C (ML)

**OLD:** "The XGBoost model was trained on 3,200 simulated challenge-interaction events… evaluated on a held-out set of 200 samples (Table V). High recall (87.7%)… moderate specificity (48.7%)… Rolling acceptance rate (importance 0.118) and distance to hex centroid (0.075) were the dominant predictors…"

**RECOMMENDED:** Replace with §5.4–5.7, including the corrected task framing, the 510-sample test set, the corrected metrics, the baseline comparison, and the honest observation that territorial features contributed little.

### 18.10 §V.D (RAG)

**OLD:** "The TF-IDF retrieval pipeline was benchmarked over 100 simulated coaching sessions against a 52-statement knowledge base indexed across a 512-feature vocabulary: mean retrieval latency 1.0 ms… token-overlap faithfulness score of 0.49."

**RECOMMENDED:** Replace with the implemented pipeline (§6.3) and, if a metric is wanted, Recall@k over a labelled query set.

### 18.11 §V.E (security)

**OLD:** "A systematic audit following the OWASP API Security Top 10 (2023) [29] identified 12 findings… All findings were remediated: JWT algorithm pinning to HS256, NoSQL injection protection via type-checking, rate limiting…, eight Helmet.js security headers, CORS origin restriction, bcrypt(cost = 10) hashing… Post-remediation, npm audit and OWASP ZAP scans reported zero vulnerabilities at every severity level (Table VI)…"

**RECOMMENDED:** Replace with a security-design paragraph covering what is implemented (§11.1), and either perform an audit against the current system or drop the findings table. **The words "npm audit", "Helmet", "NoSQL", "bcrypt", and "HS256" must not appear.**

### 18.12 §VI.B (limitations)

**OLD:** "The RAG pipeline currently uses TF-IDF retrieval and template-based generation… The backend currently runs as a single Node.js process without clustering, tested to a ceiling of 500 concurrent connections…"

**RECOMMENDED:** "The retrieval corpus is small and curated, and the coaching pipeline has not yet been evaluated for faithfulness at scale. The backend runs as a single process; load characteristics under production concurrency are not yet characterised."

### 18.13 §VI.D (threats to validity)

**OLD:** "…backend benchmarks measured on a single local development machine (production latency is estimated at 2–5× higher after network round-trip and cold-start costs)."

**RECOMMENDED:** "…the backend's production load characteristics are not yet characterised; measurements reported here were taken in a single-node development environment." *(Or remove entirely if §V.B becomes a methodology paragraph.)*

### 18.14 §VII (conclusion)

**OLD:** "…application of H3 resolution-9 abstraction as a privacy-preserving geospatial layer, empirically introducing 35–60× location ambiguity over raw GPS; deployment and verification of four Solidity smart contracts on Base Sepolia with sub-3-second confirmation latency at sub-cent transaction cost; a simulation-based feasibility analysis of a gradient-boosted recommendation model; a security-hardened, benchmarked backend API; and a pilot behavioural study…"

**RECOMMENDED:** "…application of on-device H3 abstraction as a privacy-preserving geospatial layer, which resolves transmitted location only to a cell of a few tens of metres rather than to a position; an independently maintained ownership layer connected through a narrow interface; a reproducible feasibility study of gradient-boosted behavioural prediction; and a modular, authenticated backend serving retrieval-augmented coaching."

### 18.15 §VII (future work)

**OLD:** "Third, integration of a production large language model into the RAG pipeline, with FAISS-based dense retrieval replacing TF-IDF…"

**RECOMMENDED:** "Third, expanding the retrieval corpus and evaluating coaching faithfulness at scale, building on the dense-retrieval and language-model pipeline already in place."

---

## 19. Implementation Checklist Before Final Submission

### 19.1 Can be fixed in the paper only

- [ ] Correct H3 resolution 9 → 10 (all occurrences).
- [ ] Correct GPS interval 10 s → 2 s.
- [ ] Replace Eq. (3) with the dimensionless form; recompute the factor (§7.6).
- [ ] Correct cell area and edge length, or state their source consistently.
- [ ] Qualify the raw-GPS claim with the viewport-bbox exception (§7.5).
- [ ] Replace the ML section with recomputed metrics + baseline + provenance caveat.
- [ ] Replace the RAG description with the implemented pipeline.
- [ ] Replace the authentication description (Supabase-issued, ES256-verified).
- [ ] Remove MongoDB, Node.js, Redis, Helmet, bcrypt, HS256, npm audit, ZAP.
- [ ] Remove benchmark numbers (RPS, p99, gas, coverage) unless artifacts are produced.
- [ ] Move Kafka and microservice decomposition to a labelled target-architecture subsection.
- [ ] Re-scope design goal (2) to verifiable ownership rather than server-independent immutability.
- [ ] Fix Table I FitQuest row, Table III split, Table V replacement, remove Tables IV and VI.
- [ ] Modify Figs. 1, 2, 3; remove Fig. 4 if no pilot records.
- [ ] Apply all formatting fixes in §15.
- [ ] Cite reference [30].
- [ ] Define `RAG`, `JWT`, `H3`, `NFT`, `HMAC`, `TLS` at first body use.
- [ ] Normalise all runs to Times New Roman; fix subheading size, reference size, paragraph spacing, indentation, footer.

### 19.2 Minor code changes worth implementing (optional — none required by this plan)

These make *existing paper claims* true rather than requiring the paper to weaken:

- [ ] **CORS restriction** — replace `allow_origins=["*"]` with an explicit origin list. Small config change; converts a currently-false claim into a true one.
- [ ] **Rate limiting** — if the paper is to claim it, implement it; otherwise remove the claim. Do not claim it as-is.
- [ ] **Dwell/distance thresholds in the capture engine** — small addition; would let §III.C keep Eqs. (1)–(2) if the authors want the richer model to be the implemented one.
- [ ] **Decay on the defence score** — a small periodic decrement; gives the revisit incentive the pilot debrief describes and would let the health/decay narrative survive in present tense.
- [ ] **Ownership-state field in the map API** — small; supports the lifecycle-state presentation in Fig. 2.
- [ ] **In-app territory legend** — small UI addition; supports §IV.A's colour description.

**Balance to strike:** implementing *all* of these would let the paper keep most of its original territory narrative. Implementing *none* is acceptable — but then §III.C must be rewritten to the step-contest model (§18.4). The one combination that is not acceptable is claiming the mechanics without implementing them.

### 19.3 Experiments/evidence to collect

- [ ] Reproducible backend latency benchmark (modest, documented environment) — *if* any performance claim is to remain.
- [ ] Retrieval Recall@k over a labelled query set — replaces the deleted faithfulness metric.
- [ ] On-device hex-assignment stability across a repeated route — directly supports the abstraction claim.
- [ ] Capture the ML experiment command and environment in the paper for reproducibility (it is already deterministic; say so).
- [ ] Confirm the exact `h3` library version used for the paper's cell-geometry figures.

### 19.4 External blockchain evidence

- [ ] Contract deployment addresses + explorer verification links.
- [ ] Foundry test suite + coverage report (if the 51/94.2% claims are kept).
- [ ] Transaction timing log (n = 50) for the confirmation-latency claims.
- [ ] Gas receipts for the per-mint cost claim.
- [ ] Confirmation of the integration interface's actual shape, so §9.3 describes it correctly rather than aspirationally.
- [ ] **If any of these cannot be produced** → delete the corresponding claim and keep the design description. Do not retain an unevidenced number.

### 19.5 Human / external evidence required

- [ ] Pilot study records: participant counts, group assignment, duration, consent/ethics reference, raw outcome measures, statistical test outputs.
- [ ] Ethics approval reference for the pilot.
- [ ] Verification of references [3], [22], [23], [24], [26] against their source texts (they support quantitative or strong claims).
- [ ] Confirmation of the literature-search scope behind "the only system that combines…".

### 19.6 Major future work (belongs in the paper's future-work section, not the implementation section)

- [ ] Kafka event bus and independent service scaling.
- [ ] Production deployment, TLS, monitoring, CI/CD regression gates.
- [ ] Horizontal scaling / container orchestration.
- [ ] Larger real-user ML training and challenge-ranking extension.
- [ ] Corpus expansion and coaching-faithfulness evaluation.
- [ ] Additional privacy mechanisms beyond cell-level abstraction.
- [ ] Ownership-subsystem evolution and possible mainnet migration.

---

## 20. Final Pre-Submission Checklist

### Factual consistency
- [ ] Every technology named in §III/§IV exists in the described system.
- [ ] No implementation claim rests on a subsystem outside the core without an explicit label.
- [ ] Every "implemented" statement is true in the present tense of the actual system.
- [ ] Removed claims leave no orphaned sentences, table rows, or figure labels.

### Reproducibility
- [ ] Every retained number has a stated source, environment, or artifact.
- [ ] The ML experiment's determinism is stated (fixed seed, fixed rounds, no early stopping, validation-only threshold).
- [ ] Split rules and embargo are described.
- [ ] Synthetic-data provenance is stated wherever ML numbers appear.

### Numerical consistency
- [ ] No number appears twice with different values.
- [ ] The §17 master table has been applied everywhere.
- [ ] Percentage/decimal presentations agree (e.g. 0.7375 vs 73.75%).
- [ ] Grep check for the deprecated strings listed at the end of §17.

### Architecture consistency
- [ ] Fig. 1, §III.B, §IV.B, and §VI.B describe the same architecture.
- [ ] No section still implies Kafka, microservices, MongoDB, Redis, or Node.js is current.
- [ ] The target architecture is labelled as such everywhere it appears.

### Blockchain separation
- [ ] The ownership layer is described as independently maintained.
- [ ] The integration boundary is stated explicitly (§9.3).
- [ ] No core-architecture section depends on contract internals.
- [ ] All contract measurements are either artifact-backed or explicitly flagged as external.
- [ ] The abstraction is presented as a decoupling decision, not as an omission.

### ML metrics
- [ ] Target variable correctly named (`inactive_next_3d`).
- [ ] Test size 510; threshold 0.27; specificity 0.7085; F1 0.8222; accuracy 0.8118.
- [ ] Baseline comparison present.
- [ ] Feature-importance features and values corrected.
- [ ] Synthetic-data limitation stated in §V.C **and** §VI.B.

### RAG description
- [ ] Dense embeddings, 1536-d, pgvector, HNSW cosine, top-4, similarity threshold.
- [ ] Corpus size stated honestly.
- [ ] LLM described as implemented, with safety constraints and caching.
- [ ] No TF-IDF, no template generation, no faithfulness score.

### Authentication
- [ ] Supabase-issued, ES256-verified, JWKS, aud/iss/exp/sub.
- [ ] No bcrypt, no HS256, no backend password storage.

### H3 / privacy
- [ ] Resolution 10; 2 s sampling; corrected geometry.
- [ ] Eq. (3) dimensionally valid and symbolically defined before use.
- [ ] Viewport-bbox exception acknowledged.
- [ ] "Structurally infeasible" softened absent support.

### Territory mechanics
- [ ] §III.C describes the implemented step contest.
- [ ] Every constant retained is either implemented or labelled design space.
- [ ] Fig. 2 matches §III.C.
- [ ] Any retained decay/dwell claim is either implemented or explicitly future.

### References
- [ ] [30] cited.
- [ ] All references cited in text (template rule).
- [ ] "et al." used only for six or more authors.
- [ ] Quantitative-claim references verified against source.
- [ ] No fabricated or silently substituted citations.

### Figures
- [ ] No figure label describes a mechanic that does not exist.
- [ ] All figures legible in greyscale.
- [ ] Fig. 4 removed unless pilot records exist.
- [ ] Axis labels use words, not symbols or unit ratios.

### Tables
- [ ] Tables IV and VI removed (or replaced with defensible equivalents).
- [ ] Table V replaced with recomputed metrics.
- [ ] Table III split by evidence class.
- [ ] No table mixes designed properties with unverifiable measurements without labelling.

### Formatting
- [ ] All items in §15 resolved.
- [ ] Fonts normalised to Times New Roman throughout.
- [ ] Margins, header (1.27 cm), footer (2.89 cm) correct.
- [ ] Subheadings 10 pt; references 9 pt.
- [ ] No space between paragraphs; no indentation.
- [ ] No page numbers.
- [ ] Abbreviations defined at first use in the body.

### PDF rendering
- [ ] Generate the PDF and inspect a **printed** copy (the template explicitly requires this).
- [ ] Equations render centred with numbers flush right.
- [ ] Figures and tables sit at page tops/bottoms, not mid-page.
- [ ] No figure/table appears before its first mention.
- [ ] Colour-dependent figures still readable in black and white.
- [ ] Page count within the venue's limit.

---

## Appendix — Verification log for this plan

Everything below was re-verified in this session against the current repository. Nothing was modified.

| Finding | How verified |
|---|---|
| ML metrics reproduced exactly | Re-ran the experiment pipeline in memory against the on-disk feature and dataset CSVs; matched every committed JSON value |
| Specificity, MCC, NPV, FPR computed | Derived from the reproduced confusion matrix (test TP 222 / FP 79 / TN 192 / FN 17) |
| H3 geometry | Measured 696 cells per resolution with `h3` 4.5.0; area consistent with edge via `(3√3/2)s²` |
| H3 resolution = 10 | `HexCaptureEngine.kt:136`; `map/service.py:19` |
| GPS interval = 2 s | `LocationTrackingManager.kt:25-26` |
| RAG stack | `config.py`, `rag/constants.py`, `rag/corpus.py`, migration `0003` |
| Corpus = 6 documents | `rag/corpus.py` entries; `rag/README.md` |
| Authentication | `core/security.py` — ES256-only, JWKS, aud/iss/exp/sub |
| No bcrypt anywhere | Repo-wide grep across app, requirements, migrations |
| CORS allow-all | `app/main.py:15` |
| Territory mechanics | `runs/service.py` capture/reinforce/steal branches |
| No dwell/health/decay/attack | Repo-wide grep for those concepts |
| Test counts | `pytest --collect-only` = 417; 332 `@Test` across 40 Android test files |
| Reference [30] uncited | Citation scan across the body text |
| Formatting deviations | Paragraph-level `w:sz`, `w:rFonts`, and `sectPr` inspection of both DOCX files |
| Template requirements | Written instruction text of `Paper_template.docx` |

**Files created:** `FITQUEST_PAPER_REVISION_PLAN.md` (this file).
**Files modified:** none.
**Commits made:** none.

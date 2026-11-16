# FitQuest Thesis Academic Review Log

## Review scope and authority

This review covered the preserved thesis draft, the institutional sample, the audited FitQuest implementation evidence, the thesis fact/reference/visual registers, the prior paper source, and the marketplace understanding document. The original files `docs/thesis/THESIS_DRAFT.md` and `docs/thesis/FITQUEST_THESIS_DRAFT.docx` were treated as immutable inputs.

The source-of-truth order used during revision was:

1. audited implementation at commit `3d15a3d61e5f4b0f80e7af35da776bb348c79d5b` and explicitly dated verification evidence;
2. `THESIS_FACTS.md` and `PROJECT_UNDERSTANDING.md` within their stated boundaries;
3. the current thesis draft and `THESIS_VISUAL_REQUIREMENTS.md`;
4. the prior paper and earlier discussion only as contextual material; and
5. general knowledge only for academic expression and document formatting.

The substantive prior-paper source was identified as `paper/FitQuest_Final_Paper.tex`. Its DOCX/PDF forms were treated as rendered derivatives. Duplicate copies of the sample thesis and prior paper in the primary workspace and thesis worktree were hash-equivalent. The earlier paper was not allowed to override audited implementation facts.

## Source-conflict register

| Conflict or ambiguity | Resolution applied |
|---|---|
| Earlier paper reported a two-week pilot and quantitative participant outcomes, but supporting study records were unavailable. | Excluded as verified thesis evidence; no participant result, significance test, effect size, or efficacy claim was inserted. |
| Historical documents described Google Maps, H3 resolution 9, Kafka, MongoDB, HS256, simulated leaderboard data, and deferred authentication. | Superseded for implementation claims by the audited baseline: MapLibre/MapTiler, H3 resolution 10, PostgreSQL, ES256/JWKS, server leaderboard, and implemented authentication. |
| Later uncommitted signup/configuration/migration work exists in the primary workspace. | Identified only as post-baseline supplemental evidence; not silently merged into the reproducible baseline. |
| The marketplace understanding document describes intended integration. | Treated as design intent, not proof of an Android/FastAPI bridge. Marketplace source is shown as a separate bounded subsystem. |
| Marketplace deployment, contract test success, and operational addresses were not re-verified. | No deployment or current test-health claim was made. |
| H3 reduces coordinate precision but does not provide differential privacy or anonymity. | Retained explicitly as a privacy limitation. |
| `grounded=true` denotes retrieved chunks, not factual or medical entailment. | Wording distinguishes retrieval availability from factual verification. |
| The recommendation rules contain an at-risk reachability conflict. | Documented as a source-level limitation rather than presenting all branches as normally reachable. |
| Coaching queues, registrations, cooldowns, caches, subscriptions, and deduplication are process-local. | Diagram and prose describe live delivery as non-durable and unsuitable for horizontal scaling without shared infrastructure. |
| Client authentication establishes account identity but not sensor truth. | Territory/XP outcomes are described as server-calculated from client-reported inputs, not fully server-authoritative gameplay. |
| XGBoost 3.2.0 reproduction and historical 3.4.1 results differ in threshold-dependent metrics. | Version records remain separate; only the 3.2.0 values are charted in the revised thesis. |
| A current 3.4.1 result JSON has a complete importance distribution, but no preserved matching 3.2.0 JSON exists. | Fig. 5.3 displays only the two verified 3.2.0 gain values and is explicitly titled “Selected”; no full-distribution claim is made. |
| Aggregate AUC values exist, but 3.2.0 prediction vectors were not preserved. | Optional ROC-curve Fig. 5.1 was not fabricated and was removed from the submission copy. |
| Existing table-control notes described six administrative and six formal tables. | Correct inventory is 11 editable tables: five administrative/front-matter tables and six formal/appendix tables. |
| Chapter 5’s objective table contained marketplace integration and user efficacy rather than Objectives 11–12. | Rebuilt the table as O1–O12; marketplace integration and efficacy remain boundaries, not stated objectives. |
| The model outperformed persistence on ranking/probability metrics but had lower selected-threshold accuracy and F1. | Added the missing balanced interpretation to Section 5.5.4. |

## Academic editing decisions

The thesis was reviewed chapter by chapter and paragraph by paragraph. The revision:

- restructured and tightened the abstract around objective, method, result, and conclusion;
- replaced ambiguous “current” wording with “audited baseline/source” where a fixed revision was intended;
- removed drafting instructions from the acknowledgement and reduced declaration methodology prose;
- corrected Objective 9 so “valid” does not imply factual or clinical validation and so TTS is described as implemented behavior rather than a preference UI;
- distinguished source-level implementation from fresh runtime proof;
- replaced unsupported formal “design-science” positioning with an engineering design-and-development description;
- removed the irrelevant GPT-5.6-Sol process-history sentence;
- removed the opaque statement that an undefined “code-defined success criterion passed”;
- expanded the XGBoost result discussion to disclose the persistence baseline’s threshold-level advantage in accuracy and F1;
- aligned the Chapter 5 assessment with all twelve objectives;
- clarified the device/backend authority boundary;
- strengthened the conclusion’s direct answer to the project aim; and
- renamed Appendix A as conceptual audited-baseline contract summaries rather than implying a current normative schema.

The 29-entry IEEE citation sequence was preserved. No new source or citation was invented. Institutional wording and necessary technical terms were retained where paraphrase would reduce precision.

## Formatting audit and decision

The institutional sample was measured through DOCX/XML inspection. Defensible conventions retained in the revised thesis are:

- A4 portrait;
- Times New Roman 12 pt body;
- justified paragraphs with 1.5 spacing and no first-line indentation;
- front-matter lower-Roman numbering and main-matter Arabic numbering beginning at 1;
- approximately 25 mm front-matter margins with a 12.5 mm gutter;
- main-matter margins of approximately 34.3 mm top, 30 mm left, 12.5 mm right, and 13 mm bottom;
- 16/14/12 pt semantic heading hierarchy;
- table captions above and figure captions below;
- centered 12 pt bold-italic captions; and
- centered footer page numbers.

Sample defects were intentionally not copied: duplicate title pages, 28 fragmented sections, repeated page-number restarts, manual TOC/list tables, malformed numbering, mixed fonts, and inconsistent caption punctuation. The revised thesis retains a cleaner three-section structure and updateable Word fields.

## Figures and tables

Seventeen supported figures were inserted:

- Fig. 1.1;
- Figs. 3.1–3.12;
- Figs. 4.1–4.2; and
- Figs. 5.2–5.3.

Architecture and method figures show mechanisms and labelled flows rather than decorative component inventories. Quantitative figures use verified 3.2.0 values, a zero baseline, direct numeric labels, patterns for monochrome readability, and a mechanically validated categorical palette. Every figure has alternative text and a chapter-numbered `SEQ Figure` caption. Fig. 5.1 was intentionally omitted because aggregate AUC values cannot reconstruct a defensible ROC curve.

All eleven editable tables remain present. The Chapter 5 objective table was revised to O1–O12. The six formal/appendix tables retain descriptive `SEQ Table` captions; five administrative/front-matter tables remain unnumbered.

## Originality and integrity review

No substantive internal paragraph duplication was found in the source review. Similarity-risk hotspots were standard technical definitions, institutional front matter, and descriptions based on official documentation. The revision uses genuine sentence restructuring and synthesis rather than synonym substitution, while preserving citations and exact identifiers/metrics. No plagiarism percentage or AI-detection score is claimed because no authorized institutional similarity tool was run.

## Output

The submission-oriented revision is `FITQUEST_THESIS_REVISED.docx`. It was reopened and finalized with Microsoft Word, which updated fields and pagination. The original draft remains unchanged.

## 2026-11-16 — NFT skin integration and marketplace revision

### Scope and evidence decision

The complete update guide, pending-items resolution, marketplace architecture, blockchain-specific architecture, latest revised DOCX, application source and marketplace source were audited. A material source conflict was preserved: the author confirms SIWE wallet linking, backend PostgreSQL linked-wallet/applied-skin state and cosmetic skins on captured H3 cells, while the inspected Android/FastAPI tree contains no SIWE route, wallet/skin schema, NFT client call, IPFS artwork loader or skin-bearing map payload. The thesis therefore classifies this feature as **author-confirmed supplemental implementation**, not audited-baseline source verification or independently witnessed runtime evidence. The protected commit `3d15a3d61e5f4b0f80e7af35da776bb348c79d5b` remains unchanged.

### Revision outcome

- Applied guide items C-01–C-42 across the Abstract, Chapters 1–6, Appendices A–F, Social Utility, references, figures and tables.
- Added §3.3.9, §3.4.5, revised §3.8/§3.9, added §4.5 and §5.9, and updated Chapter 6 conclusions/limitations/future scope.
- Documented `GET /nft/owner/:wallet`, `GraphService.getTokensByOwner`, exact marketplace routes, the admin mint sequence, five documented addresses and the author-provided Graph endpoint.
- Preserved eventual consistency, missing CID event data, process-local mint jobs, stale Redis data, URI-layout mismatch, admin web/API mismatch, bearer-token logging, stale indexed auction end time and 50-current-tests-versus-51-documentation limitations.
- Kept skins cosmetic-only and retained fitness access without cryptocurrency, NFT purchase or public-wallet disclosure.
- Removed the Room entity-count pending question and retained six account-owned Room entities.
- Added EIP-4361, EIP-2981 and IPFS documentation as references [30]–[32].
- Marketplace screenshots were not embedded because the described image files were absent; no Android wallet/skin screenshot was available.

### Document and rendering validation

The final files are in `thesis_revision_output/`. Microsoft Word 2019 reopened the final DOCX, refreshed the TOC and caption lists, repaginated it to 82 pages/18,503 words, and exported the final PDF. Independent OOXML validation found three A4 sections, 16 editable tables, 19 figures/media items, 19 `SEQ Figure` fields, 11 formal `SEQ Table` fields, alt text on all drawings, zero comments and zero tracked-change nodes. All 82 PDF pages were rendered; the complete contact sheet and targeted individual-page inspection found no clipping, overlap, blank interior page, malformed glyph, missing visual, broken table or detached caption.

Final SHA-256 values:

- DOCX: `9e703f6753b4df80636c6887649a1bad2d42e983ac5736f0bc64830cb68c5bcd`
- PDF: `d8c66cc284d5b91358225decd105a55893270ef800f43472f77cd87444bf1ba1`
- preserved source backup: `9cc6713050d12bd7bcc77241ad51f990206b216a56a861e7c5f984a1059d6716`

No application code, database, deployment, environment configuration or blockchain transaction was modified or executed.

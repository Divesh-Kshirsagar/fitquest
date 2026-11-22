# FitQuest Camera-Ready Final Verification

## Submission Status

**READY AFTER USER ACTION**

The manuscript files are technically complete, open successfully, remain within the documented eight-page maximum, and passed a complete rendered-page inspection. Final submission still requires the authors to confirm that the venue portal accepts DOCX/PDF and the stated author order, affiliation, and email block. The optional NFT cosmetic bridge remains author-reported supplemental implementation because its Android/FastAPI source and witnessed end-to-end evidence were not available.

## Final Deliverables

- `paper/FitQuest_Camera_Ready_Final.docx` — authoritative editable manuscript finalized and paginated by Microsoft Word 2019.
- `paper/FitQuest_Camera_Ready_Final.pdf` — authoritative six-page A4 PDF exported from the final DOCX by Microsoft Word 2019.
- `paper/FitQuest_Camera_Ready_Final.tex` — editable canonical manuscript source.
- `paper/tex2docx.py` — reproducible TeX-to-DOCX generator for the constructs used by the manuscript.

The earlier legacy `.doc` remains in the repository but was **not regenerated in this pass** and is not part of the final package because the task requires DOCX/PDF at minimum. The original draft and official template were not overwritten.

## Major Revisions in This Final Pass

1. **NFT/wallet evidence boundary corrected.**
   - The separately maintained marketplace source verifies an ERC-721 ownership/metadata model and `GET /nft/owner/:wallet`, which obtains indexed token IDs and enriches them with direct contract reads.
   - SIWE linking, PostgreSQL linked-wallet/applied-skin persistence, and NFT artwork on captured H3 cells are described as **author-reported supplemental implementation**, not audited-core or independently witnessed runtime behavior.
   - The paper does not claim live Base Sepolia/subgraph health, a passing current Foundry suite, completed transactions, gas/latency results, or a verified end-to-end mobile bridge.
   - NFT skins are described as optional and cosmetic only, with no effect on capture, XP, fitness records, or access to essential functionality.

2. **A material ML evaluation limitation disclosed.**
   - The XGBoost metrics still match the stored deterministic artifact.
   - The prior wording incorrectly implied embargoes between every adjacent temporal split. The actual pipeline applies a three-day embargo only between training and validation. Validation labels for June 7–9 use outcomes from June 10–12, the first three test dates.
   - The manuscript now states this overlap and limits claims of untouched temporal generalization. Future work explicitly calls for a second horizon-length embargo.

3. **Territory claims narrowed to the actual run-sync state machine.**
   - The table is now titled as the run-synchronization transition set.
   - Capture/reinforce/steal/no-transfer behavior and XP values remain aligned with the implementation.
   - The paper discloses authenticated create/update map routes that can bypass game rules and the absence of model-boundary non-negative per-cell-step enforcement.

4. **Coaching claims made exact.**
   - Runtime context is now described as lifetime activity, latest reported daily activity, and territory/capture state—not “recent runs.”
   - The six documents are described as the bundled seed corpus, not a fixed runtime invariant.
   - Output checks are described as trim/nonempty/length validation; the `grounded` flag means retrieval returned at least one chunk, not independently measured factual faithfulness.

5. **References updated and verified.**
   - Added EIP-4361/SIWE and official IPFS documentation.
   - Updated the OWASP reference title/URL.
   - All 16 references are cited, and every citation resolves to a bibliography entry.

## Technical Verification

### Implemented core

Verified against current source:

- Android/Kotlin/Compose client with Room, MapLibre/MapTiler, H3, Fused Location Provider, and authenticated REST/WebSocket clients.
- FastAPI modular backend with SQLModel/SQLAlchemy, Alembic, and Supabase PostgreSQL.
- H3 resolution 10 and requested high-accuracy location updates at approximately two-second intervals.
- Run-sync claim/reinforce/steal logic and XP outcomes: 50 / 10 / 100 / 0.
- Replay-aware run identifiers preventing repeated run credit.
- Supabase bearer authentication with ES256, JWKS lookup, issuer, audience, expiry, and subject checks.
- RAG defaults: 1,536-dimensional Gemini embeddings, pgvector/HNSW cosine retrieval, top-k 4, threshold 0.50, and six bundled WHO/CDC-derived seed documents.

### NFT/wallet classification

| Claim | Final classification |
|---|---|
| Marketplace `/nft/owner/:wallet` route and contract-backed token enrichment | Verified in separately maintained marketplace source |
| ERC-721 token ownership and IPFS CID metadata design | Verified in marketplace source |
| SIWE wallet linking in FitQuest | Author-reported supplemental implementation; exact controls/source unavailable |
| PostgreSQL linked-wallet/applied-skin persistence | Author-reported supplemental implementation; exact schema/migration unavailable |
| Cosmetic NFT artwork on captured H3 cells | Author-reported supplemental implementation; rendering source/runtime evidence unavailable |
| Live chain/subgraph/deployment and end-to-end mobile bridge | Not independently verified; not claimed |

### XGBoost experiment

- Data: synthetic, 30 users × 180 days = 5,400 rows.
- Features: 21, computed using information through day D only.
- Target: positive when at least two of D+1 through D+3 have fewer than 1,000 steps.
- Stored run environment: XGBoost 3.4.1, seed 42, one thread, 200 fixed rounds, no early stopping.
- Threshold: 0.27, selected by validation argmax-F1 over 0.01–0.99.
- Test size: 510.
- Confusion matrix: TP 222, FP 79, TN 192, FN 17.
- Test metrics: ROC-AUC 0.913354, PR-AUC 0.908521, accuracy 0.811765, precision 0.737542, recall 0.928870, specificity 0.708487, F1 0.822222, balanced accuracy 0.818679, MCC 0.646711, Brier 0.118374.
- Persistence baseline ROC-AUC: 0.795272.
- Limitation now disclosed: no validation/test embargo; validation target windows overlap the first three test dates.

No expensive experiment, provider call, blockchain transaction, deployment, database write, or fresh product test suite was run for this document-only pass.

## Template Compliance

| Requirement | Result |
|---|---|
| A4 (210 × 297 mm) | PASS — 595.32 × 841.92 pt PDF |
| Two-column body | PASS |
| Margins: top/bottom 3.25 cm, left 3 cm, right 2.5 cm | PASS |
| Header distance 1.27 cm / footer distance 2.89 cm | PASS |
| Times New Roman main text | PASS in DOCX/PDF; embedded Times New Roman fonts verified |
| Title 20 pt | PASS |
| Section headings 10 pt, Roman-numbered, centered | PASS |
| Subheadings 10 pt italic, lettered, left-aligned | PASS |
| Single spacing, no body paragraph indent/spacing | PASS |
| Table captions above / figure caption below | PASS |
| Automatic hyphenation | PASS |
| No page numbers | PASS — no PAGE/NUMPAGES fields and none visible |
| References numbered and cited | PASS — 16/16 |
| Page limit | PASS — 6 pages against the documented 8-page maximum |
| Figures/tables readable and inside margins | PASS |

DOCX structural checks: three sections; eight editable tables (including the architecture figure built from editable tables); one equation object; no comments; no tracked insertions/deletions; no page-number fields.

## Rendering and File Integrity

- Microsoft Word 2019 reopened and saved the final DOCX, reporting **6 pages and 4,093 words**.
- Microsoft Word 2019 exported the final PDF from that DOCX.
- PDF: 6 A4 pages, tagged, unencrypted, unrotated.
- Every PDF page was rendered at 150 DPI and inspected individually.
- No clipping, overlap, blank interior page/column, malformed or replacement glyph, placeholder, detached caption, table overflow, or printed page number was found.
- DOCX ZIP signature/package opens successfully; PDF text extraction contains the revised SIWE, NFT evidence-boundary, temporal-overlap, XGBoost-version, and limitation language.

## Remaining Issues Requiring User Action

1. Confirm final author order, names, six email addresses, and shared affiliation before upload.
2. Confirm the exact conference portal requirements (accepted file types, naming, copyright form, submission ID/header/footer requirements). The supplied template itself does not state a portal workflow.
3. If the authors want to describe the NFT bridge as independently verified rather than author-reported, provide the SIWE/application source, PostgreSQL migration, Android rendering source, screenshots/device notes, and witnessed cross-client execution.
4. If the ML result is to be described as a strictly held-out temporal evaluation, add a validation/test embargo and rerun the deterministic experiment; current metrics must not be silently retained after changing the split.
5. The final paper discloses territory create/update bypass routes. Close them before claiming the run-sync state machine is the only mutation path.

## SHA-256

- `FitQuest_Camera_Ready_Final.docx`: `62ae5241e556d5120b3a085258649d300b8e38335e4c83e1a5e76270740453ca`
- `FitQuest_Camera_Ready_Final.pdf`: `69dcd1c13df135a673838b05c442fca28a46c9c0d156c77449cca7d122f5375c`
- `FitQuest_Camera_Ready_Final.tex`: `bc55fb40d571a9b5d35681d235faa103d04ee2eb671afa4f8818e8e92386a311`

## Final Checklist

- [x] Technical claims verified.
- [x] Implementation accurately represented.
- [x] Latest wallet/NFT changes reflected with the correct evidence boundary.
- [x] Experimental results verified against stored artifacts.
- [x] Abstract and conclusion consistent.
- [x] Architecture diagram accurate and evidence-bounded.
- [x] Figures and tables checked.
- [x] References checked.
- [x] Template compliance verified.
- [x] Page limit satisfied.
- [x] PDF visually inspected.
- [x] DOCX opens successfully.
- [x] No unresolved critical manuscript defects.
- [ ] Author/venue portal details confirmed by the submitting author.

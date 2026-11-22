# 0001 — Evidence-Bounded Camera-Ready Paper

## Decision

The camera-ready FitQuest manuscript separates four evidence classes:

1. **Verified implemented core:** the inspected Android/FastAPI/PostgreSQL system.
2. **Recorded offline experiment:** the deterministic synthetic XGBoost run and stored results.
3. **Separately maintained marketplace source:** ERC-721 contracts, metadata/owner retrieval, and marketplace components that are not part of the verified Android/FastAPI bridge.
4. **Author-reported supplemental implementation:** SIWE wallet linking, PostgreSQL linked-wallet/applied-skin state, and NFT artwork applied cosmetically to captured H3 cells.

The manuscript may describe class 4 as author-reported implementation, but it must not elevate it to independently verified source, testing, deployment, or runtime evidence. Core fitness functionality remains independent of wallet/NFT availability, and NFT cosmetics do not affect capture rules, XP, or fitness data.

The XGBoost results remain reportable as synthetic pipeline evidence, but the manuscript must disclose that the implemented split has a three-day train/validation embargo and no validation/test embargo. Validation labels for June 7–9 consume outcomes from June 10–12, which are the opening test dates. The stored metrics therefore are not described as a strictly untouched temporal test.

## Reason

The final audit found two material evidence gaps that could otherwise overstate the contribution:

- the NFT bridge is confirmed by the author but absent from the inspected Android/FastAPI source and witnessed runtime evidence; and
- the previous manuscript language implied complete temporal isolation that the experiment code does not enforce.

Separating evidence classes preserves the project contribution without presenting plans, author statements, separate repositories, or overlapping evaluation windows as stronger proof than they provide.

## Affected Components

- `paper/FitQuest_Camera_Ready_Final.tex`
- `paper/FitQuest_Camera_Ready_Final.docx`
- `paper/FitQuest_Camera_Ready_Final.pdf`
- `paper/tex2docx.py`
- `FITQUEST_CAMERA_READY_VERIFICATION.md`

No application, database, deployment, provider, or blockchain component is changed by this decision.

## Validation and Submission Implications

- Final authors must confirm venue-portal requirements and author metadata before upload.
- Stronger NFT claims require inspectable SIWE/application source, the PostgreSQL migration, rendering source, screenshots/device notes, and witnessed cross-client behavior.
- A strictly held-out temporal ML claim requires adding a validation/test embargo and rerunning the experiment; existing results must not be silently reused after changing the split.
- The manuscript must keep the territory create/update bypass routes and narrow coaching-validation semantics visible as limitations until implementation changes address them.

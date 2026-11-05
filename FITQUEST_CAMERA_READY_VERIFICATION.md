# FitQuest Camera-Ready Verification

## Deliverables

The final manuscript deliverables are:

- `paper/FitQuest_Camera_Ready_Final.doc`
- `paper/FitQuest_Camera_Ready_Final.docx`
- `paper/FitQuest_Camera_Ready_Final.tex`
- `paper/FitQuest_Camera_Ready_Final.pdf`

The legacy `.doc` file is a genuine Microsoft Compound Document File, created and reopened with Microsoft Word 2019; it is not a renamed `.docx` file.

## Evidence and Claim Audit

The manuscript was reconciled against the audited repository and the reproducible synthetic-fitness experiment. In particular:

- Territory claiming, reinforcement, failed challenges, transfers, and their XP outcomes match the implemented server state transitions.
- The implemented core is described as Android/Kotlin, a modular FastAPI/Python application, and Supabase PostgreSQL.
- H3 resolution 10, the cell-area and edge-length reference values, the coordinate-bearing viewport exception, and residual location risks are stated without claiming anonymity or differential privacy.
- Authentication is described as Supabase authentication with ES256/JWKS verification and issuer, audience, expiry, and subject checks. The paper does not claim backend bcrypt authentication or HS256 verification.
- Runtime coaching is separated from the offline XGBoost study. The paper states the 1,536-dimensional `gemini-embedding-001` contract, pgvector/HNSW retrieval, top-k 4, threshold 0.50, and six-document curated corpus without inventing RAG accuracy, hallucination rates, or human-quality scores.
- The XGBoost target is defined exactly as at least two of days D+1 through D+3 having fewer than 1,000 steps. The 5,400 synthetic records, test n=510, threshold 0.27, confusion matrix, reported metrics, and persistence baseline match the reproducible experiment artifacts. Results are explicitly limited to synthetic-data feasibility.
- ERC-721 ownership is described as an independently maintained, optional external boundary. The paper does not claim verified Solidity sources, deployment addresses, receipts, gas results, or end-to-end minting in the audited core repository.
- Kafka, independent service deployment, and blockchain integration are future work, not current deployment.
- The unsupported pilot study and unsupported human-outcome claims were removed.
- Fourteen bibliography entries are present; every entry is cited and every citation has a matching entry.

## Author and Administrative Verification

The following order appears consistently in the manuscript:

1. Anuradha Hiwase
2. Om Ingle
3. Divesh Kshirsagar
4. Atul Thakre
5. Anuj Bolewar
6. Khushi Vegad

The shared affiliation is:

> Department of Computer Science and Engineering (Artificial Intelligence and Machine Learning), Yeshwantrao Chavan College of Engineering, Nagpur, Maharashtra, India

The six supplied email addresses were verified in the generated DOCX and rendered outputs. No academic titles or additional affiliations were invented. The acknowledgment thanks the department rather than presenting an author as thanking themself.

## Format and Pagination Verification

### Microsoft Word outputs

Microsoft Word 2019 reopened and repaginated both Word formats.

- DOCX: **5 pages**, 3,670 words.
- Legacy DOC: **5 pages**, 3,669 words.
- Both rendered on A4 at 595.32 × 841.92 points.
- Automatic hyphenation is enabled in the DOCX.
- No header, footer, `PAGE`, or `NUMPAGES` field is present.
- Table captions are above tables; the figure caption is below the architecture figure.
- The architecture diagram is editable Word content, not a placeholder image.
- `n=510`, `D+1`, and `D+3` are visibly present and searchable in both Word renderings.
- The one-word DOC/DOCX statistic difference is caused by Word's legacy conversion of the display equation object: native-text comparison found no prose, citation, table, author, or administrative difference. The independently rendered legacy DOC remains five pages and visually matches the DOCX.

### TeX/PDF outputs

The TeX source was compiled twice with Tectonic 0.17.0.

- PDF: **6 pages**, A4 at 595.28 × 841.89 points.
- PDF is unencrypted and unrotated.
- No page numbers are printed, as required.
- The final successful build reports no TeX errors and no overfull horizontal or vertical boxes; only underfull-box warnings from narrow justified columns and compact tables remain.
- The PDF embeds all listed fonts. Tectonic's `mathptmx` path uses embedded Nimbus Roman/Latin Modern/Computer Modern substitutions rather than the proprietary Times New Roman files. The Word outputs embed Times New Roman and Cambria Math. This font substitution is disclosed rather than misreported.

### Visual inspection

Every rendered Word page (5), legacy-DOC page (5), and TeX PDF page (6) was inspected. The checks found:

- no clipping or text outside the page area;
- no malformed or replacement-box glyphs in the page images;
- no placeholder figure or placeholder text;
- no table overflow;
- no blank interior page or blank body column;
- readable equations, comparison symbols, superscripts, citations, captions, and references;
- consistent author order, affiliation, and email block;
- no printed page numbers.

The TeX PDF's last page has a short right reference column because the bibliography ends naturally. An attempted forced column-balance introduced a small vertical overflow and was therefore rejected; the clean, unforced layout was retained.

## Page-Target Disposition

All formats are safely below the mandatory **eight-page maximum**: Word is five pages and TeX/PDF is six pages. The requested approximate 7.5–8-page target was not forced. Reaching it would have required padding or format manipulation after the evidence-bounded rewrite, contrary to the instruction to prefer substantive content and accuracy over page-filling. The verified page counts above are actual rendered counts, not estimates.

## Cross-Format Consistency

DOCX, DOC, TeX, and PDF contain the same manuscript substance: title, author block, abstract, sections, territory rules, privacy qualifications, coaching architecture, synthetic experiment, limitations, acknowledgment, and fourteen references. Layout and pagination differ because Microsoft Word and Tectonic use different line-breaking and font engines. The legacy DOC's display-equation text map differs from DOCX internally, but the equation is visually intact in its independent PDF rendering.

## Tool and External-Service Disclosures

- `graphify update .` could not be run because `graphify` is not installed or available on `PATH` in this environment.
- No authorized external similarity-detection service was used; therefore, a similarity percentage is **unverified**.
- No authorized external AI-content detector was used; therefore, an AI-content percentage is **unverified**.
- No claim is made that automated detector scores can establish originality or authorship.

## SHA-256

- `FitQuest_Camera_Ready_Final.doc`: `a281093af3ab9f86543c18a1cae703de1ac45f0274b72c6f19100bd33a8f23cf`
- `FitQuest_Camera_Ready_Final.docx`: `f6e31f04469f485ca9482b83b28b7cd31b1948516ac9ea95142687f051ee0f5b`
- `FitQuest_Camera_Ready_Final.tex`: `a96878921fd9255c3cd74355c41c200be03fb1622b3f24ad7b800ceede6574f8`
- `FitQuest_Camera_Ready_Final.pdf`: `471fa07c640e78d0b2da80c9940391edfd4e923edf4aecc9b1ce57cdb40c0b9b`

## Final Status

The four requested manuscript formats exist, are readable, remain below eight pages, and have been rendered and checked. The Word outputs are visually submission-ready. The TeX/PDF output is content-complete and cleanly rendered, with the disclosed TeX font substitutions and natural final bibliography whitespace. No unsupported study, metric, deployment, audit, security certification, or blockchain artifact is presented as fact.

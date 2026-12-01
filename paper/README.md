# Paper

## Overview
LaTeX-to-DOCX conversion, formatting, and citation-auditing toolchain for the FitQuest camera-ready paper (`FitQuest_Camera_Ready_Final.tex` / `FitQuest_Final_Paper.tex`). Provides custom OOXML/OMML rendering to match the Grenze two-column A4 specification, along with standalone scripts for LaTeX command census, bibliography reordering, citation verification, equation width measurement, and Word-based PDF export.

## Interface
- `tex2docx.py`:
  - Constants: `HERE`, `TEX`, `OUT`, `BODY_PT`, `TITLE_PT`, `AUTHOR_PT`, `AFFIL_PT`, `SEC_PT`, `CAP_PT`, `TAB_PT`, `REF_PT`, `DISP_PT`, `TEXT_W`, `GUTTER`, `COL_W`, `COL_TWIPS`, `ROMAN`, `ALPHA`, `UNHANDLED`, `CITE_MAP`, `REF_MAP`, `ACCENTS`, `TEXT_CMDS`, `GREEK`, `SYMBOLS`, `FUNCS`, `DELIMS`, `TIGHT`, `MATH_CTX`, `CM_PER_PT`, `TBLPR_ORDER`
  - Parsing & Math: `read_brace(s, j)`, `parse_runs(s, st=None)`, `tok_math(s)`, `build_math(toks, depth=0)`, `math_element(latex)`, `inline_math_runs(latex)`, `math_plain(latex)`, `math_runs(latex)`
  - Document & Table Helpers: `set_cols(section, num, twips)`, `page_setup(section)`, `add_runs(p, runs, size=BODY_PT, base_italic=False)`, `blank(doc, size=1)`, `para(...)`, `text_cm(s, pt, bold=False)`, `cell_plain(runs)`, `hr(doc)`, `tblpr_set(tblPr, tag, attrs)`, `set_table_width(t, widths_cm)`, `set_cell_margins(cell, top=45, left=45, bottom=45, right=45)`
  - Prescan & Renderers: `prescan(body, bib)`, `rows_of_tabular(chunk)`, `render_table(doc, chunk)`, `add_arch_text(cell, heading, detail)`, `render_archdiagram(doc)`, `render_figure(doc, chunk)`, `render_equation(doc, chunk, number)`, `render_list(doc, chunk, ordered, size=BODY_PT)`, `render_note(doc, note)`, `main()`
- `census.py`: Standalone script (`__main__`) counting LaTeX commands and bare special characters in `FitQuest_Final_Paper.tex`.
- `check_refs.py`: Standalone script (`__main__`) auditing `FitQuest_Final_Paper.tex` for uncited references, undefined citations, and first-appearance citation order.
- `check_docx.py`: Standalone script (`__main__`) verifying that `[N]` citation marks in `FitQuest_Final_Paper.docx` match `FitQuest_Final_Paper.tex` in exact order.
- `reorder_refs.py`: Standalone script (`__main__`) reordering `\bibitem` entries in `FitQuest_Final_Paper.tex` to match first-appearance citation order.
- `measure_eq.py`: Standalone script (`__main__`) rendering display equations from `FitQuest_Final_Paper.tex` at 7.5, 8.0, and 9.0 pt into `_x/measure.docx` via `tex2docx`.
- `docx2pdf.py`: Standalone script (`__main__`) automating Microsoft Word via COM (`win32com.client`) to update fields and export `FitQuest_Final_Paper.docx` to PDF.
- Subdirectories (assets & generated outputs, no code contracts): `figures/`, `docxpdf/`, `preview/`, `preview_docx/`, `_x/`

## Invariants
- `[tex2docx.py:prescan]` The `\begin{thebibliography}` block must be stripped from the document body before calling `prescan` and rendering body paragraphs so citations are not double-counted; `\cite` and `\ref` resolution depends on `CITE_MAP` and `REF_MAP` populated by `prescan`.
- `[tex2docx.py:tblpr_set]` `w:tblPr` child elements must be inserted in `TBLPR_ORDER` sequence so Word does not ignore table properties.
- `[tex2docx.py:set_table_width]` Tables must declare `w:tblW`, `w:tblLayout="fixed"`, `w:tblGrid`, and per-cell widths together to prevent column overflow beyond `COL_W` (7.115 cm).
- `[tex2docx.py:render_equation]` `MATH_CTX['sz']` must be reset to `None` after rendering each display equation so subsequent inline math is not pinned to `DISP_PT`.
- `[tex2docx.py:main]` `w:autoHyphenation` must be inserted directly after `w:defaultTabStop` in `doc.settings.element`; unrecognized LaTeX commands must be recorded in `UNHANDLED` rather than silently dropped.
- `[reorder_refs.py]` Refuses to rewrite `FitQuest_Final_Paper.tex` (`assert not missing and not extra`) if any bibliography key is uncited or any cited key is undefined.

## Side Effects
- `[tex2docx.py:main]` Reads `FitQuest_Camera_Ready_Final.tex` and any referenced `\includegraphics` image files; writes `FitQuest_Camera_Ready_Final.docx`; mutates module-level `UNHANDLED`, `CITE_MAP`, `REF_MAP`, `MATH_CTX`, and `_FONTS`.
- `[tex2docx.py:_font]` Reads Windows system font files `C:/Windows/Fonts/times.ttf` and `C:/Windows/Fonts/timesbd.ttf` via `PIL.ImageFont.truetype`.
- `[reorder_refs.py]` Overwrites `FitQuest_Final_Paper.tex` in-place with reordered `\bibitem` entries.
- `[measure_eq.py]` Reads `FitQuest_Final_Paper.tex`, mutates `tex2docx.MATH_CTX['sz']`, and writes `_x/measure.docx`.
- `[docx2pdf.py]` Launches a Microsoft Word COM instance (`win32com.client.Dispatch('Word.Application')`), updates fields in `FitQuest_Final_Paper.docx`, and writes `FitQuest_Final_Paper_docx.pdf`.
- `[census.py]`, `[check_refs.py]`, `[check_docx.py]` Read `FitQuest_Final_Paper.tex` (and `FitQuest_Final_Paper.docx` in `check_docx.py`) and print reports to stdout.

## Verification
No automated test suite exists. Run the individual scripts from `paper/` as needed:
- Build camera-ready DOCX: `python tex2docx.py`
- Audit LaTeX references: `python check_refs.py`
- Audit DOCX citation numbers: `python check_docx.py`
- Count LaTeX commands: `python census.py`
- Reorder bibliography in-place: `python reorder_refs.py`
- Measure display equation widths: `python measure_eq.py`
- Export DOCX to PDF (Windows + Microsoft Word): `python docx2pdf.py`

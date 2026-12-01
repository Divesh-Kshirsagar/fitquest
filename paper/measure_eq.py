"""Measure the rendered width of each display equation at candidate sizes.

LibreOffice's maths renderer spaces operators more generously than Word's, so
the size at which an equation still fits beside its flush-right number has to
be measured rather than assumed.
"""
import fitz
import tex2docx as T
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Pt

BS = chr(92)
src = open('FitQuest_Final_Paper.tex', encoding='utf-8').read()
body = src.split(BS + 'begin{equation}')[1:]
eqs = [c.split(BS + 'end{equation}')[0].strip() for c in body]
eqs = [e.split(BS + 'label')[0].strip() for e in eqs]

doc = Document()
s = doc.sections[0]
T.page_setup(s)
T.set_cols(s, 1, 0)
for pt in (7.5, 8.0, 9.0):
    for e in eqs:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.LEFT
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.space_after = Pt(2)
        T.MATH_CTX['sz'] = int(round(pt * 2))
        p._p.append(T.math_element(e))
        T.MATH_CTX['sz'] = None
doc.save('_x/measure.docx')
print('wrote _x/measure.docx')

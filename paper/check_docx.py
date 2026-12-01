"""Audit: the DOCX must reproduce the .tex citation numbers exactly.

Comparing rendered PDFs is unreliable because a citation split across a line
break extracts as "[19" + "], [20]".  This compares the numbers as they appear
in the DOCX paragraphs against the numbers the .tex sources them to.
"""
import re

from docx import Document

B = chr(92)
Q = B + B
src = open('FitQuest_Final_Paper.tex', encoding='utf-8').read()

bib = src.split(B + 'begin{thebibliography')[1]
bib = bib.split(B + 'end{thebibliography}')[0]
keys = re.findall(Q + r'bibitem\{([^}]+)\}', bib)
cite_map = {k: i for i, k in enumerate(keys, 1)}

body = src.split(B + 'begin{document}')[1]
body = body.split(B + 'begin{thebibliography}')[0]

expected = []
for m in re.finditer(Q + r'cite\{([^}]+)\}', body):
    for k in m.group(1).split(','):
        expected.append(cite_map[k.strip()])

doc = Document('FitQuest_Final_Paper.docx')
paras = [p.text for p in doc.paragraphs]

got = []
for t in paras:
    if t.strip() == 'REFERENCES':
        break
    for m in re.finditer(r'\[(\d+)\]', t):
        got.append(int(m.group(1)))

print('citations in .tex        :', len(expected))
print('citation marks in DOCX   :', len(got))
if expected == got:
    print('RESULT: identical sequence, in order')
else:
    n = min(len(expected), len(got))
    first = next((i for i in range(n) if expected[i] != got[i]), n)
    print('RESULT: MISMATCH at index', first)
    print('  tex :', expected[max(0, first - 4):first + 6])
    print('  docx:', got[max(0, first - 4):first + 6])

# every reference must be cited, and none may be cited that is not listed
print('uncited references      :', [k for k in keys
                                     if k not in re.findall(
                                         Q + r'cite\{([^}]+)\}', body)
                                     and not any(
                                         k in g.split(',')
                                         for g in re.findall(
                                             Q + r'cite\{([^}]+)\}', body))])

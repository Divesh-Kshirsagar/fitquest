"""Audit: every listed reference must be cited in the text (template rule)."""
import re

B = chr(92)
src = open('FitQuest_Final_Paper.tex', encoding='utf-8').read()
body, bib = src.split(B + 'begin{thebibliography')

keys = re.findall(B + r'bibitem\{([^}]+)\}', bib)
cited = set()
for m in re.findall(B + r'cite\{([^}]+)\}', body):
    for k in m.split(','):
        cited.add(k.strip())

print('bib entries      :', len(keys))
print('distinct cited   :', len(cited))
print('UNCITED          :', [k for k in keys if k not in cited])
print('CITED/UNDEFINED  :', [c for c in sorted(cited) if c not in keys])

# in-text citation order (first appearance)
order = []
for m in re.finditer(B + r'cite\{([^}]+)\}', body):
    for k in m.group(1).split(','):
        k = k.strip()
        if k not in order:
            order.append(k)
print('first-appearance order matches list order:', order == keys)
if order != keys:
    for i, (a, b) in enumerate(zip(order, keys)):
        if a != b:
            print('  first divergence at index', i, ':', a, 'vs', b)
            break

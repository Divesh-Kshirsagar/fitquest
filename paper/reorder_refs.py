"""Renumber the bibliography into first-citation order.

The template requires citations to be numbered consecutively. Rewriting the
body text changed the order in which references are first cited, so the list
order no longer matched. Every entry is preserved verbatim; only its position
in the list changes.
"""
import re

B = chr(92)
Q = B + B
PATH = 'FitQuest_Final_Paper.tex'

src = open(PATH, encoding='utf-8').read()
head, tail = src.split(B + 'begin{thebibliography}')
body, rest = tail.split(B + 'end{thebibliography}')

# split into (key, entry-text) pairs; entry text runs until the next \bibitem
parts = re.split('(' + Q + r'bibitem\{[^}]+\})', body)
preamble = parts[0]
entries = {}
for i in range(1, len(parts), 2):
    key = re.match(Q + r'bibitem\{([^}]+)\}', parts[i]).group(1)
    entries[key] = parts[i + 1]

order = []
for m in re.finditer(Q + r'cite\{([^}]+)\}', head):
    for k in m.group(1).split(','):
        k = k.strip()
        if k not in order:
            order.append(k)

missing = [k for k in entries if k not in order]
extra = [k for k in order if k not in entries]
print('entries:', len(entries), '| cited order:', len(order))
print('uncited :', missing)
print('undefined:', extra)
assert not missing and not extra, 'refusing to renumber with unmatched keys'

renumbered = preamble
for key in order:
    renumbered += B + 'bibitem{' + key + '}' + entries[key]

out = head + B + 'begin{thebibliography}' + renumbered + B + 'end{thebibliography}' + rest
open(PATH, 'w', encoding='utf-8').write(out)
print('renumbered in citation order')

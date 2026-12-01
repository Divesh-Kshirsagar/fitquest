"""Census of LaTeX commands used in the paper body (toolchain reconnaissance
for the LaTeX -> DOCX converter)."""
import re
import collections

B = chr(92)
src = open('FitQuest_Final_Paper.tex', encoding='utf-8').read()
body = src.split(B + 'begin{thebibliography')[0]

c = collections.Counter(re.findall(B + B + r'([A-Za-z]+)', body))
for k, v in sorted(c.items(), key=lambda x: -x[1]):
    print('%5d  %s' % (v, k))

print()
print('--- bare special chars ---')
for ch in ['~', '%', '&', '_', '#', '$']:
    print('%5d  %r' % (body.count(ch), ch))

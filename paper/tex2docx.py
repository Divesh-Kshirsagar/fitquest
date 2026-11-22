# -*- coding: utf-8 -*-
"""Generate the final camera-ready DOCX from its canonical LaTeX source.

The Word and LaTeX deliverables carry the same manuscript. Only the constructs
used by the final manuscript are supported; unrecognised commands are reported
so content cannot be dropped silently.

Formatting follows the written Grenze specification and the supplied visual
structure: A4, full-width title block, two-column body, Times New Roman, 9 pt
body, 20 pt title, 10 pt section/author lines, 8 pt captions/tables, no page
numbers, no paragraph indentation, and no paragraph spacing.
"""

import collections
import os
import re

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_TAB_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt
from PIL import ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(HERE, 'FitQuest_Camera_Ready_Final.tex')
OUT = os.path.join(HERE, 'FitQuest_Camera_Ready_Final.docx')

BODY_PT = 9
TITLE_PT = 20
AUTHOR_PT = 10
AFFIL_PT = 9
SEC_PT = 10
CAP_PT = 8
TAB_PT = 8
REF_PT = 9
DISP_PT = 9                   # equations use the required body size

TEXT_W = 15.5                 # A4 21.0 - 3.0 left - 2.5 right
GUTTER = 1.27                  # match the supplied template's two-column region
COL_W = (TEXT_W - GUTTER) / 2.0        # 7.115 cm
COL_TWIPS = int(GUTTER * 567)          # centimetres to twentieths of a point

ROMAN = ['', 'I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X']
ALPHA = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'

UNHANDLED = []
CITE_MAP = {}
REF_MAP = {}


# ---------------------------------------------------------------------------
#  helpers
# ---------------------------------------------------------------------------

def read_brace(s, j):
    """Return (contents, index after) for the brace group at or after j."""
    while j < len(s) and s[j] in ' \t\n':
        j += 1
    if j >= len(s) or s[j] != '{':
        return '', j
    depth = 0
    k = j
    while k < len(s):
        if s[k] == '\\':
            k += 2
            continue
        if s[k] == '{':
            depth += 1
        elif s[k] == '}':
            depth -= 1
            if depth == 0:
                return s[j + 1:k], k + 1
        k += 1
    return s[j + 1:], len(s)


ACCENTS = {'a': 'á', 'e': 'é', 'i': 'í', 'o': 'ó', 'u': 'ú',
           'A': 'Á', 'E': 'É', 'I': 'Í', 'O': 'Ó', 'U': 'Ú'}

TEXT_CMDS = {
    'textbf': ('bold', True), 'textit': ('italic', True),
    'emph': ('italic', True), 'texttt': ('mono', True),
    'textsc': ('small', True), 'textsuperscript': ('sup', True),
    'textrm': (None, None), 'textnormal': (None, None),
}


# ---------------------------------------------------------------------------
#  inline LaTeX -> run specs
# ---------------------------------------------------------------------------

def parse_runs(s, st=None):
    """Turn inline LaTeX into run dicts.

    Each dict carries the text plus the style flags in force, or, for an
    inline formula, the raw LaTeX under 'math'.
    """
    st = st or {}
    out = []
    buf = []

    def flush():
        if buf:
            out.append(dict(text=''.join(buf), **st))
            del buf[:]

    i = 0
    while i < len(s):
        c = s[i]

        if c == '\\':
            m = re.match(r'\\([A-Za-z]+)', s[i:])
            if m:
                name = m.group(1)
                j = i + 1 + len(name)
                if name in TEXT_CMDS:
                    arg, j = read_brace(s, j)
                    flush()
                    st2 = dict(st)
                    flag, val = TEXT_CMDS[name]
                    if flag:
                        st2[flag] = val
                    out.extend(parse_runs(arg, st2))
                    i = j
                    continue
                if name == 'cite':
                    arg, j = read_brace(s, j)
                    flush()
                    nums = [str(CITE_MAP.get(k.strip(), '?'))
                            for k in arg.split(',')]
                    out.append(dict(text='[' + '], ['.join(nums) + ']', **st))
                    i = j
                    continue
                if name == 'ref':
                    arg, j = read_brace(s, j)
                    flush()
                    out.append(dict(text=REF_MAP.get(arg.strip(), '??'), **st))
                    i = j
                    continue
                if name in ('label', 'hspace', 'index', 'protect'):
                    _, j = read_brace(s, j) if name != 'protect' else (None, j)
                    i = j
                    continue
                if name == 'url':
                    arg, j = read_brace(s, j)
                    flush()
                    out.append(dict(text=arg, **st))
                    i = j
                    continue
                if name in ('ldots', 'dots', 'textellipsis'):
                    buf.append('…')
                    i = j
                    continue
                if name in ('archdiagram', 'downarrow'):
                    flush()
                    out.append(dict(text='[architecture diagram]' if name == 'archdiagram' else '↓', **st))
                    i = j
                    continue
                if name == 'fontsize':
                    _, j = read_brace(s, j)
                    _, j = read_brace(s, j)
                    i = j
                    continue
                if name in ('quad', 'qquad'):
                    buf.append('  ')
                    i = j
                    continue
                if name in ('%', '&', '_', '#', '$', '{', '}'):
                    buf.append(name)
                    i = j
                    continue
                UNHANDLED.append(name)
                i = j
                continue
            m2 = re.match(r"\\(['`^\"~])([A-Za-z])", s[i:])
            if m2:
                buf.append(ACCENTS.get(m2.group(2), m2.group(2)))
                i += m2.end()
                continue
            nxt = s[i + 1] if i + 1 < len(s) else ''
            if nxt in '%&_#$':
                buf.append(nxt)
                i += 2
                continue
            if nxt == ' ':
                buf.append(' ')
                i += 2
                continue
            i += 2
            continue

        if c == '$':
            j = s.find('$', i + 1)
            if j == -1:
                buf.append(c)
                i += 1
                continue
            flush()
            # Inline math must carry its LaTeX source under ``text`` so the
            # OMML renderer preserves variables such as D in D+1..D+3.
            out.append(dict(text=s[i + 1:j], math=True, **st))
            i = j + 1
            continue

        if c == '~':
            buf.append(' ')
            i += 1
            continue
        if c in '{}':
            # a bare grouping brace in text mode is invisible: 5{,}400
            i += 1
            continue
        if s.startswith('---', i):
            buf.append('—')
            i += 3
            continue
        if s.startswith('--', i):
            buf.append('–')
            i += 2
            continue
        buf.append(c)
        i += 1

    flush()
    return out


# ---------------------------------------------------------------------------
#  inline LaTeX math -> OMML
# ---------------------------------------------------------------------------

GREEK = {
    'alpha': 'α', 'beta': 'β', 'gamma': 'γ', 'delta': 'δ', 'epsilon': 'ε',
    'zeta': 'ζ', 'eta': 'η', 'theta': 'θ', 'iota': 'ι', 'kappa': 'κ',
    'lambda': 'λ', 'mu': 'μ', 'nu': 'ν', 'xi': 'ξ', 'pi': 'π', 'rho': 'ρ',
    'sigma': 'σ', 'tau': 'τ', 'upsilon': 'υ', 'phi': 'φ', 'chi': 'χ',
    'psi': 'ψ', 'omega': 'ω', 'varphi': 'φ', 'varepsilon': 'ε',
    'Gamma': 'Γ', 'Delta': 'Δ', 'Theta': 'Θ', 'Lambda': 'Λ', 'Xi': 'Ξ',
    'Pi': 'Π', 'Sigma': 'Σ', 'Phi': 'Φ', 'Psi': 'Ψ', 'Omega': 'Ω',
}

SYMBOLS = {
    'times': '×', 'pm': '±', 'leq': '≤', 'geq': '≥', 'neq': '≠',
    'cdot': '·', 'in': '∈', 'rightarrow': '→', 'approx': '≈',
    'infty': '∞', 'partial': '∂', 'to': '→', 'ldots': '…', 'dots': '…',
}

FUNCS = {'max', 'min', 'log', 'exp', 'argmax', 'argmin'}

DELIMS = ('bigl', 'Bigl', 'biggl', 'Biggl', 'left',
          'bigr', 'Bigr', 'biggr', 'Biggr', 'right', 'big', 'Big')

# Characters whose surrounding maths spacing the renderer adds but the paper
# does not want, because the display equations must fit a narrow column.
TIGHT = set('(),=+-*/:')
TIGHT.add('−')          # minus sign


def _m(tag):
    return OxmlElement('m:' + tag)


# OMML runs carry their own w:rPr; without it a renderer falls back to the
# document default size, which makes inline math in an 8 pt table cell wider
# than the cell and overflow it.
MATH_CTX = {'sz': None, 'font': 'Times New Roman'}


def _mrun(text, plain=False, nor=False):
    # m:nor marks the run as literal text, which stops the maths renderer from
    # inserting operator spacing around it.  Punctuation and binary operators
    # are the widest offenders, and the two display equations have to share
    # their line with a flush-right equation number inside a 7.45 cm column.
    # CT_RPR's child order is m:lit, m:nor, m:scr, m:sty, so m:nor goes first.
    r = _m('r')
    if plain or nor:
        rpr = _m('rPr')
        if nor:
            rpr.append(_m('nor'))
        if plain:
            sty = _m('sty')
            sty.set(qn('m:val'), 'p')
            rpr.append(sty)
        r.append(rpr)
    if MATH_CTX['sz']:
        rpr = OxmlElement('w:rPr')
        rf = OxmlElement('w:rFonts')
        for a in ('w:ascii', 'w:hAnsi', 'w:cs'):
            rf.set(qn(a), MATH_CTX['font'])
        rpr.append(rf)
        for tag in ('w:sz', 'w:szCs'):
            e = OxmlElement(tag)
            e.set(qn('w:val'), str(MATH_CTX['sz']))
            rpr.append(e)
        r.append(rpr)
    t = _m('t')
    t.set(qn('xml:space'), 'preserve')
    t.text = text
    r.append(t)
    return r


def tok_math(s):
    """Tokenise a LaTeX math fragment."""
    toks = []
    i = 0
    while i < len(s):
        c = s[i]
        if c == '\\':
            m = re.match(r'\\([A-Za-z]+)', s[i:])
            if m:
                name = m.group(1)
                i += 1 + len(name)
                args = []
                if name in ('frac', 'dfrac', 'tfrac'):
                    for _ in range(2):
                        a, i = read_brace(s, i)
                        args.append(a)
                elif name in ('mathrm', 'text', 'mathbf', 'mathit',
                              'operatorname', 'textnormal', 'mbox'):
                    a, i = read_brace(s, i)
                    args.append(a)
                elif name in DELIMS:
                    while i < len(s) and s[i] == ' ':
                        i += 1
                    if i < len(s):
                        args.append(s[i])
                        i += 1
                toks.append(('cmd', name, args))
                continue
            nxt = s[i + 1] if i + 1 < len(s) else ''
            if nxt in (',', ';', ':', ' '):
                toks.append(('chr', ' '))
                i += 2
                continue
            if nxt == '!':
                i += 2
                continue
            toks.append(('chr', nxt))
            i += 2
            continue
        if c == '{':
            a, i = read_brace(s, i)
            toks.append(('grp', tok_math(a)))
            continue
        if c == '_':
            # a subscript is either braced or a single character: F_1, L_2
            if i + 1 < len(s) and s[i + 1] == '{':
                a, i = read_brace(s, i + 1)
            else:
                a, i = (s[i + 1] if i + 1 < len(s) else ''), i + 2
            toks.append(('sub', tok_math(a)))
            continue
        if c == '^':
            if i + 1 < len(s) and s[i + 1] == '{':
                a, i = read_brace(s, i + 1)
            else:
                a, i = (s[i + 1] if i + 1 < len(s) else ''), i + 2
            toks.append(('sup', tok_math(a)))
            continue
        toks.append(('chr', c))
        i += 1
    return toks


def _delim(beg, inner, end):
    d = _m('d')
    dpr = _m('dPr')
    for tag, val in (('begChr', beg), ('endChr', end)):
        e = _m(tag)
        e.set(qn('m:val'), val)
        dpr.append(e)
    d.append(dpr)
    e = _m('e')
    for c in inner:
        e.append(c)
    d.append(e)
    return d


def build_math(toks, depth=0):
    """Turn tokens into a flat list of OMML elements."""
    els = []
    opens = []          # stack of indices into els
    for t in toks:
        kind = t[0]
        if kind == 'chr':
            els.append(_mrun(t[1], nor=t[1] in TIGHT))
        elif kind == 'grp':
            els.extend(build_math(t[1], depth + 1))
        elif kind == 'cmd':
            name, args = t[1], t[2]
            if name in ('frac', 'dfrac', 'tfrac'):
                f = _m('f')
                num = _m('num')
                for c in build_math(tok_math(args[0])):
                    num.append(c)
                den = _m('den')
                for c in build_math(tok_math(args[1])):
                    den.append(c)
                f.append(num)
                f.append(den)
                els.append(f)
            elif name in ('mathrm', 'text', 'mathbf', 'mathit',
                          'operatorname', 'textnormal', 'mbox'):
                for c in build_math(tok_math(args[0])):
                    if c.tag == qn('m:r'):
                        rpr = _m('rPr')
                        sty = _m('sty')
                        sty.set(qn('m:val'), 'p')
                        rpr.append(sty)
                        c.insert(0, rpr)
                    els.append(c)
            elif name == 'lfloor':
                opens.append(len(els))
                els.append(_mrun('⌊'))
            elif name == 'rfloor':
                if opens:
                    k = opens.pop()
                    inner = els[k + 1:]
                    del els[k:]
                    els.append(_delim('⌊', inner, '⌋'))
            elif name in DELIMS:
                d = args[0] if args else ('(' if name.endswith('l')
                                          or name == 'left' else ')')
                if name.endswith('l') or name in ('left', 'bigl', 'Bigl',
                                                  'biggl', 'Biggl'):
                    opens.append(len(els))
                    els.append(_mrun(d))
                else:
                    if opens:
                        k = opens.pop()
                        inner = els[k + 1:]
                        del els[k:]
                        els.append(_delim('(', inner, d))
            elif name in FUNCS:
                els.append(_mrun(name, plain=True))
            elif name in GREEK:
                els.append(_mrun(GREEK[name]))
            elif name in SYMBOLS:
                els.append(_mrun(SYMBOLS[name]))
            else:
                UNHANDLED.append('math:' + name)
        elif kind == 'sub':
            base = els.pop() if els else _mrun('')
            el = _m('sSub')
            e = _m('e')
            e.append(base)
            el.append(e)
            s2 = _m('sub')
            for c in build_math(t[1]):
                s2.append(c)
            el.append(s2)
            els.append(el)
        elif kind == 'sup':
            base = els.pop() if els else _mrun('')
            el = _m('sSup')
            e = _m('e')
            e.append(base)
            el.append(e)
            s2 = _m('sup')
            for c in build_math(t[1]):
                s2.append(c)
            el.append(s2)
            els.append(el)
    return els


def math_element(latex):
    """Build an <m:oMath> element for a LaTeX math fragment."""
    om = _m('oMath')
    for e in build_math(tok_math(latex)):
        om.append(e)
    return om


# ---------------------------------------------------------------------------
#  document scaffolding
# ---------------------------------------------------------------------------

def set_cols(section, num, twips):
    sectPr = section._sectPr
    cols = sectPr.find(qn('w:cols'))
    if cols is None:
        cols = OxmlElement('w:cols')
        sectPr.append(cols)
    cols.set(qn('w:num'), str(num))
    cols.set(qn('w:space'), str(twips))
    cols.set(qn('w:equalWidth'), '1')


def page_setup(section):
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(3.25)
    section.bottom_margin = Cm(3.25)
    section.left_margin = Cm(3.0)
    section.right_margin = Cm(2.5)
    section.header_distance = Cm(1.27)
    section.footer_distance = Cm(2.89)


def inline_math_runs(latex):
    """Return styled text fragments for simple inline mathematics.

    Word's OMML-to-PDF text map can omit ordinary italic variables (for example,
    ``n`` in ``n=510`` and ``D`` in ``D+1``). Inline formulae in this paper use
    only symbols, variables, digits, superscripts, and subscripts, so normal Word
    runs preserve both their appearance and searchable/exported text. Display
    equations continue to use OMML.
    """
    out = []

    def emit(text, italic=False, subscript=False, superscript=False):
        if text:
            out.append((text, italic, subscript, superscript))

    def plain_text(toks):
        return ''.join(part[0] for part in walk(toks))

    def walk(toks):
        parts = []
        for tok in toks:
            kind = tok[0]
            if kind == 'chr':
                ch = tok[1]
                parts.append((ch, ch.isalpha(), False, False))
            elif kind == 'grp':
                parts.extend(walk(tok[1]))
            elif kind == 'cmd':
                name, args = tok[1], tok[2]
                if name in GREEK:
                    parts.append((GREEK[name], True, False, False))
                elif name in SYMBOLS:
                    parts.append((SYMBOLS[name], False, False, False))
                elif name in FUNCS:
                    parts.append((name, False, False, False))
                elif name in ('mathrm', 'text', 'textnormal', 'mbox',
                              'operatorname', 'mathbf', 'mathit'):
                    text = plain_text(tok_math(args[0]))
                    parts.append((text, name == 'mathit', False, False))
                else:
                    text = args[0] if args else name
                    parts.append((text, False, False, False))
            elif kind in ('sub', 'sup'):
                text = plain_text(tok[1])
                parts.append((text, any(ch.isalpha() for ch in text),
                              kind == 'sub', kind == 'sup'))
        return parts

    for text, italic, subscript, superscript in walk(tok_math(latex)):
        emit(text, italic, subscript, superscript)
    return out


def add_runs(p, runs, size=BODY_PT, base_italic=False):
    for r in runs:
        if r.get('math'):
            for txt, italic, subscript, superscript in inline_math_runs(r['text']):
                if not txt:
                    continue
                run = p.add_run(txt)
                f = run.font
                f.name = 'Times New Roman'
                f.size = Pt(size)
                f.bold = bool(r.get('bold'))
                f.italic = bool(italic or r.get('italic') or base_italic)
                f.subscript = subscript
                f.superscript = superscript
            continue
        txt = r['text']
        if not txt:
            continue
        run = p.add_run(txt)
        f = run.font
        f.name = 'Courier New' if r.get('mono') else 'Times New Roman'
        f.size = Pt(size)
        f.bold = bool(r.get('bold'))
        f.italic = bool(r.get('italic') or base_italic)
        if r.get('small'):
            f.small_caps = True
        if r.get('sup'):
            f.superscript = True
    return p


def blank(doc, size=1):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(0)
    pf.space_after = Pt(0)
    pf.line_spacing = 1.0
    r = p.add_run('')
    r.font.size = Pt(size)
    return p


def para(doc, runs, size=BODY_PT, align=None, space_before=0, space_after=0,
         italic=False, keep_with_next=False, first_line=Cm(0),
         left_indent=None, hanging=None):
    p = doc.add_paragraph()
    pf = p.paragraph_format
    pf.space_before = Pt(space_before)
    pf.space_after = Pt(space_after)
    pf.line_spacing = 1.0
    pf.first_line_indent = hanging if hanging is not None else first_line
    if left_indent is not None:
        pf.left_indent = left_indent
    if align is not None:
        pf.alignment = align
    if keep_with_next:
        pf.keep_with_next = True
    add_runs(p, runs, size=size, base_italic=italic)
    return p


# ---------------------------------------------------------------------------
#  text measurement, used to size table columns to their content
# ---------------------------------------------------------------------------

_FONTS = {}
_FONT_FILES = {False: 'C:/Windows/Fonts/times.ttf',
               True: 'C:/Windows/Fonts/timesbd.ttf'}
CM_PER_PT = 0.0352778


def _font(pt, bold):
    key = (int(round(pt * 8)), bold)
    f = _FONTS.get(key)
    if f is None:
        f = ImageFont.truetype(_FONT_FILES[bold], key[0])
        _FONTS[key] = f
    return f


def text_cm(s, pt, bold=False):
    """Width of s in centimetres when set in Times New Roman at pt."""
    if not s:
        return 0.0
    px = _font(pt, bold).getlength(s)
    return px / (pt * 8) * pt * CM_PER_PT


def math_plain(latex):
    """Approximate rendered text of a formula, for measurement only."""

    def walk(toks):
        out = []
        for t in toks:
            k = t[0]
            if k == 'chr':
                out.append(t[1])
            elif k == 'grp':
                out.append(walk(t[1]))
            elif k in ('sub', 'sup'):
                out.append(walk(t[1]))
            elif k == 'cmd':
                n, a = t[1], t[2]
                if n in ('frac', 'dfrac', 'tfrac'):
                    out.append(walk(tok_math(a[0])) + '/' + walk(tok_math(a[1])))
                elif n in ('mathrm', 'text', 'mathbf', 'mathit',
                           'operatorname', 'textnormal', 'mbox'):
                    out.append(walk(tok_math(a[0])))
                elif n in FUNCS:
                    out.append(n)
                elif n in GREEK:
                    out.append(GREEK[n])
                elif n in SYMBOLS:
                    out.append(SYMBOLS[n])
                elif n == 'lfloor':
                    out.append('⌊')
                elif n == 'rfloor':
                    out.append('⌋')
                elif n in DELIMS:
                    out.append(a[0] if a else '')
        return ''.join(out)

    return walk(tok_math(latex))


def cell_plain(runs):
    """Plain text of a cell plus whether any of it is bold."""
    parts = []
    bold = False
    for r in runs:
        bold = bold or bool(r.get('bold'))
        parts.append(math_plain(r['text']) if r.get('math') else r['text'])
    return ''.join(parts), bold


def hr(doc):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(3)
    p.paragraph_format.space_after = Pt(3)
    pPr = p._p.get_or_add_pPr()
    bdr = OxmlElement('w:pBdr')
    bottom = OxmlElement('w:bottom')
    bottom.set(qn('w:val'), 'single')
    bottom.set(qn('w:sz'), '6')
    bottom.set(qn('w:space'), '1')
    bottom.set(qn('w:color'), '000000')
    bdr.append(bottom)
    pPr.append(bdr)
    return p


# w:tblPr children are order-sensitive; a misplaced element makes Word ignore
# the table properties, which is how a table escapes its column.
TBLPR_ORDER = ['tblStyle', 'tblpPr', 'tblOverlap', 'bidiVisual',
               'tblStyleRowBandSize', 'tblStyleColBandSize', 'tblW', 'jc',
               'tblCellSpacing', 'tblInd', 'tblBorders', 'shd', 'tblLayout',
               'tblCellMar', 'tblLook', 'tblCaption', 'tblDescription']


def tblpr_set(tblPr, tag, attrs):
    el = tblPr.find(qn('w:' + tag))
    if el is None:
        el = OxmlElement('w:' + tag)
        idx = TBLPR_ORDER.index(tag)
        for child in tblPr:
            name = child.tag.split('}')[1]
            if name in TBLPR_ORDER and TBLPR_ORDER.index(name) > idx:
                child.addprevious(el)
                break
        else:
            tblPr.append(el)
    for k, v in attrs.items():
        el.set(qn('w:' + k), v)
    return el


def set_table_width(t, widths_cm):
    """Pin a table to explicit column widths.

    Setting cell.width alone is not enough: without a fixed layout and a
    matching w:tblGrid the renderer recomputes the columns and the table can
    grow past the column edge.
    """
    total = sum(widths_cm)
    tbl = t._tbl
    tblPr = tbl.tblPr
    tblpr_set(tblPr, 'tblW', {'w': str(int(round(total * 567))),
                              'type': 'dxa'})
    tblpr_set(tblPr, 'tblLayout', {'type': 'fixed'})
    grid = tbl.find(qn('w:tblGrid'))
    if grid is not None:
        tbl.remove(grid)
    grid = OxmlElement('w:tblGrid')
    for w in widths_cm:
        gc = OxmlElement('w:gridCol')
        gc.set(qn('w:w'), str(int(round(w * 567))))
        grid.append(gc)
    tblPr.addnext(grid)
    for row in t.rows:
        for i, cell in enumerate(row.cells):
            if i < len(widths_cm):
                cell.width = Cm(widths_cm[i])


# ---------------------------------------------------------------------------
#  pre-scan: citation numbers and label numbers
# ---------------------------------------------------------------------------

def prescan(body, bib):
    for n, k in enumerate(re.findall(r'\\bibitem\{([^}]+)\}', bib), 1):
        CITE_MAP[k] = n

    sec = 0
    sub = 0
    for m in re.finditer(
            r'\\section\{[^}]*\}(?:\\label\{([^}]*)\})?'
            r'|\\subsection\{[^}]*\}(?:\\label\{([^}]*)\})?', body):
        if m.group(0).startswith('\\section'):
            sec += 1
            sub = 0
            if m.group(1):
                REF_MAP[m.group(1)] = ROMAN[sec]
        else:
            sub += 1
            if m.group(2):
                REF_MAP[m.group(2)] = '%s-%s' % (ROMAN[sec], ALPHA[sub - 1])

    for n, m in enumerate(re.finditer(
            r'\\begin\{table\}(.*?)\\end\{table\}', body, re.S), 1):
        lab = re.search(r'\\label\{([^}]*)\}', m.group(1))
        if lab:
            REF_MAP[lab.group(1)] = ROMAN[n]
    for n, m in enumerate(re.finditer(
            r'\\begin\{figure\}(.*?)\\end\{figure\}', body, re.S), 1):
        lab = re.search(r'\\label\{([^}]*)\}', m.group(1))
        if lab:
            REF_MAP[lab.group(1)] = str(n)
    return body


# ---------------------------------------------------------------------------
#  floats
# ---------------------------------------------------------------------------

def rows_of_tabular(chunk):
    m = re.search(r'\\begin\{tabular\}', chunk)
    if not m:
        return [], []
    # the column spec contains braces of its own (>{...} modifiers), so it has
    # to be read by brace matching rather than by a [^}]* pattern
    spec, j = read_brace(chunk, m.end())
    end = chunk.find('\\end{tabular}', j)
    bodytxt = chunk[j:end if end != -1 else len(chunk)]
    widths = [float(x) for x in re.findall(r'p\{([\d.]+)cm\}', spec)]
    bodytxt = re.sub(r'\\(hline|toprule|midrule|bottomrule)', '', bodytxt)
    rows = []
    for raw in bodytxt.split('\\\\'):
        raw = raw.strip()
        if not raw:
            continue
        cells = re.split(r'(?<!\\)&', raw)
        rows.append([c.strip() for c in cells])
    return widths, rows


def render_table(doc, chunk):
    cap = re.search(r'\\caption\{(.*?)\}\s*(?:\\label|\\begin)', chunk, re.S)
    lab = re.search(r'\\label\{([^}]*)\}', chunk)
    num = REF_MAP.get(lab.group(1), '?') if lab else '?'
    caption_txt = re.sub(r'\s+', ' ', cap.group(1)).strip() if cap else ''

    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.line_spacing = 1.0
    p.paragraph_format.keep_with_next = True
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = p.add_run('Table ' + num + '. ')
    r.font.size = Pt(CAP_PT)
    r.font.name = 'Times New Roman'
    r.font.small_caps = True
    add_runs(p, parse_runs(caption_txt), size=CAP_PT)

    widths, rows = rows_of_tabular(chunk)
    if not rows:
        return
    ncol = max(len(r) for r in rows)

    # Size each column to the widest thing it has to hold, then fit the total
    # to the column.  Widths taken straight from the p{} specs understate the
    # rendered table, and a column narrower than its content overflows.
    target = COL_W - 0.1
    parsed = [[parse_runs(r[ci] if ci < len(r) else '') for ci in range(ncol)]
              for r in rows]
    natural = []
    for ci in range(ncol):
        w = 0.0
        for ri in range(len(rows)):
            txt, bold = cell_plain(parsed[ri][ci])
            w = max(w, text_cm(txt, TAB_PT, bold))
        natural.append(w + 0.22)

    total = sum(natural)
    if total <= target:
        extra = (target - total) / ncol
        widths = [w + extra for w in natural]
    else:
        widths = [max(0.75, w * target / total) for w in natural]
        widths = [w * target / sum(widths) for w in widths]

    t = doc.add_table(rows=len(rows), cols=ncol)
    t.style = 'Table Grid'
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    for ri, row in enumerate(rows):
        for ci in range(ncol):
            cell = t.cell(ri, ci)
            cp = cell.paragraphs[0]
            cp.paragraph_format.space_before = Pt(0)
            cp.paragraph_format.space_after = Pt(0)
            cp.paragraph_format.line_spacing = 1.0
            cp.paragraph_format.first_line_indent = Cm(0)
            add_runs(cp, parsed[ri][ci], size=TAB_PT)
    set_table_width(t, widths)
    # A row must not be split across a page break (the template's tables are
    # read as units), and a table that does break must repeat its header.
    for ri, row in enumerate(t.rows):
        trPr = row._tr.get_or_add_trPr()
        cant = OxmlElement('w:cantSplit')
        trPr.append(cant)
        if ri == 0:
            hdr = OxmlElement('w:tblHeader')
            trPr.append(hdr)
    old = t._tbl.tblPr.find(qn('w:tblCellMar'))
    if old is not None:
        t._tbl.tblPr.remove(old)
    mar = tblpr_set(t._tbl.tblPr, 'tblCellMar', {})
    for side in ('top', 'left', 'bottom', 'right'):
        e = OxmlElement('w:' + side)
        e.set(qn('w:w'), '45' if side in ('left', 'right') else '0')
        e.set(qn('w:type'), 'dxa')
        mar.append(e)
    blank(doc, 4)


def set_cell_margins(cell, top=45, left=45, bottom=45, right=45):
    tc_pr = cell._tc.get_or_add_tcPr()
    old = tc_pr.find(qn('w:tcMar'))
    if old is not None:
        tc_pr.remove(old)
    mar = OxmlElement('w:tcMar')
    for side, value in (('top', top), ('left', left),
                        ('bottom', bottom), ('right', right)):
        edge = OxmlElement('w:' + side)
        edge.set(qn('w:w'), str(value))
        edge.set(qn('w:type'), 'dxa')
        mar.append(edge)
    tc_pr.append(mar)


def add_arch_text(cell, heading, detail):
    set_cell_margins(cell, top=40, left=55, bottom=40, right=55)
    cp = cell.paragraphs[0]
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cp.paragraph_format.space_before = Pt(0)
    cp.paragraph_format.space_after = Pt(0)
    cp.paragraph_format.line_spacing = 1.0
    r = cp.add_run(heading)
    r.font.size = Pt(TAB_PT)
    r.font.bold = True
    r.font.name = 'Times New Roman'
    r.add_break()
    r = cp.add_run(detail)
    r.font.size = Pt(TAB_PT)
    r.font.name = 'Times New Roman'


def render_archdiagram(doc):
    """Render the source-contained architecture figure as editable Word tables."""
    width = COL_W - 0.25
    for heading, detail in (
            ('Implemented Android client',
             'Kotlin, Compose, Room, MapLibre/MapTiler, H3'),
            ('Implemented modular FastAPI application',
             'run sync, territory, map, coaching, account scope'),
            ('Implemented Supabase PostgreSQL',
             'account data, territory state, pgvector/HNSW retrieval')):
        box = doc.add_table(rows=1, cols=1)
        box.style = 'Table Grid'
        box.alignment = WD_TABLE_ALIGNMENT.CENTER
        box.autofit = False
        set_table_width(box, [width])
        add_arch_text(box.cell(0, 0), heading, detail)

        if heading != 'Implemented Supabase PostgreSQL':
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.line_spacing = 1.0
            r = p.add_run('↓  ' + ('authenticated REST and WebSocket'
                                   if heading == 'Implemented Android client'
                                   else 'SQLModel and Alembic') + '  ↓')
            r.font.size = Pt(TAB_PT)
            r.font.name = 'Times New Roman'

    t = doc.add_table(rows=2, cols=2)
    t.style = 'Table Grid'
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    set_table_width(t, [width / 2.0, width / 2.0])
    add_arch_text(t.cell(0, 0), 'Offline experiment',
                  'Synthetic XGBoost study')
    add_arch_text(t.cell(0, 1), 'Supplemental boundary',
                  'Marketplace ownership; author-reported SIWE/skin bridge')
    merged = t.cell(1, 0).merge(t.cell(1, 1))
    set_cell_margins(merged, top=40, left=55, bottom=40, right=55)
    cp = merged.paragraphs[0]
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cp.paragraph_format.space_before = Pt(0)
    cp.paragraph_format.space_after = Pt(0)
    cp.paragraph_format.line_spacing = 1.0
    r = cp.add_run('Proposed scale-out: ')
    r.font.size = Pt(TAB_PT)
    r.font.bold = True
    r.font.name = 'Times New Roman'
    r = cp.add_run('distributed log and independently scaled services')
    r.font.size = Pt(TAB_PT)
    r.font.name = 'Times New Roman'


def render_figure(doc, chunk):
    cap = re.search(r'\\caption\{(.*?)\}\s*(?:\\label|\\end)', chunk, re.S)
    lab = re.search(r'\\label\{([^}]*)\}', chunk)
    num = REF_MAP.get(lab.group(1), '?') if lab else '?'
    caption_txt = re.sub(r'\s+', ' ', cap.group(1)).strip() if cap else ''

    img = re.search(r'\\includegraphics\[[^\]]*\]\{([^}]*)\}', chunk)
    holder = re.search(r'\\figholder\{(.*?)\}\{(.*?)\}\s*\n', chunk, re.S)
    arch = re.search(r'\\archdiagram\b', chunk)

    if img:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_before = Pt(3)
        p.paragraph_format.space_after = Pt(2)
        p.paragraph_format.line_spacing = 1.0
        p.add_run().add_picture(img.group(1), width=Cm(COL_W - 0.3))
    elif arch:
        render_archdiagram(doc)
    else:
        box = doc.add_table(rows=1, cols=1)
        box.style = 'Table Grid'
        box.alignment = WD_TABLE_ALIGNMENT.CENTER
        set_table_width(box, [COL_W - 0.1])
        cell = box.cell(0, 0)
        cp = cell.paragraphs[0]
        cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
        cp.paragraph_format.space_before = Pt(5)
        cp.paragraph_format.space_after = Pt(5)
        cp.paragraph_format.line_spacing = 1.0
        r = cp.add_run('[INSERT FIGURE %s HERE]' % num)
        r.font.size = Pt(CAP_PT)
        r.font.bold = True
        r.font.name = 'Times New Roman'
        if holder:
            cp.add_run().add_break()
            note = re.sub(r'\s+', ' ', holder.group(2)).strip()
            r2 = cp.add_run(note)
            r2.font.size = Pt(CAP_PT)
            r2.font.italic = True
            r2.font.name = 'Times New Roman'
        blank(doc, 4)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(2)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.0
    r = p.add_run('Fig. %s. ' % num)
    r.font.size = Pt(CAP_PT)
    r.font.name = 'Times New Roman'
    add_runs(p, parse_runs(caption_txt), size=CAP_PT)


def math_runs(latex):
    """Flatten a LaTeX maths fragment into (text, italic, vertical) triples.

    LibreOffice sizes an imported m:oMath from its own formula base size and
    ignores the size the runs carry, so a display equation cannot be made to
    fit a narrow column while it remains an equation object.  The two display
    equations contain no fractions or large operators, so setting them as
    ordinary styled runs is faithful to the mathematics and keeps the size
    under the document's control in every renderer.
    """
    out = []

    def emit(toks, italic, vert=None):
        for t in toks:
            kind = t[0]
            if kind == 'chr':
                ch = t[1]
                out.append((ch, italic and ch.isalpha(), vert))
            elif kind == 'grp':
                emit(t[1], italic, vert)
            elif kind == 'cmd':
                name, args = t[1], t[2]
                if name in ('mathrm', 'text', 'mathbf', 'mathit',
                            'operatorname', 'textnormal', 'mbox'):
                    emit(tok_math(args[0]), False, vert)
                elif name == 'frac':
                    emit(tok_math(args[0]), italic, vert)
                    out.append(('/', False, vert))
                    emit(tok_math(args[1]), italic, vert)
                elif name in ('lfloor', 'rfloor'):
                    out.append(('⌊' if name == 'lfloor' else '⌋',
                                False, vert))
                elif name in DELIMS:
                    if args:
                        out.append((args[0], False, vert))
                elif name in FUNCS:
                    out.append((name, False, vert))
                elif name in GREEK:
                    out.append((GREEK[name], False, vert))
                elif name in SYMBOLS:
                    out.append((SYMBOLS[name], False, vert))
                else:
                    UNHANDLED.append('math:' + name)
            elif kind in ('sub', 'sup'):
                emit(t[1], italic, 'sub' if kind == 'sub' else 'sup')

    emit(tok_math(latex), True)
    return out


def render_equation(doc, chunk, number):
    """A display equation and its number, on one line, inside one column.

    Tab stops cannot carry this: a renderer that imports the formula as a block
    drops the tabs onto separate lines.  A borderless two-cell table puts the
    equation and the flush-right number on the same line whatever the renderer
    does with the formula itself.
    """
    inner = re.sub(r'\\begin\{equation\}|\\end\{equation\}', '', chunk).strip()
    num_w = 0.9
    t = doc.add_table(rows=1, cols=2)
    t.autofit = False
    set_table_width(t, [COL_W - num_w, num_w])
    old = t._tbl.tblPr.find(qn('w:tblCellMar'))
    if old is not None:
        t._tbl.tblPr.remove(old)
    mar = tblpr_set(t._tbl.tblPr, 'tblCellMar', {})
    for side in ('top', 'left', 'bottom', 'right'):
        e = OxmlElement('w:' + side)
        e.set(qn('w:w'), '0')
        e.set(qn('w:type'), 'dxa')
        mar.append(e)

    eqc, nc = t.cell(0, 0), t.cell(0, 1)
    ep = eqc.paragraphs[0]
    ep.alignment = WD_ALIGN_PARAGRAPH.CENTER
    ep.paragraph_format.space_before = Pt(4)
    ep.paragraph_format.space_after = Pt(4)
    ep.paragraph_format.line_spacing = 1.0
    ep.paragraph_format.first_line_indent = Cm(0)
    # Word's OMML renderer is tighter than LibreOffice's, but the equations must
    # also fit beside a flush-right number in a 7.45 cm column under the looser
    # renderer, so display equations are set one point below body size.
    MATH_CTX['sz'] = int(round(DISP_PT * 2))
    ep._p.append(math_element(inner))

    np_ = nc.paragraphs[0]
    np_.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    np_.paragraph_format.space_before = Pt(4)
    np_.paragraph_format.space_after = Pt(4)
    np_.paragraph_format.line_spacing = 1.0
    np_.paragraph_format.first_line_indent = Cm(0)
    nr = np_.add_run('(%d)' % number)
    nr.font.size = Pt(BODY_PT)
    nr.font.name = 'Times New Roman'
    MATH_CTX['sz'] = None


def render_list(doc, chunk, ordered, size=BODY_PT):
    body = re.sub(r'\\begin\{(enumerate|itemize)\}(\[[^\]]*\])?', '', chunk)
    body = re.sub(r'\\end\{(enumerate|itemize)\}', '', body)
    items = re.split(r'\\item\b', body)[1:]
    for n, it in enumerate(items, 1):
        it = re.sub(r'\s+', ' ', it).strip()
        p = doc.add_paragraph()
        pf = p.paragraph_format
        pf.space_before = Pt(1)
        pf.space_after = Pt(1)
        pf.line_spacing = 1.0
        pf.left_indent = Cm(0.55)
        pf.first_line_indent = Cm(-0.55)
        pf.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        r = p.add_run(('%d) ' % n) if ordered else '•  ')
        r.font.size = Pt(size)
        r.font.name = 'Times New Roman'
        add_runs(p, parse_runs(it), size=size)


# ---------------------------------------------------------------------------
#  production note
# ---------------------------------------------------------------------------

def render_note(doc, note):
    center = note.split('\\begin{center}')[1].split('\\end{center}')[0]
    lines = [l.strip() for l in center.split('\\\\') if l.strip()]
    head = re.sub(r'\{?\\fontsize\{[^}]*\}\{[^}]*\}\\selectfont', '', lines[0])
    head = head.replace('\\bfseries', '').replace('\\itshape', '')
    head = head.strip().strip('{}').strip()
    para(doc, parse_runs(head), size=12, align=WD_ALIGN_PARAGRAPH.CENTER,
         space_after=4)
    for l in lines[1:]:
        t = re.sub(r'\{?\\fontsize\{[^}]*\}\{[^}]*\}\\selectfont', '', l)
        t = t.replace('\\itshape', '').replace('\\bfseries', '')
        t = re.sub(r'^\s*\[[\d.]+pt\]\s*', '', t)
        t = re.sub(r'\s+', ' ', t).strip().strip('{}').strip()
        para(doc, parse_runs(t), size=NOTE_PT,
             align=WD_ALIGN_PARAGRAPH.CENTER, space_after=3, italic=True)
    hr(doc)

    body = note.split('\\end{center}')[-1]
    body = body.split('\\end{document}')[0]
    body = re.sub(r'\\vspace\{[^}]*\}', '', body)
    body = re.sub(r'\\hrule', '\n\n@@RULE@@\n\n', body)
    body = re.sub(r'\{?\\fontsize\{[^}]*\}\{[^}]*\}\\selectfont', '', body)
    body = body.strip()
    if body.endswith('}'):
        body = body[:-1]

    pending = []

    def flush():
        if pending:
            t = re.sub(r'\s+', ' ', ' '.join(pending)).strip()
            if t:
                para(doc, parse_runs(t), size=NOTE_PT,
                     align=WD_ALIGN_PARAGRAPH.JUSTIFY, space_after=4)
            del pending[:]

    for block in body.split('\n\n'):
        t = block.strip()
        if not t:
            continue
        if t == '@@RULE@@':
            flush()
            hr(doc)
            continue
        if '\\begin{itemize}' in t:
            before, rest = t.split('\\begin{itemize}', 1)
            if before.strip():
                pending.append(before)
            flush()
            render_list(doc, '\\begin{itemize}' + rest, False, size=NOTE_PT)
            continue
        pending.append(t)
    flush()


# ---------------------------------------------------------------------------
#  main
# ---------------------------------------------------------------------------

def main():
    src = open(TEX, encoding='utf-8').read()

    head = src

    bib = src.split('\\begin{thebibliography}')[1]
    bib_text = bib.split('\\end{thebibliography}')[0]
    bib_text = re.sub(r'^\s*\{99\}', '', bib_text, count=1)
    entries = re.split(r'\\bibitem\{[^}]*\}', bib_text)[1:]

    # work from \begin{document} onward; the preamble is formatting only
    body = head.split('\\begin{document}', 1)[1]
    # strip the full-width title block out of the body
    body = re.sub(r'\\twocolumn\[.*?\n\]', '', body, flags=re.S)
    # the bibliography is rendered separately, so keep it out of the flow and
    # out of the citation scan (counting it twice shifted every number by 30)
    body = body.split('\\begin{thebibliography}')[0]
    prescan(body, bib_text)

    doc = Document()
    st = doc.styles['Normal']
    st.font.name = 'Times New Roman'
    st.font.size = Pt(BODY_PT)
    st.element.rPr.rFonts.set(qn('w:eastAsia'), 'Times New Roman')
    st.paragraph_format.space_before = Pt(0)
    st.paragraph_format.space_after = Pt(0)
    st.paragraph_format.line_spacing = 1.0

    s0 = doc.sections[0]
    page_setup(s0)
    set_cols(s0, 1, 0)

    # ---------------- title block ----------------
    tb = head.split('\\twocolumn[')[1].split('\\end{center}')[0]
    tb = re.sub(r'\\vspace\{[^}]*\}', '', tb)
    tb = re.sub(r'\{?\\fontsize\{[^}]*\}\{[^}]*\}\\selectfont', '', tb)
    tb = tb.replace('\\begin{center}', '')
    # the font-size groups leave their closing braces behind; the only braces
    # that carry meaning here are the author superscripts
    tb = tb.replace('\\textsuperscript{1}', '\x01')
    tb = tb.replace('}', ' ').replace('{', ' ')
    tb = tb.replace('\x01', '\\textsuperscript{1}')
    parts = [re.sub(r'\s+', ' ', p).strip()
             for p in tb.split('\\par') if p.strip()]

    para(doc, parse_runs(parts[0]), size=TITLE_PT,
         align=WD_ALIGN_PARAGRAPH.CENTER, space_after=6)

    authors = parts[1].replace('\\\\[2pt]', '|').replace('\\\\', '|')
    for line in [x.strip() for x in authors.split('|') if x.strip()]:
        para(doc, parse_runs(re.sub(r'\s+', ' ', line)), size=AUTHOR_PT,
             align=WD_ALIGN_PARAGRAPH.CENTER, space_after=2)

    para(doc, parse_runs(parts[2].replace('\\\\', ' ')), size=AFFIL_PT,
         align=WD_ALIGN_PARAGRAPH.CENTER, space_before=4)
    para(doc, parse_runs(parts[3].replace('\\\\', ' ')), size=AFFIL_PT,
         align=WD_ALIGN_PARAGRAPH.CENTER, space_after=6)

    # ---------------- body, two columns ----------------
    s1 = doc.add_section(WD_SECTION.CONTINUOUS)
    page_setup(s1)
    set_cols(s1, 2, COL_TWIPS)

    lines = body.split('\n')
    n = len(lines)
    i = 0
    buf = []
    eq_num = 0
    sec_num = 0
    sub_num = 0

    def flush():
        if buf:
            t = re.sub(r'\s+', ' ', ' '.join(buf)).strip()
            if t:
                para(doc, parse_runs(t), size=BODY_PT,
                     align=WD_ALIGN_PARAGRAPH.JUSTIFY)
            del buf[:]

    while i < n:
        s = lines[i].strip()

        if not s or s.startswith('%'):
            flush()
            i += 1
            continue

        if s.startswith('\\begin{'):
            flush()
            env = re.match(r'\\begin\{(\w+)\}', s).group(1)
            chunk = []
            depth = 0
            j = i
            while j < n:
                t = lines[j].strip()
                if t.startswith('\\begin{' + env + '}'):
                    depth += 1
                if t.startswith('\\end{' + env + '}'):
                    depth -= 1
                    chunk.append(lines[j])
                    j += 1
                    if depth == 0:
                        break
                    continue
                chunk.append(lines[j])
                j += 1
            blob = '\n'.join(chunk)
            if env == 'table':
                render_table(doc, blob)
            elif env == 'figure':
                render_figure(doc, blob)
            elif env == 'equation':
                eq_num += 1
                render_equation(doc, blob, eq_num)
            elif env in ('enumerate', 'itemize'):
                render_list(doc, blob, env == 'enumerate')
            i = j
            continue

        m = re.match(r'\\section(\*?)\{(.*?)\}', s)
        if m and s.startswith('\\section'):
            flush()
            starred = m.group(1) == '*'
            if not starred:
                sec_num += 1
                sub_num = 0
            p = doc.add_paragraph()
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_before = Pt(10)
            p.paragraph_format.space_after = Pt(5)
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.keep_with_next = True
            r = p.add_run('' if starred else ROMAN[sec_num] + '.  ')
            r.font.size = Pt(SEC_PT)
            r.font.name = 'Times New Roman'
            r2 = p.add_run(m.group(2))
            r2.font.size = Pt(SEC_PT)
            r2.font.name = 'Times New Roman'
            r2.font.small_caps = True
            i += 1
            continue

        m = re.match(r'\\subsection\{(.*?)\}', s)
        if m and s.startswith('\\subsection{'):
            flush()
            sub_num += 1
            p = doc.add_paragraph()
            p.paragraph_format.space_before = Pt(6)
            p.paragraph_format.space_after = Pt(3)
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.keep_with_next = True
            r = p.add_run(ALPHA[sub_num - 1] + '.  ')
            r.font.size = Pt(SEC_PT)
            r.font.name = 'Times New Roman'
            r.font.italic = True
            r2 = p.add_run(m.group(1))
            r2.font.size = Pt(SEC_PT)
            r2.font.name = 'Times New Roman'
            r2.font.italic = True
            i += 1
            continue

        m = re.match(r'\\paragraph\{(.*?)\}\s*(.*)$', s)
        if m:
            flush()
            buf.append('\\textit{%s}' % m.group(1))
            if m.group(2).strip():
                buf.append(m.group(2).strip())
            i += 1
            continue

        if re.match(r'\\(vspace|hrule|centering|tabfont|clearpage|onecolumn'
                    r'|thispagestyle|twocolumn|small|normalsize|noindent)\b',
                    s):
            flush()
            i += 1
            continue

        buf.append(s)
        i += 1
    flush()

    # ---------------- references ----------------
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.0
    r = p.add_run('REFERENCES')
    r.font.size = Pt(SEC_PT)
    r.font.small_caps = True
    r.font.name = 'Times New Roman'

    for k, e in enumerate(entries, 1):
        e = re.sub(r'\s+', ' ', e).strip()
        if not e:
            continue
        runs = [dict(text='[%d]  ' % k)] + parse_runs(e)
        para(doc, runs, size=REF_PT, align=WD_ALIGN_PARAGRAPH.JUSTIFY,
             space_after=1, left_indent=Cm(0.5), hanging=Cm(-0.5))

    # A continuous break at the end of the two-column section makes the
    # renderer balance the references across both columns of the final page,
    # instead of leaving one full column blank beside a half-empty one.
    sb = doc.add_section(WD_SECTION.CONTINUOUS)
    page_setup(sb)
    set_cols(sb, 2, COL_TWIPS)

    # The template calls for automatic hyphenation.  CT_Settings is a sequence,
    # and w:autoHyphenation must follow w:defaultTabStop, so it is inserted
    # directly after it rather than appended.
    st = doc.settings.element
    anchor = st.find(qn('w:defaultTabStop'))
    if anchor is not None:
        hy = OxmlElement('w:autoHyphenation')
        hy.set(qn('w:val'), '1')
        anchor.addnext(hy)

    doc.save(OUT)
    print('wrote', OUT)
    if UNHANDLED:
        print('unhandled:', dict(collections.Counter(UNHANDLED)))


if __name__ == '__main__':
    main()

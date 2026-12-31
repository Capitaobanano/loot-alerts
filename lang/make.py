#!/usr/bin/env python3
"""Turns lang/pt.txt into src/com/rog/lootalerts/Pt.java. Run it after changing the Portuguese texts."""
import os, re, sys
here = os.path.dirname(os.path.abspath(__file__))
pairs = {}
cut = lambda s: re.split(r'(?<=[.!?…]) (?=[A-ZÀ-Ý"#*+\-0-9])', s)
for i, l in enumerate(open(here + '/pt.txt', encoding='utf-8').read().split('\n')[2:], 3):
    if '|' not in l: continue
    en, pt = l.split('|')
    kinds = lambda s: re.findall(r'[#*]', s)
    if kinds(en) != kinds(pt) or len(cut(en)) != len(cut(pt)): sys.exit('line %d does not match: %s' % (i, l))
    for a, b in [(en, pt)] + list(zip(cut(en), cut(pt))):
        if a.endswith('.') and b.endswith('.'): a, b = a[:-1], b[:-1]
        pairs.setdefault(a, b)
q = lambda s: '"' + s.replace('\\', '\\\\').replace('"', '\\"') + '"'
open(here + '/../src/com/rog/lootalerts/Pt.java', 'w', encoding='utf-8').write(
    'package com.rog.lootalerts;\n/** Made by lang/make.py from lang/pt.txt: English, Portuguese, English, Portuguese... Change that file, not this one. */\n'
    'final class Pt {\n    private Pt() { }\n    static final String[] TEXTS = {\n' + ''.join('        %s, %s,\n' % (q(a), q(b)) for a, b in pairs.items()) + '    };\n}\n')
print(len(pairs), 'texts')

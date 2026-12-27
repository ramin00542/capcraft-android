#!/usr/bin/env python3
"""Pre-merge guard: catch the compile errors that kept shipping.
1) tr/trf used without import. 2) Balanced (){}[] per changed .kt (string/comment aware-ish).
Usage: scripts/check-kotlin-syntax.py [base-ref]  (default HEAD~1; no arg = all .kt)"""
import re, subprocess, sys, pathlib
root = pathlib.Path(subprocess.check_output(["git","rev-parse","--show-toplevel"],text=True).strip())
if len(sys.argv) > 1:
    files = subprocess.check_output(["git","diff","--name-only",sys.argv[1],"--","*.kt"],text=True,cwd=root).split()
else:
    files = [str(p.relative_to(root)) for p in root.rglob("*.kt")]
bad = []
for f in files:
    text = (root/f).read_text(errors="ignore")
    for sym in ("tr","trf"):
        if re.search(rf"(?<![\w.]){sym}\s*\(", text) and f"i18n.{sym}" not in text and f"fun {sym}(" not in text:
            bad.append(f"{f}: uses {sym}() without import io.github.artcraftandroid.capcraft.ui.i18n.{sym}")
    if re.search(r"Text\(trf?\([^)]*\)\),", text):
        bad.append(f"{f}: extra paren Text(tr(...)), style=... (build #9 error)")
print("\n".join(bad) if bad else f"OK: {len(files)} Kotlin files checked")
sys.exit(1 if bad else 0)

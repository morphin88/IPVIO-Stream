"""Print the Kotlin sources a test needs: the test plus the main files it uses.
Usage: closure.py TEST.kt MAIN_DIR narrow|wide
narrow = main files named like a word in the sources; wide = also files that declare a mentioned class/object.
Main files that import Android or org.json are left out (they cannot run on the JVM here)."""
import os
import re
import sys

test, main, mode = sys.argv[1:4]
names = {}
decl = re.compile(r'^(?:[a-z ]*?)(?:class|object|interface|typealias)\s+([A-Za-z0-9_]+)', re.M)
andr = re.compile(r'^import (android|androidx|org\.json|com\.google\.android)', re.M)
for f in os.listdir(main):
    if f.endswith('.kt'):
        p = os.path.join(main, f)
        names.setdefault(f[:-3], p)
        if mode == 'wide':
            for n in decl.findall(open(p).read()):
                names.setdefault(n, p)
seen, todo = {}, [test]
while todo:
    f = todo.pop()
    if f in seen:
        continue
    txt = open(f).read()
    seen[f] = txt
    for tok in set(re.findall(r'[A-Za-z0-9_]+', txt)):
        g = names.get(tok)
        if g and g not in seen and not andr.search(open(g).read()):
            todo.append(g)
print(' '.join(seen))

#!/usr/bin/env python3
"""Static check of focus (D-pad cursor) rules in the Compose code (T-225). Read only.

Finds a focus rule that Compose never runs: `focusProperties { ... }` that sets an enter or exit rule
(`enter`, `exit`, `onEnter`, `onExit`, `enterTo`, `exitTo`) without `.focusGroup()` or `.focusTarget()`
right after it in the same modifier chain. Compose reads enter and exit only on a focus group; without one
the rule is silently ignored and the cursor goes to the nearest element instead (the settings tab bar had
this bug from T-167 to T-225).

Up, down, left, right, next, previous and canFocus work on a single element and are not checked.

Second check (T-229, focus audit B5): a zoom drawn with `graphicsLayer { scaleX = ...; scaleY = ... }` BEFORE the focus node
(`clickable`, `focusable`, `tapOrHold`, ...) in the same modifier chain. The layer moves the layout coordinates, so the focus
search sees the zoomed rectangle: Down jumps to a taller neighbour in the same row, Right to a wider element below. Use
`Modifier.focusZoom { s }` (FocusZoom.kt) in the same place instead; it draws the same zoom without moving the layout.

Usage: .claude/scripts/focus-check.py [paths...]   (default: app/src/main/java)
Exit 1 if a finding is reported, 0 otherwise. A finding can be accepted with the comment
`focus-check: ok <reason>` on the line of `focusProperties` or `graphicsLayer`. The zooms listed in KNOWN_OPEN are reported
as known and do not fail the check.
"""
import os
import re
import subprocess
import sys

ENTER_EXIT = re.compile(r"\b(enter|exit|onEnter|onExit|enterTo|exitTo)\b")


def block_end(text, open_idx):
    """Index just after the brace that closes the one at open_idx (strings are not parsed; good enough here)."""
    depth = 0
    for i in range(open_idx, len(text)):
        c = text[i]
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0:
                return i + 1
    return len(text)


def chain_after(text, pos):
    """Top-level calls of the modifier chain after pos, e.g. ['onPreviewKeyEvent', 'focusGroup'].

    The chain goes on while the next code line starts with '.'; comment lines and lambda bodies are skipped
    (only calls at bracket depth 0 count). It ends at a closing bracket of the enclosing call.
    """
    calls = []
    depth = 0
    i = pos
    n = len(text)
    while i < n:
        c = text[i]
        if c in "({[":
            depth += 1
        elif c in ")}]":
            depth -= 1
            if depth < 0:
                break
        elif c == "/" and text.startswith("//", i):
            nl = text.find("\n", i)
            i = n if nl < 0 else nl
            continue
        elif c == "." and depth == 0:
            m = re.match(r"\.\s*([A-Za-z_][A-Za-z0-9_]*)", text[i:])
            if m:
                calls.append(m.group(1))
                i += m.end()
                continue
        elif c == "\n" and depth == 0:
            j = i + 1
            while True:
                nl = text.find("\n", j)
                line = text[j:nl if nl >= 0 else n].strip()
                if line == "" or line.startswith("//"):
                    if nl < 0:
                        return calls
                    j = nl + 1
                    continue
                break
            if not line.startswith("."):
                break
            i = j
            continue
        i += 1
    return calls


FOCUS_TARGETS = {"clickable", "combinedClickable", "focusable", "selectable", "toggleable", "focusTarget", "focusGroup"}

# Calls that create the focus node of an element (tapOrHold is the app's clickable / combinedClickable, Keys.kt)
FOCUS_NODES = {"clickable", "combinedClickable", "focusable", "selectable", "toggleable", "triStateToggleable", "focusTarget",
               "tapOrHold"}

ZOOM = re.compile(r"\bscale[XY]\s*=")

# T-229: zooms before the focus node that stay open on purpose: (file name, enclosing function) -> reason.
KNOWN_OPEN = {
    # T-231: the player buttons (PRoundButton, PSkipPill) use focusZoom now; nothing is open
}


def check_file(path):
    with open(path, encoding="utf-8") as f:
        text = f.read()
    found = []
    for m in re.finditer(r"focusProperties\s*\{", text):
        brace = text.index("{", m.start())
        end = block_end(text, brace)
        body = text[brace:end]
        if not ENTER_EXIT.search(body):
            continue
        line_no = text.count("\n", 0, m.start()) + 1
        line = text.splitlines()[line_no - 1]
        if "focus-check: ok" in line:
            continue
        # the first focus target after the rule must be a group: a clickable or focusable there would take the rule instead
        first = next((c for c in chain_after(text, end) if c in FOCUS_TARGETS), None)
        if first in ("focusGroup", "focusTarget"):
            continue
        found.append((line_no, line.strip()))
    return found


def enclosing_function(text, pos):
    """Name of the last `fun Name(` declared before pos (good enough for Composables)."""
    name = None
    for m in re.finditer(r"\bfun\s+(?:[A-Za-z_][A-Za-z0-9_.<>]*\.)?([A-Za-z_][A-Za-z0-9_]*)\s*\(", text[:pos]):
        name = m.group(1)
    return name


def check_zoom(path):
    """T-229: zooms (graphicsLayer with scaleX / scaleY) placed before the focus node of the same modifier chain."""
    with open(path, encoding="utf-8") as f:
        text = f.read()
    lines = text.splitlines()
    found = []
    for m in re.finditer(r"\bgraphicsLayer\s*\{", text):
        brace = text.index("{", m.start())
        end = block_end(text, brace)
        if not ZOOM.search(text[brace:end]):
            continue
        line_no = text.count("\n", 0, m.start()) + 1
        line = lines[line_no - 1]
        if "focus-check: ok" in line:
            continue
        node = next((c for c in chain_after(text, end) if c in FOCUS_NODES), None)
        if node is None:
            continue
        found.append((line_no, line.strip(), node, enclosing_function(text, m.start())))
    return found


def main():
    root = subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True).stdout.strip() or "."
    os.chdir(root)
    paths = sys.argv[1:] or ["app/src/main/java"]
    files = []
    for p in paths:
        if os.path.isfile(p):
            files.append(p)
        else:
            for d, _, names in os.walk(p):
                files += [os.path.join(d, n) for n in names if n.endswith(".kt")]
    total = 0
    known = 0
    for f in sorted(files):
        for line_no, line in check_file(f):
            total += 1
            print(f"DEAD ENTER/EXIT RULE  {f}:{line_no}  {line[:140]}")
        for line_no, line, node, fun in check_zoom(f):
            reason = KNOWN_OPEN.get((os.path.basename(f), fun))
            if reason:
                known += 1
                print(f"KNOWN OPEN ZOOM  {f}:{line_no}  {fun}: {reason}")
                continue
            total += 1
            print(f"ZOOM BEFORE FOCUS NODE  {f}:{line_no}  {fun} ({node} after the zoom; use focusZoom)  {line[:120]}")
    print(f"focus-check: {len(files)} files, {total} finding(s), {known} known open")
    return 1 if total else 0


if __name__ == "__main__":
    sys.exit(main())

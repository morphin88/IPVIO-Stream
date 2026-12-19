#!/usr/bin/env python3
# Finds German-looking string literals in the app code (outside Dict*.kt) that the dictionaries do not translate
# into English (issue #284, T-247). The German text is the translation key (CLAUDE.md section 5): a text without a
# dictionary row is shown as written, so it is German in the English UI.
# Read only. Exit 0 = no finding outside the allow-list, 1 = findings, 2 = setup error.
#
# Usage: .claude/scripts/untranslated-check.py [--all] [--list] [files...]
#   --all   also print the entries that the allow-list hides (with their reason)
#   --list  print "file:line<TAB>call<TAB>literal" only (for task files)
#   files   restrict the scan (default: every .kt file under app/src/main outside Dict*.kt)
#
# How it works
#  1. Main dictionary blocks = the blocks registered with I18nCore.load(...) (same set the app registers).
#  2. English lookup = port of I18nCore.lookup (exact rows, {0}/{#0} patterns, "A · B", "Name: value", decoration).
#  3. Every string literal outside comments is tokenised (escapes, raw strings, $templates). A literal is a
#     candidate when it looks German (umlaut, ß, or a word of GERMAN_WORDS). Candidates that the lookup does not
#     translate are findings. The enclosing call is printed to show whether it is a UI call.
#  4. Skipped on purpose: the German first argument of t("de", "en") / tr(li, "de", "en") (explicit translation),
#     lines with Log., and entries in the allow-list `.claude/scripts/untranslated-allow.txt`.
# Limits: German detection is a word list, so German text without a listed word is not found. A literal with a
# template ($x) is tested with sample values and may be a false positive or negative. The runtime decides.
import glob, os, re, subprocess, sys

REPO = subprocess.run(['git', 'rev-parse', '--show-toplevel'], capture_output=True, text=True).stdout.strip()
if not REPO:
    print('untranslated-check: not inside the repository', file=sys.stderr); sys.exit(2)
SRC = os.path.join(REPO, 'app/src/main/java/com/ipvio/stream')
ALLOW = os.path.join(REPO, '.claude/scripts/untranslated-allow.txt')

GERMAN_WORDS = set('''nicht und oder ist sind wird werden wurde bitte keine keinen keiner für über zurück weiter abbrechen speichern
schließen einstellungen sendung sendungen verbindung fehler sprache datei hinzufügen entfernen zurücksetzen wiedergabe gefunden
erreichbar bereits kategorie kategorien lade laden wähle wählen tonspur untertitel mediathek nutzer ende sender suche liste
alle alles gesehen ungesehen staffel serie serien folge folgen film filme löschen öffnen schließen auswählen aktivieren
deaktivieren einschalten ausschalten ein aus mit ohne auf nach vor noch auch nur kein dein deine deinen dem den der die das
einen eine einem eines zum zur beim vom bei wenn dann als wie was wer wo warum diese dieser dieses jetzt später gerade neu
neue neuen alte alten aktualisieren aktualisiert herunterladen heruntergeladen verfügbar gesperrt freigeben anzeigen ausblenden
einblenden verbergen weiterschauen fortsetzen starten beenden stoppen pausieren abspielen vorwärts rückwärts lautstärke helligkeit
hilfe info über hinweis warnung achtung anmelden abmelden konto passwort benutzername profil profile ansicht ansichten sortierung
sortieren filter filtern zuletzt beliebt beliebteste bewertung bewertungen jahr jahre monat monate woche wochen tag tage stunde
stunden minute minuten sekunde sekunden heute gestern morgen uhr datum zeit dauer größe seite seiten von bis alle kein
leer leere gespeichert gespeicherte favoriten favorit empfohlen verlauf verlaufen abgelaufen lokal netzwerk gerät geräte'''.split())
UMLAUT = re.compile('[äöüßÄÖÜ]')
WORD = re.compile(r"[A-Za-zÄÖÜäöüß]+")
# Words that are German and English alike or are technical tokens: never enough alone to call a literal German.
AMBIG = set('''info film filme serie serien start stop sender suche liste von bis ein aus mit auf an in is die war was wer wo
alle tag zeit uhr leer filter profil profile name text file code mode type data key id''' .split())
PH = re.compile(r'\{(#?)(\d)\}')
DECO = re.compile(r'^([‹›\s]*)(.*?)([\s‹›]*)$', re.S)
DOT = re.compile(r'\s*·\s*')

# ---------- dictionaries -------------------------------------------------------------------------------------------
RAWKEYS = []
def load_rows():
    names = set()
    files = glob.glob(SRC + '/*.kt')
    for f in files:
        s = open(f, encoding='utf-8').read()
        for m in re.finditer(r'I18nCore\.load\(([^)]*)\)', s):
            names.update(x.strip() for x in m.group(1).split(',') if x.strip())
    blocks = {}
    for f in glob.glob(SRC + '/Dict*.kt'):
        s = open(f, encoding='utf-8').read()
        for m in re.finditer(r'val\s+(\w+)\s*=\s*"""(.*?)"""', s, re.S):
            blocks[m.group(1)] = m.group(2)
    missing = sorted(n for n in names if n not in blocks)
    if missing:
        print('untranslated-check: registered blocks not found: ' + ', '.join(missing), file=sys.stderr); sys.exit(2)
    exact, pats = {}, []
    for n in sorted(names):
        for line in blocks[n].splitlines():
            if not line.strip() or line.startswith('#') or '¦' not in line: continue
            p = [x.strip().replace('\\n', '\n') for x in line.split('¦')]
            k = p[0]; en = p[1] if len(p) > 1 and p[1] else k
            if PH.search(k):
                out = ['^']; last = 0; num = []
                for m in PH.finditer(k):
                    out.append(re.escape(k[last:m.start()])); out.append(r'([\d.,:]+)' if m.group(1) == '#' else '(.+?)')
                    num.append(m.group(1) == '#'); last = m.end()
                out.append(re.escape(k[last:])); out.append('$')
                pats.append((len(''.join(out)), re.compile(''.join(out), re.S), en, num)); RAWKEYS.append(k)
            else:
                exact[k] = en; RAWKEYS.append(k)
    pats.sort(key=lambda x: -x[0])
    return exact, pats

EXACT, PATS = load_rows()
# Calls whose string arguments are not shown text: parsing, matching, preferences, search keywords (T-247).
SKIP_CALLS = {'replace', 'Regex', 'rx', 'mapOf', 'getInt', 'putInt', 'getString', 'putString', 'getBoolean', 'putBoolean',
              'equals', 'startsWith', 'endsWith', 'contains', 'indexOf', 'if', 'when', 'SettingHit'}
# A literal that is only a piece of a longer built text is covered when a dictionary key contains the piece: the built
# text is then translated as a whole through that row (pattern with {0} / {#0}).

def lookup(s, depth=0):
    if depth > 4: return None
    if s in EXACT: return EXACT[s]
    d = DECO.match(s)
    if d:
        pre, core, suf = d.groups()
        if core and (pre or suf) and core != s:
            r = lookup(core, depth + 1)
            if r is not None: return pre + r + suf
    for _, rx, en, num in PATS:
        m = rx.match(s)
        if not m: continue
        out = en
        for i, g in enumerate(m.groups()):
            v = g if (i < len(num) and num[i]) else (lookup(g, depth + 1) or g)
            out = out.replace('{%d}' % i, v).replace('{#%d}' % i, v)
        return out
    seps = list(DOT.finditer(s))
    if seps:
        parts = []; last = 0
        for m in seps: parts.append(s[last:m.start()]); last = m.end()
        parts.append(s[last:])
        tr = []; hit = False
        for part in parts:
            r = lookup(part, depth + 1)
            if r is not None: hit = True; tr.append(r)
            else: tr.append(part)
        if hit: return tr[0] + ''.join(m.group(0) + tr[i + 1] for i, m in enumerate(seps))
    c = s.find(': ')
    if c > 0:
        a = lookup(s[:c], depth + 1); b = lookup(s[c + 2:], depth + 1)
        if a is not None or b is not None: return (a or s[:c]) + ': ' + (b or s[c + 2:])
    return None

# ---------- Kotlin tokenizer ---------------------------------------------------------------------------------------
def literals(src):
    """Yield (line, literal_text, has_template, call, argpos, prefix) for every string literal outside comments.
    call = name of the innermost open call (or ''), argpos = index of the argument in it (0-based), prefix = text
    of the call arguments before this literal (to recognise t("de", "en") and tr(li, "de", "en"))."""
    i, n, line = 0, len(src), 1
    stack = []  # (name, argcount, start_index)
    last_ident = ''
    while i < n:
        c = src[i]
        if c == '\n': line += 1; i += 1; continue
        if src.startswith('//', i):
            while i < n and src[i] != '\n': i += 1
            continue
        if src.startswith('/*', i):
            depth = 1; i += 2
            while i < n and depth:
                if src.startswith('/*', i): depth += 1; i += 2
                elif src.startswith('*/', i): depth -= 1; i += 2
                else:
                    if src[i] == '\n': line += 1
                    i += 1
            continue
        if c == '"':
            start_line = line; qstart = i
            raw = src.startswith('"""', i)
            i += 3 if raw else 1
            buf = []; tmpl = False
            while i < n:
                if raw and src.startswith('"""', i):
                    i += 3
                    while i < n and src[i] == '"': buf.append('"'); i += 1
                    break
                if not raw and src[i] == '"': i += 1; break
                if not raw and src[i] == '\\' and i + 1 < n:
                    e = src[i + 1]
                    buf.append({'n': '\n', 't': '\t', '"': '"', '\\': '\\', "'": "'", '$': '$'}.get(e, ''))
                    if e == 'u' and i + 5 < n:
                        try: buf.append(chr(int(src[i + 2:i + 6], 16))); i += 6; continue
                        except ValueError: pass
                    i += 2; continue
                if src[i] == '$' and i + 1 < n and (src[i + 1] == '{' or src[i + 1].isalpha() or src[i + 1] == '_'):
                    tmpl = True
                    if src[i + 1] == '{':
                        d = 1; i += 2
                        while i < n and d:
                            if src[i] == '{': d += 1
                            elif src[i] == '}': d -= 1
                            elif src[i] == '\n': line += 1
                            i += 1
                    else:
                        i += 1
                        while i < n and (src[i].isalnum() or src[i] == '_'): i += 1
                    buf.append('\x00'); continue
                if src[i] == '\n': line += 1
                buf.append(src[i]); i += 1
            name = stack[-1][0] if stack else ''
            argpos = stack[-1][1] if stack else 0
            prefix = src[stack[-1][2]:qstart] if stack else ''
            yield start_line, ''.join(buf), tmpl, name, argpos, prefix, qstart, i
            continue
        if c == "'":
            # char literal
            j = i + 1
            if j < n and src[j] == '\\': j += 2
            else: j += 1
            while j < n and src[j] != "'" and j - i < 8: j += 1
            i = j + 1; continue
        if c == '(':
            m = re.search(r'([A-Za-z_][A-Za-z0-9_]*)\s*$', src[max(0, i - 80):i])
            stack.append([m.group(1) if m else '', 0, i]); i += 1; continue
        if c == ')':
            if stack: stack.pop()
            i += 1; continue
        if c == ',' and stack: stack[-1][1] += 1
        i += 1

def merged(src):
    """Like literals(), but "a" + "b" (a text split over lines) is one literal: it is one dictionary key."""
    cur = None
    for line, lit, tmpl, call, argpos, prefix, a, b in literals(src):
        if cur and re.fullmatch(r'\s*\+\s*', src[cur[7]:a]):
            cur = (cur[0], cur[1] + lit, cur[2] or tmpl, cur[3], cur[4], cur[5], cur[6], b)
            continue
        if cur: yield cur
        cur = (line, lit, tmpl, call, argpos, prefix, a, b)
    if cur: yield cur

def looks_german(s):
    t = s.replace('\x00', ' ')
    if UMLAUT.search(t): return True
    words = [w.lower() for w in WORD.findall(t)]
    hits = [w for w in words if w in GERMAN_WORDS]
    strong = [w for w in hits if w not in AMBIG]
    return bool(strong) or (len(hits) >= 2)

def is_fragment(s):
    # a piece of a built text: it starts or ends with a space, bracket or colon
    return len(s.strip(' (:)')) >= 6 and (s[:1] in ' ):.,“”' or s[-1:] in ' (:„')

def sample_fill(s):
    return s.replace('\x00', '1')

def allowlist():
    out = {}
    if os.path.exists(ALLOW):
        for l in open(ALLOW, encoding='utf-8'):
            l = l.rstrip('\n')
            if not l.strip() or l.startswith('#'): continue
            key, _, why = l.partition('\t')
            out[key.replace('\\n', '\n')] = why or 'allow-listed'
    return out

def main():
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    show_all = '--all' in sys.argv; list_only = '--list' in sys.argv
    files = args or sorted(f for f in glob.glob(SRC + '/**/*.kt', recursive=True) if not os.path.basename(f).startswith('Dict'))
    allow = allowlist()
    findings, allowed = [], []
    for f in files:
        rel = os.path.relpath(f, REPO)
        src = open(f, encoding='utf-8').read()
        for line, lit, tmpl, call, argpos, prefix, _a, _b in merged(src):
            if not lit.strip() or not looks_german(lit): continue
            if call in ('t', 'tr') and '"' not in prefix:
                continue  # German key of an explicit t("de", "en") / tr(li, "de", "en")
            if call in SKIP_CALLS: continue
            if re.search(r'<[a-zA-Z!/]|function\s*\w*\(|\bvar\s', lit): continue  # HTML or JavaScript text, not UI text
            if is_fragment(lit) and any(lit.strip(' (:)') and lit.strip(' (:)') in k for k in RAWKEYS): continue
            probe = sample_fill(lit)
            if lookup(probe) is not None or lookup(probe.strip()) is not None: continue
            if tmpl:
                # a template is translated per runtime value; try the fixed fragments on their own
                frags = [x.strip() for x in lit.split('\x00') if x.strip()]
                if frags and all(lookup(x) is not None or not looks_german(x) for x in frags): continue
            shown = lit.replace('\x00', '{…}')
            rec = (rel, line, call or '-', shown, tmpl)
            if shown in allow: allowed.append(rec + (allow[shown],))
            else: findings.append(rec)
    if list_only:
        for r in findings: print('%s:%d\t%s\t%s' % (r[0], r[1], r[2], r[3].replace('\n', '\\n')))
        return 1 if findings else 0
    print('Untranslated check: %d finding(s), %d allow-listed, %d rows loaded.' % (len(findings), len(allowed), len(EXACT) + len(PATS)))
    for r in findings:
        print('  %s:%d  %s(%s)%s' % (r[0], r[1], r[2], repr(r[3]), '  [template]' if r[4] else ''))
    if show_all:
        for r in allowed: print('  allowed: %s:%d  %s  -- %s' % (r[0], r[1], repr(r[3]), r[5]))
    return 1 if findings else 0

if __name__ == '__main__':
    sys.exit(main())

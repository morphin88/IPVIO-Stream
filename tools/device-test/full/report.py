"""report.html of full_test.py: one file that can be read offline (screenshots inside), no addresses or serial numbers."""
import base64, html, os, re

import soak

ORDER = ("WORSE", "FAILS ON BOTH", "flaky", "N/A", "fixed", "same")
STYLE = """body{font-family:Segoe UI,system-ui,sans-serif;margin:24px;max-width:1100px;color:#111}
table{border-collapse:collapse;width:100%;margin:8px 0 24px}td,th{border:1px solid #ccc;padding:6px 8px;text-align:left;vertical-align:top;font-size:14px}
.WORSE,.FAIL{background:#ffd9d9}.BOTH{background:#ffe9d0}.flaky{background:#fff6c2}.fixed{background:#d8f5d8}.PASS{background:#eefaee}
pre{background:#f4f4f4;padding:10px;overflow:auto;font-size:12px}img{max-width:100%;border:1px solid #ccc}
.verdict{font-size:18px;border:2px solid #333;padding:12px 16px;border-radius:8px}"""

BY_HAND = ["A real portal, and your provider in the test app when you skipped the playlist question", "Google Drive backup and upload, Trakt, MDBList", "Two devices with live sync",
           "Pulling the plug while saving (the test only ends the app process)", "Updating your installed app to the new version (not part of this test)",
           "Sound and picture quality, smoothness as you see it", "USB stick (move downloads), voice search, phone 'Play'",
           "Sports Hub with real games, reminders that are due, multi view"]


def verdict(main, audit):
    m, a = (main or {}).get("result"), (audit or {}).get("result")
    if not m or not a:
        return "N/A"
    if "flaky" in (m, a) and "FAIL" not in (m, a):
        return "flaky"
    if a == "FAIL":
        return "WORSE" if m in ("PASS", "flaky") else "FAILS ON BOTH"
    if a == "PASS" and m == "FAIL":
        return "fixed"
    if "N/A" in (m, a) or "SKIP" in (m, a):
        return "N/A"
    return "same"


def rows(data):
    s = data["safe"]
    ids = list(s["normal"]) + [i for i in s["test"] if i not in s["normal"]]
    out = [(i, (s["test"].get(i) or s["normal"].get(i))["title"], s["normal"].get(i), s["test"].get(i),
            verdict(s["normal"].get(i), s["test"].get(i))) for i in ids]
    return sorted(out, key=lambda r: (ORDER.index(r[4]), r[0]))


def summary(data):
    """The verdict in three lines."""
    table, full = rows(data), data["full"]
    worse = [r[0] for r in table if r[4] == "WORSE"]
    failed = sorted(i for i, r in full.items() if r["result"] == "FAIL")
    count = lambda v: sum(r[4] == v for r in table)
    if not table:
        first = "Safe set: not run."
    elif not data["safe"]["normal"]:
        first = "Safe set: run on the test app only (%d steps, %d failed)." % (
            len(table), sum((r[3] or {}).get("result") == "FAIL" for r in table))
    elif worse:
        first = "NOT READY: worse than your installed app in: %s." % ", ".join(worse)
    else:
        first = "Safe set: no step is worse than with your installed app."
    second = "Safe set, %d steps: %d same, %d fixed, %d worse, %d failing on both, %d flaky, %d not comparable." % (
        len(table), count("same"), count("fixed"), count("WORSE"), count("FAILS ON BOTH"), count("flaky"), count("N/A"))
    third = "Full set (test app only): not run." if not full else "Full set (test app only): %d scenarios, %d failed%s." % (
        len(full), len(failed), ": " + ", ".join(failed) if failed else "")
    lines = [first, second, third]
    run = data.get("soak")
    if run and run.get("steps"):
        lines.append("Long run: %d steps in %.1f hours, %d failed, %d with a crash or ANR." % (
            sum(x["done"] for x in run["steps"].values()), run["seconds"] / 3600, len(run["failures"]),
            sum(x["why"].startswith("crash or ANR") for x in run["failures"])))
    return lines


def long_run(run, folder):
    out = ["<h2>Long run on the test app</h2>"]
    if run.get("stopped"):
        out.append("<p><b>%s</b></p>" % esc(run["stopped"]))
    out.append("<table><tr><th>Step</th><th>Done</th><th>Failed</th><th>Note</th></tr>")
    for r in run["steps"].values():
        out.append('<tr><td>%s</td><td>%d</td><td class="%s">%d</td><td>%s</td></tr>' % (
            esc(r["title"]), r["done"], "FAIL" if r["failed"] else "PASS", r["failed"], esc(r.get("note", ""))))
    out.append("</table>")
    blocks = [b for b in run["live"] if b]
    if blocks:
        out.append("<h3>Memory (MB) per stretch of live TV in one app process</h3><p>Growth in one stretch after the other "
                   "points to a leak; a single step up after the start is normal.</p>"
                   "<table><tr><th>Stretch</th><th>Readings</th><th>Lowest</th><th>Highest</th><th>End minus start</th></tr>")
        for i, b in enumerate(blocks, 1):
            g = soak.growth(b)
            out.append("<tr><td>%d</td><td>%d</td><td>%d</td><td>%d</td><td>%s</td></tr>" % (
                i, len(b), min(b), max(b), "too short" if g is None else "%+d" % g))
        out.append("</table>")
    for f in run["failures"]:
        out.append("<details><summary>%s %s: %s</summary>%s%s</details>" % (
            esc(f["at"]), esc(f["title"]), esc(f["why"][:200]),
            "<pre>%s</pre>" % esc(f["log"]) if f.get("log") else "", image(folder, f.get("shot"))))
    return "".join(out)


def clean(text):
    """No addresses in the report."""
    return re.sub(r"\b\d{1,3}(\.\d{1,3}){3}\b", "x.x.x.x", text or "")


def esc(text):
    return html.escape(clean(str(text)))


def image(folder, name):
    p = os.path.join(folder, name or "")
    if not name or not os.path.isfile(p):
        return ""
    with open(p, "rb") as f:
        return '<img src="data:image/png;base64,%s">' % base64.b64encode(f.read()).decode()


def median(values):
    v = sorted(values)
    n = len(v)
    return None if not n else v[n // 2] if n % 2 else round((v[n // 2 - 1] + v[n // 2]) / 2, 1)


MEASURES = (("start_ms", "Cold start (ms until the first screen)"), ("frames_janky", "Scrolling Home: janky frames (%)"),
            ("frames_p90", "Scrolling Home: 90th percentile frame time (ms)"), ("pss_mb", "Memory after scrolling (MB, PSS)"))


def speed_rows(data):
    def values(app, key):
        sp = data["speed"][app]
        return sp.get(key, []) if key == "start_ms" else [f[key] for f in sp.get("frames", []) if key in f]
    out = []
    for key, label in MEASURES:
        n, t = values("normal", key), values("test", key)
        m, a = median(n), median(t)
        if m is None and a is None:
            continue
        diff = "%+.0f %%" % ((a - m) * 100 / m) if m and a is not None else "-"
        span = lambda v: "%g to %g" % (min(v), max(v)) if v else "-"
        out.append([label, "-" if m is None else m, "-" if a is None else a, diff, span(n), span(t)])
    return out


def cell(r):
    return '<td class="%s">%s</td>' % (r["result"], r["result"]) if r else "<td>-</td>"


def bench_rows(data):
    """[metric, installed median, test median, difference, installed range, test range] of the speed test."""
    out = []
    span = lambda v: "%g to %g (%d)" % (min(v), max(v), len(v)) if v else "-"
    for metric, apps in (data.get("bench") or {}).items():
        if metric == "crashes":
            continue
        n, t = apps.get("normal", []), apps.get("test", [])
        m, a = median(n), median(t)
        diff = "%+.0f %%" % ((a - m) * 100 / m) if m and a is not None else "-"
        out.append([metric, "-" if m is None else m, "-" if a is None else a, diff, span(n), span(t)])
    return out


def bench_text(data):
    """The speed test as plain text, without channel names: safe to send on."""
    lines = ["IPVIO speed test (median; lower is better)", "%-52s %10s %10s %8s" % ("measure", "installed", "test", "diff")]
    lines += ["%-52s %10s %10s %8s" % (r[0][:52], r[1], r[2], r[3]) for r in bench_rows(data)]
    crashes = (data.get("bench") or {}).get("crashes") or {}
    lines.append("Crashes or ANRs: installed %d, test %d" % (crashes.get("normal", 0), crashes.get("test", 0)))
    lines += ["Note: " + private(n) for n in data.get("notes", [])]
    return "\n".join(lines)


def print_bench(data, folder, say):
    text = bench_text(data)
    with open(os.path.join(folder, "SPEED.txt"), "w", encoding="utf-8") as f:
        f.write(text + "\n")
    for line in text.splitlines():
        say(line)
    say("Saved: " + os.path.join(folder, "SPEED.txt"))


def private(text):
    """A note or reason for the text file: no addresses or logins, and no screen texts (they can hold channel names)."""
    import safeset
    text = re.sub(r"(?s)\(screen: .*", "(screen texts left out)", text or "")
    return clean(safeset.redact(text))


def result_text(data):
    """Everything in short, as plain text: verdict, speed table, failed steps and notes. No pictures, no logs."""
    lines = ["IPVIO device test"] + [clean(l) for l in summary(data)]
    if data.get("bench"):
        lines += [""] + bench_text(data).splitlines()
    else:
        lines += ["Note: " + private(n) for n in data.get("notes", [])]
    bad = [("set A %s app" % app, i, r) for app in ("normal", "test") for i, r in data["safe"][app].items() if r["result"] == "FAIL"]
    bad += [("set B", i, r) for i, r in data["full"].items() if r["result"] in ("FAIL", "flaky")]
    bad += [("long run", f["step"], {"title": f["title"], "why": f["why"]}) for f in (data.get("soak") or {}).get("failures", [])]
    lines += ["", "Failed steps: %d" % len(bad)]
    lines += ["%s %s %s: %s" % (where, i, r.get("title", ""), private(r.get("why", ""))[:140]) for where, i, r in bad[:60]]
    return "\n".join(lines)


def write_result(data, folder):
    with open(os.path.join(folder, "RESULT.txt"), "w", encoding="utf-8") as f:
        f.write(result_text(data) + "\n")


def write(data, folder):
    d = data.get("device") or {}
    out = ['<!doctype html><html><head><meta charset="utf-8"><title>IPVIO device test</title><style>%s</style></head><body>' % STYLE,
           "<h1>IPVIO Stream: device test</h1>",
           "<p><b>Private: the pictures can show your channels and titles. Keep this file to yourself or look through it "
           "before you send it.</b></p>",
           '<div class="verdict">%s</div>' % "<br>".join(esc(l) for l in summary(data)),
           "<p>Device: %s, Android %s, %s. Network to the test provider: %s.</p>" % (
               esc(d.get("model", "?")), esc(d.get("android", "?")), html.escape(str(d.get("os", ""))), esc(data.get("network", "?")))]
    out += ["<p><b>%s</b></p>" % esc(n) for n in data.get("notes", [])]

    speed = speed_rows(data)
    if speed:
        out.append("<h2>Speed</h2>")
        if not data.get("same_playlist"):
            out.append("<p><b>Different playlists, not comparable:</b> your app has your playlist, the test app has the test "
                       "provider's large one.</p>")
        out.append("<table><tr><th>Measure (median)</th><th>Installed app</th><th>Test app</th><th>Difference</th>"
                   "<th>Installed: from to</th><th>Test: from to</th></tr>")
        out += ["<tr>%s</tr>" % "".join("<td>%s</td>" % esc(c) for c in r) for r in speed]
        out.append("</table><p>A difference is real when the two ranges do not overlap. The test app has the audit build, which "
                   "also contains everything developed since your installed version.</p>")

    if data.get("bench"):
        out.append("<h2>Speed test</h2><pre>%s</pre>" % esc(bench_text(data)))

    out.append("<h2>Set A: safe set on both apps</h2><table><tr><th>Id</th><th>What</th><th>Installed app</th><th>Test app</th>"
               "<th>Verdict</th><th>Note</th></tr>")
    for ident, title, m, a, v in rows(data):
        note = "".join("<div>%s: %s</div>" % (b, esc(r["why"])) for b, r in (("installed", m), ("test", a)) if r and r.get("why"))
        out.append('<tr><td>%s</td><td>%s</td>%s%s<td class="%s">%s</td><td>%s</td></tr>' % (
            ident, esc(title), cell(m), cell(a), v.split()[-1], v, note))
    out.append("</table>")

    if data["full"]:
        out.append("<h2>Set B: full set, test app only</h2><table><tr><th>Id</th><th>What</th><th>Result</th><th>Note</th></tr>")
        for ident, r in sorted(data["full"].items(), key=lambda x: (x[1]["result"] != "FAIL", x[0])):
            out.append("<tr><td>%s</td><td>%s</td>%s<td>%s</td></tr>" % (ident, esc(r["title"]), cell(r), esc(r.get("why", ""))))
        out.append("</table>")

    if data.get("soak", {}).get("steps"):
        out.append(long_run(data["soak"], folder))

    out.append("<h2>Still to test by hand</h2><ul>%s</ul>" % "".join("<li>%s</li>" % esc(x) for x in BY_HAND))

    everything = [("installed app", i, r) for i, r in data["safe"]["normal"].items()]
    everything += [("test app", i, r) for i, r in data["safe"]["test"].items()]
    everything += [("full set", i, r) for i, r in data["full"].items()]
    out.append("<h2>Pictures and crash logs</h2>")
    for where, ident, r in sorted(everything, key=lambda x: (x[2]["result"] != "FAIL", x[1])):
        picture = image(folder, r.get("shot"))
        if picture or r.get("log"):
            out.append("<details%s><summary>%s %s (%s): %s</summary>%s%s</details>" % (
                " open" if r["result"] == "FAIL" else "", ident, esc(r["title"]), where, r["result"],
                "<pre>%s</pre>" % esc(r["log"]) if r.get("log") else "", picture))
    out.append("</body></html>")
    with open(os.path.join(folder, "report.html"), "w", encoding="utf-8") as f:
        f.write("".join(out))

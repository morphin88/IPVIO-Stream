"""Issue helper, step 2: post the answer, checked by plain code (T-487).

The helper itself can only read. This script is the only part that writes to GitHub: labels come from
a fixed list, links to other places are dropped, nobody is pinged, and every answer says that it is
automatic. $RESULT = the helper's JSON, $ISSUE, $LEAK, $DRY_RUN, $GITHUB_REPOSITORY, $GH_TOKEN.

The idea and the split into a reading and a posting part come from VesperTV (GPL-3.0),
https://github.com/NoXqc/VesperTV, .github/scripts/post_issue_reply.py.
"""
import json
import os
import re
import subprocess
import sys
from urllib.parse import urlparse

KIND_LABEL = {"bug": "bug", "feature": "enhancement", "question": "question", "setup": "question", "duplicate": "duplicate"}
AREAS = ("epg", "home-ui", "iptv", "movies-series", "phone-remote", "player", "settings", "sports", "translation")
NEEDS_INFO = "needs-info"
MAX_REPLY = 5000
REPO_PATH = "/emrodev/ipvio-stream"

FOOTER = ("\n\n---\n<sub>Automatic answer from the issue helper (Claude). It can be wrong. "
          "The maintainer reads every issue too.</sub>")
LEAK_WARNING = (
    "**Your post shows a playlist address with a login, or the MAC address of a portal.** Issues are public. "
    "Please edit your post, remove it, and ask your provider for a new password. "
    "Older versions of the text stay visible under \"edited\" until you delete them there.")
# Tokens of GitHub and Anthropic. An answer that holds one is never posted.
TOKEN = re.compile(r"(gh[opsur]_[A-Za-z0-9]{16,}|github_pat_\w{16,}|sk-ant-[\w-]{8,})")


def link_ok(url):
    try:
        u = urlparse(url)
    except ValueError:
        return False
    host, path = (u.hostname or "").lower(), u.path.lower().rstrip("/")
    if u.scheme != "https" or u.username or ".." in path:
        return False

    def under(base):
        return path == base or path.startswith(base + "/")

    return ((host == "github.com" and under(REPO_PATH))
            or (host == "emrodev.github.io" and under("/ipvio-stream"))
            or (host in ("reddit.com", "www.reddit.com") and under("/r/ipvio")))


def clean(text):
    text = text.replace("\r\n", "\n")
    text = re.sub(r"<!--.*?(-->|\Z)", "", text, flags=re.S)
    text = re.sub(r"</?[A-Za-z][^>\n]*>", "", text)   # no raw HTML; "< 5" and "Settings > Playlists" stay

    def md(m):
        return f"[{m.group(2)}]({m.group(3)})" if link_ok(m.group(3)) and not m.group(1) else m.group(2)

    text = re.sub(r"(!?)\[([^\]\n]{0,200})\]\(\s*([^)\s]+)[^)\n]*\)", md, text)
    text = re.sub(r"^\s*\[[^\]\n]+\]:\s*\S+.*$", "", text, flags=re.M)   # link definitions
    text = re.sub(r"(?:https?:)?//[^\s)\]>\"']+|\bwww\.[^\s)\]>\"']+",
                  lambda m: m.group(0) if link_ok(m.group(0).rstrip(".,;:!?")) else "(link removed)", text, flags=re.I)
    text = re.sub(r"\b[\w.-]+/[\w.-]+#\d+", "(reference removed)", text)   # no links into other projects
    text = re.sub(r"@(?=[A-Za-z0-9])", "@\u200b", text)                      # pings nobody
    if len(text) > MAX_REPLY:
        text = text[:MAX_REPLY].rsplit("\n", 1)[0] + "\n\n…"
    return text.strip()


def plan(result, leak, event):
    """What to do for a helper result: (labels to add, comment text or "", remove needs-info)."""
    kind = result.get("kind")
    follow_up = event == "issue_comment"
    warning = LEAK_WARNING if leak and not follow_up else ""
    if kind not in (*KIND_LABEL, "other", "spam") or kind == "spam":
        # No usable answer, or spam: only the warning about a visible login, if there is one
        return [], (warning + FOOTER if warning else ""), follow_up and kind == "spam"
    labels = [KIND_LABEL[kind]] if kind in KIND_LABEL else []
    if result.get("area") in AREAS:
        labels.append("area: " + result["area"])
    # Asked once: after the reporter's answer the helper does not ask again, so it writes two answers at most
    if result.get("needs_info") is True and not follow_up:
        labels.append(NEEDS_INFO)
    reply = clean(str(result.get("reply", "")))
    if TOKEN.search(reply):
        raise ValueError("the answer holds something that looks like a token")
    body = "\n\n".join(p for p in (warning, reply) if p)
    return labels, (body + FOOTER if body else ""), follow_up


def gh(*args, body=None):
    r = subprocess.run(["gh", *args], input=body, text=True, capture_output=True, check=False)
    if r.returncode != 0:
        print(f"::warning::gh {' '.join(args[:3])}: {r.stderr.strip()[:300]}")
    return r


def summary(text):
    print(text)
    path = os.environ.get("GITHUB_STEP_SUMMARY")
    if path:
        with open(path, "a", encoding="utf-8") as f:
            f.write(text + "\n")


def main():
    issue, repo = os.environ.get("ISSUE", ""), os.environ.get("GITHUB_REPOSITORY", "")
    if not issue.isdigit() or not repo:
        print("::error::No issue number.")
        return 1
    try:
        result = json.loads(os.environ.get("RESULT") or "{}")
        result = result if isinstance(result, dict) else {}
    except ValueError:
        result = {}
    if not result:
        print("::warning::The helper gave no result.")
    try:
        labels, body, done = plan(result, os.environ.get("LEAK") == "true", os.environ.get("GITHUB_EVENT_NAME", ""))
    except ValueError as e:
        print(f"::error::Nothing posted: {e}.")
        return 1

    note = clean(str(result.get("maintainer_note", "")))[:600]
    if TOKEN.search(note):
        note = ""
    summary(f"### Issue {issue}: {result.get('kind', 'no result')}\n\nLabels: {', '.join(labels) or 'none'}\n\nNote: {note or 'none'}")
    if os.environ.get("DRY_RUN") == "true":
        summary(f"\nDry run, nothing posted. The answer would be:\n\n{body or '(none)'}")
        return 0

    failed = False
    if NEEDS_INFO in labels:   # the other labels exist already; "already exists" is not an error here
        subprocess.run(["gh", "label", "create", NEEDS_INFO, "--repo", repo, "--color", "fbca04",
                        "--description", "Waiting for details from the reporter"], capture_output=True, check=False)
    if labels:
        failed |= gh("issue", "edit", issue, "--repo", repo, "--add-label", ",".join(labels)).returncode != 0
    if done:
        failed |= gh("issue", "edit", issue, "--repo", repo, "--remove-label", NEEDS_INFO).returncode != 0
    if body:
        failed |= gh("issue", "comment", issue, "--repo", repo, "--body-file", "-", body=body).returncode != 0
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())

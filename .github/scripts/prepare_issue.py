"""Issue helper, step 1: decide whether the helper answers, and write what it may read (T-487).

Reads the issue with $GH_TOKEN (read only) and writes text files into .issue/ in the checkout:
issue.txt (issue and comments), other-issues.txt (titles, to find duplicates) and dev-changelog.txt
(changes that are not released yet). Playlist addresses with a login, MAC addresses of portals and
passwords are replaced before the text is written, so they do not reach the helper.

Step outputs: go=true|false, leak=true|false (the public issue shows a playlist login).
Standard library and `gh` only.
"""
import json
import os
import re
import subprocess
import sys
from datetime import datetime, timezone

DAILY_LIMIT = 10          # issues of other people per day the helper answers
TEAM = ("OWNER", "MEMBER", "COLLABORATOR")
MAX_TEXT = 60_000

# Values people write in place of a real login.
PLACEHOLDER = re.compile(r"^[<\[{(]*(x+|\*+|\.+|user(name)?|pass(word)?|login|your\w*|test|abc|123)?[>\]})]*$", re.I)
# Sites whose normal links look like host/word/word/number.
PUBLIC_HOSTS = ("github.com", "githubusercontent.com", "github.io", "reddit.com", "imgur.com", "youtube.com", "themoviedb.org")

URL = re.compile(r"[a-z][a-z0-9+.-]*://[^\s<>\"')\]]+", re.I)
QUERY_LOGIN = re.compile(r"[?&](?:username|user|password|pass|token|mac)=([^&\s]*)", re.I)
USERINFO = re.compile(r"^[a-z][a-z0-9+.-]*://[^/@\s]+:[^/@\s]+@", re.I)
PATH_LOGIN = re.compile(r"^[a-z][a-z0-9+.-]*://[^/\s]+/(?:(?:live|movie|series|timeshift)/([^/\s]+)/[^/\s]+/|([^/\s]+)/[^/\s]+/\d+(?:\.\w+)?/?$)", re.I)
PORTAL_MAC = re.compile(r"\b00:1A:79(?::[0-9A-F]{2}){3}\b", re.I)
PASSWORD_LINE = re.compile(r"\b(password|passwort|pwd)(\s*[:=]\s*)(\S+)", re.I)


def host_of(url):
    host = re.sub(r"^[a-z][a-z0-9+.-]*://", "", url, flags=re.I)
    return re.split(r"[/?#]", host)[0].split("@")[-1].split(":")[0].lower()


def url_has_login(url):
    host = host_of(url)
    if any(host == h or host.endswith("." + h) for h in PUBLIC_HOSTS):
        return False
    values = [v for v in QUERY_LOGIN.findall(url) if not PLACEHOLDER.match(v)]
    if values or USERINFO.match(url):
        return True
    m = PATH_LOGIN.match(url)
    return bool(m) and not PLACEHOLDER.match(m.group(1) or m.group(2) or "")


def redact(text):
    """The text without logins, and whether an address with a login or a portal MAC address was in it."""
    leak = False

    def url(m):
        nonlocal leak
        if url_has_login(m.group(0)):
            leak = True
            return "<playlist address removed>"
        return m.group(0)

    text = URL.sub(url, text or "")
    if PORTAL_MAC.search(text):
        leak = True
        text = PORTAL_MAC.sub("<MAC address removed>", text)
    # Not counted as a leak: "password: wrong" is an ordinary sentence.
    text = PASSWORD_LINE.sub(lambda m: m.group(0) if PLACEHOLDER.match(m.group(3)) else f"{m.group(1)}{m.group(2)}<removed>", text)
    return text, leak


def refuse_reason(issue, comments, event, today_count):
    """Why the helper stays silent, or None."""
    if issue.get("pull_request"):
        return "this is a pull request"
    if event == "workflow_dispatch":
        return None
    if issue.get("author_association") in TEAM:
        return "the issue is from the project itself"
    if event == "issue_comment":
        labels = {l.get("name") for l in issue.get("labels", [])}
        if "needs-info" not in labels:
            return "the helper did not ask for anything"
        if not comments or comments[-1]["user"]["login"] != issue["user"]["login"]:
            return "the last comment is not from the reporter"
    if today_count > DAILY_LIMIT:
        return f"daily limit reached ({today_count} new issues today)"
    return None


def unreleased(changelog):
    """The section "Unreleased" of the changelog."""
    m = re.search(r"^## Unreleased\s*\n(.*?)(?=^## |\Z)", changelog, re.S | re.M)
    return (m.group(1).strip() if m else "")[:MAX_TEXT]


def gh(*args):
    r = subprocess.run(["gh", "api", *args], text=True, capture_output=True, check=False)
    if r.returncode != 0:
        raise RuntimeError(f"gh api {args[0]}: {r.stderr.strip()[:300]}")
    return r.stdout


def output(**values):
    path = os.environ.get("GITHUB_OUTPUT")
    for k, v in values.items():
        print(f"{k}={v}")
        if path:
            with open(path, "a", encoding="utf-8") as f:
                f.write(f"{k}={v}\n")


def write(name, text):
    os.makedirs(".issue", exist_ok=True)
    with open(os.path.join(".issue", name), "w", encoding="utf-8") as f:
        f.write(text[:MAX_TEXT] + "\n")


def main():
    repo = os.environ["GITHUB_REPOSITORY"]
    number = os.environ.get("ISSUE", "")
    event = os.environ.get("GITHUB_EVENT_NAME", "")
    if not number.isdigit():
        print("::error::No issue number.")
        return 1
    if os.environ.get("HAS_TOKEN") != "true":
        print("::notice::The repository secret CLAUDE_CODE_OAUTH_TOKEN is not set. The issue helper is off.")
        output(go="false", leak="false")
        return 0

    base = f"repos/{repo}/issues"
    issue = json.loads(gh(f"{base}/{number}"))
    # The API gives the oldest comments first; an issue with more than 100 comments needs a person anyway.
    comments = json.loads(gh(f"{base}/{number}/comments?per_page=100"))
    others = json.loads(gh(f"{base}?state=all&per_page=100"))
    others = [i for i in others if not i.get("pull_request")]
    today = datetime.now(timezone.utc).strftime("%Y-%m-%d")
    count = sum(1 for i in others if i["created_at"].startswith(today) and i.get("author_association") not in TEAM)

    why = refuse_reason(issue, comments, event, count)
    if why:
        print(f"::notice::No answer: {why}.")
        output(go="false", leak="false")
        return 0

    parts, leak = [], False
    for who, body in [("REPORTER", issue.get("body"))] + [
            ("REPORTER" if c["user"]["login"] == issue["user"]["login"] else
             "PROJECT" if c.get("author_association") in TEAM or c["user"]["type"] == "Bot" else "OTHER USER",
             c.get("body")) for c in comments]:
        text, found = redact(body)
        # Only the reporter can edit the text the warning is about.
        leak = leak or (found and who == "REPORTER")
        parts.append(f"--- {who} ---\n{text}")
    title, found = redact(issue["title"])
    leak = leak or found
    labels = ", ".join(l["name"] for l in issue.get("labels", [])) or "none"
    write("issue.txt", f"Issue {number}: {title}\nLabels: {labels}\nState: {issue['state']}\n\n" + "\n\n".join(parts))
    write("other-issues.txt", "\n".join(
        f"#{i['number']} [{i['state']}] {redact(i['title'])[0]}" for i in others if str(i["number"]) != number))
    try:
        log = gh("-H", "Accept: application/vnd.github.raw+json", f"repos/{repo}/contents/CHANGELOG.md?ref=dev")
        write("dev-changelog.txt", unreleased(log))
    except RuntimeError as e:
        print(f"::warning::{e}")
        write("dev-changelog.txt", "(not available)")
    output(go="true", leak=str(leak).lower())
    return 0


if __name__ == "__main__":
    sys.exit(main())

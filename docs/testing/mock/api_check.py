"""API checks for the mock IPTV server (mock_iptv.py): every endpoint and fault switch, answered as the app expects.

Runs on the Mac against a running mock; no TV, emulator or app needed. It writes <state>/config.json to switch faults
and the catalogue size, and puts the previous config back at the end.

Usage:
  python3 api_check.py [--base http://127.0.0.1:8098] [--state docs/testing/mock/.state] [--large] [--walk]
    --large  also check the provider-sized catalogue (config "profile": "large")
    --walk   with --large: page through all of "ENGLISH | TV SHOWS" (15,844 shows, 1,132 Stalker pages) like the app
             does while the user scrolls
    --replica  also check the replica profile (a real portal's shape from portal_snapshot.json, T-357): the language
             versions of one title in two categories, only one of them on page 1 (T-356)
Exit code 0 = all checks passed.
"""
import argparse
import base64
import http.client
import json
import os
import random
import sys
import time
import xml.etree.ElementTree as ET
from urllib.parse import urlencode, urlparse

ap = argparse.ArgumentParser()
ap.add_argument("--base", default="http://127.0.0.1:8098")
ap.add_argument("--state", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), ".state"))
ap.add_argument("--large", action="store_true")
ap.add_argument("--walk", action="store_true")
ap.add_argument("--replica", action="store_true", help="check the replica profile (needs .state/portal_snapshot.json)")
A = ap.parse_args()
U = urlparse(A.base)
CONFIG = os.path.join(A.state, "config.json")
MAC = "00:1A:79:00:00:01"
RESULTS = []


# Plumbing -------------------------------------------------------------------------------------------------------------
def get(path, params=None, headers=None, method="GET"):
    """(status, headers, body bytes) of one request."""
    conn = http.client.HTTPConnection(U.hostname, U.port or 80, timeout=60)
    conn.request(method, path + ("?" + urlencode(params) if params else ""), headers=headers or {})
    r = conn.getresponse()
    body = r.read()
    conn.close()
    return r.status, {k.lower(): v for k, v in r.getheaders()}, body


def xtream(**p):
    st, _, b = get("/player_api.php", {"username": "demo", "password": "demo", **p})
    assert st == 200, "HTTP %d" % st
    return json.loads(b)


class Portal:
    """Talks to the mock's Stalker portal the way StalkerApi does (cookie with the MAC, Bearer token)."""

    def __init__(self, mac=MAC):
        self.mac, self.token = mac, None

    def raw(self, type_, action, **extra):
        h = {"Cookie": "mac=%s; stb_lang=en; timezone=Europe/Berlin" % self.mac, "X-User-Agent": "Model: MAG250; Link: WiFi",
             "User-Agent": "Mozilla/5.0 (QtEmbedded; U; Linux; C) MAG200 stbapp ver: 2 rev: 250 Safari/533.3"}
        if self.token:
            h["Authorization"] = "Bearer " + self.token
        return get("/stalker_portal/server/load.php", {"type": type_, "action": action, "JsHttpRequest": "1-xml", **extra}, h)

    def js(self, type_, action, **extra):
        st, _, b = self.raw(type_, action, **extra)
        assert st == 200, "HTTP %d" % st
        if b"Authorization failed" in b:
            return "AUTH_FAILED"
        return json.loads(b)["js"]

    def login(self):
        self.token = self.js("stb", "handshake", token="", prehash="0")["token"]
        self.js("stb", "get_profile")
        return self


def config(d):
    with open(CONFIG, "w") as f:
        json.dump(d, f)


def check(name):
    """Decorator: run the check now, record pass/fail with the reason."""
    def run(fn):
        t0 = time.time()
        try:
            note = fn() or ""
            RESULTS.append((True, name, note, time.time() - t0))
            print("PASS  %-58s %s" % (name, note), flush=True)
        except Exception as e:  # report every failure and go on with the other checks
            RESULTS.append((False, name, "%s: %s" % (type(e).__name__, e), time.time() - t0))
            print("FAIL  %-58s %s: %s" % (name, type(e).__name__, e), flush=True)
        return fn
    return run


def eq(a, b, what):
    assert a == b, "%s: expected %r, got %r" % (what, b, a)


# Checks ---------------------------------------------------------------------------------------------------------------
def run_small():
    config({})

    @check("Xtream login: auth 1, Active, end date in the future")
    def _():
        u = xtream()["user_info"]
        eq(u["auth"], 1, "auth"); eq(u["status"], "Active", "status")
        assert int(u["exp_date"]) > time.time(), "exp_date in the past"

    @check("Xtream categories: every stream points to a known category")
    def _():
        out = []
        for kind, cats, streams in [("live", "get_live_categories", "get_live_streams"), ("vod", "get_vod_categories", "get_vod_streams"),
                                    ("series", "get_series_categories", "get_series")]:
            ids = {c["category_id"] for c in xtream(action=cats)}
            rows = xtream(action=streams)
            bad = [r for r in rows if r["category_id"] not in ids]
            assert not bad, "%s: %d rows with an unknown category" % (kind, len(bad))
            out.append("%s %d/%d" % (kind, len(ids), len(rows)))
        return ", ".join(out)

    @check("Xtream category_id filter returns only that category")
    def _():
        cats = xtream(action="get_vod_categories")
        c = cats[2]["category_id"]
        rows = xtream(action="get_vod_streams", category_id=c)
        assert rows and all(r["category_id"] == c for r in rows), "mixed rows"
        return "category %s: %d movies" % (cats[2]["category_name"], len(rows))

    @check("Xtream series info: seasons match episodes, specials as season 0")
    def _():
        se = xtream(action="get_series")
        sp = next(s for s in se if s["name"] == "Specials Included")
        info = xtream(action="get_series_info", series_id=sp["series_id"])
        eq(sorted(int(k) for k in info["episodes"]), sorted(s["season_number"] for s in info["seasons"]), "season keys")
        assert "0" in info["episodes"], "no specials"
        gap = next(s for s in se if s["name"] == "Episode Gap")
        nums = [e["episode_num"] for e in xtream(action="get_series_info", series_id=gap["series_id"])["episodes"]["1"]]
        eq(nums, [1, 2, 3, 5, 6, 9], "episode gap")

    @check("Xtream movie info: duration, plot, cast present")
    def _():
        m = xtream(action="get_vod_streams")[0]
        i = xtream(action="get_vod_info", vod_id=m["stream_id"])["info"]
        assert i["duration_secs"] > 0 and i["plot"] and i["cast"], "missing fields"

    @check("Xtream short EPG: base64 titles, limit respected")
    def _():
        ch = next(c for c in xtream(action="get_live_streams") if c["epg_channel_id"])
        rows = xtream(action="get_short_epg", stream_id=ch["stream_id"], limit=4)["epg_listings"]
        assert 1 <= len(rows) <= 4, "%d rows" % len(rows)
        assert base64.b64decode(rows[0]["title"]).decode(), "empty title"

    @check("XMLTV: valid XML, every programme on a known channel, stop after start")
    def _():
        st, _, b = get("/xmltv.php", {"username": "demo", "password": "demo"})
        eq(st, 200, "HTTP")
        root = ET.fromstring(b)
        chans = {c.get("id") for c in root.iter("channel")}
        progs = list(root.iter("programme"))
        assert all(p.get("channel") in chans for p in progs), "programme on unknown channel"
        assert all(p.get("stop") > p.get("start") for p in progs), "stop before start"
        return "%d channels, %d programmes" % (len(chans), len(progs))

    @check("M3U (Xtream get.php): one URL per entry, count = channels + movies + episodes")
    def _():
        st, _, b = get("/get.php", {"username": "demo", "password": "demo", "type": "m3u_plus"})
        lines = b.decode().splitlines()
        eq(lines[0].startswith("#EXTM3U"), True, "header")
        inf = sum(1 for x in lines if x.startswith("#EXTINF"))
        urls = sum(1 for x in lines if x.startswith("http"))
        eq(inf, urls, "EXTINF vs URL")
        eps = sum(len(v) for s in xtream(action="get_series") for v in xtream(action="get_series_info", series_id=s["series_id"])["episodes"].values())
        eq(inf, len(xtream(action="get_live_streams")) + len(xtream(action="get_vod_streams")) + eps, "entries")
        return "%d entries" % inf

    @check("Stalker login: handshake token, profile status 0")
    def _():
        p = Portal()
        p.token = p.js("stb", "handshake", token="", prehash="0")["token"]
        eq(p.js("stb", "get_profile")["status"], 0, "status")

    @check("Stalker channels: genres, all-at-once list and pages agree")
    def _():
        p = Portal().login()
        genres = p.js("itv", "get_genres")
        eq(genres[0]["id"], "*", "first genre")
        allc = p.js("itv", "get_all_channels")
        first = p.js("itv", "get_ordered_list", genre="*", p=1)
        eq(first["total_items"], allc["total_items"], "totals")
        eq(len(first["data"]), first["max_page_items"], "page size")
        return "%d genres, %d channels" % (len(genres) - 1, allc["total_items"])

    @check("Stalker paging: pages cover a category once, no duplicates")
    def _():
        p = Portal().login()
        cat = next(c for c in p.js("vod", "get_categories") if c["id"] != "*")
        seen, page, total = [], 1, None
        while True:
            o = p.js("vod", "get_ordered_list", category=cat["id"], p=page, sortby="added")
            total = o["total_items"]
            if not o["data"]:
                break
            seen += [x["id"] for x in o["data"]]
            page += 1
        eq(len(seen), total, "titles"); eq(len(set(seen)), total, "unique")
        return "%s: %d titles in %d pages" % (cat["title"], total, page - 1)

    @check("Stalker movies: newest first (sortby=added)")
    def _():
        p = Portal().login()
        d = p.js("vod", "get_ordered_list", category="*", p=1, sortby="added")["data"]
        eq([x["added"] for x in d], sorted((x["added"] for x in d), reverse=True), "order")

    @check("Stalker series: seasons, then episodes with a play command")
    def _():
        p = Portal().login()
        s = p.js("series", "get_ordered_list", category="*", p=1)["data"][0]
        seasons = p.js("series", "get_ordered_list", movie_id=s["id"], season_id="0", p=1)["data"]
        assert seasons, "no seasons"
        eps = p.js("series", "get_ordered_list", movie_id=s["id"], season_id=seasons[0]["id"], p=1)["data"]
        assert eps and eps[0]["cmd"].startswith("ffrt http"), "no episode command"
        return "%s: %d seasons" % (s["name"], len(seasons))

    @check("Stalker create_link turns a cmd into a playable URL")
    def _():
        p = Portal().login()
        ch = p.js("itv", "get_ordered_list", genre="*", p=1)["data"][0]
        cmd = p.js("itv", "create_link", cmd=ch["cmd"])["cmd"]
        st, h, _ = get(urlparse(cmd.split(" ", 1)[1]).path, method="HEAD")
        eq(st, 200, "HEAD on the link")

    @check("Images: logo and poster are PNG")
    def _():
        for path in ("/img/logo/1001.png", "/img/poster/5001.png"):
            st, h, b = get(path)
            eq(st, 200, path); eq(b[:8], b"\x89PNG\r\n\x1a\n", "signature")

    @check("Video: Range request answers 206 with Content-Range")
    def _():
        m = xtream(action="get_vod_streams")[0]
        st, h, b = get("/movie/demo/demo/%d.%s" % (m["stream_id"], m["container_extension"]), headers={"Range": "bytes=100-199"})
        eq(st, 206, "status"); eq(len(b), 100, "length")
        assert h["content-range"].startswith("bytes 100-199/"), h.get("content-range")

    @check("Dead links: 404 and 503 channels answer with their error")
    def _():
        rows = {c["name"]: c["stream_id"] for c in xtream(action="get_live_streams")}
        for name, code in (("DEAD LINK 404", 404), ("DEAD LINK 503", 503)):
            eq(get("/live/demo/demo/%d.ts" % rows[name], method="HEAD")[0], code, name)

    # Fault switches ---------------------------------------------------------------------------------------------------
    @check("Fault down: API answers 503")
    def _():
        config({"down": True})
        eq(get("/player_api.php", {"username": "demo", "password": "demo"})[0], 503, "status")

    @check("Fault auth fail: Xtream auth 0, Stalker profile status 2")
    def _():
        config({"auth": "fail"})
        eq(xtream()["user_info"]["auth"], 0, "auth")
        eq(Portal().login().js("stb", "get_profile")["status"], 2, "profile")

    @check("Fault expired: status Expired, end date in the past")
    def _():
        config({"auth": "expired"})
        u = xtream()["user_info"]
        eq(u["status"], "Expired", "status")
        assert int(u["exp_date"]) < time.time(), "exp_date"

    @check("Fault require_ua: 403 without VLC, 200 with it")
    def _():
        config({"require_ua": "VLC/"})
        m = xtream(action="get_vod_streams")[0]
        path = "/movie/demo/demo/%d.%s" % (m["stream_id"], m["container_extension"])
        eq(get(path, headers={"User-Agent": "okhttp/4"}, method="HEAD")[0], 403, "other UA")
        eq(get(path, headers={"User-Agent": "VLC/3.0.21 LibVLC/3.0.21"}, method="HEAD")[0], 200, "VLC UA")

    @check("Fault stalker_auth_failed: login works, channels 'Authorization failed'")
    def _():
        config({"stalker_auth_failed": True})
        p = Portal()
        p.token = p.js("stb", "handshake", token="")["token"]
        assert p.token, "no token"
        eq(p.js("itv", "get_all_channels"), "AUTH_FAILED", "answer")

    @check("Fault stalker_single_device: second login on the MAC kicks the first")
    def _():
        config({"stalker_single_device": True})
        a, b = Portal().login(), None
        assert a.js("itv", "get_genres") != "AUTH_FAILED", "first box refused"
        b = Portal().login()
        eq(a.js("itv", "get_genres"), "AUTH_FAILED", "old session")
        assert b.js("itv", "get_genres") != "AUTH_FAILED", "new session refused"
        other = Portal("00:1A:79:00:00:02").login()
        assert b.js("itv", "get_genres") != "AUTH_FAILED", "other MAC must not kick this one"
        assert other.js("itv", "get_genres") != "AUTH_FAILED", "other MAC refused"

    @check("Fault stalker_no_all_channels: empty list, pages still work")
    def _():
        config({"stalker_no_all_channels": True})
        p = Portal().login()
        eq(p.js("itv", "get_all_channels")["data"], [], "all channels")
        assert p.js("itv", "get_ordered_list", genre="*", p=1)["data"], "paged channels"

    @check("Fault stalker_page: page size follows the switch")
    def _():
        config({"stalker_page": 25})
        o = Portal().login().js("vod", "get_ordered_list", category="*", p=1)
        eq(o["max_page_items"], 25, "max_page_items"); eq(len(o["data"]), 25, "rows")

    @check("Fault rate_limit_rps: burst gets 429 with Retry-After")
    def _():
        config({"rate_limit_rps": 3})
        time.sleep(1.1)
        codes = [get("/player_api.php", {"username": "demo", "password": "demo"}) for _ in range(8)]
        assert any(c[0] == 429 for c in codes), "no 429"
        eq(next(c[1] for c in codes if c[0] == 429).get("retry-after"), "1", "Retry-After")
        return "%d of 8 refused" % sum(1 for c in codes if c[0] == 429)

    @check("Fault slow_ms: answer waits")
    def _():
        config({"slow_ms": 800})
        t0 = time.time(); xtream()
        assert time.time() - t0 >= 0.8, "too fast"

    @check("Fault vod false / epg false: no titles, guide 404")
    def _():
        config({"vod": False, "epg": False})
        eq(xtream(action="get_vod_streams"), [], "movies"); eq(xtream(action="get_series"), [], "series")
        eq(get("/xmltv.php")[0], 404, "guide")
    config({})


def run_large():
    config({"profile": "large"})

    @check("Large: catalogue sizes (Xtream)")
    def _():
        t0 = time.time()
        n = {k: len(xtream(action=a)) for k, a in (("live", "get_live_streams"), ("movies", "get_vod_streams"), ("series", "get_series"))}
        assert n["live"] > 5000 and n["movies"] > 40000 and n["series"] > 45000, n
        return "%(live)d live, %(movies)d movies, %(series)d series" % n + " (%.1f s incl. first build)" % (time.time() - t0)

    @check("Large: 61 series categories, ENGLISH | TV SHOWS has 15,844 (Xtream filter)")
    def _():
        cats = {c["category_name"]: c["category_id"] for c in xtream(action="get_series_categories")}
        eq(len(cats), 61, "categories")
        eq(len(xtream(action="get_series", category_id=cats["ENGLISH | TV SHOWS"])), 15844, "shows")

    @check("Large: Stalker total_items 15,844, 14 per page, last page 10")
    def _():
        p = Portal().login()
        cid = next(c["id"] for c in p.js("series", "get_categories") if c["title"] == "ENGLISH | TV SHOWS")
        o = p.js("series", "get_ordered_list", category=cid, p=1)
        eq(o["total_items"], 15844, "total"); eq(len(o["data"]), 14, "first page")
        last = p.js("series", "get_ordered_list", category=cid, p=1132)
        eq(len(last["data"]), 15844 - 1131 * 14, "last page")
        eq(p.js("series", "get_ordered_list", category=cid, p=1133)["data"], [], "past the end")

    @check("Large: same show in two categories (dubbed copy)")
    def _():
        se = xtream(action="get_series")
        cats = {c["category_id"]: c["category_name"] for c in xtream(action="get_series_categories")}
        by = {}
        for s in se:
            by.setdefault(s["name"], set()).add(cats[s["category_id"]])
        both = [t for t, g in by.items() if {"ENGLISH | TV SHOWS", "HINDI DUB | ENG SERIES"} <= g]
        assert len(both) >= 300, len(both)
        return "%d shared titles" % len(both)

    @check("Large: titles in non-Latin scripts present")
    def _():
        names = [s["name"] for s in xtream(action="get_series")]
        found = {sc for sc, rng in (("Arabic", (0x600, 0x6FF)), ("Devanagari", (0x900, 0x97F)), ("Hangul", (0xAC00, 0xD7AF)),
                                    ("Cyrillic", (0x400, 0x4FF)), ("Greek", (0x370, 0x3FF)), ("CJK", (0x4E00, 0x9FFF)))
                 if any(rng[0] <= ord(ch) <= rng[1] for n in names for ch in n)}
        eq(len(found), 6, "scripts")
        return ", ".join(sorted(found))

    @check("Large: random series info works (episodes made on demand)")
    def _():
        se = xtream(action="get_series")
        r = random.Random(7)
        for s in r.sample(se, 25):
            info = xtream(action="get_series_info", series_id=s["series_id"])
            assert info["episodes"] and all(info["episodes"].values()), s["name"]
            ids = [int(e["id"]) for v in info["episodes"].values() for e in v]
            assert max(ids) < 2 ** 31, "episode id does not fit a 32-bit int"

    @check("Large: plain M3U leaves the on-demand episodes out")
    def _():
        st, _, b = get("/playlist.m3u")
        n = b.count(b"#EXTINF")
        assert n < 60000, n
        return "%d entries, %.1f MB" % (n, len(b) / 1e6)

    @check("Large: XMLTV still valid")
    def _():
        t0 = time.time()
        st, _, b = get("/xmltv.php")
        root = ET.fromstring(b)
        return "%d channels, %d programmes, %.1f MB, %.1f s" % (len(list(root.iter("channel"))), len(list(root.iter("programme"))),
                                                                len(b) / 1e6, time.time() - t0)

    if A.walk:
        @check("Large walk: all 1,132 pages of ENGLISH | TV SHOWS, no gaps or repeats")
        def _():
            p = Portal().login()
            cid = next(c["id"] for c in p.js("series", "get_categories") if c["title"] == "ENGLISH | TV SHOWS")
            t0, ids, page = time.time(), [], 1
            while True:
                d = p.js("series", "get_ordered_list", category=cid, p=page)["data"]
                if not d:
                    break
                ids += [x["id"] for x in d]
                page += 1
            eq(len(ids), 15844, "shows"); eq(len(set(ids)), 15844, "unique")
            return "%d pages in %.1f s" % (page - 1, time.time() - t0)
    config({})


def run_replica():
    """T-357 set L: the shape that made "Michael" play in French (T-356), replayed from the real portal's snapshot."""
    import subprocess
    config({"profile": "replica"})
    pt = Portal().login()

    def names(cat, sortby="added", p=1, **extra):
        d = pt.js("vod", "get_ordered_list", category=cat, sortby=sortby, p=p, **extra)
        return [x["name"].strip() for x in d["data"]], d

    @check("Replica: categories and live channels as on the portal")
    def _():
        cats = pt.js("vod", "get_categories")
        eq(len(cats) - 1, 124, "movie categories"); eq(pt.js("series", "get_categories"), False, "series area")
        live = pt.js("itv", "get_all_channels")
        assert live["total_items"] > 10000, live["total_items"]
        return "%d categories, %d channels" % (len(cats) - 1, live["total_items"])

    @check("Replica L: French version on page 1, English deep in its category")
    def _():
        fr, d313 = names("313"); en, d134 = names("134")
        assert "Michael 4K (French)" in fr, fr
        assert not any(n.startswith("Michael") for n in en), en
        eq(d134["total_items"], 1150, "ENGLISH MOVIES | 4K size")
        return "FRENCH | 4K page 1 has it; ENGLISH MOVIES | 4K (1150) page 1 does not"

    @check("Replica L: search= is ignored, sortby=name pages A to Z")
    def _():
        a, _ = names("134"); b, _ = names("134", search="Michael")
        eq(a, b, "search ignored")
        p1, d = names("134", sortby="name")
        last = (d["total_items"] + d["max_page_items"] - 1) // d["max_page_items"]
        pl, _ = names("134", sortby="name", p=last)
        assert p1[-1].lower() < pl[0].lower(), (p1[-1], pl[0])
        return "%d pages by name" % last

    @check("Replica L: binary search by name finds the English version in <= 13 requests")
    def _():
        _, d = names("134", sortby="name")
        pages = (d["total_items"] + 13) // 14
        req, lo, hi = 1, 1, pages
        while lo < hi:
            mid = (lo + hi + 1) // 2
            req += 1
            f, _ = names("134", sortby="name", p=mid)
            if f[0].lower() <= "michael":
                lo = mid
            else:
                hi = mid - 1
        found = []
        for p in (lo, lo + 1):
            req += 1
            found += [n for n, x in zip(*[names("134", sortby="name", p=p)[0]] * 2) if n.lower().startswith("michael ")]
        assert "Michael 4K" in found, found
        assert req <= 13, req
        return "%d requests, found %s" % (req, found)

    def files_of(cat, title):
        d = pt.js("vod", "get_ordered_list", category=cat, sortby="name", p=1)
        mid = None
        p, total = 1, d["total_items"]
        while mid is None and (p - 1) * 14 < total:
            for x in pt.js("vod", "get_ordered_list", category=cat, sortby="name", p=p)["data"]:
                if x["name"].strip() == title:
                    mid = x["id"]
            p += 1
        assert mid, title
        return pt.js("vod", "get_ordered_list", movie_id=mid)["data"]

    @check("Replica L: file lists carry the language (PHP-serialized, as on the portal)")
    def _():
        en = files_of("134", "Michael 4K"); fr = files_of("313", "Michael 4K (French)")
        assert '"en"' in en[0]["languages"] and en[0]["name"].startswith("English"), en[0]
        assert '"fr"' in fr[0]["languages"] and fr[0]["name"].startswith("French"), fr[0]
        return "%s | %s" % (en[0]["name"], fr[0]["name"])

    @check("Replica L: each file plays a video whose audio track is tagged with its language")
    def _():
        out = []
        for cat, title, want in (("134", "Michael 4K", "eng"), ("313", "Michael 4K (French)", "fre")):
            f = files_of(cat, title)[0]
            link = pt.js("vod", "create_link", cmd=f["cmd"], series="", forced_storage="undefined", disable_ad="0", download="0")["cmd"]
            url = link.split(" ")[-1]
            r = subprocess.run(["ffprobe", "-v", "error", "-select_streams", "a", "-show_entries", "stream_tags=language",
                                "-of", "csv=p=0", url], capture_output=True, text=True, timeout=60)
            eq(r.stdout.strip(), want, title + " audio tag")
            out.append(want)
        return " / ".join(out)

    @check("Replica L7: a portal that ignores sortby=name is recognizable")
    def _():
        config({"profile": "replica", "replica_name_order": "none"})
        p1, d = names("134", sortby="name")
        last = (d["total_items"] + 13) // 14
        pl, _ = names("134", sortby="name", p=last)
        pairs = sum(1 for a, b in zip(p1, p1[1:]) if a.lower() <= b.lower())
        assert pairs * 3 < (len(p1) - 1) * 2, "page 1 still ordered (%d of %d pairs)" % (pairs, len(p1) - 1)
        config({"profile": "replica"})
        return "page 1 ordered in %d of %d pairs" % (pairs, len(p1) - 1)
    config({})


if __name__ == "__main__":
    try:
        with open(CONFIG) as f:
            before = f.read()
    except OSError:
        before = None
    try:
        get("/player_api.php", {"username": "demo", "password": "demo"})
    except OSError as e:
        sys.exit("mock not reachable at %s (%s); start it first: python3 mock_iptv.py" % (A.base, e))
    try:
        run_small()
        if A.large:
            run_large()
        if A.replica:
            run_replica()
    finally:
        if before is None:
            os.path.exists(CONFIG) and os.remove(CONFIG)
        else:
            with open(CONFIG, "w") as f:
                f.write(before)
    bad = [r for r in RESULTS if not r[0]]
    print("\n%d checks, %d passed, %d failed (%.1f s)" % (len(RESULTS), len(RESULTS) - len(bad), len(bad), sum(r[3] for r in RESULTS)))
    sys.exit(1 if bad else 0)

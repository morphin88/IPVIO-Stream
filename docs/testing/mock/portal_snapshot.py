"""Snapshot of a real Stalker portal's shape for the mock's replica profile (T-238). Run it rarely; the mock replays it.

What it fetches (about as many requests as one playlist load in the app, with a pause between requests):
  - movie and series categories with their real sizes (page 1 of each, sorted by newest, like the app's first load)
  - all live channels and genres (one request each)
  - the file list (with its language field) of up to --files movies from page 1 of the categories
  - the episode list shape of up to 3 series
  - titles named with --find (e.g. "Michael") in the named categories, by name-sorted paging (binary search)
What it never stores: stream addresses, tokens, image addresses, the MAC or any credential. Streams in the replica
come from the mock's own test files. Output: <state>/portal_snapshot.json (git-ignored). Nothing is printed except counts.

Usage: python3 -I portal_snapshot.py --backup <ipvio_backup.json with playlists> [--find Michael --find-cats 134,313]
"""
import argparse, hashlib, json, os, sys, time, urllib.parse as up, urllib.request as ur

ap = argparse.ArgumentParser()
ap.add_argument("--backup", required=True, help="IPVIO backup with playlists (the Stalker entry gives portal and MAC)")
ap.add_argument("--out", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), ".state", "portal_snapshot.json"))
ap.add_argument("--pause", type=float, default=0.35)
ap.add_argument("--files", type=int, default=40)
ap.add_argument("--find", action="append", default=[])
ap.add_argument("--find-cats", default="")
A = ap.parse_args()

UA = "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2 rev: 250 Safari/533.3"
VER = ("ImageDescription: 0.2.18-r23-250; ImageDate: Thu Sep 13 11:31:16 EEST 2018; PORTAL version: 5.6.1; "
       "API Version: JS API version: 343; STB API version: 146; Player Engine version: 0x58c")
url = next(p["url"] for p in json.load(open(A.backup))["playlists"] if p["url"].startswith("stalker:"))
body = url[len("stalker:"):]
i = body.rfind("#mac=")
PORTAL, parts = body[:i], body[i + 5:].split("#")
MAC = parts[0]
KV = dict(p.split("=", 1) for p in parts[1:] if "=" in p)
TOK = [""]
NREQ = [0]
e = up.quote


def call(q):
    time.sleep(A.pause)
    NREQ[0] += 1
    h = {"User-Agent": UA, "X-User-Agent": "Model: MAG250; Link: WiFi", "Referer": PORTAL, "Accept": "*/*",
         "Cookie": "mac=%s; stb_lang=en; timezone=Europe/Berlin" % MAC}
    if TOK[0]:
        h["Authorization"] = "Bearer " + TOK[0]
    b = ur.urlopen(ur.Request(PORTAL + "?" + q + "&JsHttpRequest=1-xml", headers=h), timeout=60).read().decode("utf-8", "replace")
    if "Authorization failed" in b:
        sys.exit("portal answered Authorization failed (another app logged in with this MAC?) after %d requests" % NREQ[0])
    return json.loads(b[b.index("{"):])["js"]


KEEP = ("id", "name", "o_name", "year", "added", "category_id", "has_files", "is_series", "is_movie", "genres_str",
        "rating_imdb", "rating_kinopoisk", "kinopoisk_id", "time", "description", "director", "actors", "country", "age",
        "hd", "high_quality", "censored", "protocol", "series", "lock", "fav", "is_season", "is_episode", "is_file",
        "season_id", "series_number", "languages", "quality", "number", "tv_genre_id", "xmltv_id", "tv_archive",
        "tv_archive_duration", "title")


def clean(d):
    """Only shape and catalogue fields; no addresses, tokens or images. cmd is kept only as its shape."""
    out = {}
    for k, v in d.items():
        if k not in KEEP:
            continue
        if isinstance(v, str):
            if "http" in v or "://" in v:
                continue
            v = v[:300]
        out[k] = v
    c = d.get("cmd")
    if isinstance(c, str):
        out["cmd_shape"] = "url" if "://" in c else c if c.startswith("/media/") else ("empty" if not c else "other")
    out["has_logo"] = bool(d.get("logo") or d.get("screenshot_uri"))
    return out


TOK[0] = call("type=stb&action=handshake&token=&prehash=0")["token"]
sn = KV.get("sn") or hashlib.md5(MAC.encode()).hexdigest()[:13].upper()
dev = KV.get("id1") or hashlib.sha256(MAC.encode()).hexdigest().upper()
call("type=stb&action=get_profile&hd=1&ver=%s&num_banks=2&sn=%s&stb_type=MAG250&client_type=STB&image_version=218"
     "&video_out=hdmi&device_id=%s&device_id2=%s&auth_second_step=1&hw_version=1.7-BD-00&not_valid_token=0&api_signature=262"
     % (e(VER), e(sn), e(dev), e(KV.get("id2") or dev)))

snap = {"taken": time.strftime("%Y-%m-%d %H:%M:%S"), "page_size": 14, "vod": [], "series": [], "files": {}, "episodes": {},
        "found": [], "live_genres": [], "live": []}

genres = call("type=itv&action=get_genres")
snap["live_genres"] = [{"id": str(g.get("id")), "title": g.get("title", "")} for g in genres]
ch = call("type=itv&action=get_all_channels")
data = ch.get("data", []) if isinstance(ch, dict) else ch
snap["live"] = [clean(x) for x in data]
print("live: %d channels in %d genres" % (len(snap["live"]), len(snap["live_genres"])), flush=True)

for typ in ("vod", "series"):
    cats = call("type=%s&action=get_categories" % typ)
    snap[typ + "_categories_answer"] = "list" if isinstance(cats, list) else repr(cats)[:20]
    for c in cats if isinstance(cats, list) else []:
        if not isinstance(c, dict) or c.get("id") == "*":
            continue
        js = call("type=%s&action=get_ordered_list&category=%s&genre=*&sortby=added&hd=0&fav=0&not_ended=0&p=1" % (typ, e(str(c["id"]))))
        items = js.get("data", []) if isinstance(js, dict) else []
        snap["page_size"] = int(js.get("max_page_items", 14) or 14) if isinstance(js, dict) else 14
        snap[typ].append({"id": str(c["id"]), "title": c.get("title", ""), "total": int(js.get("total_items", len(items)) or 0)
                          if isinstance(js, dict) else len(items), "page1": [clean(x) for x in items]})
    print("%s: %d categories, %d titles in total" % (typ, len(snap[typ]), sum(x["total"] for x in snap[typ])), flush=True)

# File lists (language per file): spread over categories so every language is sampled
seen = 0
for cat in snap["vod"]:
    for it in cat["page1"][:2]:
        if seen >= A.files:
            break
        if it.get("has_files"):
            fl = call("type=vod&action=get_ordered_list&movie_id=%s&p=1" % e(str(it["id"])))
            snap["files"][str(it["id"])] = [clean(f) for f in (fl.get("data", []) if isinstance(fl, dict) else [])]
            seen += 1
print("file lists: %d" % len(snap["files"]), flush=True)

for cat in snap["series"][:3]:
    if not cat["page1"]:
        continue
    sid = str(cat["page1"][0]["id"])
    seasons = call("type=series&action=get_ordered_list&movie_id=%s&season_id=0&episode_id=0&p=1" % e(sid))
    sdata = seasons.get("data", []) if isinstance(seasons, dict) else []
    snap["episodes"][sid] = {"seasons": [clean(x) for x in sdata]}
    if sdata:
        first = str(sdata[0].get("id"))
        eps = call("type=series&action=get_ordered_list&movie_id=%s&season_id=%s&episode_id=0&p=1" % (e(sid), e(first)))
        snap["episodes"][sid]["episodes_of_first"] = [clean(x) for x in (eps.get("data", []) if isinstance(eps, dict) else [])]
print("series shapes: %d" % len(snap["episodes"]), flush=True)


def by_name(cat, p):
    return call("type=vod&action=get_ordered_list&category=%s&genre=*&sortby=name&hd=0&fav=0&not_ended=0&p=%d" % (e(cat), p))


for word in A.find:
    target = word.lower()
    for cid in [c for c in A.find_cats.split(",") if c]:
        first = by_name(cid, 1)
        total, per = int(first.get("total_items", 0)), int(first.get("max_page_items", 14)) or 14
        names = [x["name"].strip().lower() for x in first.get("data", [])]
        if not names:
            continue
        asc, lo, hi = names[0] <= names[-1], 1, (total + per - 1) // per
        while lo < hi:
            mid = (lo + hi + 1) // 2
            d = by_name(cid, mid).get("data", [])
            if d and ((d[0]["name"].strip().lower() <= target) == asc):
                lo = mid
            else:
                hi = mid - 1
        for p in (lo - 1, lo, lo + 1):
            if p < 1:
                continue
            for x in by_name(cid, p).get("data", []):
                if x["name"].strip().lower().startswith(target):
                    fl = call("type=vod&action=get_ordered_list&movie_id=%s&p=1" % e(str(x["id"])))
                    snap["files"][str(x["id"])] = [clean(f) for f in (fl.get("data", []) if isinstance(fl, dict) else [])]
                    snap["found"].append(clean(x))
print("found: %s" % [x["name"].strip() for x in snap["found"]], flush=True)

os.makedirs(os.path.dirname(A.out), exist_ok=True)
with open(A.out, "w") as f:
    json.dump(snap, f)
os.chmod(A.out, 0o600)
print("snapshot: %s, %d requests" % (A.out, NREQ[0]))

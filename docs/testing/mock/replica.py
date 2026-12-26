"""Replica profile of the mock (T-357): a real Stalker portal's shape, replayed from portal_snapshot.json.

The snapshot (portal_snapshot.py, git-ignored) holds the portal's categories with their real sizes, the first page of each,
some file lists with their language field, and titles looked up by name. This module answers Stalker requests from it:
  - categories and live channels as on the portal;
  - get_ordered_list sortby=added: the real first page, then generated older titles up to the real size;
  - get_ordered_list sortby=name: the same titles sorted by name (as the portal does; search= is ignored like there);
  - movie_id=<id>: the file list ("English / Ultra high quality (4K)", languages a:1:{i:0;s:2:"en";});
  - create_link /media/file_<id>.mpg: a local test video whose audio track is tagged with the file's language.
No stream address, token or image of the real portal is used. Switches in config.json:
  {"profile": "replica"}               turn it on
  {"replica_name_order": "none"}       the portal ignores sortby=name (pages come in a shuffled order)
  {"replica_search": true}             the portal honours search= (most do not)
  {"replica_plant": ["Dirty Harry"]}   load tests: every third category gets these titles deep inside (page 20 or later)
  {"replica_front": ["Dirty Hairy"]}   search tests: every third category gets these titles on page 1, which the app loads at start
  {"replica_max_total": 70}            index tests: every category has at most this many titles (a full read takes minutes)
"""
import json, os, random, re, threading, time

_lock = threading.Lock()
_state = {"path": None, "mtime": 0, "snap": None, "cats": {}, "byname": {}, "files": {}, "fileid": {}, "movie": {}}

WORDS = ("Silent Harbor Midnight Echo Broken Crown Golden Hour Last Signal Iron Valley Paper Moon Hidden River Cold Fire "
         "Lost City Neon Tide Wild Card Dark Water Black Sun First Light Red Planet Glass House Long Road Blue Ridge "
         "Night Shift Final Cut Steel Rain Crimson Sky Quiet Storm Lucky Strike Open Range Burning Bridge Northern Star").split()
LANG_WORD = {"en": "English", "fr": "French", "hi": "Hindi", "ta": "Tamil", "te": "Telugu", "ml": "Malayalam", "kn": "Kannada",
             "pa": "Punjabi", "gu": "Gujarati", "mr": "Marathi", "bn": "Bangla", "ur": "Urdu", "ar": "Arabic", "es": "Spanish",
             "pt": "Portuguese", "pl": "Polish"}
MEDIA_LANGS = ("en", "fr", "hi")
FILLER_BASE = 90000000   # generated titles: FILLER_BASE + category * 100000 + n (the category can be read back from the id)   # test videos with a tagged audio track; other languages use the untagged one


# Test fixtures added to the snapshot (T-356): the English version of a series whose French version is on page 1 of
# "FRENCH | SERIES", placed deep in "ENGLISH | TV SHOWS" like the English "Michael 4K" (names only, no portal data)
FIXTURES = [{"id": "88000001", "name": "The Cage", "o_name": "The Cage", "year": "2024", "added": "2025-03-01 12:00:00",
             "category_id": "20", "is_series": "1", "has_files": 3, "genres_str": "Drama", "rating_imdb": 7.0}]
EPISODES = 3   # episodes per series season in the replica (one season)


def snapshot_path(state_dir):
    return os.path.join(state_dir, "portal_snapshot.json")


def available(state_dir):
    return os.path.exists(snapshot_path(state_dir))


def lang_of_category(title):
    t = title.upper()
    for code, word in LANG_WORD.items():
        if re.search(r"\b%s\b" % word.upper(), t):
            return code
    return "en" if "ENG" in t else ""


def php_langs(codes):
    return "a:%d:{%s}" % (len(codes), "".join('i:%d;s:%d:"%s";' % (i, len(c), c) for i, c in enumerate(codes)))


def _load(state_dir):
    p = snapshot_path(state_dir)
    m = os.path.getmtime(p)
    if _state["path"] == p and _state["mtime"] == m:
        return _state
    with open(p) as f:
        snap = json.load(f)
    _state.update(path=p, mtime=m, snap=snap, cats={}, byname={}, files={}, fileid={}, movie={})
    for k, v in snap.get("files", {}).items():
        _state["files"][str(k)] = v
    # category of every title the snapshot holds, so a file list does not need every category built
    _state["catof"] = {}
    for c in snap["vod"]:
        for x in c["page1"]:
            _state["catof"].setdefault(str(x["id"]), c["id"])
    have = {str(x["id"]) for x in snap.get("found", [])}
    snap.setdefault("found", []).extend(dict(x) for x in FIXTURES if x["id"] not in have)
    for x in snap.get("found", []):
        _state["catof"].setdefault(str(x["id"]), str(x.get("category_id")))
    return _state


def _filler(cat, n_needed, older_than, seed):
    """Generated titles for the part of a category the snapshot does not hold, older than its first page."""
    r = random.Random(seed)
    lang = lang_of_category(cat["title"])
    suffix = "" if lang in ("en", "") else " (%s)" % LANG_WORD.get(lang, lang)
    q4k = " 4K" if "4K" in cat["title"].upper() else ""
    out = []
    t = older_than
    for i in range(n_needed):
        t -= r.randint(600, 86400)
        name = "%s %s %d%s%s" % (r.choice(WORDS), r.choice(WORDS), r.randint(1, 9999), q4k, suffix)
        out.append({"id": str(FILLER_BASE + seed % 1000 * 100000 + i), "name": name, "o_name": name, "year": str(r.randint(1970, 2026)),
                    "added": time.strftime("%Y-%m-%d %H:%M:%S", time.gmtime(t)), "category_id": cat["id"], "has_files": 1,
                    "genres_str": "Drama", "rating_imdb": round(r.uniform(4, 9), 1), "cmd_shape": "/media/%d.mpg" % (9000000 + i),
                    "filler": True})
    return out


def _ts(added):
    try:
        return time.mktime(time.strptime(added, "%Y-%m-%d %H:%M:%S"))
    except (TypeError, ValueError):
        return 0


def _category_items(st, cid):
    """All titles of a category, newest first (real first page, found titles at their real date, then generated ones)."""
    if cid in st["cats"]:
        return st["cats"][cid]
    snap = st["snap"]
    cat = next((c for c in snap["vod"] if c["id"] == cid), None)
    if cat is None:
        return []
    items = [dict(x) for x in cat["page1"]]
    have = {x["id"] for x in items}
    items += [dict(x) for x in snap.get("found", []) if x.get("category_id") == cid and x["id"] not in have]
    oldest = min((_ts(x.get("added")) for x in cat["page1"] if x.get("added")), default=time.time())
    total = min(cat["total"], st.get("cap") or cat["total"])
    items += _filler(cat, max(0, total - len(items)), oldest, int(cid) if cid.isdigit() else hash(cid) % 1000)
    _plant(st, cid, items)
    items.sort(key=lambda x: _ts(x.get("added")), reverse=True)
    items = _front(st, cid, items)
    st["cats"][cid] = items
    for x in items:
        st["movie"][x["id"]] = (x, cat)
    return items


def _plant(st, cid, items):
    """Load tests: rename generated titles deep in every third category to the names in config "replica_plant"."""
    names = st.get("plant") or []
    seed = int(cid) if cid.isdigit() else hash(cid) % 1000
    if not names or seed % 3 or len(items) < 40:
        return
    # Page 20 or later in a big category; near the end of a small one (replica_max_total), always after page 1
    base = min(280, len(items) - 7 * len(names) - 1)
    for i, n in enumerate(names):
        at = base + i * 7
        if items[at].get("filler"):
            items[at]["name"] = items[at]["o_name"] = "%s (%s)" % (n, cid)


def _front(st, cid, items):
    """Search tests: titles on page 1 of every third category get the names in config "replica_front" (the app loads them at start)."""
    names = st.get("front") or []
    seed = int(cid) if cid.isdigit() else hash(cid) % 1000
    if not names or seed % 3 != 1 or len(items) < 2 * len(names):
        return items
    return [dict(x, name=names[i], o_name=names[i]) if i < len(names) else x for i, x in enumerate(items)]


def _by_name(st, cid, shuffled):
    key = (cid, shuffled)
    if key not in st["byname"]:
        items = sorted(_category_items(st, cid), key=lambda x: x["name"].lower())
        if shuffled:
            items = items[:]
            random.Random(7).shuffle(items)
        st["byname"][key] = items
    return st["byname"][key]


def _page(items, p, per):
    return {"total_items": len(items), "max_page_items": per, "cur_page": p, "selected_item": 0, "data": items[(p - 1) * per: p * per]}


def _row(base, x):
    """A title as the portal sends it (cmd "/media/<id>.mpg", cover from the mock's own images)."""
    r = {k: v for k, v in x.items() if k not in ("cmd_shape", "has_logo", "filler")}
    r["cmd"] = "/media/%s.mpg" % x["id"]
    r["screenshot_uri"] = "%s/img/poster/%s.png" % (base, int(x["id"]) % 100000 if str(x["id"]).isdigit() else 1)
    return r


def _files(st, mid):
    """File list of a movie: from the snapshot when it holds it, otherwise one file in the language of its category."""
    if mid in st["files"]:
        out = []
        for f in st["files"][mid]:
            f = {k: v for k, v in f.items() if k not in ("cmd_shape", "has_logo")}
            f["cmd"] = "/media/file_%s.mpg" % f["id"]
            st["fileid"][str(f["id"])] = _lang_of_file(f)
            out.append(f)
        return out
    x, cat = st["movie"].get(mid, (None, None))
    if x is None:
        return []
    lang = lang_of_category(cat["title"]) or "en"
    fid = "8" + mid
    st["fileid"][fid] = lang
    q = "Ultra high quality (4K)" if "4K" in cat["title"].upper() else "High quality"
    return [{"id": fid, "name": "%s / %s" % (LANG_WORD.get(lang, lang), q), "languages": php_langs([lang]), "quality": "7",
             "is_file": True, "cmd": "/media/file_%s.mpg" % fid}]


def _series_level(st, mid, season_id):
    """A series of this portal (a title with is_series=1 in a movie category): season_id=0 gives its seasons, a season
    id gives that season's episodes, each with a file in the language of the series' category."""
    x, cat = st["movie"].get(mid, (None, None))
    if x is None:
        return []
    if season_id in ("", "0"):
        return [{"id": "%s:1" % mid, "name": "Season 1", "is_season": 1, "series": list(range(1, EPISODES + 1))}]
    lang = lang_of_category(cat["title"]) or "en"
    out = []
    for n in range(1, EPISODES + 1):
        fid = "7%s%02d" % (mid, n)
        st["fileid"][fid] = lang
        out.append({"id": "%s:1:%d" % (mid, n), "name": "Episode %d" % n, "series_number": n, "is_episode": 1,
                    "cmd": "/media/file_%s.mpg" % fid})
    return out


def _lang_of_file(f):
    m = re.findall(r's:\d+:"([a-z]{2,3})"', f.get("languages") or "")
    if m:
        return m[0]
    n = (f.get("name") or "").split("/")[0].strip().lower()
    return next((c for c, w in LANG_WORD.items() if w.lower() == n), "")


def media_lang(fid):
    """Language of the test video for a file id (the tagged files exist for MEDIA_LANGS; others play untagged)."""
    lang = _state["fileid"].get(str(fid), "")
    return lang if lang in MEDIA_LANGS else "und"


def answer(state_dir, base, q, cfg):
    """Answer of the replica for a Stalker request, or None when the generic mock should answer (handshake, profile …)."""
    st = _load(state_dir)
    snap = st["snap"]
    t, a = q.get("type", [""])[0], q.get("action", [""])[0]
    p = int(q.get("p", ["1"])[0] or 1)
    per = int(snap.get("page_size", 14))
    with _lock:
        if t == "itv":
            if a == "get_genres":
                return [{"id": "*", "title": "All"}] + [g for g in snap["live_genres"] if g["id"] != "*"]
            rows = [dict(x, cmd="ffrt %s/replica/live/%d.ts" % (base, i), id=str(x.get("id", i))) for i, x in enumerate(snap["live"])]
            if a == "get_all_channels":
                return {"total_items": len(rows), "data": rows}
            if a == "get_ordered_list":
                g = q.get("genre", ["*"])[0]
                return _page(rows if g in ("*", "") else [x for x in rows if str(x.get("tv_genre_id")) == g], p, per)
            if a in ("get_short_epg", "get_epg_info"):
                return []
            return None
        if t == "series":
            if a == "get_categories":
                return False          # this portal has no series area: shows live in the movie categories
            return []
        if t == "vod":
            if a == "get_categories":
                return [{"id": "*", "title": "All"}] + [{"id": c["id"], "title": c["title"], "alias": c["title"]} for c in snap["vod"]]
            if a == "get_ordered_list":
                mid = q.get("movie_id", [""])[0]
                if mid:
                    if mid not in st["movie"]:     # build the movie's category, so the movie is known
                        cid = st["catof"].get(mid)
                        if cid is None and mid.isdigit() and int(mid) >= FILLER_BASE:
                            cid = str((int(mid) - FILLER_BASE) // 100000)
                        if cid is not None:
                            _category_items(st, cid)
                    x = st["movie"].get(mid, (None, None))[0]
                    if x is not None and str(x.get("is_series")) == "1":
                        return _page(_series_level(st, mid, q.get("season_id", [""])[0]), p, per)
                    return _page(_files(st, mid), p, per)
                cid = q.get("category", ["*"])[0]
                if cid in ("*", ""):
                    cid = snap["vod"][0]["id"]
                search = q.get("search", [""])[0]
                st["plant"] = cfg.get("replica_plant") or []
                st["front"] = cfg.get("replica_front") or []
                if st.get("cap") != cfg.get("replica_max_total"):
                    st["cap"] = cfg.get("replica_max_total")
                    st["cats"] = {}
                if q.get("sortby", ["added"])[0] == "name":
                    items = _by_name(st, cid, cfg.get("replica_name_order") == "none")
                else:
                    items = _category_items(st, cid)
                if search and cfg.get("replica_search"):
                    items = [x for x in items if search.lower() in x["name"].lower()]
                pg = _page(items, p, per)
                pg["data"] = [_row(base, x) for x in pg["data"]]
                return pg
            if a == "create_link":
                cmd = q.get("cmd", [""])[0]
                m = re.search(r"/media/file_(\w+)\.mpg", cmd)
                if m:
                    return {"id": "1", "cmd": "ffrt %s/replica/movie/%s/%s.mp4" % (base, media_lang(m.group(1)), m.group(1))}
                m = re.search(r"/media/(\d+)\.mpg", cmd)
                if m:   # the plain movie command: this portal answers without an address (the app then asks for the file)
                    return {"id": "1", "cmd": ""}
            return None
    return None

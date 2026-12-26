"""Mock IPTV provider for testing IPVIO Stream on the Android TV emulator. No real provider or account needed.

One process answers as all source types the app supports, from the same catalogue (mockdata.py):
  Xtream    http://10.0.2.2:PORT/get.php?username=demo&password=demo&type=m3u_plus   (+ player_api.php, xmltv.php)
  M3U       http://10.0.2.2:PORT/playlist.m3u      plain M3U with catch-up attributes and url-tvg
  XMLTV     http://10.0.2.2:PORT/xmltv.php          guide for every channel with a tvg-id, yesterday to +2 days
  Stalker   portal http://10.0.2.2:PORT/c/  (any MAC)
  Images    /img/logo/<id>.png, /img/poster/<id>.png   (generated, one colour per id)
  Video     live: endless MPEG-TS from ffmpeg (each quality at its real size); movies/episodes: files with Range support

Faults are read from <state>/config.json on every request (edit it while the app runs):
  {"down": true}                 every API request answers 503
  {"auth": "fail"}               Xtream user_info auth=0, Stalker profile status 2
  {"profile_status": 1}          Stalker account blocked
  {"slow_ms": 3000}              every API answer waits this long
  {"live_extra": 10000}          10,000 filler channels on top (large list, memory)
  {"vod": false}                 no movies and series
  {"epg": false}                 xmltv.php answers 404
  {"vod_stall_after_kb": 2048}   a movie or episode stops sending after this many KB and keeps the connection open
                                 (a provider that stalls mid-film). Only the first request per URL stalls; a new request
                                 for the same URL (a reconnect) is served normally. Restart the server to arm it again.
  {"vod_long": true}             movies and episodes are a 10 minute video: with the normal 60 s ones a title counts as watched to the
                                 end before a place is kept ("Continue watching")
  {"vod_dead_after_kb": 2048}    a movie or episode never sends more than a trickle beyond this place of the file, on every
                                 request: a stall that no reconnect repairs
  {"stalker_link_fail": "text"}  create_link gives no address when the title's command contains the text ("" = off)
  {"vod_trickle": true}          with vod_stall_after_kb: instead of going silent, send 1 KB every 5 s (a throttled link;
                                 the player's read timeout never fires, it just keeps buffering)
  {"refuse_ua": "VLC/"}          the same requests answer 403 when the User-Agent contains it (#478)
  {"require_ua": "VLC/"}         live, movie, series and timeshift requests answer 403 unless the User-Agent contains it
  {"profile": "large"}           provider-sized catalogue on top (mockdata.build_large): ~5,200 channels, ~40,000 movies,
                                 ~45,000 series in 54 categories, "ENGLISH | TV SHOWS" alone 15,844 (portal paging 14)
  {"auth": "expired"}            Xtream user_info status "Expired" with an end date in the past
  {"stalker_auth_failed": true}  every Stalker request after the handshake answers "Authorization failed." (MAC not
                                 active, subscription ended)
  {"stalker_single_device": true} only the newest handshake token of a MAC works; an older one gets "Authorization
                                 failed." (a second box or app logged in with the same MAC)
  {"stalker_no_all_channels": true} get_all_channels is empty; channels only page by page
  {"stalker_page": 14}           Stalker page size (max_page_items)
  {"rate_limit_rps": 5}          more than 5 API requests per second answer 429 with Retry-After: 1
  {"epg_cut": true}              xmltv.php promises the whole guide and closes the connection half way (T-611)
  {"list_cut": true}             playlist and catalogue answers (get.php, playlist.m3u, get_*_streams, get_series,
                                 get_all_channels) are cut off half way
  {"net_down": true}             dropout: running streams end at once, every new request is closed without an answer
  {"max_streams": 1}             stream limit: a video request while this many streams run answers 403
  {"stalker_expire": 1}          all portal tokens given out before this value changed are dead ("Authorization failed.")
Every video request is logged with its User-Agent.
Usage: python3 mock_iptv.py [--port 8098] [--state DIR] [--media DIR] [--make-media]
Without ffmpeg, live channels are a ready-made file played in a loop (tsloop.py); make the files once with
--make-media on a machine that has ffmpeg.
"""
import argparse, hashlib, html, json, os, re, struct, subprocess, sys, threading, time, zlib
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse, parse_qs, unquote

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import shutil  # noqa: E402

import mockdata  # noqa: E402
import tsloop  # noqa: E402
import replica  # noqa: E402

ap = argparse.ArgumentParser()
ap.add_argument("--port", type=int, default=8098)
ap.add_argument("--state", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), ".state"))
ap.add_argument("--media", help="folder with the videos (default: <state>/media)")
ap.add_argument("--make-media", action="store_true", help="make every video, then stop (needs ffmpeg)")
ARGS = ap.parse_args()
STATE = os.path.abspath(ARGS.state)
MEDIA = os.path.abspath(ARGS.media or os.path.join(STATE, "media"))
os.makedirs(MEDIA, exist_ok=True)
os.makedirs(STATE, exist_ok=True)
FFMPEG = "ffmpeg"
PER = 14   # Stalker page size

# Video files used for movies and episodes: name -> (width, height). "uhd_crop" is a cinema-wide 4K film (3828x1596).
LONG_LOCK = threading.Lock()
VIDEOS = {"hd": (1280, 720), "fhd": (1920, 1080), "wide": (1916, 800), "uhd_crop": (3828, 1596)}
LIVE_SIZE = {"HD": (1280, 720), "FHD": (1920, 1080), "4K": (3840, 2160), None: (1280, 720)}


STALLED = set()            # files that already stalled once (vod_stall_after_kb)
STALLED_LOCK = threading.Lock()


def cfg():
    try:
        with open(os.path.join(STATE, "config.json")) as f:
            return json.load(f)
    except (OSError, ValueError):
        return {}


_cat_lock = threading.Lock()
_cat = {}


def catalogue():
    c = cfg()
    key = (int(c.get("live_extra", 0)), c.get("profile", "small"))
    with _cat_lock:
        if _cat.get("key") != key:
            t0 = time.time()
            ch, mv, se = mockdata.build(key[0], key[1])
            _cat.clear()
            _cat.update(key=key, ch=ch, mv=mv, se=se, chid={x.id: x for x in ch}, mvid={x.id: x for x in mv},
                        seid={x.id: x for x in se}, idx={"ch": index(ch), "mv": index(mv), "se": index(se)}, cache={})
            print("catalogue %s: %d channels, %d movies, %d series (%.1f s)" % (key[1], len(ch), len(mv), len(se), time.time() - t0),
                  flush=True)
        return _cat


def index(items):
    """Category index of a list: (group -> category id, [(id, group)] in order, category id -> items)."""
    gid, order, by = {}, [], {}
    for it in items:
        if it.group not in gid:
            gid[it.group] = str(len(gid) + 1)
            order.append((gid[it.group], it.group))
        by.setdefault(gid[it.group], []).append(it)
    return gid, order, by


def cached(name, make):
    """Answer [name] made once per catalogue (big lists are expensive to build and to turn into JSON)."""
    cat = catalogue()
    box = cat["cache"]
    if name not in box:
        box[name] = make()
    return box[name]


# Test tones are quiet (about -30 dB): device tests run on TVs in living rooms.
TONE_VOLUME = 0.03

LANG_MEDIA = {"en": ("eng", 440), "fr": ("fre", 660), "hi": ("hin", 880), "und": (None, 550)}


def ensure_lang_videos():
    """T-357: one test video per audio language, its track tagged like a provider's file ("fre" as on the real portal).
    Each language has its own tone (en 440 Hz, fr 660 Hz, hi 880 Hz, untagged 550 Hz), so the language is audible too."""
    for lang, (tag, hz) in LANG_MEDIA.items():
        p = os.path.join(MEDIA, "lang_%s.mp4" % lang)
        if os.path.exists(p):
            continue
        print("making", os.path.basename(p), flush=True)
        subprocess.run([FFMPEG, "-v", "error", "-y", "-f", "lavfi", "-i", "testsrc2=size=1280x720:rate=25:duration=60",
                        "-f", "lavfi", "-i", "sine=frequency=%d:duration=60" % hz, "-af", "volume=%s" % TONE_VOLUME, "-c:v", "libx264", "-preset", "veryfast",
                        "-pix_fmt", "yuv420p", "-b:v", "1500k", "-c:a", "aac", "-shortest"]
                       + (["-metadata:s:a:0", "language=" + tag] if tag else []) + ["-movflags", "+faststart", p], check=True)


def long_video(path, c):
    """[path], or with "vod_long" a 10 minute video (made at the first use)."""
    if not c.get("vod_long"):
        return path
    p = os.path.join(MEDIA, "long.mp4")
    with LONG_LOCK:
        if not os.path.exists(p):
            tmp = p + ".part"
            subprocess.run([FFMPEG, "-v", "error", "-y", "-f", "lavfi", "-i", "testsrc2=size=1280x720:rate=25:duration=600",
                            "-f", "lavfi", "-i", "sine=frequency=440:duration=600", "-af", "volume=%s" % TONE_VOLUME, "-c:v", "libx264",
                            "-preset", "ultrafast", "-pix_fmt", "yuv420p", "-b:v", "500k", "-c:a", "aac", "-shortest", "-movflags",
                            "+faststart", "-f", "mp4", tmp], check=True)
            os.replace(tmp, p)
    return p


def ensure_videos():
    """Makes the movie files once (60 s test pattern with a tone, H.264/AAC). Takes about a minute the first time."""
    for name, (w, h) in VIDEOS.items():
        for ext in ("mp4", "mkv"):
            p = os.path.join(MEDIA, "%s.%s" % (name, ext))
            if os.path.exists(p):
                continue
            print("making", os.path.basename(p), flush=True)
            subprocess.run([FFMPEG, "-v", "error", "-y", "-f", "lavfi", "-i", "testsrc2=size=%dx%d:rate=25:duration=60" % (w, h),
                            "-f", "lavfi", "-i", "sine=frequency=440:duration=60", "-af", "volume=%s" % TONE_VOLUME, "-c:v", "libx264",
                            "-preset", "veryfast", "-pix_fmt", "yuv420p", "-b:v", "2M" if w < 3000 else "6M", "-c:a", "aac", "-shortest"]
                           + (["-movflags", "+faststart"] if ext == "mp4" else []) + [p], check=True)


# Images ---------------------------------------------------------------------------------------------------------------
def png(w, h, seed, stripes):
    """A small PNG: a colour gradient picked from [seed], with diagonal stripes for posters. No image library needed."""
    d = hashlib.md5(seed.encode()).digest()
    r0, g0, b0 = d[0], d[1], d[2]
    rows = []
    for y in range(h):
        row = bytearray([0])
        for x in range(w):
            k = (y * 255) // max(1, h - 1)
            s = 40 if stripes and ((x + y) // 12) % 2 else 0
            row += bytes(((r0 + k // 3 + s) % 256, (g0 + s) % 256, (b0 + 255 - k // 3) % 256))
        rows.append(bytes(row))
    raw = zlib.compress(b"".join(rows), 6)

    def chunk(t, data):
        return struct.pack(">I", len(data)) + t + data + struct.pack(">I", zlib.crc32(t + data) & 0xffffffff)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)) + chunk(b"IDAT", raw) + chunk(b"IEND", b"")


_img_cache = {}


def image(kind, ident):
    key = (kind, ident)
    if key not in _img_cache:
        _img_cache[key] = png(160, 90, "logo" + ident, False) if kind == "logo" else png(200, 300, "poster" + ident, True)
    return _img_cache[key]


# Xtream ---------------------------------------------------------------------------------------------------------------
def groups(items):
    """(group -> category id, [(id, group)]) of one of the catalogue lists, from the index."""
    cat = catalogue()
    key = "ch" if items is cat["ch"] else "mv" if items is cat["mv"] else "se" if items is cat["se"] else None
    if key:
        gid, order, _ = cat["idx"][key]
        return gid, order
    gid, order, _ = index(items)
    return gid, order


def x_live(base, cat):
    gid, _ = groups(cat["ch"])
    return [{"num": i + 1, "name": c.name, "stream_type": "live", "stream_id": c.id,
             "stream_icon": "%s/img/logo/%d.png" % (base, c.id) if c.logo else "", "epg_channel_id": c.epg or "",
             "added": "1790000000", "category_id": gid[c.group], "tv_archive": 1 if c.archive else 0,
             "tv_archive_duration": c.archive} for i, c in enumerate(cat["ch"])]


def x_vod(base, cat):
    gid, _ = groups(cat["mv"])
    return [{"num": i + 1, "name": m.title, "stream_type": "movie", "stream_id": m.id, "year": str(m.year),
             "stream_icon": "%s/img/poster/%d.png" % (base, m.id) if m.poster else "", "rating": str(m.rating),
             "added": str(m.added), "category_id": gid[m.group], "container_extension": m.ext} for i, m in enumerate(cat["mv"])]


def x_series(base, cat):
    gid, _ = groups(cat["se"])
    return [{"num": i + 1, "name": s.title, "series_id": s.id, "cover": "%s/img/poster/%d.png" % (base, s.id),
             "plot": s.plot, "genre": s.genre, "rating": str(s.rating), "releaseDate": "%d-03-01" % s.year,
             "category_id": gid[s.group], "last_modified": "1790000000"} for i, s in enumerate(cat["se"])]


def episode_id(sid, season, ep):
    return sid * 10000 + season * 100 + ep


# T-387: episode names as a provider sends them, some in Arabic; None = only the series name and the episode mark
EPISODE_NAMES = ["The Arrival", "Old Friends", "الحلقة الثالثة", None, "A Quiet Night", "العودة إلى البيت", "Crossroads"]


def episode_title(s, season, e):
    name = EPISODE_NAMES[(e - 1) % len(EPISODE_NAMES)]
    return "%s S%02dE%02d%s" % (s.title, season, e, " - " + name if name else "")


def x_series_info(base, s):
    eps = {}
    for season, nums in s.seasons.items():
        eps[str(season)] = [{"id": str(episode_id(s.id, season, e)), "episode_num": e, "season": season,
                             "title": episode_title(s, season, e), "container_extension": "mp4",
                             "info": {"duration_secs": 60, "plot": "Episode %d of season %d." % (e, season),
                                      "movie_image": "%s/img/poster/%d.png" % (base, episode_id(s.id, season, e))}} for e in nums]
    return {"seasons": [{"season_number": n, "name": "Season %d" % n if n else "Specials", "episode_count": len(v)}
                        for n, v in sorted(s.seasons.items())],
            "info": {"name": s.title, "cover": "%s/img/poster/%d.png" % (base, s.id), "plot": s.plot, "genre": s.genre,
                     "rating": str(s.rating), "releaseDate": "%d-03-01" % s.year, "cast": "", "director": ""},
            "episodes": eps}


def x_vod_info(base, m):
    return {"info": {"name": m.title, "plot": m.plot, "description": m.plot, "director": m.director, "cast": ", ".join(m.cast),
                     "genre": m.genre, "rating": str(m.rating), "releasedate": "%d-05-01" % m.year, "duration_secs": m.minutes * 60,
                     "duration": "%02d:%02d:00" % divmod(m.minutes, 60), "movie_image": "%s/img/poster/%d.png" % (base, m.id),
                     "backdrop_path": ["%s/img/poster/%d.png" % (base, m.id)]},
            "movie_data": {"stream_id": m.id, "name": m.title, "container_extension": m.ext}}


def epg_rows(c, now, limit=None):
    rows = mockdata.guide(c, now - 86400, now + 2 * 86400)
    if limit:
        rows = [x for x in rows if x[1] > now][:limit]
    import base64
    b = lambda s: base64.b64encode(s.encode()).decode()
    return [{"id": str(i), "epg_id": c.epg, "title": b(t), "description": b(d), "lang": "en", "channel_id": c.epg,
             "start": time.strftime("%Y-%m-%d %H:%M:%S", time.gmtime(s)), "end": time.strftime("%Y-%m-%d %H:%M:%S", time.gmtime(e)),
             "start_timestamp": str(s), "stop_timestamp": str(e), "now_playing": 1 if s <= now < e else 0,
             "has_archive": 1 if c.archive and e < now else 0} for i, (s, e, t, d, _) in enumerate(rows)]


def player_api(base, q):
    c, cat = cfg(), catalogue()
    action = q.get("action", [""])[0]
    if not action:
        auth = c.get("auth")
        ok = auth != "fail"
        status = "Expired" if auth == "expired" else "Active" if ok else "Disabled"
        exp = "1700000000" if auth == "expired" else "1893456000"
        return {"user_info": {"username": "demo", "auth": 1 if ok else 0, "status": status,
                              "exp_date": exp, "is_trial": "0", "active_cons": "0", "max_connections": "2"},
                "server_info": {"url": base.split("//")[1].split(":")[0], "port": base.rsplit(":", 1)[-1], "server_protocol": "http",
                                "timezone": "UTC", "timestamp_now": int(time.time())}}
    vod = c.get("vod", True)
    want = q.get("category_id", [""])[0]   # Xtream lets the app ask for one category only

    def only(rows):
        return [x for x in rows if str(x["category_id"]) == want] if want else rows
    if action == "get_live_categories":
        return [{"category_id": i, "category_name": n, "parent_id": 0} for i, n in groups(cat["ch"])[1]]
    if action == "get_live_streams":
        return only(cached("x_live" + base, lambda: x_live(base, cat)))
    if action == "get_vod_categories":
        return [{"category_id": i, "category_name": n, "parent_id": 0} for i, n in groups(cat["mv"])[1]] if vod else []
    if action == "get_vod_streams":
        return only(cached("x_vod" + base, lambda: x_vod(base, cat))) if vod else []
    if action == "get_series_categories":
        return [{"category_id": i, "category_name": n, "parent_id": 0} for i, n in groups(cat["se"])[1]] if vod else []
    if action == "get_series":
        return only(cached("x_series" + base, lambda: x_series(base, cat))) if vod else []
    if action == "get_vod_info":
        m = cat["mvid"].get(int(q.get("vod_id", ["0"])[0] or 0))
        return x_vod_info(base, m) if m else {}
    if action == "get_series_info":
        s = cat["seid"].get(int(q.get("series_id", ["0"])[0] or 0))
        return x_series_info(base, s) if s else {}
    if action in ("get_short_epg", "get_simple_data_table"):
        ch = cat["chid"].get(int(q.get("stream_id", ["0"])[0] or 0))
        if not ch or not ch.epg:
            return {"epg_listings": []}
        return {"epg_listings": epg_rows(ch, int(time.time()), int(q.get("limit", ["4"])[0]) if action == "get_short_epg" else None)}
    return {}


def m3u(base, xtream):
    cat = catalogue()
    user = "/demo/demo" if xtream else "/m3u/m3u"
    out = ['#EXTM3U url-tvg="%s/xmltv.php?username=demo&password=demo"' % base]
    for c in cat["ch"]:
        a = ['tvg-id="%s"' % (c.epg or ""), 'tvg-name="%s"' % c.name.replace('"', "'")]
        if c.logo:
            a.append('tvg-logo="%s/img/logo/%d.png"' % (base, c.id))
        a.append('group-title="%s"' % c.group)
        if c.archive:
            a.append('catchup="%s" catchup-days="%d"' % ("xc" if xtream else "default", c.archive))
            if not xtream:
                a.append('catchup-source="%s/timeshift%s/{duration}/{Y}-{m}-{d}:{H}-{M}/%d.ts"' % (base, user, c.id))
        out.append("#EXTINF:-1 %s,%s" % (" ".join(a), c.name))
        out.append("%s/live%s/%d.ts" % (base, user, c.id))
    if cfg().get("vod", True):
        for m in cat["mv"]:
            logo = ' tvg-logo="%s/img/poster/%d.png"' % (base, m.id) if m.poster else ""
            out.append('#EXTINF:-1%s group-title="%s",%s (%d)' % (logo, m.group, m.title, m.year))
            out.append("%s/movie%s/%d.%s" % (base, user, m.id, m.ext))
        for s in cat["se"]:
            if s.lazy:   # large catalogue: hundreds of thousands of episodes would make the list unusable
                continue
            for season, nums in sorted(s.seasons.items()):
                for e in nums:
                    out.append('#EXTINF:-1 tvg-logo="%s/img/poster/%d.png" group-title="%s",%s S%02dE%02d' % (base, s.id, s.group, s.title, season, e))
                    out.append("%s/series%s/%d.mp4" % (base, user, episode_id(s.id, season, e)))
    return "\n".join(out) + "\n"


def xmltv():
    cat, now = catalogue(), int(time.time())
    fmt = lambda t: time.strftime("%Y%m%d%H%M%S +0000", time.gmtime(t))
    out = ['<?xml version="1.0" encoding="UTF-8"?>', '<tv generator-info-name="ipvio-mock">']
    with_epg = [c for c in cat["ch"] if c.epg]
    for c in with_epg:
        out.append('<channel id="%s"><display-name>%s</display-name></channel>' % (c.epg, html.escape(c.name)))
    for c in with_epg:
        for s, e, t, d, k in mockdata.guide(c, now - 86400, now + 2 * 86400):
            out.append('<programme start="%s" stop="%s" channel="%s"><title>%s</title><desc>%s</desc><category>%s</category></programme>'
                       % (fmt(s), fmt(e), c.epg, html.escape(t), html.escape(d), k))
    out.append("</tv>")
    return "\n".join(out)


# Stalker --------------------------------------------------------------------------------------------------------------
AUTH_FAILED = object()     # answer with the bare text real portals send when they reject the session
TOKENS = {}                # MAC -> newest token (stalker_single_device: an older token is rejected)
TOKENS_LOCK = threading.Lock()
_token_no = [0]


def s_page(items, p, per):
    return {"total_items": len(items), "max_page_items": per, "cur_page": p, "selected_item": 0,
            "data": items[(p - 1) * per: p * per]}


def channel_cmd(base, cid):
    """Every second channel has a placeholder as on many real portals: only create_link knows its address."""
    return "ffrt http://localhost/ch/%d_" % cid if cid % 2 else "ffrt %s/live/stalker/mock/%d.ts" % (base, cid)


def s_live_rows(base, cat):
    gid = cat["idx"]["ch"][0]
    return [{"id": str(x.id), "name": x.name, "number": str(i + 1), "cmd": channel_cmd(base, x.id),
             "tv_genre_id": gid[x.group], "xmltv_id": x.epg or "", "logo": "%s/img/logo/%d.png" % (base, x.id) if x.logo else "",
             "tv_archive": "1" if x.archive else "0", "tv_archive_duration": str(x.archive * 24)} for i, x in enumerate(cat["ch"])]


def s_movie(base, m):
    return {"id": str(m.id), "name": m.title, "year": str(m.year), "rating_imdb": str(m.rating), "description": m.plot,
            "director": m.director, "actors": ", ".join(m.cast), "genres_str": m.genre, "time": str(m.minutes),
            "screenshot_uri": "%s/img/poster/%d.png" % (base, m.id) if m.poster else "",
            "cmd": "ffrt %s/movie/stalker/mock/%d.%s" % (base, m.id, m.ext), "added": time.strftime("%Y-%m-%d %H:%M:%S", time.gmtime(m.added))}


def s_series(base, s):
    return {"id": str(s.id), "name": s.title, "is_series": "1", "description": s.plot, "year": str(s.year),
            "rating_imdb": str(s.rating), "genres_str": s.genre, "screenshot_uri": "%s/img/poster/%d.png" % (base, s.id),
            "cmd": "", "series": []}


_expire = {"value": None, "dead_until": 0}


def session_ok(c, mac, auth_header):
    """False when the portal would answer "Authorization failed" for this request (see the config switches)."""
    if c.get("stalker_auth_failed"):
        return False
    with TOKENS_LOCK:
        if c.get("stalker_expire") != _expire["value"]:
            _expire.update(value=c.get("stalker_expire"), dead_until=_token_no[0] if c.get("stalker_expire") else 0)
        dead = _expire["dead_until"]
    if dead:
        given = re.search(r"mocktoken(\d+)", auth_header or "")
        if not given or int(given.group(1)) <= dead:
            return False
    if c.get("stalker_single_device"):
        token = (auth_header or "").replace("Bearer", "").strip()
        with TOKENS_LOCK:
            return bool(token) and TOKENS.get(mac) == token
    return True


def stalker(base, q, mac="", auth_header=""):
    c, cat = cfg(), catalogue()
    t, a = q.get("type", [""])[0], q.get("action", [""])[0]
    p = int(q.get("p", ["1"])[0] or 1)
    per = int(c.get("stalker_page", PER))
    if a == "handshake":
        with TOKENS_LOCK:   # every login gets a new token; with stalker_single_device only the newest one works
            _token_no[0] += 1
            token = "mocktoken%d" % _token_no[0]
            TOKENS[mac] = token
        return {"token": token, "random": "0"}
    if not session_ok(c, mac, auth_header):
        return AUTH_FAILED
    if a == "get_profile":
        return {"id": "1", "status": 2 if c.get("auth") == "fail" else c.get("profile_status", 0), "name": "Mock"}
    if c.get("profile") == "replica" and replica.available(STATE):   # T-357: a real portal's shape from portal_snapshot.json
        ans = replica.answer(STATE, base, q, c)
        if ans is not None:
            return ans
    if a == "create_link":
        cmd = q.get("cmd", [""])[0]
        if c.get("stalker_link_fail") and c["stalker_link_fail"] in cmd:
            print("    LINK REFUSED: %s" % cmd, flush=True)
            return {"id": "1", "cmd": ""}
        ph = re.search(r"//localhost/ch/(\d+)_", cmd)
        if ph:
            return {"id": "1", "cmd": "ffrt %s/live/stalker/mock/%s.ts" % (base, ph.group(1))}
        m = re.search(r"(https?://\S+)", cmd)
        return {"id": "1", "cmd": "ffrt " + m.group(1) if m else cmd}
    if t == "itv":
        gid, gl, by = cat["idx"]["ch"]
        if a == "get_genres":
            return [{"id": "*", "title": "All"}] + [{"id": i, "title": n} for i, n in gl]
        chans = cached("s_live" + base, lambda: s_live_rows(base, cat))
        if a == "get_all_channels":
            if c.get("stalker_no_all_channels"):   # portals that only hand out channels page by page
                return {"total_items": 0, "data": []}
            return {"total_items": len(chans), "data": chans}
        if a == "get_ordered_list":
            g = q.get("genre", ["*"])[0]
            return s_page(chans if g in ("*", "") else [x for x in chans if x["tv_genre_id"] == g], p, per)
        if a in ("get_short_epg", "get_epg_info"):
            ch = cat["chid"].get(int(q.get("ch_id", ["0"])[0] or 0))
            if not ch or not ch.epg:
                return []
            now = int(time.time())
            return [{"id": str(i), "ch_id": str(ch.id), "name": t2, "descr": d, "start_timestamp": s, "stop_timestamp": e,
                     "t_time": time.strftime("%H:%M", time.gmtime(s)), "t_time_to": time.strftime("%H:%M", time.gmtime(e))}
                    for i, (s, e, t2, d, _) in enumerate(x for x in mockdata.guide(ch, now - 3600, now + 86400) if x[1] > now)][:10]
    if t in ("vod", "series") and not c.get("vod", True):
        return []
    if t == "vod":
        gid, gl, by = cat["idx"]["mv"]
        if a == "get_categories":
            return [{"id": "*", "title": "All"}] + [{"id": i, "title": n} for i, n in gl]
        if a == "get_ordered_list":
            g = q.get("category", ["*"])[0]
            # sortby=added: newest first, like real portals
            ms = cached("s_vod_sorted" + g, lambda: sorted(cat["mv"] if g in ("*", "") else by.get(g, []), key=lambda m: -m.added))
            return s_page([s_movie(base, m) for m in ms[(p - 1) * per: p * per]], 1, per) | {"total_items": len(ms), "cur_page": p}
    if t == "series":
        gid, gl, by = cat["idx"]["se"]
        if a == "get_categories":
            return [{"id": "*", "title": "All"}] + [{"id": i, "title": n} for i, n in gl]
        if a == "get_ordered_list":
            mid = q.get("movie_id", [""])[0]
            if mid:
                s = cat["seid"].get(int(re.sub(r"\D", "", mid.split(":")[0]) or 0))
                if not s:
                    return s_page([], p, per)
                sid = q.get("season_id", ["0"])[0]
                if sid in ("", "0"):
                    return s_page([{"id": "%d:%d" % (s.id, n), "name": "Season %d" % n if n else "Specials", "is_season": True,
                                    "series": []} for n in sorted(s.seasons)], p, per)
                n = int(sid.split(":")[-1])
                return s_page([{"id": str(episode_id(s.id, n, e)), "name": "Episode %d" % e, "is_episode": True, "series_number": e,
                                "cmd": "ffrt %s/series/stalker/mock/%d.mp4" % (base, episode_id(s.id, n, e))}
                               for e in s.seasons.get(n, [])], p, per)
            g = q.get("category", ["*"])[0]
            ss = cat["se"] if g in ("*", "") else by.get(g, [])
            return s_page([s_series(base, x) for x in ss[(p - 1) * per: p * per]], 1, per) | {"total_items": len(ss), "cur_page": p}
    return {}


_rate = {"sec": 0, "n": 0}
# Load tests: API requests being answered right now, and the most at once since the start (written to the log line)
_flight = {"now": 0, "max": 0}
_flight_lock = threading.Lock()
_rate_lock = threading.Lock()


def allow(rps):
    """Simple provider rate limit over all API requests: at most [rps] per second, the rest get 429."""
    with _rate_lock:
        now = int(time.time())
        if _rate["sec"] != now:
            _rate.update(sec=now, n=0)
        _rate["n"] += 1
        return _rate["n"] <= rps


# Streams --------------------------------------------------------------------------------------------------------------
def media_for(kind, ident):
    cat = catalogue()
    if kind == "movie":
        m = cat["mvid"].get(ident)
        return ("uhd_crop" if m and m.video == "uhd_crop" else m.video if m else "fhd"), (m.ext if m else "mp4")
    return "hd", "mp4"


HAVE_FFMPEG = shutil.which(FFMPEG) is not None and not os.environ.get("MOCK_NO_FFMPEG")
STREAMS_LOCK = threading.Lock()
_streams = 0
_live_cache = {}
LIVE_LOCK = threading.Lock()


def live_file(w, h):
    """The live stream of size w x h as a ready-made file (made with ffmpeg at the first use when there is ffmpeg)."""
    p = os.path.join(MEDIA, "live_%dx%d.ts" % (w, h))
    with LIVE_LOCK:
        if not os.path.exists(p):
            rate = 15 if w > 3000 else 25
            subprocess.run([FFMPEG, "-v", "error", "-y", "-f", "lavfi", "-i", "testsrc2=size=%dx%d:rate=%d:duration=30" % (w, h, rate),
                            "-f", "lavfi", "-i", "sine=frequency=440:duration=30", "-af", "volume=%s" % TONE_VOLUME, "-c:v", "libx264",
                            "-preset", "veryfast", "-g", str(rate * 2), "-pix_fmt", "yuv420p", "-b:v", "6M" if w > 3000 else "2M",
                            "-c:a", "aac", "-shortest", "-f", "mpegts", p + ".part"], check=True)
            os.replace(p + ".part", p)
        if p not in _live_cache:
            with open(p, "rb") as f:
                _live_cache[p] = tsloop.parse(f.read())
        return _live_cache[p]


class H(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def do_HEAD(self):
        self.route(False)

    def do_GET(self):
        self.route(True)

    def route(self, body):
        u = urlparse(self.path)
        q = parse_qs(u.query)
        c = cfg()
        base = "http://" + (self.headers.get("Host") or "10.0.2.2:%d" % ARGS.port)
        path = u.path
        api = path.endswith(".php") or path.endswith(".m3u")
        extra = " ".join("%s=%s" % (k, q[k][0]) for k in ("category", "sortby", "p", "movie_id", "search") if q.get(k, [""])[0])
        if api:
            with _flight_lock:
                _flight["now"] += 1
                _flight["max"] = max(_flight["max"], _flight["now"])
                extra += " inflight=%d max=%d" % (_flight["now"], _flight["max"])
        print(time.strftime("%H:%M:%S"), self.command, path, q.get("action", [""])[0], q.get("type", [""])[0], extra, flush=True)
        try:
            self.route2(u, q, c, base, path, api, body)
        finally:
            if api:
                with _flight_lock:
                    _flight["now"] -= 1

    def route2(self, u, q, c, base, path, api, body):
        if c.get("net_down"):
            self.close_connection = True
            return
        if api and c.get("down"):
            return self.send(503, b"down", "text/plain", body)
        if api and c.get("slow_ms"):
            time.sleep(c["slow_ms"] / 1000)
        if api and c.get("rate_limit_rps") and not allow(int(c["rate_limit_rps"])):
            self.send_response(429)
            self.send_header("Retry-After", "1")
            self.send_header("Content-Length", "0")
            self.end_headers()
            return
        if path.startswith("/img/"):
            parts = path.split("/")
            return self.send(200, image(parts[2], parts[3].split(".")[0]), "image/png", body)
        cut = bool(c.get("list_cut"))
        if path == "/player_api.php":
            big = q.get("action", [""])[0] in ("get_live_streams", "get_vod_streams", "get_series")
            return self.json(player_api(base, q), body, cut and big)
        if path == "/get.php":
            return self.send(200, cached("m3u_x" + base, lambda: m3u(base, True).encode()), "audio/x-mpegurl", body, cut)
        if path == "/playlist.m3u":
            return self.send(200, cached("m3u_p" + base, lambda: m3u(base, False).encode()), "audio/x-mpegurl", body, cut)
        if path == "/xmltv.php":
            if c.get("epg") is False:
                return self.send(404, b"no guide", "text/plain", body)
            return self.send(200, cached("xmltv%d" % (int(time.time()) // 600), lambda: xmltv().encode()), "application/xml", body,
                             bool(c.get("epg_cut")))
        if path.endswith("load.php") or path.endswith("portal.php"):
            mac = re.search(r"mac=([^;]+)", self.headers.get("Cookie") or "")
            ans = stalker(base, q, unquote(mac.group(1)) if mac else "", self.headers.get("Authorization") or "")
            if ans is AUTH_FAILED:
                return self.send(200, b"Authorization failed.", "text/html", body)
            return self.json({"js": ans}, body, cut and q.get("action", [""])[0] == "get_all_channels")
        if path in ("/c/", "/c", "/stalker_portal/c/"):
            return self.send(200, b"<html>mock portal</html>", "text/html", body)
        m = re.match(r"^/replica/(live|movie)/(?:(\w+)/)?(\w+)\.(\w+)$", path)   # T-357: streams of the replica profile
        if m:
            print("    UA:", self.headers.get("User-Agent") or "(none)", "| Range:", self.headers.get("Range") or "-", flush=True)
            if m.group(1) == "live":
                return self.live(int(m.group(3)) % 1000, body, replica=True)
            return self.file(long_video(os.path.join(MEDIA, "lang_%s.mp4" % m.group(2)), c), body,
                             c.get("vod_stall_after_kb"), bool(c.get("vod_trickle")), c.get("vod_dead_after_kb"))
        m = re.match(r"^/(live|movie|series|timeshift)/(.+)/(\d+)\.(\w+)$", path)
        if m:
            kind, ident = m.group(1), int(m.group(3))
            ua = self.headers.get("User-Agent") or ""
            print("    UA:", ua or "(none)", "| Range:", self.headers.get("Range") or "-", flush=True)
            need = c.get("require_ua")
            if need and need not in ua:
                return self.send(403, b"forbidden user agent", "text/plain", body)
            if c.get("refuse_ua") and c["refuse_ua"] in ua:
                return self.send(403, b"refused user agent", "text/plain", body)
            global _streams
            with STREAMS_LOCK:
                if c.get("max_streams") and body and _streams >= int(c["max_streams"]):
                    print("    STREAM LIMIT: %d running" % _streams, flush=True)
                    return self.send(403, b"too many connections", "text/plain", body)
                _streams += 1
            try:
                return self.video(kind, ident, m.group(4), c, body)
            finally:
                with STREAMS_LOCK:
                    _streams -= 1
        self.send(404, b"not found", "text/plain", body)

    def video(self, kind, ident, asked, c, body):
            if kind in ("live", "timeshift"):
                return self.live(ident, body)
            name, ext = media_for(kind, ident)
            return self.file(long_video(os.path.join(MEDIA, "%s.%s" % (name, "mkv" if asked == "mkv" else ext)), c), body,
                             c.get("vod_stall_after_kb"), bool(c.get("vod_trickle")), c.get("vod_dead_after_kb"))

    def json(self, obj, body, cut=False):
        self.send(200, json.dumps(obj, ensure_ascii=False).encode(), "application/json", body, cut)

    def send(self, status, data, ctype, body, cut=False):
        self.send_response(status)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        if body:
            try:
                if cut:   # the length above promises everything: the client sees a transfer that broke off
                    print("    CUT after %d of %d bytes" % (len(data) // 2, len(data)), flush=True)
                    data = data[:len(data) // 2]
                    self.close_connection = True
                self.wfile.write(data)
            except (BrokenPipeError, ConnectionResetError):
                pass

    def live(self, ident, body, replica=False):
        ch = None if replica else catalogue()["chid"].get(ident)
        if ch is None and not replica:
            return self.send(404, b"no such channel", "text/plain", body)
        if ch is None:   # replica: every channel streams the test pattern in HD
            ch = mockdata.Channel(ident, "replica", "replica")
        if ch.dead in (404, 503):
            return self.send(ch.dead, b"dead link", "text/plain", body)
        self.send_response(200)
        self.send_header("Content-Type", "video/mp2t")
        self.send_header("Connection", "close")
        self.end_headers()
        self.close_connection = True
        if not body:
            return
        if ch.dead == "stall":
            time.sleep(60)
            return
        w, h = LIVE_SIZE.get(ch.quality, LIVE_SIZE[None])
        rate = 15 if w > 3000 else 25
        if not HAVE_FFMPEG:
            def write(b):
                self.wfile.write(b)
            try:
                tsloop.stream(live_file(w, h), write, stop=lambda: bool(cfg().get("net_down")))
            except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError):
                pass
            return
        cmd = [FFMPEG, "-v", "error", "-re", "-f", "lavfi", "-i", "testsrc2=size=%dx%d:rate=%d" % (w, h, rate),
               "-f", "lavfi", "-i", "sine=frequency=%d" % (300 + ident % 500), "-af", "volume=%s" % TONE_VOLUME, "-c:v", "libx264", "-preset", "ultrafast",
               "-tune", "zerolatency", "-g", str(rate * 2), "-pix_fmt", "yuv420p", "-b:v", "3M", "-c:a", "aac", "-f", "mpegts", "pipe:1"]
        proc = subprocess.Popen(cmd, stdout=subprocess.PIPE)
        try:
            while True:
                b = proc.stdout.read(65536)
                if not b or cfg().get("net_down"):
                    break
                self.wfile.write(b)
        except (BrokenPipeError, ConnectionResetError):
            pass
        finally:
            proc.kill()

    def file(self, p, body, stall_kb=None, trickle=False, dead_kb=None):
        size = os.path.getsize(p)
        start, end = 0, size - 1
        m = re.match(r"bytes=(\d*)-(\d*)", self.headers.get("Range") or "")
        if m:
            if m.group(1):
                start = int(m.group(1))
            if m.group(2):
                end = min(int(m.group(2)), size - 1)
            self.send_response(206)
            self.send_header("Content-Range", "bytes %d-%d/%d" % (start, end, size))
        else:
            self.send_response(200)
        self.send_header("Content-Type", "video/x-matroska" if p.endswith(".mkv") else "video/mp4")
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("Content-Length", str(end - start + 1))
        self.end_headers()
        if not body:
            return
        stall_at = None
        if stall_kb:
            with STALLED_LOCK:
                if self.path not in STALLED:   # per requested URL: the test files are shared by many titles
                    STALLED.add(self.path)
                    stall_at = int(stall_kb) * 1024
        if dead_kb:
            stall_at, trickle = max(0, int(dead_kb) * 1024 - start), True
        with open(p, "rb") as f:
            f.seek(start)
            left = end - start + 1
            sent = 0
            try:
                while left > 0:
                    if cfg().get("net_down"):
                        self.close_connection = True
                        return
                    if stall_at is not None and sent >= stall_at:
                        print("    %s after %d KB: %s" % ("TRICKLE" if trickle else "STALL", sent // 1024, self.path), flush=True)
                        if not trickle:
                            time.sleep(600)   # keep the connection open without data, as a stuck provider does
                            return
                        while left > 0:       # throttled: a little data now and then, never enough to play
                            b = f.read(min(1024, left))
                            if not b:
                                return
                            self.wfile.write(b)
                            self.wfile.flush()
                            left -= len(b)
                            time.sleep(5)
                        return
                    b = f.read(min(65536, left) if stall_at is None else min(65536, left, max(1, stall_at - sent)))
                    if not b:
                        break
                    self.wfile.write(b)
                    left -= len(b)
                    sent += len(b)
            except (BrokenPipeError, ConnectionResetError):
                pass

    def log_message(self, *a):
        pass


if __name__ == "__main__":
    ensure_videos()
    ensure_lang_videos()
    if ARGS.make_media:
        long_video("", {"vod_long": True})
        for size in sorted(set(LIVE_SIZE.values())):
            live_file(*size)
        print("media ready in", MEDIA)
        sys.exit(0)
    if not HAVE_FFMPEG:
        for size in sorted(set(LIVE_SIZE.values())):
            live_file(*size)
    ch, mv, se = mockdata.build()
    print("mock IPTV on port %d: %d channels, %d movies, %d series (%d episodes)" % (
        ARGS.port, len(ch), len(mv), len(se), sum(len(v) for s in se for v in s.seasons.values())), flush=True)
    ThreadingHTTPServer(("0.0.0.0", ARGS.port), H).serve_forever()

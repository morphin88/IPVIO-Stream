#!/usr/bin/env python3
"""T-108a: size and query speed of the draft playlist database (docs/tasks/T-108-playlist-database.md).

Input: the tab-separated list written by PlaylistMeasureTest (IPVIO_MEASURE=1 IPVIO_MEASURE_DUMP=<file>).
Builds several schema variants with Python's sqlite3 and prints file sizes and timings.

Only SQL that Android 7 (API 24, platform SQLite 3.9.2) understands is used: no row values "(a, b) > (?, ?)"
(SQLite 3.15), no UPSERT (3.24), no window functions (3.25), no FTS5. Timings are from the machine that runs the
script and are only an indication; a TV stick is many times slower. Ratios between variants are what counts.

Usage: python3 -I t108a-db-measure.py <dump.tsv> <work-dir> [titles]
"""
import os
import random
import sqlite3
import struct
import sys
import time

SERVER_PRE_LEN_MIN = 8


def prefix_of(url):
    """Address up to and including the last '/', like EpisodeTable.prefixOf (server, user, password shared)."""
    if not url:
        return ""
    i = url.rfind("/")
    return url[: i + 1] if i >= SERVER_PRE_LEN_MIN else ""


def load(path, limit):
    rows = []
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            rows.append(p)
            if limit and len(rows) >= limit:
                break
    return rows


def episodes_for(rid, rnd):
    """Generated episodes of one series: 1 to 4 seasons, 6 to 24 episodes each (assumption, see task file)."""
    out = []
    for s in range(1, 1 + rnd.randint(1, 4)):
        for n in range(1, 1 + rnd.randint(6, 24)):
            out.append((s, n, "%d.mkv" % (5_000_000 + rid * 100 + s * 30 + n)))
    return out


def ep_blob(eps):
    """Compact block like EpisodeTable: count, then season/num (int32) and suffix length-prefixed (one shared prefix)."""
    b = bytearray(struct.pack("<I", len(eps)))
    for s, n, suf in eps:
        e = suf.encode()
        b += struct.pack("<IB", (s << 16) | n, len(e)) + e
    return bytes(b)


def build(rows, path, variant):
    if os.path.exists(path):
        os.remove(path)
    db = sqlite3.connect(path, isolation_level=None)
    db.execute("PRAGMA page_size=4096")
    db.execute("PRAGMA journal_mode=WAL")
    db.execute("PRAGMA synchronous=NORMAL")
    split = variant["split"]
    db.execute("CREATE TABLE prefix(id INTEGER PRIMARY KEY, text TEXT NOT NULL)")
    db.execute("CREATE TABLE grp(id INTEGER PRIMARY KEY, name TEXT NOT NULL, kind INT, lang TEXT, ord INT)")
    if split:
        db.execute("""CREATE TABLE item(id TEXT NOT NULL, kind INT, title TEXT, title_norm TEXT, year INT, url_pre INT,
            url_suf TEXT, logo_pre INT, logo_suf TEXT, grp INT, quality TEXT, tvg_id TEXT, lang TEXT, src INT, added INT,
            tmdb INT, ord INT)""")
    else:
        db.execute("""CREATE TABLE item(id TEXT NOT NULL, kind INT, title TEXT, title_norm TEXT, year INT, url TEXT,
            logo TEXT, grp INT, quality TEXT, tvg_id TEXT, lang TEXT, src INT, added INT, tmdb INT, ord INT)""")
    if variant["eps"] == "table":
        db.execute("CREATE TABLE episode(series INT, season INT, num INT, url_pre INT, url_suf TEXT)")
    elif variant["eps"] == "blob":
        db.execute("CREATE TABLE episodes(series INTEGER PRIMARY KEY, pre INT, data BLOB)")
    if variant["fts"]:
        # Contentless FTS4 on the folded title: the "simple" tokenizer is enough because title_norm is already folded
        db.execute("CREATE VIRTUAL TABLE item_fts USING fts4(content='', title_norm)")

    prefixes, groups = {}, {}

    def pre(s):
        p = prefix_of(s)
        if p not in prefixes:
            prefixes[p] = len(prefixes) + 1
            db.execute("INSERT INTO prefix VALUES(?,?)", (prefixes[p], p))
        return prefixes[p], s[len(p):]

    def grp(name, kind, lang):
        k = (name, kind)
        if k not in groups:
            groups[k] = len(groups) + 1
            db.execute("INSERT INTO grp VALUES(?,?,?,?,?)", (groups[k], name, kind, lang, groups[k]))
        return groups[k]

    rnd = random.Random(108)
    t0 = time.perf_counter()
    batch = 5000
    n_eps = 0
    ord_in = {}
    for start in range(0, len(rows), batch):
        db.execute("BEGIN")
        for i in range(start, min(start + batch, len(rows))):
            r = rows[i]
            (rid, kind, title, norm, year, url, logo, group, q, tvg, lang, src, added, tmdb) = r
            kind = int(kind)
            g = grp(group, kind, lang)
            o = ord_in.get(g, 0) + 1
            ord_in[g] = o
            rowid = i + 1
            if split:
                up, us = pre(url)
                lp, ls = pre(logo) if logo else (0, None)
                db.execute("INSERT INTO item(rowid,id,kind,title,title_norm,year,url_pre,url_suf,logo_pre,logo_suf,grp,quality,"
                           "tvg_id,lang,src,added,tmdb,ord) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                           (rowid, rid, kind, title, norm, int(year) or None, up, us, lp, ls, g, q or None, tvg or None, lang,
                            int(src), int(added) or None, int(tmdb) or None, o))
            else:
                db.execute("INSERT INTO item(rowid,id,kind,title,title_norm,year,url,logo,grp,quality,tvg_id,lang,src,added,tmdb,ord)"
                           " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                           (rowid, rid, kind, title, norm, int(year) or None, url, logo or None, g, q or None, tvg or None, lang,
                            int(src), int(added) or None, int(tmdb) or None, o))
            if variant["fts"]:
                db.execute("INSERT INTO item_fts(docid, title_norm) VALUES(?,?)", (rowid, norm))
            if kind == 2 and variant["eps"]:
                eps = episodes_for(rowid, rnd)
                n_eps += len(eps)
                ep_pre, _ = pre(url)
                if variant["eps"] == "table":
                    db.executemany("INSERT INTO episode VALUES(?,?,?,?,?)", [(rowid, s, n, ep_pre, suf) for s, n, suf in eps])
                else:
                    db.execute("INSERT INTO episodes VALUES(?,?,?)", (rowid, ep_pre, ep_blob(eps)))
        db.execute("COMMIT")
    t_insert = time.perf_counter() - t0
    t1 = time.perf_counter()
    # Indexes after the insert (design rule 5)
    db.execute("CREATE UNIQUE INDEX item_id ON item(id)")
    db.execute("CREATE INDEX item_kgo ON item(kind, grp, ord)")
    db.execute("CREATE INDEX item_kl ON item(kind, lang)")
    db.execute("CREATE INDEX item_kadd ON item(kind, added)")
    db.execute("CREATE INDEX item_tmdb ON item(tmdb) WHERE tmdb IS NOT NULL")
    if variant["norm_index"]:
        db.execute("CREATE INDEX item_norm ON item(title_norm)")
    if variant["eps"] == "table":
        db.execute("CREATE INDEX episode_s ON episode(series, season, num)")
    db.execute("ANALYZE")
    t_index = time.perf_counter() - t1
    db.execute("PRAGMA wal_checkpoint(TRUNCATE)")
    db.close()
    return {"insert_s": t_insert, "index_s": t_index, "bytes": os.path.getsize(path), "episodes": n_eps}


def median_ms(fn, runs=5):
    fn()
    ts = []
    for _ in range(runs):
        t = time.perf_counter()
        fn()
        ts.append((time.perf_counter() - t) * 1000)
    ts.sort()
    return ts[len(ts) // 2]


def n_movies(db):
    return db.execute("SELECT COUNT(*) FROM item WHERE kind=1").fetchone()[0]


def queries(path, rows, fts):
    db = sqlite3.connect(path)
    db.execute("PRAGMA cache_size=-2000")   # about 2 MB page cache, like Android's default per connection
    res = {}
    big = db.execute("SELECT grp, COUNT(*) c FROM item WHERE kind=1 GROUP BY grp ORDER BY c DESC LIMIT 1").fetchone()[0]
    cols = "rowid,id,title,year,logo_pre,logo_suf,quality,tmdb"
    # First page of the largest category (keyset paging inside a category: "grp = ? AND ord > ?")
    res["page first 60"] = median_ms(lambda: db.execute(f"SELECT {cols} FROM item WHERE kind=1 AND grp=? ORDER BY ord LIMIT 60", (big,)).fetchall())
    # Keyset paging over all movies, newest first (a long list): page 1 and a page after 100,000 titles.
    # Without row values (Android 7): "added < ? OR (added = ? AND rowid < ?)".
    order = "ORDER BY added DESC, rowid DESC LIMIT 60"
    res["newest movies page 1"] = median_ms(lambda: db.execute(f"SELECT {cols} FROM item WHERE kind=1 {order}").fetchall())
    skip = min(100_000, max(0, int(0.5 * n_movies(db))))
    a, rid = db.execute("SELECT added, rowid FROM item WHERE kind=1 ORDER BY added DESC, rowid DESC LIMIT 1 OFFSET ?", (skip,)).fetchone()
    res[f"newest movies after {skip} (keyset)"] = median_ms(lambda: db.execute(
        f"SELECT {cols} FROM item WHERE kind=1 AND (added < ? OR (added = ? AND rowid < ?)) {order}", (a, a, rid)).fetchall())
    res[f"newest movies after {skip} (OFFSET)"] = median_ms(lambda: db.execute(
        f"SELECT {cols} FROM item WHERE kind=1 {order} OFFSET ?", (skip,)).fetchall())
    res["counts per category (all)"] = median_ms(lambda: db.execute("SELECT kind, grp, COUNT(*) FROM item GROUP BY kind, grp").fetchall())
    rnd = random.Random(7)
    fav = [rows[rnd.randrange(len(rows))][0] for _ in range(300)]
    res["300 titles by id"] = median_ms(lambda: db.execute("SELECT %s FROM item WHERE id IN (%s)" % (cols, ",".join("?" * len(fav))), fav).fetchall())
    res["live channels into memory"] = median_ms(lambda: db.execute("SELECT * FROM item WHERE kind=0 ORDER BY grp, ord").fetchall(), runs=3)
    for q in ["night", "amelie", "the last", "xqzv"]:
        res[f"search LIKE '%{q}%' (all hits)"] = median_ms(lambda q=q: db.execute("SELECT rowid FROM item WHERE kind<>0 AND title_norm LIKE ?", ("%" + q + "%",)).fetchall())
        res[f"search LIKE '%{q}%' (first 60)"] = median_ms(lambda q=q: db.execute("SELECT rowid FROM item WHERE kind<>0 AND title_norm LIKE ? LIMIT 60", ("%" + q + "%",)).fetchall())
        if fts:
            m = " ".join(w + "*" for w in q.split())
            res[f"search FTS4 '{m}' (all hits)"] = median_ms(lambda m=m: db.execute("SELECT docid FROM item_fts WHERE item_fts MATCH ?", (m,)).fetchall())
    db.close()
    return res


def main():
    dump, work = sys.argv[1], sys.argv[2]
    limit = int(sys.argv[3]) if len(sys.argv) > 3 else 0
    os.makedirs(work, exist_ok=True)
    rows = load(dump, limit)
    n = len(rows)
    variants = [
        ("A draft: prefix split, episodes table", dict(split=True, eps="table", fts=False, norm_index=False)),
        ("B prefix split, episodes as block", dict(split=True, eps="blob", fts=False, norm_index=False)),
        ("C full addresses, episodes as block", dict(split=False, eps="blob", fts=False, norm_index=False)),
        ("D = B + FTS4 on title_norm", dict(split=True, eps="blob", fts=True, norm_index=False)),
        ("E = B, no episodes (titles only)", dict(split=True, eps=None, fts=False, norm_index=False)),
    ]
    print(f"titles={n}")
    for name, v in variants:
        path = os.path.join(work, name[0] + ".db")
        r = build(rows, path, v)
        print(f"{name}: {r['bytes'] / 1e6:.1f} MB ({r['bytes'] / n:.0f} B/title), episodes={r['episodes']}, "
              f"insert {r['insert_s']:.1f} s, indexes {r['index_s']:.1f} s")
        if name[0] in "BD":
            for k, ms in queries(path, rows, v["fts"]).items():
                print(f"   {k}: {ms:.2f} ms")


if __name__ == "__main__":
    main()

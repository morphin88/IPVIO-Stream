package com.ipvio.stream

/**
 * Phone search (remote control in the browser), pure parts without Android: JSON building blocks and the page for the phone.
 * The TV serves the page (see [PhoneImport]); it searches and starts titles via the API under /api/.
 */
object RemoteLogic {
    /**
     * Does the call [name] close the QR card on the TV? Not those the page sends by itself all the time: "state" and "input", and
     * "quick" every 30 s (T-591, S15-17), which took the card away while a second phone was scanning it.
     */
    fun closesCard(name: String): Boolean = name != "state" && name != "input" && name != "quick"

    /** Text as a JSON string (with quotes). */
    fun q(s: String): String {
        val b = StringBuilder(s.length + 2)
        b.append('"')
        for (c in s) when {
            c == '"' -> b.append("\\\"")
            c == '\\' -> b.append("\\\\")
            c == '\n' -> b.append("\\n")
            c == '\r' -> b.append("\\r")
            c == '\t' -> b.append("\\t")
            c < ' ' -> b.append("\\u").append(String.format("%04x", c.code))
            else -> b.append(c)
        }
        return b.append('"').toString()
    }

    /**
     * A title for the list on the phone: id, title, year, quality, category; T-160d adds the poster address "p" and the
     * rating "r" (one decimal) when known. Without them the text is exactly as before.
     */
    fun item(id: String, title: String, year: Int?, quality: String?, group: String, poster: String? = null, rating: Double? = null,
             genres: List<String> = emptyList(), countries: List<String> = emptyList(), lang: String = "", langName: String = ""): String =
        "{\"id\":" + q(id) + ",\"t\":" + q(title) + ",\"y\":" + (year ?: 0) + ",\"q\":" + q(quality.orEmpty()) + ",\"g\":" + q(group) +
            extra(poster, rating) + facets(genres, countries, lang, langName) + "}"

    /** Optional filter fields for the phone: genres "ge", country codes "co", language code "lg" and its name "ln". */
    private fun facets(genres: List<String>, countries: List<String>, lang: String, langName: String): String =
        (if (genres.isNotEmpty()) ",\"ge\":" + arr(genres.map { q(it) }) else "") +
            (if (countries.isNotEmpty()) ",\"co\":" + arr(countries.map { q(it) }) else "") +
            (if (lang.isNotBlank() && langName.isNotBlank()) ",\"lg\":" + q(lang) + ",\"ln\":" + q(langName) else "")

    /** Optional poster ("p") and rating ("r") fields. */
    private fun extra(poster: String?, rating: Double?): String =
        (if (!poster.isNullOrBlank()) ",\"p\":" + q(poster) else "") + (rating?.takeIf { it > 0 }?.let { ",\"r\":" + oneDecimal(it) } ?: "")

    /** 7.25 -> "7.3", always with a dot. */
    fun oneDecimal(v: Double): String = String.format(java.util.Locale.US, "%.1f", v)

    /** A started title for "Continue watching": id, title, kind (m/s), season, episode, progress in percent, poster (T-160d). */
    fun resume(id: String, title: String, kind: String, season: Int, ep: Int, pct: Int, poster: String? = null): String =
        "{\"id\":" + q(id) + ",\"t\":" + q(title) + ",\"k\":" + q(kind) + ",\"s\":$season,\"e\":$ep,\"p\":${pct.coerceIn(0, 100)}" +
            (if (!poster.isNullOrBlank()) ",\"img\":" + q(poster) else "") + "}"

    /** T-160d: a category for browsing: name and number of titles. */
    fun cat(name: String, count: Int): String = "{\"g\":" + q(name) + ",\"n\":" + count + "}"

    /** T-160d: one page of titles (JSON objects) and the cursor of the next page (null = last page). */
    fun page(items: List<String>, next: String?): String = "{\"i\":" + arr(items) + ",\"n\":" + (next?.let { q(it) } ?: "null") + "}"

    /**
     * T-160d: detail of a title for the phone: id, title, kind (m/s), year, poster, backdrop, description, rating, genres,
     * runtime in minutes, progress in percent and the episode to continue (0/0 = none).
     */
    fun info(id: String, title: String, kind: String, year: Int, poster: String?, backdrop: String?, overview: String?, rating: Double?,
             genres: List<String>, runtime: Int, pct: Int, season: Int, ep: Int): String =
        "{\"id\":" + q(id) + ",\"t\":" + q(title) + ",\"k\":" + q(kind) + ",\"y\":" + year +
            ",\"p\":" + q(poster.orEmpty()) + ",\"b\":" + q(backdrop.orEmpty()) + ",\"o\":" + q(overview.orEmpty()) +
            ",\"r\":" + (rating?.takeIf { it > 0 }?.let { oneDecimal(it) } ?: "0") + ",\"gn\":" + arr(genres.take(4).map(::q)) +
            ",\"rt\":" + runtime.coerceAtLeast(0) + ",\"pc\":" + pct.coerceIn(0, 100) + ",\"s\":" + season + ",\"e\":" + ep + "}"

    /**
     * T-160c: the colour keys for the phone page: per colour the press and the hold binding, each with its stored form "v"
     * and, for a channel or a category, the name "n".
     */
    fun colourKeys(slots: List<Pair<String, String>>): String {
        fun one(i: Int): String { val s = slots.getOrNull(i); return "{\"v\":" + q(s?.first ?: "none") + ",\"n\":" + q(s?.second.orEmpty()) + "}" }
        return ColourKeyLogic.COLOURS.mapIndexed { c, name -> "\"" + name + "\":[" + one(c * 2) + "," + one(c * 2 + 1) + "]" }.joinToString(",", "{", "}")
    }

    /** A live channel: the [item] JSON plus favorite flag "f" and, if known, the running show "np" with start "ns" and end "ne" (epoch seconds). */
    fun live(item: String, fav: Boolean, nowTitle: String?, start: Long, end: Long): String =
        item.dropLast(1) + ",\"f\":" + fav + (if (nowTitle != null) ",\"np\":" + q(nowTitle) + ",\"ns\":" + start + ",\"ne\":" + end else "") + "}"

    /**
     * A game for the Sports Hub on the phone: key, competition, title (single-player sports), home and away team with score,
     * state (0 not started, 1 live, 2 finished), detail, start (epoch seconds), watchable on a channel, favorite, picked by hand.
     */
    fun game(key: String, league: String, title: String, home: String, away: String, hs: String, aws: String,
             state: Int, detail: String, start: Long, watch: Boolean, fav: Boolean, pinned: Boolean): String =
        "{\"k\":" + q(key) + ",\"lg\":" + q(league) + ",\"ti\":" + q(title) + ",\"h\":" + q(home) + ",\"a\":" + q(away) +
            ",\"hs\":" + q(hs) + ",\"as\":" + q(aws) + ",\"st\":$state,\"d\":" + q(detail) + ",\"t\":$start,\"w\":$watch,\"f\":$fav,\"p\":$pinned}"

    /** A programme hit (T-051a): channel id and name, programme title, start and end in seconds. */
    fun prog(id: String, channel: String, title: String, start: Long, end: Long): String =
        "{\"id\":" + q(id) + ",\"c\":" + q(channel) + ",\"t\":" + q(title) + ",\"s\":" + start + ",\"e\":" + end + "}"

    fun arr(items: List<String>): String = items.joinToString(",", "[", "]")

    /** An episode: season, number, title. */
    fun episode(season: Int, num: Int, title: String): String = "{\"s\":$season,\"n\":$num,\"t\":" + q(title) + "}"

    /** Playback state for the display under the buttons. */
    fun state(active: Boolean, title: String, playing: Boolean, posSec: Long, durSec: Long, live: Boolean): String =
        "{\"a\":$active,\"t\":" + q(title) + ",\"pl\":$playing,\"pos\":$posSec,\"dur\":$durSec,\"live\":$live}"

    /** The buttons jump at least this many seconds; larger values are limited. */
    fun clampSkip(sec: Int): Int = sec.coerceIn(-600, 600)

    /** mm:ss or h:mm:ss. */
    fun clock(sec: Long): String {
        val s = sec.coerceAtLeast(0)
        val h = s / 3600; val m = (s % 3600) / 60; val r = s % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, r) else String.format("%d:%02d", m, r)
    }

    private fun tr(li: Int, de: String, en: String): String = when (li) {
        0 -> de
        1 -> en
        else -> I18nCore.translate(de, li).takeIf { it != de } ?: en
    }

    /** Text for an HTML attribute or a JavaScript string in single quotes. */
    private fun js(s: String): String = s.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ").replace("<", "\\x3c")

    private fun h(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;")

    /** T-160: line icons of the phone page (24 x 24, 2 px stroke, round ends), drawn as inline SVG. */
    private val ICONS = linkedMapOf(
        "search" to "<circle cx=\"11\" cy=\"11\" r=\"7\"/><path d=\"m20 20-3.5-3.5\"/>",
        "remote" to "<rect x=\"6\" y=\"2\" width=\"12\" height=\"20\" rx=\"4\"/><circle cx=\"12\" cy=\"9\" r=\"2.5\"/><path d=\"M10 15h.01M14 15h.01M10 18h.01M14 18h.01\"/>",
        "setup" to "<path d=\"M4 6h9M17 6h3M4 12h3M11 12h9M4 18h11M19 18h1\"/><circle cx=\"15\" cy=\"6\" r=\"2\"/><circle cx=\"9\" cy=\"12\" r=\"2\"/><circle cx=\"17\" cy=\"18\" r=\"2\"/>",
        "up" to "<path d=\"m6 15 6-6 6 6\"/>",
        "down" to "<path d=\"m6 9 6 6 6-6\"/>",
        "left" to "<path d=\"m15 6-6 6 6 6\"/>",
        "right" to "<path d=\"m9 6 6 6-6 6\"/>",
        "back" to "<path d=\"M9 14 4 9l5-5\"/><path d=\"M4 9h10.5a5.5 5.5 0 0 1 0 11H11\"/>",
        "playpause" to "<path d=\"m4 5 9 7-9 7z\"/><path d=\"M17 5v14M21 5v14\"/>",
        "mute" to "<path d=\"M11 5 6 9H3v6h3l5 4z\"/><path d=\"m22 9-6 6M16 9l6 6\"/>",
        "plus" to "<path d=\"M12 5v14M5 12h14\"/>",
        "minus" to "<path d=\"M5 12h14\"/>",
        "star" to "<path d=\"m12 3 2.8 5.7 6.2.9-4.5 4.4 1 6.2L12 17.3 6.5 20.2l1-6.2L3 9.6l6.2-.9z\"/>",
        "close" to "<path d=\"M6 6l12 12M18 6 6 18\"/>",
        "check" to "<path d=\"m5 12 5 5 9-10\"/>",
        "stop" to "<rect x=\"6\" y=\"6\" width=\"12\" height=\"12\" rx=\"1.5\"/>",
        "out" to "<path d=\"M7 17 17 7M8 7h9v9\"/>",
        "swipe" to "<rect x=\"3\" y=\"3\" width=\"18\" height=\"18\" rx=\"5\"/><path d=\"M8 12h8m-3-3 3 3-3 3\"/>",
        "dpad" to "<circle cx=\"12\" cy=\"12\" r=\"9\"/><circle cx=\"12\" cy=\"12\" r=\"3\"/>",
        "tracks" to "<rect x=\"3\" y=\"5\" width=\"18\" height=\"14\" rx=\"3\"/><path d=\"M7 15h4M13 15h4M7 11h2M12 11h5\"/>"
    )

    private fun svg(n: String): String = "<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\">" + ICONS[n].orEmpty() + "</svg>"

    /**
     * The classic page ("/", Stalker portal and more) is a separate page. This adds the same bottom bar as the phone page,
     * so the three tabs stay reachable: a tap stores the tab and opens "/r". Without it the bar vanished on that page.
     */
    fun withNav(li: Int, html: String): String {
        fun t(de: String, en: String) = tr(li, de, en)
        val css = "<style>body{padding-bottom:90px}#nav{position:fixed;left:0;right:0;bottom:0;z-index:10;display:grid;grid-template-columns:repeat(3,1fr);" +
            "background:#070b14;border-top:1px solid rgba(255,255,255,.11);padding:6px 8px calc(6px + env(safe-area-inset-bottom))}" +
            "#nav button{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px;height:58px;width:auto;margin:0;padding:0;border:0;border-radius:0;background:none;color:#8590a8;font-size:12.5px;font-weight:600}" +
            "#nav .ib{display:grid;place-items:center;width:58px;height:30px;border-radius:999px}#nav svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}" +
            "#nav button[aria-current=page]{color:#f4f6fb}#nav button[aria-current=page] .ib{background:rgba(255,255,255,.12)}" +
            "@media (prefers-color-scheme: light){#nav{background:#f4f6fb;border-top-color:rgba(11,15,25,.13)}#nav button{color:#5d6a85}#nav button[aria-current=page]{color:#0b0f19}#nav button[aria-current=page] .ib{background:rgba(11,15,25,.1)}}</style>"
        val nav = "<nav id=\"nav\">" + TABS.joinToString("") { (id, de) ->
            "<button data-p=\"" + id + "\"" + (if (id == "u") " aria-current=\"page\"" else "") + "><span class=\"ib\">" +
                svg(when (id) { "r" -> "remote"; "s" -> "search"; else -> "setup" }) + "</span>" + h(t(de, TAB_EN[id].orEmpty())) + "</button>"
        } + "</nav><script>Array.prototype.forEach.call(document.querySelectorAll('#nav button'),function(b){b.onclick=function(){" +
            "try{sessionStorage.setItem('ipvio_tab',b.getAttribute('data-p'))}catch(e){}location.href='/r'}})</script>"
        return html.replace("</style>", css.removePrefix("<style>").removeSuffix("</style>") + "</style>").replace("</body>", nav + "</body>")
    }

    /** T-160a: the three tabs of the page in their order (id, German label); the page opens on Search. */
    val TABS = listOf("r" to "Fernbedienung", "s" to "Suche", "u" to "Einrichtung")
    const val DEFAULT_TAB = "s"

    /**
     * T-160: the page for the phone. Three tabs: Remote (D-pad, colour keys, volume, channel, playback), Search (search
     * and browsing with posters) and Setup (playlists, categories and the other settings). Colours, radii and focus
     * follow docs/DESIGN.md; the light theme follows the phone's system setting (B-115). The tab layout follows the idea of
     * the phone page of lennylxx/webos-iptv-player (Apache-2.0); no code of that project is copied.
     */
    fun page(li: Int): String {
        fun t(de: String, en: String) = tr(li, de, en)
        val lang = I18nCore.CODES.getOrElse(li) { "en" }
        val actions = ColourKeyLogic.Action.entries.joinToString(",", "{", "}") { "'" + it.id + "':'" + js(t(it.de, ACTION_EN[it] ?: it.de)) + "'" }
        val icons = ICONS.entries.joinToString(",", "{", "}") { "'" + it.key + "':'" + js(it.value) + "'" }
        val simple = ColourKeyLogic.SIMPLE.joinToString(",", "[", "]") { "'" + it.id + "'" }
        return """<!doctype html><html lang="$lang"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><meta name="theme-color" content="#070b14">
<meta name="color-scheme" content="dark light">
<title>IPVIO Stream</title>
<style>
:root{--bg:#070b14;--bg2:#0d1322;--s1:rgba(255,255,255,.04);--s2:rgba(255,255,255,.07);--s3:rgba(255,255,255,.12);--line:rgba(255,255,255,.11);
--tx:#f4f6fb;--soft:#aab4ca;--mute:#8590a8;--acc:#4ade80;--ink:#0b0f19;--focus:#fff;--warn:#ffb020;
--kr:#e5484d;--kg:#2fb36b;--ky:#f2c230;--kb:#3d7bf5;--rc:6px;--rf:12px;--rp:22px;--ease:cubic-bezier(.16,1,.3,1)}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html{scrollbar-color:var(--s3) transparent;scrollbar-width:thin}
body{margin:0;background:var(--bg);color:var(--tx);font:16px/1.4 Inter,Manrope,system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;
padding-bottom:calc(76px + env(safe-area-inset-bottom));-webkit-font-smoothing:antialiased;caret-color:var(--acc)}
::selection{background:var(--acc);color:var(--ink)}
button{font:inherit;color:inherit;cursor:pointer;touch-action:manipulation;-webkit-user-select:none;user-select:none;-webkit-touch-callout:none}
button:focus-visible,input:focus-visible,select:focus-visible{outline:2px solid var(--focus);outline-offset:2px}
svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round;flex:none}
.ic{display:inline-flex}
[hidden]{display:none!important}
header{position:sticky;top:0;z-index:5;background:var(--bg);padding:12px 16px 10px}
.sf{position:relative}.sf svg{position:absolute;left:14px;top:50%;transform:translateY(-50%);width:20px;height:20px;color:var(--mute);pointer-events:none}
#q{width:100%;height:48px;padding:0 16px 0 44px;border-radius:var(--rf);border:1px solid var(--line);background:var(--s1);color:var(--tx);font-size:17px}
#q::placeholder{color:var(--mute)}#q:focus{outline:none;border-color:var(--soft)}
#tabs,.chips,.sub{display:flex;gap:8px;overflow-x:auto;scrollbar-width:none;margin:10px -16px 0;padding:0 16px}
#tabs::-webkit-scrollbar,.chips::-webkit-scrollbar,.sub::-webkit-scrollbar,.rowx::-webkit-scrollbar{display:none}
#tabs button,.chips button,.sub button{flex:none;height:44px;padding:0 16px;border-radius:999px;border:1px solid var(--line);background:transparent;color:var(--soft);
font-size:15px;font-weight:600;white-space:nowrap;transition:background .2s var(--ease),color .2s var(--ease)}
#tabs button.on,.chips button.on,.sub button.on{background:var(--tx);border-color:var(--tx);color:var(--bg)}
.chips button{height:44px;padding:0 14px;font-size:14px}
.chips button.on{background:var(--s3);border-color:var(--tx);color:var(--tx)}
.cnt{margin-left:8px;font-weight:500;opacity:.65;font-variant-numeric:tabular-nums}
main{padding:2px 16px 20px}
.row{display:flex;align-items:center;gap:12px;width:100%;min-height:56px;text-align:left;border:1px solid var(--line);background:var(--s1);border-radius:var(--rf);padding:10px 14px;margin:8px 0;font-size:16px}
.row:active{background:var(--s2)}
.row b{display:block;font-weight:600}.row small{color:var(--soft);font-size:14px}
.row .m{flex:1;min-width:0}.row .m b,.row .m small{display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.row>.ic{color:var(--soft)}
.logo{width:44px;height:44px;border-radius:var(--rc);object-fit:contain;background:var(--s2);flex:none}
.star{display:inline-flex;padding:6px;margin:-6px 0 -6px -6px;color:var(--warn)}.star.fill svg{fill:currentColor}
.bd{flex:none;border:1px solid var(--line);color:var(--soft);border-radius:var(--rc);padding:1px 7px;font-size:12px;font-weight:700;letter-spacing:.02em}
.bd.live{border-color:var(--acc);background:var(--acc);color:var(--ink)}
.msg{color:var(--soft);text-align:center;padding:28px 12px}
.sec{color:var(--tx);font-size:17px;font-weight:700;letter-spacing:-.01em;margin:22px 2px 8px}
.back{display:inline-flex;align-items:center;gap:4px;height:44px;padding:0 16px 0 8px;margin:10px 0 2px;border-radius:999px;border:1px solid var(--line);background:transparent;font-size:15px;font-weight:600}
.bar{display:flex;gap:8px;align-items:center;margin:8px 0}
.bar select,.fld{flex:1;width:100%;height:46px;padding:0 12px;border-radius:var(--rf);border:1px solid var(--line);background:var(--s1);color:var(--tx);font-size:16px}
.fld{margin:5px 0}
.card{background:var(--s1);border:1px solid var(--line);border-radius:var(--rf);padding:12px 14px;margin:8px 0}
.card b{display:block;font-weight:600;overflow:hidden;text-overflow:ellipsis}.card small{color:var(--soft)}
.acts{display:flex;gap:6px;flex-wrap:wrap;margin-top:10px}
.sb{height:44px;padding:0 14px;border-radius:999px;border:1px solid var(--line);background:transparent;font-size:14px;font-weight:600}
.sb.on{background:var(--acc);border-color:var(--acc);color:var(--ink)}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(104px,1fr));gap:18px 12px;margin-top:14px}
.pc{display:block;width:100%;padding:0;border:0;background:none;text-align:left;min-width:0}
.ph{position:relative;aspect-ratio:2/3;border-radius:var(--rc);overflow:hidden;background:var(--s2);border:1px solid var(--line);transition:transform .2s var(--ease)}
.ph img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;opacity:0;transition:opacity .35s var(--ease)}
.ph.ld img{opacity:1}
.ph .pt{position:absolute;inset:0;display:flex;align-items:flex-end;padding:8px;font-size:12px;font-weight:600;line-height:1.25;color:var(--mute);overflow:hidden}
.pc:active .ph{transform:scale(.97)}
.pc b{display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;font-size:14px;font-weight:600;line-height:1.3;margin-top:8px}
.pc small,.meta{display:flex;flex-wrap:wrap;align-items:center;gap:4px;color:var(--soft);font-size:13px;margin-top:3px;font-variant-numeric:tabular-nums}
.pc small svg,.meta svg{width:13px;height:13px;fill:var(--warn);stroke:none}
.pbar{height:3px;background:var(--s3);border-radius:2px;margin-top:6px;overflow:hidden}.pbar i{display:block;height:100%;background:var(--acc)}
.rowx{display:flex;gap:12px;overflow-x:auto;scrollbar-width:none;margin:0 -16px;padding:2px 16px 4px}.rowx .pc{width:112px;flex:none}
.sk .ph{animation:pulse 1.4s ease-in-out infinite}
@keyframes pulse{50%{opacity:.45}}
.ghost{display:block;margin:22px auto 4px;height:44px;padding:0 22px;border-radius:999px;border:1px solid var(--line);background:transparent;font-weight:600}
#sheet{position:fixed;inset:0;z-index:20;background:rgba(3,6,12,.62);display:flex;align-items:flex-end;justify-content:center}
.sh{position:relative;width:100%;max-width:640px;max-height:92vh;max-height:92dvh;overflow-y:auto;background:var(--bg2);border:1px solid var(--line);border-bottom:0;
border-radius:var(--rp) var(--rp) 0 0;padding-bottom:calc(16px + env(safe-area-inset-bottom));animation:up .34s var(--ease)}
@keyframes up{from{transform:translateY(28px);opacity:.3}}
.hero{position:relative;aspect-ratio:16/9;background:var(--s2)}.hero img{display:block;width:100%;height:100%;object-fit:cover}
.hero::after{content:'';position:absolute;inset:0;background:linear-gradient(to bottom,transparent 40%,var(--bg2))}
.x{position:absolute;top:12px;right:12px;z-index:2;width:40px;height:40px;border-radius:50%;border:0;background:rgba(7,11,20,.72);color:#fff;display:grid;place-items:center}
.dh{position:relative;display:flex;align-items:flex-end;gap:14px;padding:0 20px;margin-top:-56px}.dh.nohero{margin-top:0;padding-top:64px}
.dh .ph{width:96px;flex:none;box-shadow:0 8px 24px rgba(0,0,0,.35)}
.dt{min-width:0;padding-bottom:4px}
.dt h2{font:700 22px/1.2 Manrope,Inter,system-ui,sans-serif;letter-spacing:-.015em;margin:0 0 6px;text-wrap:balance}
.gn{display:flex;flex-wrap:wrap;gap:6px;padding:16px 20px 0}.gn span{border:1px solid var(--line);border-radius:999px;padding:3px 10px;font-size:13px;color:var(--soft)}
.ov{margin:0;padding:14px 20px 0;font-size:16px;line-height:1.55;max-width:65ch}
.da{display:flex;gap:10px;padding:22px 20px 4px}
.pri,.sec2{flex:1;min-height:50px;padding:0 16px;border-radius:999px;font-size:16px;font-weight:700}
.pri{border:0;background:var(--acc);color:var(--ink)}.sec2{border:1px solid var(--line);background:transparent}
#pr{max-width:480px;margin:0 auto;padding:16px 16px 8px}
.now{display:flex;align-items:center;gap:12px;padding:14px 16px;border:1px solid var(--line);background:var(--s1);border-radius:var(--rp)}
.now .dot{width:8px;height:8px;border-radius:50%;background:var(--mute);flex:none}.now.on .dot{background:var(--acc)}
.now .m{flex:1;min-width:0}.now b{display:block;font-weight:700;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.now small{color:var(--soft);font-size:14px;font-variant-numeric:tabular-nums}
.qn{display:flex;flex-wrap:wrap;gap:6px;margin:14px 0 4px}
.qn button{flex:1 0 30%;height:40px;padding:0 10px;border-radius:999px;border:1px solid var(--line);background:transparent;font-size:14px;font-weight:600;white-space:nowrap}
.pad{display:grid;grid-template-columns:52px 1fr 52px;align-items:center;gap:10px;margin:18px 0 10px}
.col{display:flex;flex-direction:column;align-items:center;border:1px solid var(--line);background:var(--s1);border-radius:999px;padding:4px 0}
.col button{width:48px;height:58px;border:0;background:none;border-radius:999px;display:grid;place-items:center}
.col span{font-size:12px;font-weight:700;letter-spacing:.08em;color:var(--soft);padding:4px 0}
.dpad{position:relative;width:100%;max-width:248px;aspect-ratio:1;justify-self:center;border-radius:50%;border:1px solid var(--line);background:var(--s1)}
.dpad button{position:absolute;border:0;background:none;display:grid;place-items:center;border-radius:50%;transition:background .12s,color .12s}
.dpad svg{width:28px;height:28px}
.dpad .u{top:3%;left:33%;width:34%;height:30%}.dpad .d{bottom:3%;left:33%;width:34%;height:30%}
.dpad .l{left:3%;top:33%;width:30%;height:34%}.dpad .r{right:3%;top:33%;width:30%;height:34%}
.dpad .ok{inset:31%;background:var(--s3);font-size:17px;font-weight:800;letter-spacing:.04em}
.trio{display:flex;justify-content:center;gap:20px;margin:6px 0 4px}
.rb{width:58px;height:58px;border-radius:50%;border:1px solid var(--line);background:var(--s1);display:grid;place-items:center;transition:background .12s,color .12s}
.dn{background:var(--tx)!important;color:var(--bg)!important}
h3{font-size:15px;font-weight:700;color:var(--soft);margin:24px 2px 10px}
.ck{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}
.ck button{display:flex;flex-direction:column;align-items:center;gap:6px;min-width:0;padding:0;border:0;background:none}
.ck i{display:grid;place-items:center;width:52px;height:52px;border-radius:50%;transition:transform .12s;font-style:normal;font-size:26px;font-weight:300;color:var(--tx)}
.ck .red i{background:var(--kr)}.ck .green i{background:var(--kg)}.ck .yellow i{background:var(--ky)}.ck .blue i{background:var(--kb)}
.ck .dn{background:none!important;color:inherit!important}.ck .dn i{transform:scale(.94);outline:2px solid var(--tx);outline-offset:2px}
.ck .off b{color:var(--mute);font-weight:500}.ck .off i{opacity:.32}.now{margin:22px 0 8px}
.ckh{display:flex;align-items:center;gap:10px;margin:24px 2px 2px}.ckh b{font-size:17px;font-weight:700}
.sw{display:block;width:30px;height:14px;border-radius:999px}.sw.red{background:var(--kr)}.sw.green{background:var(--kg)}.sw.yellow{background:var(--ky)}.sw.blue{background:var(--kb)}
.pop{padding:28px 64px 0 20px}.pop h2{font:700 20px/1.25 Manrope,Inter,system-ui,sans-serif;letter-spacing:-.01em;margin:0 0 8px}.pop p{margin:0;color:var(--soft);line-height:1.5;max-width:60ch}
.ck b{font-size:13px;font-weight:600;line-height:1.2;text-align:center;min-height:2.4em;overflow:hidden;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical}
.ck small{font-size:12px;line-height:1.25;color:var(--soft);text-align:center;min-height:1.25em;overflow:hidden;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical}
.quick{margin:12px -16px 0}.quick button{flex:none;width:76px;display:flex;flex-direction:column;align-items:center;gap:6px;padding:0;border:0;background:none;min-width:0}
.quick .lg{display:grid;place-items:center;width:64px;height:48px;border-radius:var(--rf);border:1px solid var(--line);background:var(--s1);overflow:hidden;font-weight:800;color:var(--soft)}
.quick .lg img{width:100%;height:100%;object-fit:contain;padding:4px}
.quick button:active .lg{background:var(--s3)}.quick small{max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-size:12px;color:var(--soft)}
.mid{position:relative;width:100%;max-width:248px;justify-self:center}
.padsw{position:absolute;top:-6px;right:-6px;width:40px;height:40px;border-radius:50%;border:1px solid var(--line);background:var(--bg2);display:grid;place-items:center;color:var(--soft)}
.padsw svg{width:20px;height:20px}
.swipe{aspect-ratio:1;width:100%;border-radius:var(--rp);border:1px solid var(--line);background:var(--s1);display:flex;align-items:flex-end;justify-content:center;padding:14px;text-align:center;touch-action:none;-webkit-user-select:none;user-select:none;-webkit-touch-callout:none}
.swipe span{color:var(--mute);font-size:13px;line-height:1.35;pointer-events:none}.swipe.on{background:var(--s2)}
#nowi{width:52px;height:72px;border-radius:var(--rc);object-fit:contain;background:var(--s2);flex:none}#nowi.tv{width:64px;height:48px}
.now{flex-wrap:wrap}#nowe{flex-basis:100%;min-width:0}#nowe small{display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
.now .rb{flex:none;width:46px;height:46px}
#seek{display:block;width:100%;height:36px;margin:0 0 8px;accent-color:var(--acc)}
.tr .row .bd{margin-left:auto}.tr{padding:28px 20px 4px}.tr h2{font:700 20px/1.25 Manrope,Inter,system-ui,sans-serif;margin:0 0 4px}
#btns{display:grid;grid-template-columns:repeat(5,1fr);gap:6px}
#btns button{min-width:0;height:44px;border-radius:999px;border:1px solid var(--line);background:transparent;font-size:14px;font-weight:600;font-variant-numeric:tabular-nums;display:grid;place-items:center}
#btns button:active,.qn button:active,.col button:active{background:var(--s3)}
#nav{position:fixed;left:0;right:0;bottom:0;z-index:10;display:grid;grid-template-columns:repeat(3,1fr);background:var(--bg);border-top:1px solid var(--line);
padding:6px 8px calc(6px + env(safe-area-inset-bottom))}
#nav button{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px;height:58px;border:0;background:none;color:var(--mute);font-size:12.5px;font-weight:600}
#nav .ib{display:grid;place-items:center;width:58px;height:30px;border-radius:999px;transition:background .2s var(--ease)}
#nav button[aria-current=page]{color:var(--tx)}#nav button[aria-current=page] .ib{background:var(--s3)}
#kbc{margin:12px 16px 4px;border-color:var(--acc)}
#kbc label{display:block;font-weight:700;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
#kbc small{display:block;font-size:13px}
#kbc .kbr{display:flex;gap:8px;margin-top:8px}#kbc input{flex:1;min-width:0;height:48px;margin:0}
#kbd{flex:none;height:48px;padding:0 18px;border-radius:999px;border:0;background:var(--acc);color:var(--ink);font-weight:700}
#toast{position:fixed;left:50%;transform:translateX(-50%);bottom:calc(86px + env(safe-area-inset-bottom));z-index:30;background:var(--tx);color:var(--bg);
padding:10px 18px;border-radius:999px;font-size:14px;font-weight:600;opacity:0;transition:opacity .2s;pointer-events:none;max-width:90%;text-align:center}
#toast.on{opacity:1}
.fb{display:flex;gap:8px;overflow-x:auto;scrollbar-width:none;margin:10px -16px 4px;padding:0 16px}.fb::-webkit-scrollbar{display:none}
.fb select,.fb .fx{flex:none;height:44px;padding:0 14px;border-radius:999px;border:1px solid var(--line);background:var(--bg2);color:var(--soft);font-size:14px;font-weight:600;max-width:200px}
.fb select.on{background:var(--s3);border-color:var(--tx);color:var(--tx)}
#cd{position:fixed;inset:0;background:rgba(0,0,0,.7);z-index:40;display:flex;align-items:center;justify-content:center;padding:20px}
#cd .cb{background:var(--bg2);color:var(--tx);border:1px solid var(--line);border-radius:20px;padding:22px;width:100%;max-width:340px;text-align:center}
#cd b{display:block;font-size:18px;margin-bottom:8px}#cd small{display:block;color:var(--warn);min-height:18px;margin-bottom:6px}
#cd input{width:100%;padding:12px;border-radius:14px;border:1px solid var(--line);background:var(--s2);color:var(--tx);text-align:center;font-size:28px;letter-spacing:8px}
#cd button{width:100%;height:46px;margin-top:12px;border-radius:999px;border:0;background:var(--tx);color:var(--bg);font-size:16px;font-weight:700}
/* T-506: the remote tab fits on one screen; short phones get smaller parts */
.mid,.dpad{max-width:min(248px,31vh)}
@media (max-height:900px){
#pr{padding-top:8px}
.qn{margin:0;gap:4px}.qn button{flex:1 0 auto;height:34px;padding:0 6px;font-size:12px}
.quick{margin-top:8px}.quick button{width:68px;gap:2px}.quick .lg{width:56px;height:36px}
.pad{margin:8px 0 6px}.col button{height:46px}.col span{padding:0}
.trio{margin:0}.rb{width:48px;height:48px}
h3{display:none}.ck{margin-top:8px}.ck button{gap:2px}.ck i{width:34px;height:34px;font-size:20px}.ck b{font-size:12px;min-height:0}.ck small{display:none}
.now{margin:8px 0 6px;padding:8px 12px;gap:8px}#nowi{width:40px;height:56px}#nowi.tv{width:52px;height:38px}.now .rb{width:40px;height:40px}#nowe small{-webkit-line-clamp:1}
#seek{height:28px;margin:0 0 4px}#btns button{height:38px}
}
@media (max-height:700px){.qn{flex-wrap:nowrap;overflow-x:auto}.quick small{display:none}.quick .lg{height:30px}.quick{margin-top:6px}.col button{height:32px}.mid,.dpad{max-width:min(220px,26vh)}.rb{width:42px;height:42px}.ck{margin-top:4px}.ck i{width:28px;height:28px}.pad{margin:4px 0 2px}#nowx{display:none}.now{margin:4px 0;padding:6px 10px}#btns button{height:34px}}
@media (prefers-reduced-motion:reduce){*{animation:none!important;transition:none!important}}
/* C18: follow the phone's system theme; dark stays the default, the accent buttons keep their colours */
@media (prefers-color-scheme: light){
:root{--bg:#f4f6fb;--bg2:#fff;--s1:rgba(11,15,25,.03);--s2:rgba(11,15,25,.06);--s3:rgba(11,15,25,.1);--line:rgba(11,15,25,.13);
--tx:#0b0f19;--soft:#3d4862;--mute:#5d6a85;--focus:#0b0f19;--warn:#a86400}
#sheet{background:rgba(11,15,25,.35)}.x{background:rgba(255,255,255,.85);color:#0b0f19}
.dh .ph{box-shadow:0 8px 24px rgba(11,15,25,.18)}
}
</style></head><body>
<div id="kbc" class="card" hidden><small>${h(t("Mit dem Handy tippen", "Type with your phone"))}</small><label id="kbn" for="kbi"></label><div class="kbr"><input id="kbi" class="fld" type="text" maxlength="${PhoneKeyboardLogic.MAX_TEXT}" autocomplete="off" autocapitalize="off" autocorrect="off" spellcheck="false" enterkeyhint="done"><button id="kbd">${h(t("Fertig", "Done"))}</button></div><small id="kbs"></small></div>
<header id="hd"><div class="sf">${svg("search")}<input id="q" type="search" placeholder="${h(t("Filme, Serien, Sender suchen …", "Search movies, series, channels …"))}" autocomplete="off" autocapitalize="off" enterkeyhint="search" aria-label="${h(t("Suche", "Search"))}"></div>
<div id="tabs"><button data-k="m" class="on">${h(t("Filme", "Movies"))}</button><button data-k="s">${h(t("Serien", "Series"))}</button><button data-k="l">Live TV</button><button data-k="sp">Sport</button><button data-k="p">${h(t("TV-Programm", "TV guide"))}</button></div></header>
<main id="list"></main>
<section id="pr" hidden>
<div class="qn"><button data-key="live">Live TV</button><button data-key="guide">${h(t("TV-Programm", "TV guide"))}</button><button data-key="movies">${h(t("Filme", "Movies"))}</button><button data-key="series">${h(t("Serien", "Series"))}</button><button data-key="sport">Sports Hub</button></div>
<div id="quick" class="rowx quick" aria-label="${h(t("Schnellstart", "Quick start"))}" hidden></div>
<div class="pad">
<div class="col"><button data-c="vol" data-v="1" aria-label="${h(t("Lauter", "Vol +"))}">${svg("plus")}</button><span>VOL</span><button data-c="vol" data-v="-1" aria-label="${h(t("Leiser", "Vol -"))}">${svg("minus")}</button></div>
<div class="mid"><div class="dpad" id="dpad"><button class="u" data-key="up" aria-label="${h(t("Hoch", "Up"))}">${svg("up")}</button><button class="l" data-key="left" aria-label="${h(t("Links", "Left"))}">${svg("left")}</button><button class="ok" data-key="ok">OK</button><button class="r" data-key="right" aria-label="${h(t("Rechts", "Right"))}">${svg("right")}</button><button class="d" data-key="down" aria-label="${h(t("Runter", "Down"))}">${svg("down")}</button></div>
<div id="swipe" class="swipe" role="application" aria-label="${h(t("Wischfläche", "Touchpad"))}" hidden><span>${h(t("Wischen zum Bewegen, tippen für OK", "Swipe to move, tap for OK"))}</span></div>
<button id="padsw" class="padsw"></button></div>
<div class="col"><button data-key="chup" aria-label="${h(t("Nächster Sender", "Next channel"))}">${svg("plus")}</button><span>CH</span><button data-key="chdown" aria-label="${h(t("Voriger Sender", "Previous channel"))}">${svg("minus")}</button></div>
</div>
<div class="trio"><button class="rb" data-key="back" aria-label="${h(t("Zurück", "Back"))}">${svg("back")}</button><button class="rb" data-key="playpause" aria-label="${h(t("Pause / Weiter", "Pause / Play"))}">${svg("playpause")}</button><button class="rb" data-key="mute" aria-label="${h(t("Ton aus", "Mute"))}">${svg("mute")}</button></div>
<h3>${h(t("Farbtasten", "Color keys"))}</h3>
<div class="ck"><button class="red" data-key="red"><i></i><b></b><small></small></button><button class="green" data-key="green"><i></i><b></b><small></small></button><button class="yellow" data-key="yellow"><i></i><b></b><small></small></button><button class="blue" data-key="blue"><i></i><b></b><small></small></button></div>
<div id="nowc" class="now"><img id="nowi" alt="" hidden><span class="dot"></span><div class="m"><b id="nowt"></b><small id="nows"></small></div><button id="nowtr" class="rb" aria-label="${h(t("Audio & Untertitel", "Audio & Subtitles"))}" hidden>${svg("tracks")}</button><div id="nowe" hidden><small id="nowep"></small><div class="pbar"><i id="noweb"></i></div><small id="nowx"></small></div></div>
<input id="seek" type="range" min="0" step="1" aria-label="${h(t("Spulen", "Seek"))}" hidden>
<div id="btns"><button data-c="skip" data-v="-30">-30 s</button><button data-c="skip" data-v="-10">-10 s</button><button data-c="skip" data-v="10">+10 s</button><button data-c="skip" data-v="30">+30 s</button><button data-c="stop" aria-label="${h(t("Stopp", "Stop"))}">${svg("stop")}</button></div>
</section>
<nav id="nav">${TABS.joinToString("") { (id, de) -> "<button data-p=\"" + id + "\"><span class=\"ib\">" + svg(when (id) { "r" -> "remote"; "s" -> "search"; else -> "setup" }) + "</span>" + h(t(de, TAB_EN[id].orEmpty())) + "</button>" }}</nav>
<div id="sheet" hidden role="dialog" aria-modal="true"><div class="sh"><button class="x" id="shx" aria-label="${h(t("Schließen", "Close"))}">${svg("close")}</button><div id="shb"></div></div></div>
<div id="toast" role="status"></div>
<script>
var L={subS:'${js(t("Untertitel online suchen", "Search subtitles online"))}',subNone:'${js(t("Keine Untertitel gefunden", "No subtitles found"))}',subChanged:'${js(t("Inzwischen läuft ein anderer Titel. Bitte neu suchen.", "Another title is playing now. Please search again."))}',subOk:'${js(t("Untertitel geladen", "Subtitle loaded"))}',trT:'${js(t("Audio & Untertitel", "Audio & Subtitles"))}',trA:'${js(t("Audio", "Audio"))}',trS:'${js(t("Untertitel", "Subtitles"))}',trOff:'${js(t("Aus", "Off"))}',trNoA:'${js(t("Keine Auswahl verfügbar", "No choice available"))}',trNoS:'${js(t("Dieser Stream enthält keine Untertitel.", "This stream has no subtitles."))}',trN:'${js(t("Spur", "Track"))}',next:'${js(t("Danach", "Next"))}',swOn:'${js(t("Wischfläche anzeigen", "Show touchpad"))}',swOff:'${js(t("Steuerkreuz anzeigen", "Show arrow pad"))}',
code:'${js(t("Code vom Fernseher:", "Code from the TV:"))}',fSort:'${js(t("Sortieren", "Sort"))}',fRel:'${js(t("Beste Treffer", "Best match"))}',fNew:'${js(t("Neueste zuerst", "Newest first"))}',fOld:'${js(t("Älteste zuerst", "Oldest first"))}',fBest:'${js(t("Beste Bewertung", "Top rated"))}',fRate:'${js(t("Bewertung", "Rating"))}',fYear:'${js(t("Jahr", "Year"))}',fCat:'${js(t("Kategorie", "Category"))}',fGenre:'${js(t("Genre", "Genre"))}',fCountry:'${js(t("Land", "Country"))}',fLang:'${js(t("Sprache", "Language"))}',fReset:'${js(t("Filter zurücksetzen", "Reset filters"))}',codeBad:'${js(t("Falscher Code. Gib die 4 Ziffern vom Fernseher ein.", "Wrong code. Enter the 4 digits shown on the TV."))}',lock:'${js(t("Zu viele Fehlversuche. Warte eine Minute.", "Too many attempts. Wait one minute."))}',none:'${js(t("Nichts gefunden.", "Nothing found."))}',hint:'${js(t("Tippe einen Titel ein.", "Type a title."))}',
cats:'${js(t("Kategorien", "Categories"))}',favs:'${js(t("Meine Favoriten", "My favorites"))}',manage:'${js(t("Kategorien ein-/ausblenden", "Show / hide categories"))}',manageHint:'${js(t("Tippen blendet eine Kategorie am Fernseher ein oder aus.", "Tap to show or hide a category on the TV."))}',hidden:'${js(t("ausgeblendet", "hidden"))}',shown:'${js(t("sichtbar", "visible"))}',mylists:'${js(t("Meine Senderlisten", "My channel lists"))}',imp:'${js(t("Liste importieren (Letterboxd, MyAnimeList, Trakt)", "Import list (Letterboxd, MyAnimeList, Trakt)"))}',impDone:'${js(t("Liste wurde an den Fernseher gesendet", "List sent to the TV"))}',back:'${js(t("Zurück", "Back"))}',season:'${js(t("Staffel", "Season"))}',ep:'${js(t("Folge", "Episode"))}',
ok:'${js(t("Läuft auf dem Fernseher.", "Playing on the TV."))}',err:'${js(t("Fehler. Ist der Fernseher noch an?", "Error. Is the TV still on?"))}',
load:'${js(t("Lädt …", "Loading …"))}',
set:'${js(t("Einstellungen", "Settings"))}',pls:'${js(t("Playlists", "Playlists"))}',main:'${js(t("Hauptliste", "Main list"))}',mkMain:'${js(t("Zur Hauptliste machen", "Make main list"))}',
ren:'${js(t("Umbenennen", "Rename"))}',chLogin:'${js(t("Zugangsdaten ändern", "Change login"))}',keepPw:'${js(t("Passwort (leer = unverändert)", "Password (empty = keep)"))}',saveLogin:'${js(t("Speichern", "Save"))}',del:'${js(t("Löschen", "Delete"))}',delQ:'${js(t("Diese Playlist wirklich löschen?", "Really delete this playlist?"))}',newName:'${js(t("Neuer Name:", "New name:"))}',
add:'${js(t("Playlist hinzufügen", "Add playlist"))}',m3u:'${js(t("M3U-Link", "M3U link"))}',xt:'${js(t("oder Xtream-Login", "or Xtream login"))}',srv:'${js(t("Server (z. B. http://server.tld:8080)", "Server (e.g. http://server.tld:8080)"))}',
usr:'${js(t("Benutzername", "Username"))}',pw:'${js(t("Passwort", "Password"))}',send:'${js(t("An den Fernseher senden", "Send to TV"))}',sent:'${js(t("Gesendet. Der Fernseher lädt die Playlist.", "Sent. The TV is loading the playlist."))}',
cLive:'${js(t("Live-TV-Kategorien", "Live TV categories"))}',cMov:'${js(t("Film-Kategorien", "Movie categories"))}',cSer:'${js(t("Serien-Kategorien", "Series categories"))}',genres:'${js(t("Genres", "Genres"))}',
catHint:'${js(t("Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.", "The arrows move a category, “Hide” hides it, the star makes it a favorite (Live TV only). Applies on the TV right away."))}',
up:'${js(t("Hoch", "Up"))}',down:'${js(t("Runter", "Down"))}',top:'${js(t("Anfang", "Top"))}',bottom:'${js(t("Ende", "Bottom"))}',hide:'${js(t("Ausblenden", "Hide"))}',showC:'${js(t("Einblenden", "Show"))}',
adult:'${js(t("Jugendschutz", "Parental control"))}',adultOn:'${js(t("Inhalte für Erwachsene sind ausgeblendet.", "Adult content is hidden."))}',adultOff:'${js(t("Inhalte für Erwachsene werden angezeigt.", "Adult content is shown."))}',
adultHide:'${js(t("Ausblenden", "Hide"))}',adultShow:'${js(t("Anzeigen (PIN nötig)", "Show (PIN needed)"))}',adultShow0:'${js(t("Anzeigen", "Show"))}',pinQ:'${js(t("PIN vom Fernseher:", "PIN from the TV:"))}',pinBad:'${js(t("Falsche PIN.", "Wrong PIN."))}',
lang:'${js(t("Sprache der App", "App language"))}',auto:'${js(t("Automatisch (Gerät)", "Automatic (device)"))}',done:'${js(t("Gespeichert.", "Saved."))}',
today:'${js(t("Heute", "Today"))}',sfav:'${js(t("Favoriten", "Favorites"))}',mine:'${js(t("Meine Liste", "My list"))}',teams:'${js(t("Lieblingsteams", "Favorite teams"))}',
watch:'${js(t("Ansehen", "Watch"))}',pin:'${js(t("Merken", "Keep"))}',pinned:'${js(t("Gemerkt", "Kept"))}',live:'LIVE',
noGames:'${js(t("Keine Spiele gefunden.", "No games found."))}',noFav:'${js(t("Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.", "No favorite teams yet. Choose them under “Favorite teams”."))}',
noMine:'${js(t("Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.", "No games kept yet. Tap “Keep” on a game; it then also shows in the mini score on the TV."))}',
sOff:'${js(t("Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).", "Live scores are switched off on the TV (Sports Hub)."))}',noCh:'${js(t("Kein passender Sender gefunden.", "No matching channel found."))}',
league:'${js(t("Liga wählen", "Choose a league"))}',cont:'${js(t("Weiterschauen", "Continue watching"))}',idle:'${js(t("Es läuft nichts.", "Nothing is playing."))}',wait:'${js(t("Die Playlist wird noch geladen.", "The playlist is still loading."))}',
progLive:'${js(t("Läuft jetzt", "Live now"))}',progUp:'${js(t("Demnächst", "Upcoming"))}',progHint:'${js(t("Tippe einen Sendungstitel ein, z. B. Formula 1.", "Type a programme title, e.g. Formula 1."))}',
bg:'${js(t("Die App ist auf dem Fernseher nicht geöffnet.", "The app is not open on the TV."))}',rate:'${js(t("Zu viele Tastendrücke. Kurz warten.", "Too many key presses. Wait a moment."))}',more:'${js(t("Mehr laden", "Load more"))}',playTv:'${js(t("Auf dem Fernseher abspielen", "Play on TV"))}',
epsBtn:'${js(t("Folgen", "Episodes"))}',noDesc:'${js(t("Keine Beschreibung vorhanden.", "No description available."))}',hold:'${js(t("Halten", "Hold"))}',stalker:'${js(t("Stalker-Portal und mehr", "Stalker portal and more"))}',keys:'${js(t("API-Schlüssel", "API keys"))}',paused:'${js(t("Pausiert", "Paused"))}',
unset:'${js(t("Nicht belegt", "Not set"))}',noFn:'${js(t("Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.", "This key has no function yet. You can assign one now."))}',
assign:'${js(t("Jetzt zuweisen", "Assign now"))}',press:'${js(t("Drücken", "Press"))}',aChan:'${js(t("Ein Sender …", "A channel …"))}',aCat:'${js(t("Eine Kategorie …", "A category …"))}',
ckeys:'${js(t("Farbtasten", "Color keys"))}',chcat:'${js(t("Sender und Kategorien", "Channels and categories"))}',
ckHint:'${js(t("Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.", "Each key can do one thing on press and another on hold. This also applies to remotes with color keys."))}',
close:'${js(t("Schließen", "Close"))}',schCh:'${js(t("Sender suchen", "Search channels"))}',mov:'${js(t("Filme", "Movies"))}',ser:'${js(t("Serien", "Series"))}',
kbNew:'${js(t("Was du hier tippst, ersetzt den Inhalt am Fernseher.", "What you type here replaces the content on the TV."))}',kbGone:'${js(t("Am Fernseher ist inzwischen ein anderes Feld markiert.", "Another field is selected on the TV now."))}',kbOk:'${js(t("Übernommen.", "Applied."))}',
cRed:'${js(t("Rot", "Red"))}',cGreen:'${js(t("Grün", "Green"))}',cYellow:'${js(t("Gelb", "Yellow"))}',cBlue:'${js(t("Blau", "Blue"))}'};
var P=$icons,ACT=$actions,SIMPLE=$simple;
var code='';try{code=new URLSearchParams(location.search).get('code')||localStorage.getItem('ipvio_code')||sessionStorage.getItem('ipvio_code')||''}catch(e){}
var kind='m',data={m:[],s:[],l:[]},cat=null,tm=null,seq=0,pane='s',bseq=0,dseq=0;
var qEl=document.getElementById('q'),list=document.getElementById('list'),toastEl=document.getElementById('toast'),hd=document.getElementById('hd'),pr=document.getElementById('pr');
var sheet=document.getElementById('sheet'),shb=document.getElementById('shb');
function toast(s){toastEl.textContent=s;toastEl.className='on';clearTimeout(toast.t);toast.t=setTimeout(function(){toastEl.className=''},2200)}
var askP=null,askMsg=null;
function ask(wrong){if(askP){if(wrong&&askMsg)askMsg.textContent=L.codeBad;return askP}
 askP=new Promise(function(res){var o=document.createElement('div');o.id='cd';
  var b=el('div','cb');b.appendChild(el('b',null,L.code));askMsg=el('small',null,wrong?L.codeBad:'');b.appendChild(askMsg);
  var i=document.createElement('input');i.type='text';i.inputMode='numeric';i.maxLength=4;i.autocomplete='off';i.setAttribute('pattern','[0-9]*');b.appendChild(i);
  var ok=el('button',null,'OK');
  function go(){var v=i.value.replace(/[^0-9]/g,'');if(v.length<4){askMsg.textContent=L.codeBad;return}
   code=v;badCode=null;try{sessionStorage.setItem('ipvio_code',v)}catch(e){}document.body.removeChild(o);askP=null;askMsg=null;res()}
  ok.onclick=go;i.onkeydown=function(e){if(e.key=='Enter')go()};b.appendChild(ok);o.appendChild(b);document.body.appendChild(o);i.focus()});
 return askP}
/* T-591: every request with a wrong code counts as an attempt. So one request checks a code (chk) and the others wait for it, and a refused code is not sent again, also not after a reload. */
var okCode='',badCode=null,chk=null;
document.addEventListener('visibilitychange',function(){if(!document.hidden)okCode=''});
function req(u){var c=code,end=null;if(c!==okCode)chk=new Promise(function(res){end=function(){chk=null;res()}});
 return fetch(u).then(function(r){if(r.status==403){badCode=c;if(okCode===c)okCode=''}else if(r.status!=429){okCode=c;keepCode(c)}if(end)end();return r},function(e){if(end)end();throw e})}
/* T-655: a code the TV accepted stays on this phone, so it is typed once (until the app on the TV makes a new code). */
function keepCode(c){try{localStorage.setItem('ipvio_code',c)}catch(e){}}
function dropCode(){code='';try{if(localStorage.getItem('ipvio_code')===badCode)localStorage.removeItem('ipvio_code');sessionStorage.removeItem('ipvio_code');var s=new URLSearchParams(location.search);
 if(s.has('code')){s.delete('code');s=s.toString();history.replaceState(null,'',location.pathname+(s?'?'+s:''))}}catch(e){}}
function api(p,o){function go(){if(code&&code===badCode){dropCode();return ask(true).then(go)}
  if(!code)return ask(false).then(go);
  if(chk)return chk.then(go);
  var u='/api/'+p+'?code='+encodeURIComponent(code);for(var k in o||{})u+='&'+k+'='+encodeURIComponent(o[k]);
  return req(u).then(function(r){if(r.status==403)return go();
   if(r.status==429){toast(L.lock);throw 0}
   if(!r.ok)throw 1;return r.json()})}
 return code?go():ask(false).then(go)}
function el(t,c,x){var e=document.createElement(t);if(c)e.className=c;if(x!=null)e.textContent=x;return e}
function svg(n){return '<svg viewBox="0 0 24 24" aria-hidden="true">'+(P[n]||'')+'</svg>'}
function ic(n){var s=el('span','ic');s.innerHTML=svg(n);return s}
function msg(s){list.innerHTML='';list.appendChild(el('div','msg',s))}
function row(title,sub,badge,fn){var b=el('button','row'),m=el('div','m');m.appendChild(el('b',null,title));if(sub)m.appendChild(el('small',null,sub));b.appendChild(m);
 if(badge)b.appendChild(el('span',badge==L.live?'bd live':'bd',badge));b.onclick=fn;return b}
function backBtn(fn,label){var b=el('button','back');b.appendChild(ic('left'));b.appendChild(document.createTextNode(label||L.back));b.onclick=fn;return b}
function play(id,s,n){var o={id:id};if(s!=null){o.s=s;o.e=n}return api('play',o).then(function(){toast(L.ok)}).catch(function(e){if(e!==0)toast(L.err);throw e})}
function hm(s){var d=new Date(s*1000);return (d.getHours()<10?'0':'')+d.getHours()+':'+(d.getMinutes()<10?'0':'')+d.getMinutes()}
function sz(u){return u.replace('/w500/','/w342/')}
function starBtn(on){var s=el('span','star'+(on?' fill':''));s.innerHTML=svg('star');s.setAttribute('role','button');s.setAttribute('aria-label',L.sfav);return s}
function liveRow(it,sub0){var sub=it.np?it.np+'  '+hm(it.ns)+' - '+hm(it.ne):(sub0||'');
 var b=row(it.t,sub,it.q,function(){play(it.id).catch(function(){})});
 if(it.p){var im=new Image();im.className='logo';im.alt='';im.loading='lazy';im.onerror=function(){im.remove()};im.src=it.p;b.insertBefore(im,b.firstChild)}
 var st=starBtn(it.f);st.onclick=function(ev){ev.stopPropagation();api('fav',{id:it.id}).then(function(d){it.f=d.f;st.className='star'+(d.f?' fill':'')}).catch(function(e){if(e!==0)toast(L.err)})};
 b.insertBefore(st,b.firstChild);return b}
function poster(u,t){var ph=el('div','ph');ph.appendChild(el('span','pt',t||''));
 if(u){var im=new Image();im.alt='';im.loading='lazy';im.decoding='async';im.onload=function(){ph.className='ph ld'};im.onerror=function(){im.remove()};im.src=sz(u);ph.appendChild(im)}return ph}
function meta(y,r){var m=el('small');if(y)m.appendChild(document.createTextNode(y));
 if(r&&r!='0'){if(y)m.appendChild(document.createTextNode(' · '));m.appendChild(ic('star'));m.appendChild(document.createTextNode(r))}return m}
function pcard(it,k){var b=el('button','pc');b.appendChild(poster(it.p,it.t));b.appendChild(el('b',null,it.t));b.appendChild(meta(it.y,it.r));b.onclick=function(){detail(it.id)};return b}
function skel(box,n){for(var i=0;i<n;i++){var b=el('div','pc sk');b.appendChild(el('div','ph'));b.appendChild(el('b',null,' '));box.appendChild(b)}}
var F={s:'',r:0,y:'',g:'',ge:'',co:'',lg:''};
function fsel(label,opts,val,fn){var s=el('select');s.setAttribute('aria-label',label);if(String(val)!=String(opts[0][0]))s.className='on';
 opts.forEach(function(o){var e=el('option',null,o[1]);e.value=o[0];if(String(o[0])==String(val))e.selected=true;s.appendChild(e)});s.onchange=function(){fn(s.value)};return s}
function cname(c){try{return new Intl.DisplayNames([document.documentElement.lang||'en'],{type:'region'}).of(c)||c}catch(e){return c}}
function fOk(it){if(F.r&&!(it.r>=F.r))return false;
 if(F.y){var p=F.y.split('-'),y=it.y||0;if(!y||y<+p[0]||y>+p[1])return false}
 if(F.ge&&(it.ge||[]).indexOf(F.ge)<0)return false;if(F.co&&(it.co||[]).indexOf(F.co)<0)return false;if(F.lg&&it.lg!=F.lg)return false;
 return !F.g||it.g==F.g}
function fSort(a){var b=a.slice(),t=function(x,y){return x.t.localeCompare(y.t)};
 if(F.s=='az')b.sort(t);else if(F.s=='za')b.sort(function(x,y){return t(y,x)});
 else if(F.s=='new')b.sort(function(x,y){return (y.y||0)-(x.y||0)});else if(F.s=='old')b.sort(function(x,y){return (x.y||9999)-(y.y||9999)});
 else if(F.s=='best')b.sort(function(x,y){return (y.r||0)-(x.r||0)});return b}
function fBar(a){var bar=el('div','fb'),live=kind=='l',cnt={};a.forEach(function(it){if(it.g)cnt[it.g]=(cnt[it.g]||0)+1});
 var gs=Object.keys(cnt).sort(function(x,y){return cnt[y]-cnt[x]}).slice(0,40);
 var again=function(){items(a)};
 bar.appendChild(fsel(L.fSort,[['',L.fRel],['az','A–Z'],['za','Z–A']].concat(live?[]:[['new',L.fNew],['old',L.fOld],['best',L.fBest]]),F.s,function(v){F.s=v;again()}));
 if(!live){
  bar.appendChild(fsel(L.fRate,[[0,L.fRate],[5,'5+'],[6,'6+'],[7,'7+'],[8,'8+']],F.r,function(v){F.r=+v;again()}));
  bar.appendChild(fsel(L.fYear,[['',L.fYear],['2020-3000','2020+'],['2010-2019','2010–2019'],['2000-2009','2000–2009'],['1990-1999','1990–1999'],['1-1989','≤ 1989']],F.y,function(v){F.y=v;again()}))}
 if(!live){var ge={},co={},lg={};a.forEach(function(it){(it.ge||[]).forEach(function(x){ge[x]=1});(it.co||[]).forEach(function(x){co[x]=1});if(it.lg)lg[it.lg]=it.ln});
  var gk=Object.keys(ge).sort(),ck=Object.keys(co).map(function(c){return [c,cname(c)]}).sort(function(x,y){return x[1].localeCompare(y[1])}),lk=Object.keys(lg).sort(function(x,y){return lg[x].localeCompare(lg[y])});
  if(gk.length)bar.appendChild(fsel(L.fGenre,[['',L.fGenre]].concat(gk.map(function(g){return [g,g]})),F.ge,function(v){F.ge=v;again()}));
  if(ck.length)bar.appendChild(fsel(L.fCountry,[['',L.fCountry]].concat(ck),F.co,function(v){F.co=v;again()}));
  if(lk.length>1)bar.appendChild(fsel(L.fLang,[['',L.fLang]].concat(lk.map(function(x){return [x,lg[x]]})),F.lg,function(v){F.lg=v;again()}))}
 if(gs.length>1)bar.appendChild(fsel(L.fCat,[['',L.fCat]].concat(gs.map(function(g){return [g,g+' ('+cnt[g]+')']})),F.g,function(v){F.g=v;again()}));
 if(F.s||F.r||F.y||F.g||F.ge||F.co||F.lg){var x=el('button','fx',L.fReset);x.onclick=function(){F={s:'',r:0,y:'',g:'',ge:'',co:'',lg:''};again()};bar.appendChild(x)}
 return bar}
function items(a){list.innerHTML='';if(!a.length){msg(L.none);return}
 list.appendChild(fBar(a));var b=fSort(a.filter(fOk));if(!b.length){list.appendChild(el('div','msg',L.none));return}
 if(kind=='l'){b.forEach(function(it){list.appendChild(liveRow(it,[it.y?it.y:'',it.g].filter(Boolean).join(' · ')))});return}
 var g=el('div','grid');b.forEach(function(it){g.appendChild(pcard(it,kind))});list.appendChild(g)}
function eps(it){msg(L.load);api('eps',{id:it.id}).then(function(a){list.innerHTML='';
 var bar=el('div','bar');bar.appendChild(backBtn(show));
 var seasons=[];a.forEach(function(e){if(seasons.indexOf(e.s)<0)seasons.push(e.s)});seasons.sort(function(x,y){return x-y});
 var sel=el('select');seasons.forEach(function(s){var o=el('option',null,L.season+' '+s);o.value=s;sel.appendChild(o)});bar.appendChild(sel);list.appendChild(bar);
 list.appendChild(el('div','sec',it.t));var box=el('div');list.appendChild(box);
 function fill(){box.innerHTML='';a.filter(function(e){return e.s==sel.value}).forEach(function(e){box.appendChild(row(e.n+'. '+e.t,null,null,function(){play(it.id,e.s,e.n).catch(function(){})}))})}
 sel.onchange=fill;fill()}).catch(function(e){if(e!==0)msg(L.err)})}
var rdata=null,rt=0;
function loadResume(){if(rdata&&Date.now()-rt<30000)return Promise.resolve(rdata);return api('resume').then(function(d){rdata=d;rt=Date.now();return d})}
function resumeRow(box,k){loadResume().then(function(d){var a=(d||[]).filter(function(x){return x.k==k});if(!a.length||kind!=k)return;
 box.appendChild(el('div','sec',L.cont));var r=el('div','rowx');
 a.forEach(function(x){var b=el('button','pc');b.appendChild(poster(x.img,x.t));
  if(x.p>0){var pb=el('div','pbar'),i=el('i');i.style.width=x.p+'%';pb.appendChild(i);b.appendChild(pb)}
  b.appendChild(el('b',null,x.t));if(x.k=='s'&&x.s)b.appendChild(el('small',null,L.season+' '+x.s+' · '+L.ep+' '+x.e));
  b.onclick=function(){(x.k=='s'&&x.s?play(x.id,x.s,x.e):play(x.id)).catch(function(){})};r.appendChild(b)});box.appendChild(r)}).catch(function(){})}
var bcat={},bcats={},bitems={};
function browseView(){var k=kind,me=++bseq;list.innerHTML='';
 var top=el('div');list.appendChild(top);resumeRow(top,k);
 var chips=el('div','chips');list.appendChild(chips);var grid=el('div','grid');list.appendChild(grid);var more=el('div');list.appendChild(more);
 function draw(){grid.innerHTML='';more.innerHTML='';var b=bitems[k];if(!b.a.length){grid.appendChild(el('div','msg',L.none))}
  b.a.forEach(function(it){grid.appendChild(pcard(it,k))});
  if(b.n){var m=el('button','ghost',L.more);m.onclick=function(){m.disabled=true;load(true)};more.appendChild(m)}}
 function load(next){var b=bitems[k];if(!next&&b&&b.g==bcat[k]){draw();return}
  if(!next){grid.innerHTML='';skel(grid,9)}
  api('browse',{k:k,g:bcat[k],o:next?b.n:''}).then(function(d){if(me!=bseq||kind!=k)return;
   if(!next)bitems[k]={g:bcat[k],a:[],n:null};bitems[k].a=bitems[k].a.concat(d.i);bitems[k].n=d.n;draw()}).catch(function(e){if(e!==0&&me==bseq)msg(L.err)})}
 function fill(cs){chips.innerHTML='';if(!cs.length){grid.innerHTML='';grid.appendChild(el('div','msg',L.none));return}
  if(!bcat[k]||!cs.some(function(c){return c.g==bcat[k]}))bcat[k]=cs[0].g;
  cs.forEach(function(c){var b=el('button',c.g==bcat[k]?'on':null,c.g);b.setAttribute('aria-pressed',c.g==bcat[k]?'true':'false');b.appendChild(el('span','cnt',''+c.n));
   b.onclick=function(){if(bcat[k]==c.g)return;bcat[k]=c.g;browseView()};chips.appendChild(b)});
  var on=chips.querySelector('.on');if(on)chips.scrollLeft=Math.max(0,on.offsetLeft-16);
  load(false)}
 if(bcats[k]){fill(bcats[k]);return}
 skel(grid,9);api('browse',{k:k}).then(function(cs){bcats[k]=cs;if(me==bseq&&kind==k)fill(cs)}).catch(function(e){if(e!==0&&me==bseq)msg(L.err)})}
function btn(c,t,fn){var b=el('button',c,t);b.onclick=fn;return b}
var shAt=0;
function openSheet(){shAt=Date.now();sheet.hidden=false;document.body.style.overflow='hidden'}
function closeSheet(){sheet.hidden=true;document.body.style.overflow='';shb.innerHTML=''}
sheet.onclick=function(e){if(e.target===sheet&&Date.now()-shAt>400)closeSheet()};document.getElementById('shx').onclick=closeSheet;
document.addEventListener('keydown',function(e){if(e.key=='Escape'&&!sheet.hidden)closeSheet()});
function detail(id){openSheet();shb.innerHTML='';shb.appendChild(el('div','msg',L.load));var me=++dseq;
 api('info',{id:id}).then(function(d){if(me!=dseq||sheet.hidden)return;shb.innerHTML='';var dh;
  if(d.b){var hero=el('div','hero'),im=new Image();im.alt='';im.onerror=function(){hero.remove();if(dh)dh.className='dh nohero'};im.src=d.b.replace('/w1280/','/w780/');hero.appendChild(im);shb.appendChild(hero)}
  dh=el('div','dh'+(d.b?'':' nohero'));dh.appendChild(poster(d.p,d.t));var tx=el('div','dt');tx.appendChild(el('h2',null,d.t));
  var m=meta(d.y||'',d.r);m.className='meta';if(d.rt)m.appendChild(document.createTextNode(((d.y||d.r!='0')?' · ':'')+d.rt+' min'));tx.appendChild(m);dh.appendChild(tx);shb.appendChild(dh);
  if(d.gn&&d.gn.length){var g=el('div','gn');d.gn.forEach(function(x){g.appendChild(el('span',null,x))});shb.appendChild(g)}
  shb.appendChild(el('p','ov',d.o||L.noDesc));
  var a=el('div','da'),toEps=function(){closeSheet();eps({id:d.id,t:d.t})},done=function(){closeSheet()};
  if(d.k=='s'){if(d.s){a.appendChild(btn('pri',L.cont+' · S'+d.s+' E'+d.e,function(){play(d.id,d.s,d.e).then(done,function(){})}));a.appendChild(btn('sec2',L.epsBtn,toEps))}
   else a.appendChild(btn('pri',L.epsBtn,toEps))}
  else a.appendChild(btn('pri',d.pc>0?L.cont+' · '+d.pc+' %':L.playTv,function(){play(d.id).then(done,function(){})}));
  shb.appendChild(a)}).catch(function(e){if(me==dseq){shb.innerHTML='';shb.appendChild(el('div','msg',e===0?L.none:L.err))}})}
function chList(call,o,backFn,backLabel,title){msg(L.load);api(call,o).then(function(a){list.innerHTML='';list.appendChild(backBtn(backFn,backLabel));
 if(title)list.appendChild(el('div','sec',title));if(!a.length){list.appendChild(el('div','msg',L.none));return}
 a.forEach(function(it){list.appendChild(liveRow(it))})}).catch(function(e){if(e!==0)msg(L.err)})}
function cats(){msg(L.load);api('cats').then(function(a){list.innerHTML='';
 var fb=row(L.favs,null,null,function(){chList('favs',{},cats,L.cats,L.favs)});list.appendChild(fb);
 list.appendChild(el('div','sec',L.mylists));
 api('lists').then(function(ls){ls.forEach(function(l){list.insertBefore(row(l.g,l.n+'',null,function(){chList('list',{i:l.i},cats,L.cats,l.g)}),mark)})}).catch(function(){});
 var mark=el('div','sec',L.cats);list.appendChild(mark);if(!a.length){return}
 a.forEach(function(c){list.appendChild(row(c.g,c.n+'',null,function(){chans(c.g)}))})}).catch(function(e){if(e!==0)msg(L.err)})}
function importList(){var f=document.createElement('input');f.type='file';f.onchange=function(){var x=f.files[0];if(!x)return;msg(L.load);
 fetch('/listimport?name='+encodeURIComponent(x.name)+'&code='+encodeURIComponent(code),{method:'POST',body:x}).then(function(r){if(!r.ok)throw 1;toast(L.impDone);settings()}).catch(function(){toast(L.err);settings()})};f.click()}
function chans(g){chList('channels',{g:g},cats,L.cats,null)}
function manage(){msg(L.load);api('groups').then(function(a){list.innerHTML='';list.appendChild(backBtn(cats));
 list.appendChild(el('div','msg',L.manageHint));
 a.forEach(function(c){var b=row(c.g,c.n+'',c.h?L.hidden:L.shown,null);
  b.onclick=function(){c.h=!c.h;api('hide',{g:c.g,h:c.h?1:0}).then(function(){var bd=b.querySelector('.bd');bd.textContent=c.h?L.hidden:L.shown;b.style.opacity=c.h?0.5:1}).catch(function(e){c.h=!c.h;if(e!==0)toast(L.err)})};
  if(c.h)b.style.opacity=0.5;list.appendChild(b)})}).catch(function(e){if(e!==0)msg(L.err)})}
function sb(label,fn,on){var b=el('button','sb'+(on?' on':''),label);b.onclick=function(ev){ev.stopPropagation();fn(b)};return b}
function card(title,sub,badge){var c=el('div','card');var b=el('b',null,title);if(badge){var x=el('span',badge==L.live?'bd live':'bd',badge);x.style.marginLeft='8px';b.appendChild(x)}c.appendChild(b);if(sub)c.appendChild(el('small',null,sub));return c}
function head(title,backFn){list.innerHTML='';if(backFn)list.appendChild(backBtn(backFn));if(title)list.appendChild(el('div','sec',title))}
function fail(e){if(e!==0)toast(L.err)}
/* T-655: the keys form gets the code this page holds (checked by api('state') first), so the phone is not asked again. */
function openKeys(){var f=document.createElement('form');f.method='post';f.action='/keys/open';var i=document.createElement('input');
 i.type='hidden';i.name='code';i.value=code;f.appendChild(i);document.body.appendChild(f);f.submit()}
function settings(){head(L.set,null);
 [[L.pls,plView],[L.ckeys,ckView],[L.cLive,function(){catView('live')}],[L.cMov,function(){catView('movie')}],[L.cSer,function(){catView('series')}],
  [L.imp,importList],[L.teams,function(){teamsView(false)}],[L.adult,adultView],[L.lang,langView]].forEach(function(x){var r=row(x[0],null,null,x[1]);r.appendChild(ic('right'));list.appendChild(r)});
 var ky=row(L.keys,null,null,function(){api('state').then(openKeys).catch(fail)});ky.appendChild(ic('out'));list.appendChild(ky);
 var st=row(L.stalker,null,null,function(){location.href='/'});st.appendChild(ic('out'));list.appendChild(st)}
function plView(){msg(L.load);api('pls').then(function(a){head(L.pls,settings);
 a.forEach(function(p){var c=card(p.n,p.h,p.a?L.main:null),acts=el('div','acts');
  if(!p.a)acts.appendChild(sb(L.mkMain,function(){api('plmain',{i:p.i}).then(function(){toast(L.done);setTimeout(plView,800)}).catch(fail)}));
  acts.appendChild(sb(L.ren,function(){var n=prompt(L.newName,p.n);if(n&&n.trim())api('plren',{i:p.i,n:n.trim()}).then(function(){setTimeout(plView,300)}).catch(fail)}));
  if(p.x)acts.appendChild(sb(L.chLogin,function(){if(c.querySelector('.lgf'))return;var g=el('div','lgf'),hs=el('input','fld');hs.value=p.s;hs.placeholder=L.srv;hs.autocapitalize='off';
   var us=el('input','fld');us.value=p.u;us.placeholder=L.usr;us.autocapitalize='off';var pw=el('input','fld');pw.type='password';pw.placeholder=L.keepPw;pw.autocapitalize='off';pw.autocomplete='off';
   g.appendChild(hs);g.appendChild(us);g.appendChild(pw);var ga=el('div','acts');
   ga.appendChild(sb(L.saveLogin,function(){api('plcred',{i:p.i,s:hs.value.trim(),u:us.value.trim(),p:pw.value}).then(function(){toast(L.done);setTimeout(plView,1500)}).catch(fail)},true));
   g.appendChild(ga);c.appendChild(g)}));
  acts.appendChild(sb(L.del,function(){if(confirm(L.delQ+'\n'+p.n))api('pldel',{i:p.i}).then(function(){toast(L.done);setTimeout(plView,800)}).catch(fail)}));
  c.appendChild(acts);list.appendChild(c)});
 list.appendChild(el('div','sec',L.add));
 var f=el('div','card');f.appendChild(el('small',null,L.m3u));var u=el('input','fld');u.placeholder='http://…/playlist.m3u';f.appendChild(u);
 f.appendChild(el('small',null,L.xt));var hs=el('input','fld');hs.placeholder=L.srv;var us=el('input','fld');us.placeholder=L.usr;us.autocapitalize='off';var pw=el('input','fld');pw.placeholder=L.pw;pw.autocapitalize='off';
 f.appendChild(hs);f.appendChild(us);f.appendChild(pw);
 var sa=el('div','acts');sa.appendChild(sb(L.send,function(){var b='code='+encodeURIComponent(code);
  if(u.value.trim())b+='&url='+encodeURIComponent(u.value.trim());else b+='&host='+encodeURIComponent(hs.value.trim())+'&user='+encodeURIComponent(us.value.trim())+'&pass='+encodeURIComponent(pw.value.trim());
  fetch('/send',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:b}).then(function(r){if(!r.ok)throw 1;toast(L.sent);u.value='';pw.value=''}).catch(function(){toast(L.err)})},true));
 f.appendChild(sa);list.appendChild(f)}).catch(function(e){if(e!==0)msg(L.err)})}
function catView(a,keep){var y=keep?window.scrollY:0;if(!keep)msg(L.load);api('vcats',{a:a}).then(function(d){head(a=='live'?L.cLive:a=='movie'?L.cMov:L.cSer,settings);
 list.appendChild(el('div','msg',L.catHint));
 var gens=d.c.filter(function(x){return x.gen}),cs=d.c.filter(function(x){return !x.gen});
 if(gens.length){list.appendChild(el('div','sec',L.genres));gens.forEach(function(x){var c=card(x.l,null,x.h?L.hidden:null),acts=el('div','acts');
  acts.appendChild(sb(x.h?L.showC:L.hide,function(){api('vhide',{a:a,g:x.g,h:x.h?0:1}).then(function(){catView(a,1)}).catch(fail)}));c.appendChild(acts);if(x.h)c.style.opacity=0.55;list.appendChild(c)});
  list.appendChild(el('div','sec',L.cats))}
 cs.forEach(function(x){var c=card(x.g,x.n+'',x.h?L.hidden:null),acts=el('div','acts');
  function mv(dir){api('vmove',{a:a,g:x.g,d:dir}).then(function(){catView(a,1)}).catch(fail)}
  acts.appendChild(sb(L.up,function(){mv('up')}));acts.appendChild(sb(L.down,function(){mv('down')}));
  acts.appendChild(sb(L.top,function(){mv('top')}));acts.appendChild(sb(L.bottom,function(){mv('bottom')}));
  if(a=='live')acts.appendChild(sb(L.sfav,function(){api('vfav',{g:x.g}).then(function(){setTimeout(function(){catView(a,1)},200)}).catch(fail)},x.f));
  acts.appendChild(sb(x.h?L.showC:L.hide,function(){api('vhide',{a:a,g:x.g,h:x.h?0:1}).then(function(){setTimeout(function(){catView(a,1)},200)}).catch(fail)}));
  c.appendChild(acts);if(x.h)c.style.opacity=0.55;list.appendChild(c)});
 if(keep)window.scrollTo(0,y)}).catch(function(e){if(e!==0)msg(L.err)})}
function adultView(){msg(L.load);api('adult').then(function(d){head(L.adult,settings);var c=card(d.hide?L.adultOn:L.adultOff,null,null),acts=el('div','acts');
 if(d.hide)acts.appendChild(sb(d.pin?L.adultShow:L.adultShow0,function(){var p=d.pin?prompt(L.pinQ):'';if(d.pin&&!p)return;
  api('adultset',{v:0,pin:p||''}).then(function(r){if(r.ok===false){toast(L.pinBad);return}toast(L.done);setTimeout(adultView,300)}).catch(fail)}));
 else acts.appendChild(sb(L.adultHide,function(){api('adultset',{v:1}).then(function(){toast(L.done);setTimeout(adultView,300)}).catch(fail)},true));
 c.appendChild(acts);list.appendChild(c)}).catch(function(e){if(e!==0)msg(L.err)})}
function langView(){msg(L.load);api('langs').then(function(d){head(L.lang,settings);
 [{c:'',n:L.auto}].concat(d.l).forEach(function(x){var r=row(x.n,null,null,function(){api('setlang',{c:x.c}).then(function(){toast(L.done);setTimeout(langView,300)}).catch(fail)});
  if(x.c==d.c)r.appendChild(ic('check'));list.appendChild(r)})}).catch(function(e){if(e!==0)msg(L.err)})}
var sub='today',sdata={},stime={};
function day(s){var d=new Date(s*1000),n=new Date();if(d.toDateString()==n.toDateString())return hm(s);return d.getDate()+'.'+(d.getMonth()+1)+'. '+hm(s)}
function subBar(){var b=el('div','sub');[['today',L.today],['fav',L.sfav],['mine',L.mine],['teams',L.teams]].forEach(function(x){var t=el('button',x[0]==sub?'on':null,x[1]);
 t.onclick=function(){sub=x[0];sportView()};b.appendChild(t)});return b}
function gameCard(g){var title=g.ti?g.ti:(g.h+(g.st>0?'  '+g.hs+' : '+g.as+'  ':'  vs  ')+g.a);
 var c=card(title,g.lg+' · '+(g.st==1?L.live+' '+g.d:g.st==2?g.d:day(g.t)),g.st==1?L.live:null),acts=el('div','acts');
 if(g.w&&g.st<2)acts.appendChild(sb(L.watch,function(){api('swatch',{k:g.k}).then(function(r){toast(r.ok?L.ok+' '+r.ch:L.noCh)}).catch(fail)},true));
 acts.appendChild(sb(g.p?L.pinned:L.pin,function(b){api('spin',{k:g.k}).then(function(r){g.p=r.p;b.textContent=r.p?L.pinned:L.pin;b.className='sb'+(r.p?' on':'');stime.mine=0}).catch(fail)},g.p));
 c.appendChild(acts);return c}
function sportView(){if(sub=='teams'){teamsView(true);return}
 var draw=function(d){list.innerHTML='';list.appendChild(subBar());
  if(d.off){list.appendChild(el('div','msg',L.sOff));return}
  var q=qEl.value.trim().toLowerCase(),a=d.g.filter(function(g){return !q||(g.h+' '+g.a+' '+g.ti+' '+g.lg).toLowerCase().indexOf(q)>=0});
  if(!a.length){list.appendChild(el('div','msg',sub=='fav'&&d.nofav?L.noFav:sub=='mine'?L.noMine:L.noGames));return}
  a.forEach(function(g){list.appendChild(gameCard(g))})};
 if(sdata[sub]&&Date.now()-(stime[sub]||0)<30000){draw(sdata[sub]);return}
 list.innerHTML='';list.appendChild(subBar());list.appendChild(el('div','msg',L.load));var me=sub;
 api('sport',{v:sub}).then(function(d){sdata[me]=d;stime[me]=Date.now();if(sub==me&&kind=='sp')draw(d)}).catch(function(e){if(e!==0)msg(L.err)})}
var tLeague='';
function teamsView(inSport){msg(L.load);api('sleagues').then(function(ls){list.innerHTML='';
 if(inSport)list.appendChild(subBar());else{head(L.teams,settings)}
 if(!ls.length){list.appendChild(el('div','msg',L.noGames));return}
 if(!tLeague||!ls.some(function(l){return l.p==tLeague}))tLeague=ls[0].p;
 var sel=el('select','fld');ls.forEach(function(l){var o=el('option',null,l.n);o.value=l.p;if(l.p==tLeague)o.selected=true;sel.appendChild(o)});list.appendChild(sel);
 var box=el('div');list.appendChild(box);
 function fill(){box.innerHTML='';box.appendChild(el('div','msg',L.load));api('steams',{p:tLeague}).then(function(ts){box.innerHTML='';if(!ts.length){box.appendChild(el('div','msg',L.noGames));return}
  ts.forEach(function(t){var r=row(t.n,null,null,null),st=starBtn(t.f);r.insertBefore(st,r.firstChild);
   r.onclick=function(){api('stfav',{p:tLeague,id:t.id}).then(function(x){t.f=x.f;st.className='star'+(x.f?' fill':'');stime.fav=0}).catch(fail)};box.appendChild(r)})}).catch(function(e){if(e!==0)box.innerHTML=''})}
 sel.onchange=function(){tLeague=sel.value;fill()};fill()}).catch(function(e){if(e!==0)msg(L.err)})}
var pSub='live',pSeq=0;
function progView(){var q=qEl.value.trim(),me=++pSeq;list.innerHTML='';
 var sb=el('div','sub');[['live',L.progLive],['up',L.progUp]].forEach(function(s){var b=el('button',null,s[1]);if(s[0]==pSub)b.className='on';b.onclick=function(){pSub=s[0];progView()};sb.appendChild(b)});list.appendChild(sb);
 if(!q){list.appendChild(el('div','msg',L.progHint));return}
 api('prog',{q:q,t:pSub}).then(function(a){if(me!=pSeq||kind!='p')return;
  if(!a.length){list.appendChild(el('div','msg',L.none));return}
  a.forEach(function(x){var tm=function(s){return new Date(s*1000).toLocaleTimeString([],{hour:'2-digit',minute:'2-digit'})};
   list.appendChild(row(x.t,x.c+'  ·  '+tm(x.s)+' – '+tm(x.e),null,function(){play(x.id).catch(function(){})}))})}).catch(function(e){if(e!==0)msg(L.err)})}
function show(){if(pane!='s')return;var q=qEl.value.trim();
 if(kind=='p'){progView();return}
 if(kind=='sp'){sportView();return}
 if(!q){if(kind=='l')cats();else browseView();return}
 items(data[kind])}
function search(){var q=qEl.value.trim(),me=++seq;if(!q||kind=='sp'||kind=='p'){show();return}
 api('search',{q:q}).then(function(d){if(me!=seq)return;if(d.loading){msg(L.wait);return}data=d;
  var bs=document.querySelectorAll('#tabs button');bs[0].textContent=d.nm?'${js(t("Filme", "Movies"))} '+d.nm:'${js(t("Filme", "Movies"))}';
  bs[1].textContent=d.ns?'${js(t("Serien", "Series"))} '+d.ns:'${js(t("Serien", "Series"))}';bs[2].textContent=d.nl?'Live TV '+d.nl:'Live TV';show()}).catch(function(e){if(e!==0)msg(L.err)})}
qEl.oninput=function(){clearTimeout(tm);tm=setTimeout(search,300)};
Array.prototype.forEach.call(document.querySelectorAll('#tabs button'),function(b){b.onclick=function(){kind=b.getAttribute('data-k');
 Array.prototype.forEach.call(document.querySelectorAll('#tabs button'),function(x){x.className=x==b?'on':''});show()}});
Array.prototype.forEach.call(document.querySelectorAll('[data-c]'),function(b){b.onclick=function(){
 api('ctl',{c:b.getAttribute('data-c'),v:b.getAttribute('data-v')||''}).then(function(d){if(d&&d.idle)toast(L.idle)}).catch(function(e){if(e!==0)toast(L.err)})}});
var REP={up:1,down:1,left:1,right:1,chup:1,chdown:1},COL={red:1,green:1,yellow:1,blue:1};
function send(k,o){o=o||{};o.k=k;try{if(navigator.vibrate)navigator.vibrate(8)}catch(e){}
 return api('key',o).then(function(d){if(d&&d.bg)toast(L.bg);else if(d&&d.rate)toast(L.rate)}).catch(function(e){if(e!==0)toast(L.err)})}
Array.prototype.forEach.call(document.querySelectorAll('[data-key]'),function(b){var k=b.getAttribute('data-key'),t=null,held=false,down=false,n=0;
 function stop(fire){clearTimeout(t);t=null;b.classList.remove('dn');if(fire&&down&&COL[k]&&!held)fireCol(k,false);down=false}
 b.addEventListener('pointerdown',function(e){if(e.button>0)return;e.preventDefault();try{b.setPointerCapture(e.pointerId)}catch(x){}
  down=true;held=false;b.classList.add('dn');
  if(COL[k]){t=setTimeout(function(){held=true;fireCol(k,true)},600);return}
  send(k);if(REP[k]){n=0;t=setTimeout(function loop(){send(k,{r:++n});t=setTimeout(loop,160)},450)}});
 b.addEventListener('pointerup',function(){stop(true)});
 b.addEventListener('pointercancel',function(){stop(false)});
 b.addEventListener('lostpointercapture',function(){if(down)stop(true)});
 b.addEventListener('click',function(e){if(e.detail===0){if(COL[k])fireCol(k,false);else send(k)}});
 b.addEventListener('contextmenu',function(e){e.preventDefault()})});
var CK=null,CKC=['red','green','yellow','blue'],CKN={red:L.cRed,green:L.cGreen,yellow:L.cYellow,blue:L.cBlue};
function ckLabel(b){if(!b||b.v=='none')return '';var id=b.v.split(':')[0];if(id=='ch'||id=='cat')return b.n||'';if(id=='cats')return b.v=='cats:s'?L.cSer:L.cMov;return ACT[id]||''}
function ckSlot(c,hold){return CKC.indexOf(c)*2+(hold?1:0)}
function ckLabels(){if(!CK)return;CKC.forEach(function(c){var b=document.querySelector('.ck .'+c),a=CK[c];if(!b||!a)return;var p=ckLabel(a[0]),h=ckLabel(a[1]);
 b.querySelector('b').textContent=p||L.unset;b.querySelector('small').textContent=L.hold+': '+(h||'–');b.querySelector('i').textContent=p?'':'+';b.classList.toggle('off',!p&&!h);
 b.setAttribute('aria-label',CKN[c]+': '+(p||L.unset)+(h?', '+L.hold+': '+h:''))})}
function ckeys(){return api('ckeys').then(function(d){CK=d;ckLabels();return d}).catch(function(){})}
function fireCol(k,hold){if(!CK){ckeys().then(function(){if(CK)fireCol(k,hold);else send(k,hold?{hold:1}:null)});return}var a=CK[k],b=a&&a[hold?1:0];if(a&&(!b||b.v=='none')){unset(k,hold);return}send(k,hold?{hold:1}:null)}
function unset(k,hold){openSheet();shb.innerHTML='';var w=el('div','pop');w.appendChild(el('h2',null,CKN[k]+' · '+(hold?L.hold:L.press)));w.appendChild(el('p',null,L.noFn));shb.appendChild(w);
 var a=el('div','da');a.appendChild(btn('pri',L.assign,function(){var s=ckSlot(k,hold);go('u');ckPick(s)}));a.appendChild(btn('sec2',L.close,closeSheet));shb.appendChild(a)}
function ckSet(slot,v){api('ckset',{s:slot,v:v}).then(function(d){CK=d;ckLabels();toast(L.done);ckView()}).catch(fail)}
function ckView(){head(L.ckeys,settings);list.appendChild(el('div','msg',L.ckHint));
 var draw=function(){CKC.forEach(function(c){var h0=el('div','ckh');h0.appendChild(el('i','sw '+c));h0.appendChild(el('b',null,CKN[c]));list.appendChild(h0);
  [0,1].forEach(function(h){var r=row(h?L.hold:L.press,ckLabel(CK[c][h])||L.unset,null,function(){ckPick(ckSlot(c,h))});r.appendChild(ic('right'));list.appendChild(r)})})};
 if(CK)draw();else ckeys().then(function(){if(CK&&pane=='u')draw()})}
function ckPick(slot){var c=CKC[slot>>1],h=slot&1,cur=CK&&CK[c]?CK[c][h]:{v:'none',n:''},cid=cur.v.split(':')[0];
 head(CKN[c]+' · '+(h?L.hold:L.press),ckView);
 SIMPLE.forEach(function(id){var r=row(ACT[id],null,null,function(){ckSet(slot,id)});if(cur.v==id)r.appendChild(ic('check'));list.appendChild(r)});
 list.appendChild(el('div','sec',L.chcat));
 [[L.aChan,cid=='ch'?cur.n:null,function(){ckChan(slot)},cid=='ch',true],[L.cMov,null,function(){ckSet(slot,'cats:m')},cur.v=='cats:m'],
  [L.cSer,null,function(){ckSet(slot,'cats:s')},cur.v=='cats:s'],[L.aCat,cid=='cat'?cur.n:null,function(){ckCat(slot)},cid=='cat',true]].forEach(function(x){
  var r=row(x[0],x[1],null,x[2]);r.appendChild(ic(x[3]?'check':x[4]?'right':''));list.appendChild(r)})}
function ckChan(slot){head(L.aChan,function(){ckPick(slot)});var f=el('input','fld');f.type='search';f.placeholder=L.schCh;f.autocomplete='off';list.appendChild(f);
 var box=el('div');list.appendChild(box);var sq=0,tmr=null;
 function fill(a,q){box.innerHTML='';if(!a.length){box.appendChild(el('div','msg',q?L.none:L.hint));return}
  a.forEach(function(it){var r=row(it.t,it.g,null,function(){ckSet(slot,'ch:'+it.id)});
   if(it.p){var im=new Image();im.className='logo';im.alt='';im.loading='lazy';im.onerror=function(){im.remove()};im.src=it.p;r.insertBefore(im,r.firstChild)}box.appendChild(r)})}
 function load(){var q=f.value.trim(),me=++sq;box.innerHTML='';box.appendChild(el('div','msg',L.load));
  (q?api('search',{q:q}).then(function(d){return d.l||[]}):api('favs')).then(function(a){if(me==sq)fill(a,q)}).catch(function(e){if(e!==0&&me==sq)fill([],q)})}
 f.oninput=function(){clearTimeout(tmr);tmr=setTimeout(load,300)};load()}
var ckK='l';
function ckCat(slot){head(L.aCat,function(){ckPick(slot)});var bar=el('div','sub'),box=el('div'),k=ckK;
 [['l','Live TV'],['m',L.mov],['s',L.ser]].forEach(function(x){var b=el('button',x[0]==k?'on':null,x[1]);b.onclick=function(){ckK=x[0];ckCat(slot)};bar.appendChild(b)});
 list.appendChild(bar);list.appendChild(box);box.appendChild(el('div','msg',L.load));
 (k=='l'?api('cats'):api('browse',{k:k})).then(function(a){if(ckK!=k)return;box.innerHTML='';if(!a.length){box.appendChild(el('div','msg',L.none));return}
  a.forEach(function(c){box.appendChild(row(c.g,c.n+'',null,function(){ckSet(slot,'cat:'+k+'|'+c.g)}))})}).catch(function(e){if(e!==0)box.innerHTML=''})}
function clock(s){s=Math.max(0,s|0);var h=(s/3600)|0,m=((s%3600)/60)|0,r=s%60;return(h?h+':'+(m<10?'0':''):'')+m+':'+(r<10?'0':'')+r}
var nowId='',seekHold=0,QK=null,qkT=0;
var seekEl=document.getElementById('seek'),nowImg=document.getElementById('nowi'),nowTr=document.getElementById('nowtr');
function hhmm(s){return new Date(s*1000).toLocaleTimeString([],{hour:'2-digit',minute:'2-digit'})}
var isLive=false;
function showNow(d){isLive=!!(d.a&&d.live);
 document.getElementById('nowc').className='now'+(d.a&&d.pl?' on':'');document.getElementById('nowt').textContent=d.a?(d.t||L.ok):L.idle;
 document.getElementById('nows').textContent=d.a?(d.live?L.live:clock(d.pos)+(d.dur>0?' / '+clock(d.dur):''))+(d.pl?'':' · '+L.paused):'';
 var src=d.a&&d.p?d.p:'';if(nowImg.getAttribute('data-src')!==src){nowImg.setAttribute('data-src',src);nowImg.hidden=!src;if(src)nowImg.src=src}
 nowImg.className=d.live?'tv':'';
 var ep=document.getElementById('nowe');ep.hidden=!(d.a&&(d.np||d.xp));
 if(!ep.hidden){document.getElementById('nowep').textContent=d.np?hhmm(d.ns)+' – '+hhmm(d.ne)+'  '+d.np:'';
  var w=d.np&&d.ne>d.ns?Math.max(0,Math.min(100,(Date.now()/1000-d.ns)*100/(d.ne-d.ns))):0;document.getElementById('noweb').style.width=w+'%';
  document.getElementById('nowx').textContent=d.xp?L.next+': '+hhmm(d.xs)+'  '+d.xp:''}
 nowTr.hidden=!d.a;
 var sk=d.a&&!d.live&&d.dur>0;seekEl.hidden=!sk;if(sk&&Date.now()>seekHold){seekEl.max=d.dur;seekEl.value=d.pos}
 var id=d.a&&d.id?d.id:'';if(id!==nowId){nowId=id;quick(true)}else quick(false)}
function poll(){if(pane!='r'||document.hidden||askP)return;api('state').then(showNow).catch(function(){})}
nowImg.onerror=function(){nowImg.hidden=true};
seekEl.oninput=function(){seekHold=Date.now()+8000;document.getElementById('nows').textContent=clock(+seekEl.value)+' / '+clock(+seekEl.max)};
seekEl.onchange=function(){seekHold=Date.now()+3000;api('ctl',{c:'seek',v:seekEl.value}).then(function(d){if(d&&d.idle)toast(L.idle)}).catch(function(e){if(e!==0)toast(L.err)})};
function quick(now){if(!now&&Date.now()-qkT<30000)return;qkT=Date.now();
 api('quick').then(function(a){var box=document.getElementById('quick'),sig=JSON.stringify(a.map(function(x){return [x.id,x.t,x.p]}));box.hidden=!a.length;if(sig===QK)return;QK=sig;box.innerHTML='';
  a.forEach(function(it){var b=el('button'),lg=el('span','lg'),ab=it.t.slice(0,3);
   if(it.p){var im=new Image();im.alt='';im.loading='lazy';im.onerror=function(){lg.textContent=ab};im.src=it.p;lg.appendChild(im)}else lg.textContent=ab;
   b.appendChild(lg);b.appendChild(el('small',null,it.t));b.onclick=function(){play(it.id).then(function(){setTimeout(poll,1200)},function(){})};box.appendChild(b)})}).catch(function(){})}
var LN=null;try{LN=new Intl.DisplayNames([document.documentElement.lang],{type:'language'})}catch(e){}
function trName(x,i){var n=x.n;if(!n&&x.l){try{n=LN?LN.of(x.l):x.l}catch(e){n=x.l}}if(!n)n=L.trN+' '+(i+1);
 var c={1:'Mono',2:'Stereo',6:'5.1',8:'7.1'}[x.c];return c?n+' · '+c:n}
function subFind(){shb.innerHTML='';var w=el('div','tr');shb.appendChild(w);w.appendChild(el('h2',null,L.subS));var m=el('div','msg',L.load);w.appendChild(m);
 api('subs').then(function(d){if(d.idle){m.textContent=L.idle;return}if(d.rate){m.textContent=L.rate;return}
  if(!d.hits.length){m.textContent=d.err||L.subNone;return}m.remove();
  d.hits.forEach(function(h,i){w.appendChild(row(h.l,h.m,null,function(){toast(L.load);api('subget',{i:i}).then(function(r){if(r.changed){toast(L.subChanged);closeSheet()}else if(r.rate)toast(L.rate);else if(r.idle)toast(L.idle);else if(r.ok){toast(L.subOk);closeSheet()}else toast(r.err||L.err)}).catch(fail)}))})}).catch(function(e){if(e!==0)m.textContent=L.err})}
function trDraw(d){shb.innerHTML='';var w=el('div','tr');shb.appendChild(w);w.appendChild(el('h2',null,L.trT));
 if(d.idle){w.appendChild(el('div','msg',L.idle));return}
 function opt(name,on,kind,i){var r=row(name,null,null,function(){api('track',{t:kind,i:i}).then(function(){setTimeout(trLoad,500)}).catch(fail)});r.setAttribute('aria-pressed',on?'true':'false');if(on)r.appendChild(ic('check'));w.appendChild(r)}
 w.appendChild(el('div','sec',L.trA));if(!d.a.length)w.appendChild(el('div','msg',L.trNoA));
 d.a.forEach(function(x,i){opt(trName(x,i),x.s,'a',i)});
 w.appendChild(el('div','sec',L.trS));opt(L.trOff,d.off,'s',-1);
 if(!isLive){var sr=row(L.subS,null,null,function(){subFind()});sr.appendChild(ic('right'));w.appendChild(sr)}
 d.t.forEach(function(x,i){opt(trName(x,i),x.s&&!d.off,'s',i)});if(!d.t.length)w.appendChild(el('div','msg',L.trNoS))}
function trLoad(){if(sheet.hidden)return;api('tracks').then(function(d){if(!sheet.hidden&&shb.querySelector('.tr'))trDraw(d)}).catch(fail)}
nowTr.onclick=function(){openSheet();shb.innerHTML='';var w=el('div','tr');w.appendChild(el('div','msg',L.load));shb.appendChild(w);trLoad()};
var dpadEl=document.getElementById('dpad'),swEl=document.getElementById('swipe'),padSw=document.getElementById('padsw'),swipeOn=false;
try{swipeOn=localStorage.getItem('ipvio_swipe')==='1'}catch(e){}
function padMode(){dpadEl.hidden=swipeOn;swEl.hidden=!swipeOn;padSw.innerHTML=svg(swipeOn?'dpad':'swipe');padSw.setAttribute('aria-label',swipeOn?L.swOff:L.swOn)}
padSw.onclick=function(){swipeOn=!swipeOn;try{localStorage.setItem('ipvio_swipe',swipeOn?'1':'0')}catch(e){}padMode()};
padMode();
/* A step every 44 px of travel (at most one per 90 ms, the TV limits keys); holding still after a swipe repeats it. */
var sx=0,sy=0,st=0,moved=false,last='',lastAt=0,rt2=null,rn=0,act=null;
function swStop(){clearTimeout(rt2);rt2=null;act=null;swEl.classList.remove('on')}
function swArm(){clearTimeout(rt2);rn=0;rt2=setTimeout(function loop(){send(last,{r:++rn});rt2=setTimeout(loop,160)},500)}
swEl.addEventListener('pointerdown',function(e){if(e.button>0||act!==null)return;e.preventDefault();act=e.pointerId;try{swEl.setPointerCapture(e.pointerId)}catch(x){}
 sx=e.clientX;sy=e.clientY;st=Date.now();moved=false;swEl.classList.add('on')});
swEl.addEventListener('pointermove',function(e){if(e.pointerId!==act)return;var dx=e.clientX-sx,dy=e.clientY-sy,ax=Math.abs(dx),ay=Math.abs(dy);
 if(ax<44&&ay<44)return;if(Date.now()-lastAt<90)return;
 last=ax>ay?(dx>0?'right':'left'):(dy>0?'down':'up');lastAt=Date.now();moved=true;sx=e.clientX;sy=e.clientY;send(last);swArm()});
swEl.addEventListener('pointerup',function(e){if(e.pointerId!==act)return;if(!moved&&Math.abs(e.clientX-sx)<12&&Math.abs(e.clientY-sy)<12&&Date.now()-st<600)send('ok');swStop()});
swEl.addEventListener('pointercancel',swStop);swEl.addEventListener('lostpointercapture',swStop);
document.addEventListener('visibilitychange',function(){if(document.hidden)swStop()});
swEl.addEventListener('contextmenu',function(e){e.preventDefault()});
/* T-502: the input field selected on the TV. Asked quietly every 2 s while the page is visible; never asks for the code by itself. */
var KB={f:0},kbSeen=0,kbTm=null,kbAsk=false,kbBusy=false,kbDirty=false,kbFin=false,kbHold=0;
var kbc=document.getElementById('kbc'),kbi=document.getElementById('kbi'),kbs=document.getElementById('kbs');
function kbShow(d){
 if(!d||!d.f){KB={f:0};kbc.hidden=true;kbi.value='';kbDirty=kbFin=false;return}
 /* On the remote tab the card waits for a second answer, so passing a field with the D-pad does not move the buttons */
 if(kbc.hidden&&pane=='r'&&kbSeen!=d.f){kbSeen=d.f;return}
 if(d.f!=KB.f){KB=d;kbDirty=kbFin=false;kbi.type=d.pw?'password':'text';kbi.inputMode=d.num?'numeric':'text';kbi.value=d.s?'':d.v;kbi.placeholder='';
  document.getElementById('kbn').textContent=d.n;kbs.textContent=d.s?L.kbNew:'';
  var top=window.scrollY;kbc.hidden=false;if(top>0)window.scrollBy(0,kbc.offsetHeight+16);return}
 if(!d.s&&!kbDirty&&!kbBusy&&document.activeElement!==kbi)kbi.value=d.v}
function kbPoll(){clearTimeout(kbTm);if(document.hidden)return;kbTm=setTimeout(kbPoll,2000);
 if(kbAsk||askP||chk||!code||code===badCode||Date.now()<kbHold)return;kbAsk=true;
 req('/api/input?code='+encodeURIComponent(code)).then(function(r){if(r.status==429){kbHold=Date.now()+60000;throw 0}if(!r.ok)throw 0;return r.json()})
 .then(function(d){kbAsk=false;kbShow(d)}).catch(function(){kbAsk=false})}
function kbSend(){if(kbBusy||!KB.f||(!kbDirty&&!kbFin))return;var id=KB.f,fin=kbFin,body='code='+encodeURIComponent(code)+'&f='+id;
 if(kbDirty){try{body+='&v='+encodeURIComponent(kbi.value)}catch(e){return}}if(fin)body+='&done=1';
 kbBusy=true;kbDirty=false;kbFin=false;
 fetch('/api/type',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:body})
 .then(function(r){if(r.status==429){kbHold=Date.now()+60000;toast(L.lock);throw 0}if(!r.ok)throw 1;return r.json()})
 .then(function(d){if(KB.f!=id){kbBusy=false;kbSend();return}
  if(d.rate){kbDirty=true;kbFin=kbFin||fin;setTimeout(function(){kbBusy=false;kbSend()},500);return}
  if(d.gone){kbBusy=false;kbShow(null);toast(L.kbGone);kbPoll();return}
  if(fin){toast(L.kbOk);kbi.blur()}setTimeout(function(){kbBusy=false;kbSend()},150)})
 .catch(function(e){kbBusy=false;if(e!==0)toast(L.err)})}
kbi.oninput=function(){kbDirty=true;kbSend()};
kbi.onkeydown=function(e){if(e.key=='Enter'){e.preventDefault();kbFin=true;kbSend()}};
document.getElementById('kbd').onclick=function(){kbFin=true;kbSend()};
document.addEventListener('visibilitychange',kbPoll);
function go(p){if(['r','s','u'].indexOf(p)<0)p='${DEFAULT_TAB}';pane=p;try{sessionStorage.setItem('ipvio_tab',p)}catch(e){}
 Array.prototype.forEach.call(document.querySelectorAll('#nav button'),function(b){if(b.getAttribute('data-p')==p)b.setAttribute('aria-current','page');else b.removeAttribute('aria-current')});
 hd.hidden=p!='s';list.hidden=p=='r';pr.hidden=p!='r';closeSheet();window.scrollTo(0,0);
 if(p=='s')show();else if(p=='u')settings();else{ckeys();poll();quick(true)}}
Array.prototype.forEach.call(document.querySelectorAll('#nav button'),function(b){b.onclick=function(){go(b.getAttribute('data-p'))}});
document.addEventListener('visibilitychange',poll);
setInterval(function(){if(!chk)poll()},3000);
var p0='${DEFAULT_TAB}';try{p0=sessionStorage.getItem('ipvio_tab')||p0}catch(e){}
go(p0);
if(pane!='r')ckeys();
kbPoll();
</script></body></html>"""
    }

    /** English labels of the tabs (the German text is the translation key). */
    private val TAB_EN = mapOf("r" to "Remote", "s" to "Search", "u" to "Setup")

    /** English labels of the colour key actions (German in [ColourKeyLogic.Action.de]). */
    private val ACTION_EN = mapOf(
        ColourKeyLogic.Action.NONE to "None", ColourKeyLogic.Action.LAST_CHANNEL to "Last channel",
        ColourKeyLogic.Action.CONTINUE to "Continue watching",
        ColourKeyLogic.Action.GUIDE to "TV guide", ColourKeyLogic.Action.FAVORITES to "Favorites",
        ColourKeyLogic.Action.MY_LIST to "My list", ColourKeyLogic.Action.HISTORY to "History",
        ColourKeyLogic.Action.LIVE to "Live TV", ColourKeyLogic.Action.MOVIES to "Movies",
        ColourKeyLogic.Action.SERIES to "Series", ColourKeyLogic.Action.HOME to "Start page",
        ColourKeyLogic.Action.SPORTS to "Sports", ColourKeyLogic.Action.MUTE to "Mute",
        ColourKeyLogic.Action.PHONE to "Phone remote", ColourKeyLogic.Action.SURPRISE to "Surprise me",
        ColourKeyLogic.Action.CHANNEL to "A channel …", ColourKeyLogic.Action.CATEGORIES to "Categories",
        ColourKeyLogic.Action.CATEGORY to "A category …",
        ColourKeyLogic.Action.PLAYER_INFO to "Technical info", ColourKeyLogic.Action.PLAYER_END_TIME to "End time on/off",
        ColourKeyLogic.Action.PLAYER_SUBS to "Subtitles on/off", ColourKeyLogic.Action.PLAYER_SUB_SEARCH to "Search subtitles online",
        ColourKeyLogic.Action.PLAYER_AUDIO to "Next audio track", ColourKeyLogic.Action.PLAYER_ASPECT to "Change picture format",
        ColourKeyLogic.Action.PLAYER_SLEEP to "Next sleep timer step", ColourKeyLogic.Action.PLAYER_SCORE to "Score overlay settings",
        ColourKeyLogic.Action.PLAYER_CHANNELS to "Channel list in the player", ColourKeyLogic.Action.PLAYER_GUIDE to "TV guide in the player",
        ColourKeyLogic.Action.PLAYER_FAV to "Favorite channel on/off"
    )
}

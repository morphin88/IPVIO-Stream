"""Scenarios of tv_e2e.py. Each gets a fresh app process on Home and a provider without faults, and returns a short note."""
import re, sys, time

e2e = sys.modules["__main__"] if hasattr(sys.modules["__main__"], "scenario") else __import__("tv_e2e")
scenario, check, Skip = e2e.scenario, e2e.check, e2e.Skip
CHOICES = r"^Try again$"


def play_movie(r, query="night guardian", title="Night Guardian Returns"):
    r.tv.search(query, title)
    r.tv.wait(r"^(Play|Resume.*|Play again)$", 20)
    time.sleep(1)
    r.tv.key("DPAD_CENTER")   # the page opens with the focus on Play


@scenario("P1", "Movie plays and resumes after the app was closed")
def movie_resumes(r):
    r.mock.fault(vod_long=True)
    play_movie(r)
    check(r.tv.plays(), "the movie does not play")
    time.sleep(45)   # a place is kept from 30 s on, looked at every 5 s
    r.tv.home()
    r.tv.reach(r"^Continue watching")
    r.tv.reach(r"^Night Guardian Returns", "DPAD_DOWN", 3)
    return "in Continue watching after a restart"


@scenario("P2", "A movie that stalls for good offers a way out")
def stalled_movie(r):
    r.mock.fault(vod_dead_after_kb=3000)
    play_movie(r, "lego night", "Lego Night Guardian")   # not the movie of P1: that one resumes behind the dead place
    check(r.tv.plays(), "the movie does not start")
    r.tv.wait(CHOICES, 180, "no choice on screen 3 minutes after the stream stalled for good")
    time.sleep(1)
    r.tv.shot("P2-choices")
    r.mock.fault()
    r.tv.key("DPAD_CENTER")
    r.tv.gone(CHOICES, 10)
    check(r.tv.plays(30), "Try again does not play the movie although the provider works again")
    return "Try again continued the movie"


@scenario("P3", "A dead channel says so and Back leads out")
def dead_channel(r):
    r.tv.search("dead link 404", "DEAD LINK 404")
    r.tv.wait(CHOICES, 60)
    check(not r.tv.sounding(), "something still plays")
    time.sleep(6)   # the channel bar closes first; until then Back closes the bar
    r.tv.shot("P3-choices")
    r.tv.key("BACK", pause=2)
    r.tv.wait(r"^Search", 10)


@scenario("P4", "A provider that refuses the VLC identifier for streams still plays (#478)")
def refused_identifier(r):
    r.mock.fault(refuse_ua="VLC/")
    r.tv.search("sport arena", "SPORT ARENA 1 HD")
    live = r.tv.plays(45)
    r.tv.shot("P4-live")
    r.tv.home()
    play_movie(r)
    movie = r.tv.plays(30)
    check(live and movie, "live plays: %s, movie plays: %s" % (live, movie))


@scenario("P5", "A provider that accepts only the VLC identifier still plays")
def only_vlc(r):
    r.mock.fault(require_ua="VLC/")
    m = r.mock.mark()
    r.tv.search("sport arena", "SPORT ARENA 1 HD")
    check(r.tv.plays(30), "the channel does not play")
    check("Dalvik" not in r.mock.since(m), "a stream was asked with another identifier although VLC works")


@scenario("S1", "A channel without an address does not show the old channel under its name", "stalker")
def refused_channel(r):
    r.mock.fault(stalker_link_fail="/ch/%d_" % channel_id("SPORT ARENA 2 FHD"))
    r.tv.search("sport arena", "SPORT ARENA 1 HD")
    check(r.tv.plays(40), "the first channel does not play")
    m = r.mock.mark()
    for _ in range(12):
        r.tv.key("CHANNEL_UP", pause=4)
        if "LINK REFUSED" in r.mock.since(m):
            break
    else:
        raise Skip("the refused channel was not reached with the channel keys")
    r.tv.wait(r"portal", 40)
    time.sleep(5)
    check(not r.tv.sounding(), "the old channel still plays under the name of the refused one")


@scenario("F1", "A series that is not loaded yet shows no '0 seasons'")
def unknown_seasons(r):
    r.tv.type_search("specials")
    r.tv.wait(r"^Specials Included$", 25)
    time.sleep(3)
    bad = [t for t in r.tv.labels() if t.startswith("0 seasons") or t == "1 season \u00b7 1 episode"]
    check(not bad, "shown: " + ", ".join(bad))


@scenario("F2", "Search shows the exact title first, also when the portal finds it later", "portal")
def exact_title_first(r):
    r.tv.type_search("crimson skye")
    end = time.time() + 90
    while True:
        cards = [n for n in r.tv.nodes() if n.text.startswith("Crimson") and n.box[0] > 680 and n.box[1] > 700]
        if cards and "Skye" in min(cards, key=lambda n: (n.box[1] // 60, n.box[0])).text:
            return "first card: Crimson Skye"
        check(time.time() < end, "first cards: " + ", ".join(n.text for n in cards[:4]))
        time.sleep(3)


def channel_id(name):
    sys.path.insert(0, e2e.MOCK)
    import mockdata
    c = next((c for c in mockdata.build()[0] if c.name == name), None)
    check(c, "the mock has no channel " + name)
    return c.id


@scenario("F3", "A title found by the portal search stays in Continue watching after a restart", "portal")
def found_title_stays(r):
    r.mock.fault(vod_long=True)
    r.tv.search("velvet quarry", "Velvet Quarry")
    r.tv.wait(r"^(Play|Resume.*|Play again)$", 30)
    time.sleep(1)
    r.tv.key("DPAD_CENTER")
    check(r.tv.plays(40), "the movie does not play")
    time.sleep(45)   # a place is kept from 30 s on, looked at every 5 s
    r.tv.home()
    r.tv.reach(r"^Continue watching")
    r.tv.reach(r"^Velvet Quarry", "DPAD_DOWN", 3)
    return "in Continue watching after a restart"


def played_groups(r, mark, kind):
    """Categories of the movies or series asked from the provider since [mark], in order, each once in a row."""
    sys.path.insert(0, e2e.MOCK)
    import mockdata
    movies, series = mockdata.build()[1:3]
    out = []
    for path, ident in re.findall(r"/(movie|series)/[^ ]*?/(\d+)\.\w+", r.mock.since(mark)):
        if path != kind:
            continue
        i = int(ident)
        g = next((m.group for m in movies if m.id == i), None) if kind == "movie" else next((s.group for s in series if s.id == i // 10000), None)
        if g and (not out or out[-1] != g):
            out.append(g)
    return out


def press(r, label):
    """Moves right along the button row to [label] and presses it."""
    for _ in range(12):
        if any(re.search(label, t or "") for t in r.tv.focus()):
            r.tv.key("DPAD_CENTER", pause=1.5)
            return
        r.tv.key("DPAD_RIGHT", pause=0.8)
    raise e2e.Fail("no focus on the button " + label)


def pick_language(r, label):
    """Opens the "Language" list beside "Play" and presses [label] in it; the cursor starts on the marked language."""
    press(r, r"^Language$")
    for _ in range(12):
        if any(re.search(label, t or "") for t in r.tv.focus()):
            r.tv.key("DPAD_CENTER", pause=1.5)
            return
        r.tv.key("DPAD_DOWN", pause=0.8)
    raise e2e.Fail("no focus on the language " + label)


@scenario("L1", "A movie has one Language button and resumes in the language watched")
def movie_languages(r):
    r.mock.fault(vod_long=True)
    r.tv.search("seven tongues", "Seven Tongues")
    r.tv.wait(r"^Play \u00b7 English$", 20)
    check(r.tv.wait(r"^Language$", 5), "no Language button")
    time.sleep(2)
    check(any("Play" in (t or "") for t in r.tv.focus()), "the focus is not on Play but on %s" % r.tv.focus())
    r.tv.shot("L1-buttons")
    press(r, r"^Language$")
    r.tv.wait(r"^Espa\u00f1ol$", 5)
    r.tv.shot("L1-menu")
    r.tv.key("BACK", pause=1.5)
    check(any("Language" in (t or "") for t in r.tv.focus()), "the focus is not back on Language")
    m = r.mock.mark()
    pick_language(r, r"^Deutsch$|^Fran\u00e7ais$")
    check(r.tv.plays(30), "the other language does not play")
    asked = played_groups(r, m, "movie")   # the page also reads the header of the English file
    first = [g for g in asked if not g.startswith("EN")]
    check(first, "played: %s" % asked)
    time.sleep(45)   # a place is kept from 30 s on
    r.tv.key("BACK", pause=2)
    r.tv.key("BACK", pause=3)
    r.tv.shot("L1-after")
    r.tv.home()
    r.tv.reach(r"^Continue watching")
    r.tv.reach(r"^Seven Tongues", "DPAD_DOWN", 3)
    m = r.mock.mark()
    for _ in range(6):
        if any("Seven Tongues" in (t or "") for t in r.tv.focus()):
            break
        r.tv.key("DPAD_DOWN", pause=1.5)
    else:
        raise e2e.Fail("no focus on the card in Continue watching")
    r.tv.shot("L1-card")
    r.tv.key("DPAD_CENTER", pause=1.5)
    check(r.tv.plays(30), "resume does not play")
    again = played_groups(r, m, "movie")
    check(first[0] in again, "watched %s, resumed %s" % (first, again))
    return "%s, resumed in the same" % first[0]


@scenario("L2", "A series listed once per language plays the picked language")
def series_entries(r):
    r.tv.search("border radio", "Border Radio")
    r.tv.wait(r"^Play \u00b7 English$", 30)
    r.tv.shot("L2-buttons")
    m = r.mock.mark()
    pick_language(r, r"^Deutsch$")
    check(r.tv.plays(40), "the German version does not play")
    got = played_groups(r, m, "series")
    check(got and got[-1].startswith("DE"), "played: %s" % got)
    return got[-1]


@scenario("L3", "A series with the languages inside each episode plays the picked language", "m3u")
def series_sources(r):
    series_entries(r)


def play_buttons(r):
    """The language on Play, then the entries of the "Language" list from top to bottom; the cursor ends on Play."""
    lead = r.tv.wait(r"^(Play|Resume.*|Play again) \u00b7 ", 20).text
    press(r, r"^Language$")
    r.tv.wait(r"^Espa\u00f1ol$", 5)
    names = [n.text for n in sorted((n for n in r.tv.nodes() if n.text), key=lambda n: n.box[1])]
    r.tv.key("BACK", pause=1.5)
    r.tv.key("DPAD_LEFT", pause=0.8)
    return [lead] + names


@scenario("L4", "With 'Original language first' a movie starts in its original language")
def original_first(r):
    r.setup(r.source)   # L1 starts the same movie: a clean app has no kept place
    r.mock.fault(vod_long=True)
    r.tv.search("seven tongues", "Seven Tongues")
    before = play_buttons(r)
    check(before[0].endswith("English"), "switch off, first button: %s" % before)
    time.sleep(4)
    r.tv.shot("L4-buttons-off")
    # The mock has no TMDB: the original language is written into the details the app stored (all of them: Home stores some
    # too, and only this movie has several languages here)
    r.tv.stop()
    names = [n for n in r.tv.sh("run-as %s ls files/meta3" % e2e.PKG).split() if re.fullmatch(r"-?\d+", n)]
    check(names, "no stored details of the movie")
    for n in names:
        r.tv.sh("run-as %s sed -i 's/^{/{\\\"lang\\\":\\\"es\\\",/' ./files/meta3/%s" % (e2e.PKG, n))
    check('"lang":"es"' in r.tv.sh("run-as %s cat ./files/meta3/%s" % (e2e.PKG, names[0])), "the original language was not stored")
    r.tv.home()
    r.tv.search("seven tongues", "Seven Tongues")
    off = play_buttons(r)
    check(off == before, "switch off, but the order changed: %s" % off)
    r.tv.home()
    r.tv.tap(r"^Settings$")
    r.tv.tap(r"^Audio & subtitles$")
    r.tv.wait(r"^Original language first$", 10)
    r.tv.shot("L4-switch-off")
    r.tv.tap(r"^Original language first$")
    time.sleep(1)
    r.tv.shot("L4-switch-on")
    r.tv.home()
    r.tv.search("seven tongues", "Seven Tongues")
    on = play_buttons(r)
    check(on[0].endswith("Espa\u00f1ol") and on[1:3] == ["Espa\u00f1ol", "English"], "switch on: %s" % on)
    time.sleep(2)
    r.tv.shot("L4-buttons")
    m = r.mock.mark()
    r.tv.key("DPAD_CENTER")
    check(r.tv.plays(30), "the original does not play")
    got = played_groups(r, m, "movie")
    check(got and got[-1].startswith("ES"), "played: %s" % got)
    time.sleep(7)
    r.tv.home()
    r.tv.search("seven tongues", "Seven Tongues")
    play_buttons(r)
    time.sleep(2)
    pick_language(r, r"^English$")
    check(r.tv.plays(30), "English does not play")
    time.sleep(45)   # a place is kept from 30 s on
    r.tv.home()
    r.tv.search("seven tongues", "Seven Tongues")
    again = play_buttons(r)
    check(again[0].startswith("Resume") and again[0].endswith("English") and again[1:3] == ["English", "Espa\u00f1ol"], "after watching English: %s" % again)
    r.tv.shot("L4-resume")
    return "off: %s, on: %s, started in English: %s" % (before[0], on[0], again[0])

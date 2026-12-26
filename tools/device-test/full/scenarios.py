"""More scenarios for the two-build run (audit report section d). They register in tv_e2e and use the device (ctx.dev)."""
import re, time

import tv_e2e as e2e

scenario, check, Skip, Missing = e2e.scenario, e2e.check, e2e.Skip, e2e.Missing
HOME_KEY, PAUSE_KEY, REWIND_KEY = "KEYCODE_HOME", "KEYCODE_MEDIA_PAUSE", "KEYCODE_MEDIA_REWIND"
CHANNEL = ("sport arena", "SPORT ARENA 1 HD")
MOVIE = ("night guardian", "Night Guardian Returns")


def play_channel(r):
    r.tv.search(*CHANNEL)
    check(r.tv.plays(45), "the channel does not play")


def play_movie(r):
    r.tv.search(*MOVIE)
    r.tv.wait(r"^(Play|Resume.*|Play again)$", 30)
    time.sleep(1)
    r.tv.key("DPAD_CENTER")
    check(r.tv.plays(45), "the movie does not play")


def dropout(r):
    """The provider is gone for 20 s; after that something must be asked for again and play."""
    r.mock.fault(**dict(r.faults, net_down=True))
    time.sleep(20)
    mark = r.mock.mark()
    r.mock.fault(**r.faults)
    end = time.time() + 90
    while not (r.tv.sounding() and (r.faults or re.search(r"/(live|timeshift)/", r.mock.since(mark)))):
        check(time.time() < end, "nothing plays 90 s after the connection is back")
        time.sleep(3)


@scenario("D1", "A channel goes on after the connection was gone for 20 s")
def channel_dropout(r):
    r.faults = {}
    play_channel(r)
    dropout(r)


@scenario("D2", "A movie goes on after the connection was gone for 20 s")
def movie_dropout(r):
    r.faults = {"vod_long": True}
    r.mock.fault(**r.faults)
    play_movie(r)
    time.sleep(5)
    dropout(r)


@scenario("H1", "Home while live: the channel plays again; paused stays paused")
def home_and_back(r):
    play_channel(r)
    r.tv.key(HOME_KEY, pause=3)
    r.tv.launch()
    check(r.tv.plays(30), "no live picture after Home and back")
    time.sleep(3)
    r.tv.key(PAUSE_KEY, pause=3)
    if r.tv.sounding():
        raise Skip("the pause key of the remote did not pause on this device")
    r.tv.key(HOME_KEY, pause=20)
    r.tv.launch()
    time.sleep(6)
    check(not r.tv.sounding(), "a paused channel plays again after Home and back")


@scenario("Z1", "Ten channel changes in a row, the last one plays")
def zap_ten(r):
    play_channel(r)
    for _ in range(10):
        r.tv.key("CHANNEL_UP", pause=1.5)
    time.sleep(3)
    check(r.tv.front() == e2e.PKG, "the app is not in front after zapping")
    check(r.tv.plays(45), "nothing plays after ten channel changes")


@scenario("R1", "Rewind right after a channel change, with 'Rewind live TV' on")
def rewind_after_zap(r):
    r.dev.set_prefs("ipvio_livetv", ts=True)
    try:
        r.tv.home()
        play_channel(r)
        for _ in range(3):
            r.tv.key("CHANNEL_UP", pause=0.3)
            r.tv.key(REWIND_KEY, REWIND_KEY, pause=0.3)
            time.sleep(4)
        check(r.tv.front() == e2e.PKG, "the app closed")
        check(r.tv.plays(45), "nothing plays after rewinding right after a change")
    finally:
        r.tv.stop()
        r.dev.set_prefs("ipvio_livetv", ts=False)


def channel_is_listed(r, when):
    r.tv.home()
    r.tv.type_search(CHANNEL[0])
    r.tv.wait("^%s$" % CHANNEL[1], 60, "the channels are gone %s" % when)


@scenario("K1", "App ended while a large list is saved: the old or the new list, never none")
def killed_while_saving(r):
    big = {"live_extra": 10000}
    r.dev.set_prefs("ipvio_general", refresh_mode=0, refresh_daily_v2=True)   # reload at every start
    try:
        for wait in (None, 6, 15):
            r.mock.fault(**big)
            r.tv.stop()
            r.tv.launch()
            if wait is None:   # as soon as a file of the playlist is being written
                end = time.time() + 120
                while time.time() < end and not re.search(r"\.(part|tmp)\b", r.dev.run_as("ls files")):
                    time.sleep(0.3)
            else:
                time.sleep(wait)
            r.tv.stop()
            r.mock.fault(down=True)
            channel_is_listed(r, "after the app was ended during a reload")
    finally:
        r.tv.stop()
        r.dev.set_prefs("ipvio_general", refresh_mode=2)
        r.source = None   # the next scenario starts with a fresh small list


@scenario("K2", "A playlist answer that breaks off half way keeps the old list")
def cut_list(r):
    r.dev.set_prefs("ipvio_general", refresh_mode=0, refresh_daily_v2=True)
    try:
        r.mock.fault(list_cut=True, epg_cut=True)
        r.tv.home()
        time.sleep(45)
        channel_is_listed(r, "after a reload that broke off")
    finally:
        r.tv.stop()
        r.dev.set_prefs("ipvio_general", refresh_mode=2)


@scenario("M1", "Settings > Memory > Clear: movies, search and channels are still there after a restart")
def clear_memory(r):
    r.tv.select(r"^Settings$")
    r.tv.select(r"^Memory$")
    r.tv.wait(r"^Total:", 20)
    buttons = len([n for n in r.tv.nodes() if n.text == "Clear"])
    if not buttons:
        raise Missing("no Clear button under Memory")
    for i in range(buttons):
        for _ in range(2):   # the second press confirms
            r.tv.select(r"^(Clear|Really clear\?|Sure\?|Confirm.*)$", index=i)
            time.sleep(1)
    r.tv.shot("M1-cleared")
    channel_is_listed(r, "after Clear")
    r.tv.home()
    r.tv.search(*MOVIE)
    r.tv.wait(r"^(Play|Resume.*|Play again)$", 30)


@scenario("T1", "An expired portal session is renewed: the next channel plays", "stalker")
def expired_token(r):
    r.tv.search(*CHANNEL)
    check(r.tv.plays(60), "the first channel does not play")
    r.mock.fault(stalker_expire=int(time.time()))
    r.tv.key("CHANNEL_UP", pause=5)
    check(r.tv.plays(60), "nothing plays after the portal ended the session")


@scenario("O1", "A downloaded movie plays without the provider")
def download_offline(r):
    r.tv.search("lego night", "Lego Night Guardian")
    r.tv.wait(r"^(Play|Resume.*|Play again)$", 30)
    if not r.tv.find(r"^(Download|Remove download)$"):
        raise Missing("no Download button on the movie page")
    if r.tv.find(r"^Download$"):
        r.tv.select(r"^Download$")
        if r.tv.find(r"^Got it$"):
            r.tv.select(r"^Got it$")
    r.tv.wait(r"^Remove download$", 240, "the download does not finish")
    r.mock.fault(net_down=True)
    r.tv.home()
    r.tv.search("lego night", "Lego Night Guardian")
    r.tv.wait(r"^(Play|Resume.*|Play again)$", 30)
    time.sleep(1)
    r.tv.key("DPAD_CENTER")
    check(r.tv.plays(45), "the downloaded movie does not play without the provider")


@scenario("N1", "Movie page: down to the cast, a person page and back, the app stays open")
def detail_pages(r):
    r.tv.search(*MOVIE)
    r.tv.wait(r"^(Play|Resume.*|Play again)$", 30)
    for _ in range(8):
        r.tv.key("DPAD_DOWN")
        if r.tv.find(r"^Cast$"):
            break
    r.tv.key("DPAD_DOWN", pause=1)
    r.tv.key("DPAD_CENTER", pause=4)   # a cast member, or nothing when the page has no cast
    r.tv.shot("N1-person")
    r.tv.key("BACK", pause=2)
    check(r.tv.front() == e2e.PKG, "the app closed on the movie or person page")
    check(r.tv.focused() is not None, "no element has the focus after Back")


@scenario("N2", "Ended and started five times: the playlist is still there")
def playlist_survives_restarts(r):
    for i in range(5):
        r.tv.home()
    channel_is_listed(r, "after five restarts")

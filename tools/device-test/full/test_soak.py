"""The long run with a simulated TV and a clock that jumps: python3 -m unittest test_soak (in this folder)."""
import os, sys, tempfile, unittest
from unittest import mock

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.dirname(HERE)]
import tv_e2e as e2e      # noqa: E402
import soak               # noqa: E402
import safeset            # noqa: E402
import report             # noqa: E402


class Clock:
    def __init__(self):
        self.now = 1_000_000.0

    def time(self):
        return self.now

    def sleep(self, seconds):
        self.now += seconds


class FakeTv:
    def __init__(self, clock):
        self.clock, self.deadline, self.system_dialogs = clock, None, []
        self.playing, self.paused, self.mb, self.opened = True, False, 150, 0
        self.fail_zap = False

    def limit(self, seconds):
        pass

    def key(self, *names, pause=0.6):
        if "KEYCODE_MEDIA_PAUSE" in names:
            self.paused = not self.paused
        self.clock.sleep(pause + 1)

    def sounding(self):
        return self.playing and not self.paused

    def plays(self, seconds=25):
        self.clock.sleep(1)
        return self.sounding() and not self.fail_zap

    def sh(self, cmd, timeout=60):
        if "autotest_open" in cmd:
            self.opened += 1
            return ""
        self.mb += 1
        return "TOTAL PSS: %d" % (self.mb * 1024)

    def front(self):
        return e2e.PKG

    def home(self):
        self.paused = False
        self.clock.sleep(10)

    def search(self, text, result):
        self.clock.sleep(10)

    def wait(self, pattern, seconds=20, why=None):
        self.clock.sleep(1)

    def launch(self):
        self.clock.sleep(3)

    def stop(self):
        pass

    def adb(self, *args, **kw):
        return ""

    def shot(self, name):
        pass


def check_plays(tv):
    if tv.fail_zap:
        raise e2e.Fail("no channel started")


class Ctx:
    def __init__(self, tv):
        self.tv, self.setups = tv, 0
        self.dev = mock.Mock()

    def apk(self, kind):
        return "x.apk"

    def setup(self, source):
        assert self.form == {"url": "http://example.invalid/list.m3u"}
        self.setups += 1


class LongRun(unittest.TestCase):
    def run_for(self, hours, fail=False):
        clock = Clock()
        tv = FakeTv(clock)
        tv.fail_zap = fail
        ctx, data = Ctx(tv), {}
        walk = mock.Mock()
        with mock.patch("time.time", clock.time), mock.patch("time.sleep", clock.sleep), \
                mock.patch.object(soak, "FRESH", tuple(
                    (i, t, f if i in ("starts", "homescroll", "sports") else
                     soak.browse((lambda w: check_plays(tv)) if i == "movie" else lambda w: None))
                    for i, t, f in soak.FRESH)):
            soak.run(ctx, walk, "http://example.invalid/list.m3u", data, tempfile.mkdtemp(), lambda: None, lambda t: None, clock.now + hours * 3600,
                     lambda t: "")
        return ctx, data

    def test_runs_until_the_time_is_up(self):
        ctx, data = self.run_for(3)
        self.assertEqual(data["failures"], [])
        self.assertGreater(ctx.tv.opened, 0)
        self.assertGreater(data["seconds"], 2 * 3600)
        self.assertEqual(set(data["steps"]), {"live"} | {x[0] for x in soak.LIVE} | {x[0] for x in soak.FRESH})
        self.assertGreater(soak.growth(data["live"][0]), 0)

    def test_stops_when_nothing_works(self):
        ctx, data = self.run_for(6, fail=True)
        self.assertIn("stopped", data)
        self.assertEqual(ctx.setups, 2)
        self.assertLess(data["seconds"], 3 * 3600)

    def test_report_shows_the_run(self):
        data = self.run_for(1)[1]
        out = tempfile.mkdtemp()
        report.write({"safe": {"normal": {}, "test": {}}, "full": {}, "speed": {"normal": {}, "test": {}},
                      "soak": data}, out)
        with open(os.path.join(out, "report.html"), encoding="utf-8") as f:
            self.assertIn("Long run on the test app", f.read())


if __name__ == "__main__":
    unittest.main()

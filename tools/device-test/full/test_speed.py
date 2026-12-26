"""The speed test without a device: python3 -m unittest test_speed (in this folder)."""
import os, sys, tempfile, unittest
from unittest import mock

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.dirname(HERE)]
import safeset            # noqa: E402
import speed              # noqa: E402
import report             # noqa: E402


class Speed(unittest.TestCase):
    def test_reads_the_app_timing_and_the_frames(self):
        line = "D StartPerf: channel-open from=live path=new total=812 built=+3 frame=+500"
        self.assertEqual(812, speed.open_total(line))
        self.assertIsNone(speed.open_total("channel-open from=live path=new total=-"))
        got = speed.parse_frames("Janky frames: 12 (23.30%)\n90th percentile: 21ms")
        self.assertEqual({"janky frames %": 23.3, "frame time p90 ms": 21.0}, got)

    def test_a_full_run_fills_the_table_and_counts_a_crash(self):
        walk = mock.Mock()
        walk.tv.slow, walk.tv.system_dialogs = 1.0, []
        ctx = mock.Mock()
        ctx.tv.adb.return_value = "channel-open from=live path=new total=700"
        data, notes, logs = {}, [], iter(["boom"])
        with mock.patch("time.sleep", lambda s: None), \
                mock.patch.object(safeset, "cold_start", lambda tv: 1100), \
                mock.patch.object(speed, "scroll", lambda w, p: {"janky frames %": 10.0}), \
                mock.patch.object(speed, "live_start", lambda w: 2.0), \
                mock.patch.object(speed, "movie_start", mock.Mock(side_effect=safeset.NotHere("no movie"))):
            speed.run(ctx, [("normal", walk), ("test", walk)], data, notes, lambda: None, lambda t: None,
                      lambda w: next(logs, ""))
        self.assertEqual(6, len(data["cold start ms"]["test"]))
        self.assertEqual(3, len(data["scroll Movies: janky frames %"]["normal"]))
        self.assertEqual(speed.OPENS, len(data["channel open ms (app's own timing)"]["test"]))
        self.assertEqual({"normal": 1}, data["crashes"])
        self.assertIn("movie: OK to sound s (installed app): no movie", notes)
        out = tempfile.mkdtemp()
        report.print_bench({"bench": data, "notes": notes}, out, lambda t: None)
        with open(os.path.join(out, "SPEED.txt"), encoding="utf-8") as f:
            text = f.read()
        self.assertIn("cold start ms", text)
        self.assertIn("Crashes or ANRs: installed 1, test 0", text)


    def test_the_text_file_holds_no_address_and_no_screen_texts(self):
        data = {"safe": {"normal": {}, "test": {"A01": {"title": "Home", "result": "FAIL", "why":
                "no Home page at http://x.invalid/get.php?username=u (screen: Secret Channel HD | News)"}}},
                "full": {}, "speed": {"normal": {}, "test": {}}, "notes": []}
        text = report.result_text(data)
        self.assertNotIn("Secret Channel", text)
        self.assertNotIn("x.invalid", text)


if __name__ == "__main__":
    unittest.main()

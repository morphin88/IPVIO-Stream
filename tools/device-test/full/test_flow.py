"""The order of the parts in full_test.py, without a device: python3 -m unittest test_flow (in this folder)."""
import glob, os, sys, tempfile, unittest, zipfile
from unittest import mock

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.dirname(HERE)]
import full_test as ft     # noqa: E402


class Flow(unittest.TestCase):
    def test_all_parts_run_in_order_even_when_one_breaks(self):
        out, done = tempfile.mkdtemp(), []
        apk = os.path.join(out, "a.apk")
        with zipfile.ZipFile(apk, "w") as z:
            z.writestr("AndroidManifest.xml", ft.PKG + "\0")
        tv = mock.MagicMock()
        tv.by_picture = False
        tv.sh.side_effect = lambda cmd, **kw: "34" if "version.sdk" in cmd else "package:" + ft.NORMAL if "pm list" in cmd else ""
        dev = mock.MagicMock()
        dev.info.return_value = {"model": "m", "android": "11", "os": ""}
        dev.check_network.return_value = "adb"
        dev.installed.return_value = False

        def part(name, fail=False):
            def f(*args, **kw):
                done.append(name)
                if fail:
                    raise RuntimeError("broken")
            return f

        def setup(ctx, playlist):
            done.append("set up test app")
            ctx.import_seconds = 40

        argv = ["full_test.py", "--device", "1.2.3.4", "--apk", apk, "--bench-apk", apk, "--media", out,
                "--out", out, "--yes", "--parts", "a,s,b,c", "--max-hours", "10"]
        with mock.patch.object(sys, "argv", argv), mock.patch.dict(os.environ, {"IPVIO_PLAYLIST": "http://x.invalid/l"}), \
                mock.patch.object(ft.e2e, "Tv", return_value=tv), mock.patch.object(ft, "Device", return_value=dev), \
                mock.patch.object(ft.e2e, "Mock"), mock.patch.object(ft.safeset, "labels_table", return_value=dict.fromkeys(range(200))), \
                mock.patch.object(ft, "guard"), mock.patch.object(ft, "open_installed", part("open installed")), \
                mock.patch.object(ft, "safe_set", part("set A")), mock.patch.object(ft, "set_up_test_app", setup), \
                mock.patch.object(ft.safeset, "cold_start", return_value=900), mock.patch.object(ft, "stop_both"), \
                mock.patch.object(ft.speed, "run", part("speed", fail=True)), \
                mock.patch.object(ft, "run_scenarios", part("set B", fail=True)), \
                mock.patch.object(ft.soak, "run", part("long run")), mock.patch("time.sleep"), \
                mock.patch.object(ft.signal, "signal"):
            self.assertEqual(0, ft.main())
        for name in ("set A", "speed", "set B", "long run"):
            self.assertIn(name, done)
        self.assertLess(done.index("speed"), done.index("set B"))
        self.assertLess(done.index("set B"), done.index("long run"))
        result = open(glob.glob(os.path.join(out, "run-*", "RESULT.txt"))[0], encoding="utf-8").read()
        self.assertIn("Set B stopped", result)
        self.assertIn("playlist import s", result)
        self.assertNotIn("x.invalid", result)


if __name__ == "__main__":
    unittest.main()

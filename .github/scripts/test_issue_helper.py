"""Tests of the issue helper scripts (T-487). Run: python3 .github/scripts/test_issue_helper.py"""
import unittest

import post_issue_reply as post
import prepare_issue as prep

ISSUE = {"author_association": "NONE", "user": {"login": "reporter"}, "labels": []}


class Redact(unittest.TestCase):
    def test_playlist_logins_are_removed_and_reported(self):
        for url in ("http://tv.example:8080/get.php?username=joe77&password=s3cret&type=m3u",
                    "http://tv.example/live/joe77/s3cret/123.ts",
                    "http://tv.example:80/joe77/s3cret/4711",
                    "https://joe77:s3cret@tv.example/list.m3u"):
            text, leak = prep.redact(f"My list {url} fails")
            self.assertTrue(leak, url)
            self.assertNotIn("s3cret", text)
            self.assertIn("fails", text)

    def test_portal_mac_is_removed(self):
        text, leak = prep.redact("MAC 00:1A:79:12:ab:3F")
        self.assertTrue(leak)
        self.assertNotIn("12:ab", text)

    def test_ordinary_links_and_placeholders_stay(self):
        for s in ("https://github.com/Emrodev/IPVIO-Stream/issues/479", "https://www.reddit.com/r/ipvio/123",
                  "http://server:port/get.php?username=USER&password=PASS", "http://tv.example/epg.xml.gz"):
            self.assertEqual(prep.redact(s), (s, False))

    def test_password_line_is_removed_without_a_warning(self):
        self.assertEqual(prep.redact("Password: hunter2 ok"), ("Password: <removed> ok", False))

    def test_empty_body(self):
        self.assertEqual(prep.redact(None), ("", False))


class Gate(unittest.TestCase):
    def test_new_issue_of_a_user_is_answered(self):
        self.assertIsNone(prep.refuse_reason(ISSUE, [], "issues", 1))

    def test_maintainer_pull_request_and_daily_limit_are_not(self):
        self.assertTrue(prep.refuse_reason({**ISSUE, "author_association": "OWNER"}, [], "issues", 1))
        self.assertTrue(prep.refuse_reason({**ISSUE, "pull_request": {"url": "u"}}, [], "issues", 1))
        self.assertTrue(prep.refuse_reason(ISSUE, [], "issues", prep.DAILY_LIMIT + 1))

    def test_comment_only_after_a_question(self):
        mine = [{"user": {"login": "reporter"}}]
        asked = {**ISSUE, "labels": [{"name": "needs-info"}]}
        self.assertTrue(prep.refuse_reason(ISSUE, mine, "issue_comment", 0))
        self.assertIsNone(prep.refuse_reason(asked, mine, "issue_comment", 0))
        self.assertTrue(prep.refuse_reason(asked, [{"user": {"login": "else"}}], "issue_comment", 0))

    def test_unreleased_section(self):
        self.assertEqual(prep.unreleased("# Changelog\n\n## Unreleased\n\n- New\n\n### Sub\n- A\n\n## 1.5.8\n- Old\n"), "- New\n\n### Sub\n- A")


class Clean(unittest.TestCase):
    def test_foreign_links_are_dropped(self):
        for s in ("[here](https://evil.example/x)", "https://evil.example/x", "![p](https://evil.example/p.png)", "www.evil.example",
                  "//evil.example/x", "https://github.com/Emrodev/IPVIO-Stream-fake", "https://github.com/Emrodev/IPVIO-Stream/../../evil/x",
                  "https://github.com@evil.example/Emrodev/IPVIO-Stream", "[x]: https://evil.example", "<a href='https://evil.example'>x</a>"):
            self.assertNotRegex(post.clean(s), r"evil\.example|fake|\.\./", s)

    def test_own_links_menu_paths_and_issue_numbers_stay(self):
        for s in ("[Guide](https://github.com/Emrodev/IPVIO-Stream/blob/main/docs/FAQ.md)", "See https://www.reddit.com/r/ipvio.",
                  "**Settings > Playlists > Reload**", "Same as #478", "less than < 5 s and > 3 s"):
            self.assertEqual(post.clean(s), s)

    def test_nobody_is_pinged_and_no_other_project_is_linked(self):
        self.assertNotIn("@someone", post.clean("Hi @someone and (@someone)"))
        self.assertNotIn("other/repo#5", post.clean("see other/repo#5"))


class Plan(unittest.TestCase):
    R = {"kind": "bug", "area": "iptv", "needs_info": True, "reply": "Hello", "maintainer_note": "n"}

    def test_first_answer_may_ask(self):
        labels, body, done = post.plan(self.R, False, "issues")
        self.assertEqual((labels, done), (["bug", "area: iptv", "needs-info"], False))
        self.assertTrue(body.startswith("Hello") and "Automatic answer" in body)

    def test_second_answer_does_not_ask_again(self):
        labels, _, done = post.plan(self.R, True, "issue_comment")
        self.assertNotIn("needs-info", labels)
        self.assertTrue(done)

    def test_unknown_values_are_ignored(self):
        self.assertEqual(post.plan({**self.R, "kind": "hack"}, False, "issues"), ([], "", False))
        self.assertEqual(post.plan({**self.R, "area": "priority: high", "needs_info": "yes"}, False, "issues")[0], ["bug"])

    def test_spam_posts_nothing(self):
        self.assertEqual(post.plan({**self.R, "kind": "spam"}, False, "issues"), ([], "", False))
        self.assertTrue(post.plan({**self.R, "kind": "spam"}, False, "issue_comment")[2])   # and ends the questions

    def test_leak_warning_comes_even_without_a_result(self):
        self.assertIn("ask your provider for a new password", post.plan({}, True, "issues")[1])

    def test_token_in_the_answer_stops_it(self):
        with self.assertRaises(ValueError):
            post.plan({**self.R, "reply": "ghs_" + "a" * 36}, False, "issues")


if __name__ == "__main__":
    unittest.main()

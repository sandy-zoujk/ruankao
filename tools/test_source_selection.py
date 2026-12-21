"""只使用内存样本，核对选段、分页和只读入口。"""

import contextlib
import io
import sys
import unittest
from unittest.mock import patch

from tools import source_selection as source


class SelectionTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.lines = [source.Line("start.java" if i < 1100 else source.SERVICE + "Study.java",
                                 i + 1, "正文" * 200 if i == 0 else str(i))
                     for i in range(4100)]

    def test_full_head_and_tail(self):
        ranges = source.segments(self.lines, "ordinary")
        pages = source.paginate(self.lines, ranges)
        self.assertEqual([len(page) for page in pages], [50] * 60)
        self.assertEqual(sum(pages, []), self.lines[:1500] + self.lines[-1500:])
        self.assertEqual(pages[0][0].text, "正文" * 200)

    def test_exception_is_one_unbroken_window(self):
        lines = self.lines + [source.Line("last.vue", 1, "end")]
        ranges = source.segments(lines, "exception")
        pages = source.paginate(lines, ranges)
        self.assertEqual(sum(pages[:10], []), lines[:500])
        self.assertEqual(sum(pages[10:], []), lines[1600:4100])
        self.assertEqual(source.segments(lines, "exception", "last.vue")[-1], (1601, 4101))

    def test_reject_missing_or_overlapping_anchor(self):
        for path in ("missing.vue", "start.java"):
            with self.assertRaises(ValueError):
                source.segments(self.lines, "exception", path)

    def test_short_source_is_never_padded_or_repeated(self):
        for size in (1, 49, 50, 51, 2999, 3000):
            lines = self.lines[:size]
            for mode in ("ordinary", "exception"):
                pages = source.paginate(lines, source.segments(lines, mode))
                self.assertEqual(sum(pages, []), lines)
        with self.assertRaises(ValueError):
            source.segments([], "ordinary")

    def test_snapshot_keeps_line_numbers_and_ignores_blank_lines(self):
        data = "第一行\n  \n  第三行".encode()
        tree = b"100644 blob abc\tfrontend/src/a.js\x00"
        blob = b"abc blob %d\n" % len(data) + data + b"\n"
        with patch.object(source, "git", side_effect=[b"123\n", tree]), \
             patch.object(source.subprocess, "check_output", return_value=blob):
            commit, lines = source.snapshot("main")
        self.assertEqual(commit, "123")
        self.assertEqual([(x.number, x.text) for x in lines], [(1, "第一行"), (3, "  第三行")])

    def test_default_is_preview_and_conflicting_commands_are_rejected(self):
        with patch.object(sys, "argv", ["script"]):
            self.assertFalse(source.parse_args(allow_generate=True).generate)
        for opts in (["--generate"], ["--dry-run", "--generate", "--mode", "ordinary"]):
            with patch.object(sys, "argv", ["script", *opts]), contextlib.redirect_stderr(io.StringIO()):
                with self.assertRaises(SystemExit):
                    source.parse_args(allow_generate=True)

    def test_main_window_matches_git_lines(self):
        _, lines = source.snapshot("main")
        pages = source.paginate(lines, source.segments(lines, "exception"))
        selected = sum(pages, [])
        self.assertEqual(len(set(x.location() for x in selected)), 3000)
        self.assertEqual([x for x in selected if x.path.startswith(source.SERVICE)],
                         [x for x in lines if x.path.startswith(source.SERVICE)])
        self.assertTrue(all(x.text.strip() for x in selected))


if __name__ == "__main__":
    unittest.main()

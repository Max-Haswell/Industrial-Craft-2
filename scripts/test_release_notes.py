#!/usr/bin/env python3
"""Validate release-note language and one table row per change."""
import importlib.util
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location(
    "release_notes", Path(__file__).resolve().parents[1] / ".github/scripts/release_notes.py"
)
notes = importlib.util.module_from_spec(spec)
spec.loader.exec_module(notes)


class ReleaseNotesTest(unittest.TestCase):
    def test_changes_are_separate_rows(self):
        message = "Subject\n\n- Исправлена первая ошибка.\n- Исправлена вторая ошибка.\n"
        rows = notes.changes_section([("a" * 40, message)]).splitlines()
        self.assertEqual(len(rows), 4)
        self.assertIn("Исправлена первая ошибка", rows[2])
        self.assertIn("Исправлена вторая ошибка", rows[3])
        self.assertNotIn("вторая", rows[2])

    def test_no_english_fallback(self):
        with self.assertRaises(ValueError):
            notes.extract_bullets("English subject\n\nEnglish body")
        with self.assertRaises(ValueError):
            notes.extract_bullets("Subject\n\n- Исправление\n- English change")

    def test_escapes_table_pipes(self):
        rows = notes.changes_section([("b" * 40, "Subject\n\n- Исправлен ввод A | B")])
        self.assertIn(r"A \| B", rows)


if __name__ == "__main__":
    unittest.main()

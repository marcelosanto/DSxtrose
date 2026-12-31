import hashlib
import unittest
from unittest.mock import patch

from play_draft import upload
from tag_version import version


class Delivery(unittest.TestCase):
    def test_versions(self):
        self.assertEqual(version("v0.1.1"), ("0.1.1", 2))
        self.assertGreater(version("v1.0.0")[1], version("v0.999.999")[1])
        for tag in ["v0.1.0", "v1", "v1.2.3-rc", "v1.0.1000", "v0.01.1"]:
            with self.assertRaises(ValueError):
                version(tag)

    def simulate(self, releases, code=2, existing=False, bad=False):
        self.calls = []
        self.written = None
        bundle = {"sha256": "invalid" if bad else hashlib.sha256(b"test").hexdigest(),
                  "versionCode": code}

        def api(method, path, body=None):
            self.calls.append((method, path))
            self.assertNotIn("production", path)
            if path.endswith("/edits"):
                return {"id": "one"}
            if path.endswith("/bundles"):
                return {"bundles": [bundle] if existing else []}
            if method == "GET":
                return {"releases": releases}
            if path.startswith("/upload/"):
                return bundle
            if method == "PUT":
                self.assertTrue(path.endswith("/tracks/internal"))
                self.written = body["releases"]
                return body
            return {}

        with patch("play_draft.api", api):
            upload(b"test")

    def test_update_draft(self):
        active = {"status": "completed", "versionCodes": ["1"]}
        self.simulate([active, {"status": "draft", "versionCodes": ["2"]}], 3)
        self.assertEqual(self.written[0], active)
        self.assertEqual(self.written[1]["status"], "draft")
        self.assertEqual(self.written[1]["versionCodes"], ["3"])
        self.assertTrue(self.calls[-1][1].endswith(":commit"))

    def test_first(self):
        self.simulate([])
        self.assertEqual(len(self.written), 1)

    def test_retry(self):
        self.simulate([{"status": "draft", "versionCodes": ["2"]}], existing=True)
        self.assertIsNone(self.written)
        self.assertEqual(self.calls[-1][0], "DELETE")
        self.assertFalse(any(path.startswith("/upload/") for _, path in self.calls))

    def test_protect_track(self):
        for status in ["halted", "inProgress", "draft", "completed"]:
            with self.assertRaises(RuntimeError):
                self.simulate([{"status": status, "versionCodes": ["3"]}])
            self.assertIsNone(self.written)
        with self.assertRaises(RuntimeError):
            self.simulate([], bad=True)
        self.assertIsNone(self.written)

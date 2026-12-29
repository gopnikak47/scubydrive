"""Offline unit tests; fake ADB responses only (no real device required)."""
from __future__ import annotations

import importlib.util
import unittest
from unittest.mock import patch
import subprocess
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "scripts" / "ahu_scan.py"
spec = importlib.util.spec_from_file_location("ahu_scan", MODULE_PATH)
scan = importlib.util.module_from_spec(spec)
spec.loader.exec_module(scan)


class FakeADB:
    def __init__(self, overrides=None):
        self.serial = "BENCH_FIXTURE"
        self.calls = []
        self.responses = {
            ("devices",): "List of devices attached\nBENCH_FIXTURE\tdevice\n\n",
            ("shell", "id", "-u"): "2000\n",
            scan.BOOT_COMPLETE_QUERY: "1\n",
            scan.UPTIME_QUERY: "123.45 321.11\n",
            ("shell", "getconf", "_NPROCESSORS_ONLN"): "8\n",
            ("shell", "cat", "/proc/meminfo"): "MemTotal: 4026531 kB\nMemAvailable: 2241400 kB\nHugePages_Total: 0\n",
            ("shell", "cat", "/proc/loadavg"): "0.10 0.37 0.50 1/123 456\n",
            ("shell", "df", "-k", "/data"): "Filesystem 1K-blocks Used Available Use% Mounted on\nfixture_storage 32768000 10240000 22528000 32% /data\n",
            ("shell", "wm", "size"): "Physical size: 2000x1200\nOverride size: 1600x960\n",
            ("shell", "wm", "density"): "Physical density: 220\n",
            ("shell", "pm", "list", "packages", "-3"): "package:org.fixture.music\npackage:org.fixture.maps\n",
            ("shell", "pm", "list", "packages", "com.shihab.diplay"): "package:com.shihab.diplay\n",
        }
        for key, query in scan.PROPERTY_QUERIES.items():
            self.responses[query] = {"android_api": "29\n", "android_release": "10\n", "cpu_abi_list": "arm64-v8a,armeabi-v7a\n", "soc_model": "\n"}.get(key, "Fixture\n")
        self.responses.update(overrides or {})

    def __call__(self, argv):
        self.calls.append(argv)
        if argv == ("devices",):
            return self.responses[argv]
        if argv[:2] != ("-s", self.serial):
            raise AssertionError("No unselected target may ever be used")
        query = argv[2:]
        if query not in scan.ALLOWED_QUERIES:
            raise AssertionError("Unexpected non-allowlisted command")
        return self.responses[query]


class Tests(unittest.TestCase):
    def test_confirm_required_before_any_adb_call(self):
        fake = FakeADB()
        with self.assertRaises(scan.ScanError):
            scan.scan(fake.serial, confirmed=False, runner=fake)
        self.assertEqual([], fake.calls)

    def test_serial_not_injected(self):
        for serial in [";reboot", "-other", "unsafe\nserial", "serial foo"]:
            fake = FakeADB()
            with self.assertRaises(scan.ScanError):
                scan.scan(serial, confirmed=True, runner=fake)
            self.assertEqual([], fake.calls)

    def test_read_only_default(self):
        fake = FakeADB()
        result = scan.scan(fake.serial, confirmed=True, runner=fake)
        self.assertEqual(29, result["device"]["android_api"])
        self.assertEqual("10", result["device"]["android_release"])
        self.assertIsNone(result["device"]["soc_model"])
        self.assertEqual(8, result["cpu_cores_reported_online"])
        self.assertEqual({"physical": "2000x1200", "override": "1600x960"}, result["display_size_reported"])
        self.assertFalse(result["vehicle_compatibility_verified"])
        self.assertFalse(result["camera_latency_measured"])
        self.assertNotIn("boot_snapshot", result)
        self.assertNotIn("user_packages", result)
        self.assertNotIn("diplay_exact_package_present", result)
        self.assertNotIn(fake.serial, repr(result))
        self.assertNotIn("fixture_storage", repr(result))
        self.assertNotIn("456", repr(result["load_average_1_5_15_min"]))
        self.assertNotIn(("-s", fake.serial, *scan.USER_APPS_QUERY), fake.calls)
        self.assertNotIn(("-s", fake.serial, *scan.DIPLAY_QUERY), fake.calls)
        self.assertTrue(all(c == ("devices",) or c[2:] in scan.ALLOWED_QUERIES for c in fake.calls))

    def test_boot_snapshot_requires_separate_bench_confirmation(self):
        fake = FakeADB()
        with self.assertRaises(scan.ScanError):
            scan.scan(fake.serial, confirmed=True, boot_snapshot=True, runner=fake)
        self.assertEqual(fake.calls, [])

    def test_boot_snapshot_one_shot(self):
        fake = FakeADB()
        result = scan.scan(fake.serial, confirmed=True, boot_snapshot=True,
                           confirmed_isolated_bench=True, runner=fake)
        boot = result["boot_snapshot"]
        self.assertTrue(boot["android_boot_completed_property"])
        self.assertEqual(boot["kernel_uptime_seconds_at_snapshot"], 123.45)
        self.assertIsNone(boot["boot_duration_seconds"])
        self.assertIsNone(boot["sleep_resume_support"])
        self.assertFalse(boot["camera_ready_verified"])
        for query in (scan.BOOT_COMPLETE_QUERY, scan.UPTIME_QUERY):
            self.assertEqual(fake.calls.count(("-s", fake.serial, *query)), 1)

    def test_boot_snapshot_stops_without_polling(self):
        for value in ("0", "", "unknown"):
            fake = FakeADB({scan.BOOT_COMPLETE_QUERY: value})
            with self.assertRaises(scan.ScanError):
                scan.scan(fake.serial, confirmed=True, boot_snapshot=True,
                          confirmed_isolated_bench=True, runner=fake)
            self.assertEqual(len(fake.calls), 3)
            self.assertEqual(fake.calls[-1][2:], scan.BOOT_COMPLETE_QUERY)

    def test_boot_snapshot_rejects_bad_uptime(self):
        fake = FakeADB({scan.UPTIME_QUERY: "invalid"})
        with self.assertRaises(scan.ScanError):
            scan.scan(fake.serial, confirmed=True, boot_snapshot=True,
                      confirmed_isolated_bench=True, runner=fake)
        self.assertEqual(fake.calls[-1][2:], scan.UPTIME_QUERY)

    def test_offline_wrong_or_multiple_target_stops(self):
        for output in (
            "List of devices attached\nBENCH_FIXTURE\toffline\n",
            "List of devices attached\nBENCH_FIXTURE\tunauthorized\n",
            "List of devices attached\nOTHER\tdevice\n",
            "List of devices attached\nBENCH_FIXTURE\tdevice\nOTHER\tdevice\n",
            "unexpected format",
        ):
            fake = FakeADB({("devices",): output})
            with self.assertRaises(scan.ScanError):
                scan.scan(fake.serial, confirmed=True, runner=fake)
            self.assertEqual([("devices",)], fake.calls)

    def test_non_shell_uid_stops(self):
        for value in ("0\n", "1000\n", "unexpected"):
            fake = FakeADB({scan.IDENTITY_QUERY: value})
            with self.assertRaises(scan.ScanError):
                scan.scan(fake.serial, confirmed=True, runner=fake)
            self.assertEqual(2, len(fake.calls))

    def test_unexpected_query_output_stops(self):
        fake = FakeADB({scan.CORE_QUERY: "error; unexpected response"})
        with self.assertRaises(scan.ScanError):
            scan.scan(fake.serial, confirmed=True, runner=fake)
        self.assertEqual(scan.CORE_QUERY, fake.calls[-1][2:])

    def test_optional_package_check_is_exact(self):
        fake = FakeADB()
        result = scan.scan(fake.serial, confirmed=True, check_diplay=True, runner=fake)
        self.assertTrue(result["diplay_exact_package_present"])
        self.assertNotIn("user_packages", result)
        fake = FakeADB({scan.DIPLAY_QUERY: "package:com.shihab.diplay.fake\n"})
        with self.assertRaises(scan.ScanError):
            scan.scan(fake.serial, confirmed=True, check_diplay=True, runner=fake)
        self.assertEqual(scan.DIPLAY_QUERY, fake.calls[-1][2:])

    def test_user_app_names_opt_in(self):
        fake = FakeADB()
        result = scan.scan(fake.serial, confirmed=True, include_user_apps=True, runner=fake)
        self.assertTrue(result["contains_private_package_names"])
        self.assertEqual(["org.fixture.maps", "org.fixture.music"], result["user_packages"])

    def test_unknown_command_rejected_before_runner(self):
        fake = FakeADB()
        with self.assertRaises(scan.ScanError):
            scan._query(fake.serial, ("shell", "unexpected"), fake)
        self.assertEqual([], fake.calls)

    def test_subprocess_boundary_rejects_unlisted_args(self):
        with patch.object(scan.shutil, "which") as which:
            with self.assertRaises(scan.ScanError):
                scan.run_adb(("-s", "BENCH_FIXTURE", "shell", "bad-command"))
            which.assert_not_called()

    def test_subprocess_error_stops_without_retry_or_raw_output(self):
        with patch.object(scan.shutil, "which", return_value="/mock/adb"):
            with patch.object(scan.subprocess, "run", return_value=subprocess.CompletedProcess([], 1, "", "private diagnostic")) as proc:
                with self.assertRaises(scan.ScanError) as cm:
                    scan.run_adb(("devices",))
                self.assertNotIn("private diagnostic", str(cm.exception))
                proc.assert_called_once()
                self.assertFalse(proc.call_args.kwargs["shell"])
            with patch.object(scan.subprocess, "run", side_effect=subprocess.TimeoutExpired([], 10)) as proc:
                with self.assertRaises(scan.ScanError):
                    scan.run_adb(("devices",))
                proc.assert_called_once()
                self.assertEqual(10, proc.call_args.kwargs["timeout"])

    def test_no_raw_error_or_identifier_exposed(self):
        fake = FakeADB({scan.PROPERTY_QUERIES["model"]: "unexpected@" + "BENCH_FIXTURE"})
        with self.assertRaises(scan.ScanError) as cm:
            scan.scan(fake.serial, confirmed=True, runner=fake)
        self.assertNotIn(fake.serial, str(cm.exception))

    def test_oversized_response_aborts(self):
        fake = FakeADB({scan.PROPERTY_QUERIES["model"]: "X" * (scan.MAX_OUTPUT + 1)})
        with self.assertRaises(scan.ScanError):
            scan.scan(fake.serial, confirmed=True, runner=fake)

    def test_unexpected_control_character_aborts(self):
        fake = FakeADB({scan.PROPERTY_QUERIES["model"]: "fixture\x00name"})
        with self.assertRaises(scan.ScanError):
            scan.scan(fake.serial, confirmed=True, runner=fake)


if __name__ == "__main__":
    unittest.main()



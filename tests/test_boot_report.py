"""Synthetic offline timing observations, never a vehicle or device benchmark."""
import importlib.util
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("boot_report", Path(__file__).resolve().parents[1] / "scripts/boot_report.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


def fixture():
    return {
        "schema_version": 1, "environment": "isolated_bench",
        "same_conditions_confirmed": True, "scenario": "launcher_cold",
        "timing_uncertainty_s": .1,
        "baseline": [{"first_ui_s": 3, "interactive_s": 4, "abnormal_behavior": False}],
        "candidate": [{"first_ui_s": 2, "interactive_s": 3, "abnormal_behavior": False}],
    }


class BootReportTests(unittest.TestCase):
    def test_descriptive_not_certification(self):
        r = module.analyze(fixture())
        self.assertEqual(r["median_delta_s_candidate_minus_baseline"]["first_ui"], -1)
        self.assertFalse(r["vehicle_installation_approved"])
        self.assertFalse(r["camera_compatibility_verified"])
        self.assertIsNone(r["phases"]["baseline"]["first_ui"]["p95_s"])

    def test_p95_only_for_adequate_trial_count(self):
        data = fixture()
        data["baseline"] *= 20
        self.assertEqual(module.analyze(data)["phases"]["baseline"]["first_ui"]["p95_s"], 3)

    def test_unknown_or_connected_environment_rejected(self):
        for value in ("in_vehicle", "unknown", None):
            data = fixture()
            data["environment"] = value
            with self.assertRaises(ValueError):
                module.analyze(data)

    def test_uncertain_conditions_rejected(self):
        data = fixture()
        data["same_conditions_confirmed"] = False
        with self.assertRaises(ValueError):
            module.analyze(data)

    def test_abnormal_or_unknown_behavior_stops(self):
        for value in (True, None, "unknown"):
            data = fixture()
            data["candidate"][0]["abnormal_behavior"] = value
            with self.assertRaises(ValueError):
                module.analyze(data)

    def test_invalid_timing_rejected(self):
        for value in (True, -1, float("nan"), float("inf"), 10**1000, "3", 5):
            data = fixture()
            data["candidate"][0]["first_ui_s"] = value
            with self.assertRaises(ValueError):
                module.analyze(data)

    def test_timing_uncertainty(self):
        data = fixture()
        data["candidate"][0]["interactive_s"] = 3.9
        self.assertTrue(module.analyze(data)["within_combined_uncertainty"]["interactive"])


if __name__ == "__main__":
    unittest.main()

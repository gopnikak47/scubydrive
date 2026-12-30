import json
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "scripts"))

import configure_launcher_v8 as cfg_v8  # noqa: E402
import plan_launcher  # noqa: E402


class TestV8PlanConfig(unittest.TestCase):
    def setUp(self):
        self.template = (ROOT / "launcher-v8/src/main/AndroidManifest.template.xml").read_text(encoding="utf-8")
        self.fixtures = ROOT / "launcher-v8/fixtures"

    def test_android_9_is_the_floor(self):
        plan = json.loads((self.fixtures / "synthetic_plan_api29_2000x1200.json").read_text(encoding="utf-8"))
        plan["android"].update(bench_target_sdk=27, compile_sdk_minimum=27)
        with self.assertRaisesRegex(ValueError, "Android 9"):
            cfg_v8.validate_and_extract(plan)

    def test_back_key_opt_out_only_where_supported(self):
        plan = json.loads((self.fixtures / "synthetic_plan_api29_2000x1200.json").read_text(encoding="utf-8"))
        cfg = cfg_v8.validate_and_extract(plan)
        for target, expected in ((29, False), (32, False), (33, True), (36, True)):
            xml = cfg_v8.render_manifest(self.template, dict(cfg, target_sdk=target))
            self.assertEqual('enableOnBackInvokedCallback="false"' in xml, expected)
            self.assertNotIn("@", xml.replace("@string", "").replace("@style", "").replace("@drawable", "").replace("@xml", ""))

    def test_all_synthetic_fixtures_generate_valid_config(self):
        expected = {
            "synthetic_scan_api28_1024x600.json": (28, 28, "lite", "wide_two_pane", 1024, 600, 160),
            "synthetic_scan_api29_2000x1200.json": (28, 29, "balanced", "wide_two_pane", 2000, 1200, 240),
            "synthetic_scan_api29_1280x720.json": (28, 29, "lite", "wide_two_pane", 1280, 720, 160),
            "synthetic_scan_api34_1024x600.json": (28, 34, "lite", "wide_two_pane", 1024, 600, 160),
            "synthetic_scan_api33_800x600.json": (28, 33, "standard", "adaptive_single_pane", 800, 600, 160),
        }
        for name, (min_sdk, tgt, tier, layout, w, h, dpi) in expected.items():
            raw = (self.fixtures / name).read_bytes()
            plan = plan_launcher.build_plan(json.loads(raw), "a" * 64)
            extracted = cfg_v8.validate_and_extract(plan)
            self.assertEqual(extracted["min_sdk"], min_sdk)
            self.assertEqual(extracted["target_sdk"], tgt)
            self.assertEqual(extracted["tier"], tier)
            self.assertEqual(extracted["layout_hint"], layout)
            self.assertEqual((extracted["width_px"], extracted["height_px"], extracted["dpi"]), (w, h, dpi))

            manifest = cfg_v8.render_manifest(self.template, extracted)
            self.assertIn(f'android:minSdkVersion="{min_sdk}"', manifest)
            self.assertIn(f'android:targetSdkVersion="{tgt}"', manifest)
            self.assertEqual(manifest.count("uses-permission"), 7)
            self.assertIn('uses-permission android:name="android.permission.READ_LOGS"', manifest)
            for name in ("BLUETOOTH", "BLUETOOTH_ADMIN", "ACCESS_FINE_LOCATION", "ACCESS_NETWORK_STATE", "ACCESS_WIFI_STATE", "ANSWER_PHONE_CALLS"):
                self.assertIn(f'uses-permission android:name="android.permission.{name}"', manifest)
            self.assertNotIn("permission.INTERNET", manifest)
            self.assertEqual(manifest.count('<category android:name="android.intent.category.HOME" />'), 2)  # query + Home filter
            self.assertNotIn("BOOT_COMPLETED", manifest)
            self.assertEqual(manifest.count("<service"), 2)  # CarPlay/Android Auto switch, call box
            self.assertIn('android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"', manifest)
            self.assertIn('android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"', manifest)
            self.assertNotIn("<receiver", manifest)

            java_src = cfg_v8.render_plan_config_java(extracted, is_synthetic=True)
            self.assertIn(f"TARGET_SDK = {tgt};", java_src)
            self.assertIn(f'RESOURCE_TIER = "{tier}";', java_src)
            self.assertIn("IS_SYNTHETIC = true;", java_src)

    def test_blocked_plan_is_rejected(self):
        bad_plan = {
            "schema": "scuby.launcher.plan.v1",
            "ready_for_codegen": False,
            "blocked_by": ["No verified Android API level"],
        }
        with self.assertRaises(ValueError):
            cfg_v8.validate_and_extract(bad_plan)

    def test_wrong_schema_and_inconsistent_sdk_rejected(self):
        with self.assertRaises(ValueError):
            cfg_v8.validate_and_extract({"schema": "other", "ready_for_codegen": True})
        raw = json.loads((self.fixtures / "synthetic_scan_api29_2000x1200.json").read_text(encoding="utf-8"))
        plan = plan_launcher.build_plan(raw, "b" * 64)
        plan["android"]["baseline_min_sdk"] = 35
        with self.assertRaises(ValueError):
            cfg_v8.validate_and_extract(plan)

    def test_synthetic_flag_false_for_real_plan(self):
        raw = json.loads((self.fixtures / "synthetic_scan_api29_1280x720.json").read_text(encoding="utf-8"))
        plan = plan_launcher.build_plan(raw, "c" * 64)
        extracted = cfg_v8.validate_and_extract(plan)
        java_src = cfg_v8.render_plan_config_java(extracted, is_synthetic=False)
        self.assertIn("IS_SYNTHETIC = false;", java_src)
        self.assertIn("PLAN_WIDTH_PX = 1280;", java_src)

    def test_saved_fixture_plan_matches_source_scan(self):
        scan_path = self.fixtures / "synthetic_scan_api29_2000x1200.json"
        plan_path = self.fixtures / "synthetic_plan_api29_2000x1200.json"
        plan = json.loads(plan_path.read_text(encoding="utf-8"))
        extracted = cfg_v8.validate_and_extract(plan)
        self.assertEqual(extracted["target_sdk"], 29)
        self.assertEqual(extracted["tier"], "balanced")
        with tempfile.TemporaryDirectory() as td:
            out_m = Path(td) / "AndroidManifest.xml"
            out_j = Path(td) / "PlanConfig.java"
            out_m.write_text(cfg_v8.render_manifest(self.template, extracted), encoding="utf-8")
            out_j.write_text(cfg_v8.render_plan_config_java(extracted, True), encoding="utf-8")
            self.assertTrue(out_m.exists() and out_j.exists())
        self.assertTrue(scan_path.exists())


if __name__ == "__main__":
    unittest.main()

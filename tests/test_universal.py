"""Offline synthetic fixtures; never start or connect to ADB."""
import json
import shutil
import subprocess
import sys
import tempfile
import time
import unittest
from pathlib import Path
from unittest.mock import patch
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import quick_scan as q
import plan_launcher as p

SERIAL = "fixture-unit-001"
VALUES = {
    "shell_uid":"2000", "android_api":"29", "android_release":"10",
    "display_size":"Physical size: 2000x1200\nOverride size: 1280x720",
    "display_density":"Physical density: 240\nOverride density: 160",
    "memory":"MemTotal: 1900000 kB\nMemAvailable: 800000 kB\nMemFree: 300000 kB",
    "manufacturer":"Fixture", "model":"Synthetic", "board":"test-board", "platform":"chip",
    "soc_model":"", "abi":"arm64-v8a", "abi_list":"arm64-v8a,armeabi-v7a",
    "security_patch":"2020-01-01", "storage":"Filesystem 1K-blocks Used Available Use% Mounted on\n/dev/example 6000000 2000000 4000000 34% /data",
    "cpu_online":"4", "user_packages":"package:org.example.media",
    "diplay":"package:com.shihab.diplay\npackage:com.shihab.diplay.example",
}

def payload(names, values=VALUES):
    return "".join(f"SDU1|{k}|BEGIN\n{values[k]}\nSDU1|{k}|END\n" for k in names).encode()

def run_fixture(*, end=None, error=None, identity="2000", options=False, changes=None, target=None):
    calls=[]
    vals=dict(VALUES, shell_uid=identity)
    if changes: vals.update(changes)
    names=["shell_uid"]+[k for k,_ in q.fields(options, options)]
    if end is not None: names=names[:end]
    def runner(adb, argv, deadline, allowed):
        calls.append((argv,deadline))
        assert argv in allowed
        if argv==("devices",):
            return target or f"List of devices attached\n{SERIAL}\tdevice\n".encode(), None
        return payload(names,vals), error
    report=q.capture("fake-adb", SERIAL, include_user_apps=options, check_diplay=options, runner=runner)
    return report,calls

class Universal(unittest.TestCase):
    def test_two_transports_one_budget(self):
        r,c=run_fixture()
        self.assertEqual(r["status"],"complete")
        self.assertEqual(len(c),2)
        self.assertEqual(c[0][1],c[1][1])
        self.assertNotIn(SERIAL,json.dumps(r))
        self.assertNotIn("user_packages",r["evidence"])
        self.assertNotIn("diplay",r["evidence"])
        self.assertNotIn("pm list",c[1][0][-1])
    def test_privacy_opt_in(self):
        r,c=run_fixture(options=True)
        self.assertIs(r["evidence"]["diplay"],True)
        self.assertEqual(r["evidence"]["user_packages"],["org.example.media"])
        self.assertNotIn("com.shihab.diplay.example",json.dumps(r))
    def test_partial_timeout_usable(self):
        r,c=run_fixture(end=6,error="deadline")
        self.assertEqual(r["status"],"partial")
        self.assertEqual(r["stop_reason"],"deadline")
        self.assertEqual(len(c),2)
        self.assertTrue(p.build_plan(r)["ready_for_codegen"])
        self.assertEqual(p.build_plan(r)["resources"]["tier"],"lite")
    def test_timeout_truncated_next_marker_preserves_complete_fields(self):
        names=["shell_uid"]+[k for k,_ in q.fields()][:5]
        raw=payload(names)+b"SDU1|manufac"
        def runner(adb, argv, deadline, allowed):
            if argv==("devices",):
                return f"List of devices attached\n{SERIAL}\tdevice\n".encode(),None
            return raw,"deadline"
        report=q.capture("fake-adb",SERIAL,runner=runner)
        self.assertEqual(report["status"],"partial")
        self.assertEqual(report["completed_fields"],names[1:])
        self.assertTrue(p.build_plan(report)["ready_for_codegen"])
    def test_unauthorized_root_multiple(self):
        for state in ("offline","unauthorized","device\nother\tdevice"):
            r,c=run_fixture(target=f"List of devices attached\n{SERIAL}\t{state}\n".encode())
            self.assertEqual(r["status"],"stopped")
            self.assertEqual(len(c),1)
        r,c=run_fixture(identity="0")
        self.assertEqual(r["status"],"stopped")
        self.assertEqual(r["completed_fields"],[])
    def test_malformed_and_serial(self):
        r,c=run_fixture(changes={"display_size":"strange value"})
        self.assertEqual(r["status"],"partial")
        self.assertFalse(p.build_plan(r)["ready_for_codegen"])
        r,c=run_fixture(changes={"model":SERIAL})
        self.assertIsNone(r["evidence"]["model"])
    def test_profile_10(self):
        r,_=run_fixture()
        plan=p.build_plan(r)
        self.assertTrue(plan["ready_for_codegen"])
        self.assertEqual(plan["android"]["bench_target_sdk"],29)
        self.assertEqual(plan["display"]["effective_px"],[1280,720])
        self.assertEqual(plan["display"]["approx_dp"],[1280,720])
        self.assertEqual(plan["resources"]["tier"],"lite")
        self.assertEqual(plan["build"]["permissions_default"],[])
    def test_android_variants_and_conflicts(self):
        for api,release in [(21,"5.0"),(24,"7.0"),(29,"10"),(33,"13"),(36,"16")]:
            r,_=run_fixture(changes={"android_api":str(api),"android_release":release})
            plan=p.build_plan(r)
            self.assertTrue(plan["ready_for_codegen"])
            self.assertEqual(plan["android"]["bench_target_sdk"],api)
        for api,release in [(19,"4.4"),(29,"13"),(99,"99")]:
            r,_=run_fixture(changes={"android_api":str(api),"android_release":release})
            self.assertFalse(p.build_plan(r)["ready_for_codegen"])
    def test_expired_budget_no_subprocess(self):
        with patch("quick_scan.subprocess.run") as run:
            self.assertEqual(q.invoke("fake",("devices",),time.monotonic()-1,{("devices",)}),(b"","deadline"))
            run.assert_not_called()
    def test_cold_adb_server_notice_is_not_an_error(self):
        notice=b"* daemon not running; starting now at tcp:5037\n* daemon started successfully\n"
        listing=f"List of devices attached\n{SERIAL}\tdevice\n".encode()
        shell=("-s",SERIAL,"shell","x")
        def go(argv,out,err):
            with patch("quick_scan.subprocess.run", return_value=subprocess.CompletedProcess([],0,out,err)):
                return q.invoke("fake",argv,time.monotonic()+1,{("devices",),shell})
        for out,err in ((listing,notice),(notice+listing,b"")):
            raw,error=go(("devices",),out,err)
            self.assertIsNone(error)
            q.check_target(raw,SERIAL)
        self.assertEqual(go(("devices",),listing,notice+b"error: other")[1],"adb_error")
        self.assertEqual(go(shell,b"",notice)[1],"adb_error")
    def test_storage_user_mount(self):
        row="Filesystem 1K-blocks Used Available Use% Mounted on\n/dev/x 6000 2000 4000 34% "
        self.assertEqual(q.normalize("storage",row+"/data/user/0")["total_kib"],6000)
        with self.assertRaises(ValueError):
            q.normalize("storage",row+"/data/other")
    def test_no_arbitrary_command(self):
        with patch("quick_scan.subprocess.run") as run:
            with self.assertRaises(q.ScanError):
                q.invoke("fake",("shell","anything"),time.monotonic()+1,{("devices",)})
            run.assert_not_called()
    @unittest.skipUnless(shutil.which("sh"), "POSIX shell syntax test")
    def test_fixed_shell_executes_synthetic_functions(self):
        # All commands shadowed in a local shell; no adb, device, or /proc reads.
        fake = """
id(){ printf '2000\n'; }
getprop(){ printf 'fake\n'; }
wm(){ printf 'fake\n'; }
cat(){ printf 'fake\n'; }
df(){ printf 'fake\n'; }
getconf(){ printf '4\n'; }
pm(){ printf 'package:org.example.fake\n'; }
"""
        r = subprocess.run(["sh", "-c", fake + q.shell_script(True, True)],
                           capture_output=True, check=True)
        rec, incomplete = q.parse_sections(r.stdout, [k for k,_ in q.fields(True, True)])
        self.assertFalse(incomplete)
        self.assertEqual(rec["shell_uid"], "2000")
        self.assertEqual(rec["cpu_online"], "4")
        self.assertEqual(len(rec), len(q.fields(True, True))+1)
    def test_timeout_captured_by_process_runner(self):
        buf=b"SDU1|shell_uid|BEGIN\n2000\nSDU1|shell_uid|END\n"
        with patch("quick_scan.subprocess.run", side_effect=subprocess.TimeoutExpired(
                ["fake"], 1, output=buf)) as run:
            self.assertEqual(q.invoke("fake",("devices",),time.monotonic()+1,{("devices",)}),(buf,"deadline"))
            self.assertEqual(run.call_count,1)
    def test_shell_uid_precedes_all_reads(self):
        script=q.shell_script()
        self.assertLess(script.index('[ "$uid" = 2000 ]'),script.index("getprop"))
        self.assertNotIn("/dev/",script)
        self.assertNotIn("/sys/",script)
        self.assertNotIn("dumpsys",script)

if __name__=="__main__":
    unittest.main()

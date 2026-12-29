"""Capture the signed V7 APK on the disposable API 29 CI emulator only."""
from pathlib import Path
import re
import struct
import subprocess
import time
import xml.etree.ElementTree as ET

SERIAL = "emulator-5554"
OUT = Path("screenshots")
OUT.mkdir(exist_ok=True)


def adb(*args, capture=True):
    return subprocess.run(["adb", "-s", SERIAL, *args], check=True, capture_output=capture, timeout=30).stdout


def verify():
    devices = subprocess.check_output(["adb", "devices"], timeout=30).decode().splitlines()
    connected = [s.strip() for s in devices[1:] if s.strip()]
    if connected != [SERIAL + "\tdevice"]:
        raise RuntimeError("Not a single confirmed CI emulator; stop")
    if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise RuntimeError("Not an emulator; stop")
    if adb("shell", "getprop", "ro.build.version.sdk").strip() != b"29":
        raise RuntimeError("Not Android API 29; stop")


def screen(name):
    time.sleep(1.5)
    data = adb("exec-out", "screencap", "-p")
    if not data.startswith(b"\x89PNG\r\n\x1a\n"):
        raise RuntimeError("Expected direct PNG screenshot")
    w, h = struct.unpack(">II", data[16:24])
    if w < h:
        print("Waiting for landscape Activity...")
        time.sleep(3)
        data = adb("exec-out", "screencap", "-p")
        w, h = struct.unpack(">II", data[16:24])
    if w < h:
        raise RuntimeError("Expected landscape Activity")
    (OUT / (name + ".png")).write_bytes(data)
    print(f"Captured {name}: {w}x{h}", flush=True)
    return w, h


def ui():
    adb("shell", "uiautomator", "dump", "/sdcard/scubydrive-ui.xml")
    raw = adb("exec-out", "cat", "/sdcard/scubydrive-ui.xml")
    return ET.fromstring(raw)


def tap_text(label, prefer_bottom=False):
    try:
        root = ui()
        options = []
        for n in root.iter("node"):
            if label not in (n.get("text"), n.get("content-desc")):
                continue
            bounds = n.get("bounds", "")
            nums = [int(x) for x in re.findall(r"\d+", bounds)]
            if len(nums) == 4 and nums[2] > nums[0] and nums[3] > nums[1]:
                x, y = (nums[0]+nums[2])//2, (nums[1]+nums[3])//2
                options.append((x, y))
        if options:
            x, y = sorted(options, key=lambda p:p[1], reverse=prefer_bottom)[0]
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(.6)
            return True
    except (ET.ParseError, subprocess.SubprocessError):
        pass
    print("No accessible label: " + label, flush=True)
    return False


def tap_dock(label, slot, width, height):
    if tap_text(label, prefer_bottom=True):
        return
    # The published dock has six equal columns; this fallback is only in the
    # verified disposable emulator. Screen navigation is visually reviewed afterward.
    x = round((slot+.5)*width/6)
    y = height - 110
    adb("shell","input","tap",str(x),str(y))


verify()
time.sleep(6)
w,h=screen("01-home")
if tap_text("Bắt đầu thử nghiệm") and tap_text("Xác nhận thiết bị độc lập"):
    w,h=screen("02-home-bench")
tap_dock("Ứng dụng",4,w,h);screen("03-app-drawer")
tap_dock("Nhạc",2,w,h);screen("04-music")
tap_dock("Điện thoại",3,w,h);screen("05-phone")
if tap_text("Kết nối điện thoại"):
    screen("06-phone-connection")
tap_dock("Cài đặt",5,w,h);screen("07-settings")
if tap_text("Khởi động"):
    screen("08-boot-diagnostics")
tap_dock("Trang chủ",0,w,h)
if tap_text("Áp suất lốp"):
    screen("09-tpms")
print("Screenshot capture finished; no hardware/vehicle validation implied.", flush=True)

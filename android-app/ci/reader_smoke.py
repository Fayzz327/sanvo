"""Check Sanvo Preview's entry point on the disposable GitHub runner emulator."""
from pathlib import Path
import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET


def adb(*args):
    return subprocess.check_output(["adb", "-e", *args], timeout=25)


def screenshot(name):
    time.sleep(0.5)
    (screens / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))


def find(label):
    for _ in range(5):
        time.sleep(1)
        adb("shell", "uiautomator", "dump", "/sdcard/sanvo.xml")
        tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/sanvo.xml"))
        for node in tree.iter("node"):
            if label in node.get("text", ""):
                return node
    raise AssertionError(f"Missing text: {label}")


def tap(label):
    bounds = find(label).attrib["bounds"]
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", bounds))
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))


if __name__ == "__main__":
    if os.getenv("GITHUB_ACTIONS") != "true":
        raise SystemExit("This smoke test requires a disposable CI emulator.")
    screens = Path("build/screens")
    screens.mkdir(exist_ok=True, parents=True)
    try:
        adb("shell", "am", "start", "-W", "-n", "com.sanvo.app.preview/com.sanvo.app.MainActivity")
        find("Terjemahkan komik")
        screenshot("home")
        tap("Terjemahkan komik")
        find("Asisten baca komik")
        find("Siapkan bahasa Korea")
        tap("Jepang")
        find("Siapkan bahasa Jepang")
        screenshot("savi")
        print("Smoke test passed. No screen sharing or model download requested.")
    except Exception:
        screenshot("failure")
        print(adb("logcat", "-d", "-b", "crash", "-t", "50").decode(errors="replace"))
        raise

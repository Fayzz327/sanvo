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


def tap_node(node):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.attrib["bounds"]))
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))


def find(label):
    for _ in range(7):
        time.sleep(1)
        adb("shell", "uiautomator", "dump", "/sdcard/sanvo.xml")
        tree = ET.fromstring(adb("exec-out", "cat", "/sdcard/sanvo.xml"))
        # The launcher can stall during cold boot. Never dismiss a Sanvo error.
        if any("Pixel Launcher" in n.get("text", "") for n in tree.iter("node")):
            wait = tree.find(".//node[@resource-id='android:id/aerr_wait']")
            if wait is not None:
                tap_node(wait)
                continue
        for node in tree.iter("node"):
            if label in (node.get("text", ""), node.get("content-desc", "")):
                return node
        for node in tree.iter("node"):
            if label in node.get("text", "") or label in node.get("content-desc", ""):
                return node
    print([(n.get("text"), n.get("content-desc")) for n in tree.iter("node")])
    raise AssertionError(f"Missing text: {label}")


def tap(label):
    tap_node(find(label))


if __name__ == "__main__":
    if os.getenv("GITHUB_ACTIONS") != "true":
        raise SystemExit("This smoke test requires a disposable CI emulator.")
    screens = Path("build/screens")
    screens.mkdir(exist_ok=True, parents=True)
    try:
        adb("shell", "am", "start", "-W", "-n", "com.sanvo.app.preview.live/com.sanvo.app.MainActivity")
        find("Terjemahkan komik")
        screenshot("home")
        tap("Terjemahkan komik")
        find("Komik dan video")
        tap("Video")
        find("Teks di layar")
        tap("Suara film")
        find("Model suara Vosk")
        screenshot("movie")
        tap("Komik")
        find("Siapkan bahasa Korea")
        tap("Jepang")
        find("Siapkan bahasa Jepang")
        find("Jepang → Inggris → Indonesia")
        screenshot("savi")
        tap("Coba latihan")
        find("Wait for me!")
        find("Dengarkan")
        tap("Lihat arti")
        find("Tunggu aku!")
        screenshot("practice")
        tap("Tutup arti")
        find("Lihat arti")
        tap("Selesai")
        tap("Inggris")
        find("Siapkan bahasa Inggris")
        tap("Coba latihan")
        find("Wait for me!")
        find("Lihat arti")
        screenshot("english")
        tap("Selesai")
        tap("Jepang")
        find("Siapkan bahasa Jepang")
        tap("Mode otomatis")
        find("Coba komik bergulir")
        screenshot("auto")
        tap("Coba komik bergulir")
        first_label = find("Tunggu aku!")
        art_bounds = find("Empat dialog contoh").attrib["bounds"]
        left, top, right, _ = map(int, re.findall(r"\d+", art_bounds))
        first_y = int(re.findall(r"\d+", first_label.attrib["bounds"])[1])
        # The first balloon ends 124 design units down a 400-unit-wide page.
        assert first_y > top + (right - left) * 124 / 400, (first_y, art_bounds)
        def top_of_second_caption():
            box = find("Kita mau ke mana?").attrib["bounds"]
            return int(re.findall(r"\d+", box)[1])
        before = top_of_second_caption()
        screenshot("comic")
        adb("shell", "input", "swipe", "340", "970", "340", "590", "800")
        after = top_of_second_caption()
        assert after < before - 100, (before, after)
        screenshot("scrolled")
        tap("Atur area")
        frame = find("Bingkai contoh")
        left, top, right, bottom = map(int, re.findall(r"\d+", frame.attrib["bounds"]))
        mid = str((left + right) // 2)
        # Exclude the first balloon by dragging the top edge down the page.
        adb("shell", "input", "swipe", mid, str(top + 15), mid,
            str(top + (bottom - top) // 6), "650")
        screenshot("crop")
        tap("Pakai")
        find("Kita mau ke mana?")
        assert "Tunggu aku!" not in adb("exec-out", "cat", "/sdcard/sanvo.xml").decode()
        screenshot("cropped")
        tap("Tutup contoh")
        tap("Mode otomatis")
        find("Tebak arti dulu")
        # Recreate the sheet on a narrow device. The primary action must stay visible.
        adb("shell", "wm", "density", "420")
        time.sleep(2)
        find("Siapkan bahasa Jepang")
        screenshot("compact")
        print("Smoke test passed. No screen sharing or model download requested.")
    except Exception:
        screenshot("failure")
        print(adb("logcat", "-d", "-b", "crash", "-t", "50").decode(errors="replace"))
        raise

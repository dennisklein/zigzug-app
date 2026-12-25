#!/usr/bin/env python3
"""Plays a short game with a real APK on the connected Android device and saves screenshots.

Usage: play.py APK SCREENSHOT_FOLDER
"""
import hashlib
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

APP = "io.github.dennisklein.zigzug"
PRINT_FILE = "tokens-bambu-orca.3mf"


def adb(*args, binary=False):
    result = subprocess.run(["adb", *args], capture_output=True, check=True, timeout=120)
    return result.stdout if binary else result.stdout.decode(errors="replace")


def nodes():
    """All (label, center) on the screen, or nothing while the screen moves."""
    if "dumped" not in adb("shell", "uiautomator", "dump", "/sdcard/ui.xml"):
        return []
    found = []
    for node in ET.fromstring(adb("exec-out", "cat", "/sdcard/ui.xml")).iter("node"):
        left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
        for label in {node.get("text"), node.get("content-desc")} - {"", None}:
            found.append((label, ((left + right) // 2, (top + bottom) // 2)))
    return found


def find(pattern, timeout=30):
    """Waits for a label that matches, ignores upper and lower case, and returns (label, center)."""
    end = time.time() + timeout
    seen = []
    while time.time() < end:
        try:
            seen = nodes()
        except (subprocess.CalledProcessError, ET.ParseError):
            seen = []
        for label, center in seen:
            if re.search(pattern, label, re.IGNORECASE):
                return label, center
        time.sleep(0.5)
    raise SystemExit(f"Not on the screen: {pattern}\nOn the screen: {[label for label, _ in seen]}")


def tap_at(x, y):
    adb("shell", "input", "tap", str(x), str(y))


def tap(pattern):
    tap_at(*find(pattern)[1])


def hold(x, y):
    adb("shell", "input", "swipe", *map(str, (x, y, x, y, 1000)))


def screenshot(name):
    time.sleep(1)
    (folder / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))


def active_player():
    return find(r" plays\. ")[0].split(" plays")[0]


def play():
    screenshot("start")
    tap("New table")
    for token in ("Moon", "Duck", "Key", "Umbrella", "Cactus"):
        tap(f"^{token}$")
    screenshot("who-plays")
    tap("continue")
    find("Where is Moon")
    screenshot("seats")
    tap("Spread evenly")
    tap("^Continue$")
    find("Bluff")
    screenshot("game-style")
    tap("^Start$")

    first = active_player()
    screenshot("turn")
    width, height = map(int, re.search(r"(\d+)x(\d+)", adb("shell", "wm", "size")).groups())
    tap_at(width // 2, height * 3 // 4)
    time.sleep(1)
    second = active_player()
    assert first != second, f"{first} has two turns"

    hold(width // 2, height // 2)
    find("Out of the game")
    screenshot("player-menu")
    tap("Out of the game")
    time.sleep(1)
    third = active_player()
    assert third not in (first, second), f"{third} is the wrong player after {second} is out"

    adb("shell", "am", "force-stop", APP)
    start_app()
    tap("Continue the game")
    assert active_player() == third, "The game is lost after a restart"
    tap("^Menu$")
    find("4 players in the game")
    screenshot("table-menu")
    tap("End the game")
    find("Order of leaving")
    screenshot("result")


def save_print_file(expected):
    adb("shell", "am", "force-stop", APP)
    start_app()
    tap("Print your tokens")
    find("Your slicer")
    screenshot("print")
    tap("Save file")
    tap("^save$")
    find("The file is saved")
    saved = adb("exec-out", "cat", f"/sdcard/Download/{PRINT_FILE}", binary=True)
    assert hashlib.sha256(saved).digest() == hashlib.sha256(expected).digest(), "The saved print file is damaged"


def start_app():
    adb("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")


apk, folder = sys.argv[1], pathlib.Path(sys.argv[2])
folder.mkdir(parents=True, exist_ok=True)
adb("install", "-r", apk)
# Android explains the full screen mode once. This message would cover the app.
adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed")
try:
    start_app()
    play()
    save_print_file(pathlib.Path("tokens/print", PRINT_FILE).read_bytes())
except BaseException:
    screenshot("failure")
    raise
finally:
    log = adb("logcat", "-d")
    (folder / "logcat.txt").write_text(log)
assert not re.search(rf"FATAL EXCEPTION.*\n.*Process: {APP}", log), "The app stopped with an error, see logcat.txt"
print("The game works.")

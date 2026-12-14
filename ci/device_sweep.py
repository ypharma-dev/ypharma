#!/usr/bin/env python3
"""Walk the shipped app on a real emulator and photograph every state it reaches.

Runs on a GitHub runner inside reactivecircus/android-emulator-runner, where adb talks to a
hardware-accelerated image. There is no KVM on the agent's own machine, so this is the only place the
app can be exercised the way a user exercises it.

Rules this follows:
  * A dead process or a crash buffer entry fails the job. A sweep that steps past a broken screen and
    reports green is worse than no sweep.
  * A label that cannot be found is a WARN, not a failure: the labels differ per language build and
    the point of the first run is to learn them. The UI tree at that moment is saved next to the
    screenshot so the real label can be read off it.

Usage: python3 ci/device_sweep.py <outdir>
"""
import os
import re
import subprocess
import sys
import time

PKG = "com.ypharma.app"
OUT = sys.argv[1] if len(sys.argv) > 1 else "screens"
os.makedirs(OUT, exist_ok=True)
N = [0]
WARN = []


def adb(*args, timeout=90):
    return subprocess.run(["adb", *args], capture_output=True, text=True, timeout=timeout).stdout


def adb_in(text, *args, timeout=90):
    """adb with stdin, for writing a file on the device without fighting shell quoting."""
    return subprocess.run(["adb", *args], input=text, capture_output=True, text=True, timeout=timeout)


def shot(name):
    """Screenshot plus the UI tree, so a screenshot can be read without guessing."""
    N[0] += 1
    base = os.path.join(OUT, "%02d-%s" % (N[0], name))
    png = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=90).stdout
    with open(base + ".png", "wb") as f:
        f.write(png)
    xml = ui()
    with open(base + ".xml", "w") as f:
        f.write(xml)
    print("  shot %s.png (%d bytes, %d chars of UI tree)" % (base, len(png), len(xml)))
    return xml


def ui():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml")


def alive():
    """pidof alone is not enough: on some images it answers nothing for a process that is running,
    and a check that lies costs a whole run (49153455609 failed on exactly this). Ask the process
    list as well before calling the app dead."""
    if PKG in adb("shell", "pidof", PKG):
        return True
    return PKG in adb("shell", "ps", "-A")


def die(why):
    shot("failure")
    # Put the reason in the job log, not only in the artifact: the log is what a reader sees first.
    crash = adb("logcat", "-d", "-b", "crash", "-t", "300")
    recent = adb("logcat", "-d", "-t", "600")
    with open(os.path.join(OUT, "logcat-crash.txt"), "w") as f:
        f.write(crash)
    with open(os.path.join(OUT, "logcat-recent.txt"), "w") as f:
        f.write(recent)
    print("---- crash buffer ----")
    print(crash[-4000:] or "(empty)")
    print("---- last logcat lines ----")
    print(recent[-3000:])
    raise SystemExit("FAIL: " + why)


def foreground():
    """The activity actually on screen. A live process is not enough: BACK can leave the app and the
    walk would happily photograph the launcher (run 49172859976)."""
    out = adb("shell", "dumpsys", "activity", "activities")
    for line in out.splitlines():
        if "mResumedActivity" in line or "topResumedActivity" in line:
            if PKG in line:
                return True
    return False


def check_alive(where):
    if not alive():
        die("the app is not running after " + where)
    if not foreground():
        die("the app is not on screen after " + where + " (something else is in front)")


def find_all(xml, needles, skip_input=False):
    """Every node whose text contains a needle, with its centre. The search field holds the query, so
    the first match is usually the field; callers that want a card want the lowest one on screen."""
    if isinstance(needles, str):
        needles = [needles]
    out = []
    for m in re.finditer(r"<node[^>]*>", xml):
        tag = m.group(0)
        if not any(n in tag for n in needles):
            continue
        if skip_input and 'EditText' in tag:
            continue
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        if x2 > x1 and y2 > y1:
            out.append(((x1 + x2) // 2, (y1 + y2) // 2))
    return out


def find(xml, needles, skip_input=False):
    """Centre of the first node whose text or content-desc contains any needle.

    skip_input exists because the search box holds the query: after a search, the first node that
    mentions "Panadol Extra" is the field itself, and tapping it puts the cursor back in the box
    instead of opening the card (twice now).
    """
    if isinstance(needles, str):
        needles = [needles]
    for m in re.finditer(r"<node[^>]*>", xml):
        tag = m.group(0)
        if not any(n in tag for n in needles):
            continue
        if skip_input and 'EditText' in tag:
            continue
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if b:
            x1, y1, x2, y2 = map(int, b.groups())
            if x2 > x1 and y2 > y1:
                return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def tap(needles, what, tries=10):
    for _ in range(tries):
        xy = find(ui(), needles)
        if xy:
            adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
            time.sleep(1.5)
            return True
        time.sleep(1)
    WARN.append("no control matching %r for %s" % (needles, what))
    print("  WARN: no control matching %r for %s" % (needles, what))
    return False


def step(name, needles, wait=4):
    """Tap into a screen, photograph it, and keep the app alive."""
    if not tap(needles, name):
        shot("missing-" + name)
        return False
    time.sleep(wait)
    check_alive(name)
    shot(name)
    return True


def back():
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(2)



def type_query(text):
    """Put a query in the home field, clearing whatever is there first."""
    field = find(ui(), ['resource-id="home-search-field"'])
    if field:
        adb("shell", "input", "tap", str(field[0]), str(field[1]))
        time.sleep(1.5)
    clear = find(ui(), ['resource-id="home-search-clear"'])
    if clear:
        adb("shell", "input", "tap", str(clear[0]), str(clear[1]))
        time.sleep(1.5)
    adb("shell", "input", "text", text)
    time.sleep(6)


INPUT_NODE = re.compile(r'<node[^>]*class="android\.widget\.EditText"[^>]*>')


def input_node(xml):
    """The screen's own text field, as (x, y, focused, tag) taken from the UI tree.

    Neither tool screen gives the field a testTag, and DdSearchField draws its placeholder as a
    separate Text node, so matching the placeholder finds a label rather than the field. Compose
    reports an editable BasicTextField to uiautomator as class EditText, which is a handle that does
    not move when the language, the theme or the placeholder changes.
    """
    for m in INPUT_NODE.finditer(xml):
        tag = m.group(0)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        if x2 > x1 and y2 > y1:
            return ((x1 + x2) // 2, (y1 + y2) // 2, 'focused="true"' in tag, tag)
    return None


def field_text(tag):
    m = re.search(r'\btext="([^"]*)"', tag)
    return m.group(1) if m else ""


def keyboard_shown():
    return "mInputShown=true" in adb("shell", "dumpsys", "input_method")


def hide_keyboard():
    """Dismiss the soft keyboard before a frame is taken, so the rows under the field are in it.

    BACK is only sent while the IME reports itself shown: sent blind it would leave the screen and
    the walk would photograph whatever is behind it.
    """
    if keyboard_shown():
        adb("shell", "input", "keyevent", "4")
        time.sleep(1.5)


def type_into(text, expect=None):
    """Type into the search field that is on screen, and refuse to report success unless it landed.

    The first version tapped the placeholder label and typed straight away. On the Arabic pass that
    left an empty field, and the frame it saved showed a real screen with nothing typed, which reads
    as an app with no results rather than as a harness step that never ran (14 Dec 2026).

    Now: find the EditText node, tap it, wait until the tree says it has focus, type, read the field
    back, and return False if it is still empty or does not hold the text that was asked for. A raw
    space has to be percent-encoded: `input text` stops at it and types nothing after.
    """
    hit = input_node(ui())
    if not hit:
        return False
    x, y, focused, tag = hit
    if not focused:
        adb("shell", "input", "tap", str(x), str(y))
        for _ in range(12):
            time.sleep(0.5)
            again = input_node(ui())
            if again and again[2]:
                focused = True
                break
    if not focused:
        return False
    adb("shell", "input", "text", text.replace(" ", "%s"))
    time.sleep(4)
    after = input_node(ui())
    got = field_text(after[3]) if after else ""
    if not got:
        return False
    if expect and expect.lower() not in got.lower():
        return False
    hide_keyboard()
    time.sleep(2)
    return True


def restart():
    adb("shell", "am", "force-stop", PKG)
    time.sleep(2)
    adb("shell", "am", "start", "-n", PKG + "/com.younes.ypharma.MainActivity")
    time.sleep(14)


def force_language(arabic: bool):
    """Put the app in the language this pass is about, by editing the one setting that decides it.

    The walk switches the app to Arabic near its end and leaves it there, so the first run of this
    section photographed Arabic in both passes and English in neither. Tapping the header button only
    works from the home screen, and the walk ends on a tool screen, so this edits "yp_language" in
    place instead: the rest of yp_settings is read and written back untouched, because wiping the file
    would also drop the theme and the guest session the frames depend on.
    """
    want = "arabic" if arabic else "english"
    path = "shared_prefs/yp_settings.xml"
    current = adb("shell", "run-as", PKG, "cat", path)
    if 'name="yp_language"' in current:
        updated = re.sub(r'(<string name="yp_language">)[^<]*(</string>)',
                         lambda m: m.group(1) + want + m.group(2), current)
    elif "</map>" in current:
        updated = current.replace("</map>", '<string name="yp_language">%s</string></map>' % want)
    else:
        updated = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>'
                   '<map><string name="yp_language">%s</string></map>' % want)
    adb("shell", "am", "force-stop", PKG)
    adb_in(updated, "shell", "run-as", PKG, "tee", path)
    got = adb("shell", "run-as", PKG, "cat", path)
    if want not in got:
        WARN.append("states: language setting did not land (%s)" % want)
    restart()


def capture_states():
    """No results, one character, an absurd name, the print junk, a double tap, back from a tool, and
    200% font scale. Each frame is named state-*, so a reviewer can find them apart from the walk."""
    print("== states")
    force_language(os.environ.get("YP_LOCALE", "").startswith("ar"))
    type_query("zzzzzz")
    shot("state-no-results")

    type_query("a")
    shot("state-one-char")

    type_query("Diorshow")
    shot("state-long-name")
    xy = find(ui(), ['resource-id="yp-result-card"'])
    if xy:
        adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
        time.sleep(7)
        check_alive("state long name detail")
        shot("state-long-name-detail")
        back()
        time.sleep(2)

    restart()
    type_query("Melanoxidil")
    shot("state-print-junk")

    # A tool screen, then the back key: where a user lands is part of the review.
    restart()
    step("state-tool-then-back", ['resource-id="yp-tool-dose"', "حساب الجرعة", "Dose", "جرعة"], wait=6)
    back()
    time.sleep(2)
    shot("state-after-back-from-tool")

    # The same tab tapped twice, which is the cheapest thing a user does that a screen may not expect.
    xy = find(ui(), ['resource-id="nav-tools"', 'resource-id="yp-tab-tools"', "أدوات", "Tools"])
    if xy:
        adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
        time.sleep(1)
        adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
        time.sleep(4)
        shot("state-double-tap-tab")
    else:
        WARN.append("states: no tools tab found for the double tap")

    # 200% font scale: the setting Android exposes to every user and the app has to survive.
    adb("shell", "settings", "put", "system", "font_scale", "2.0")
    restart()
    shot("state-font200-home")
    type_query("panadol")
    shot("state-font200-results")
    xy = find(ui(), ['resource-id="yp-result-card"'])
    if xy is None:
        # At 200% the first card can sit below the fold, so fall back to the lowest text match on
        # screen rather than skipping the state entirely (it was skipped in both passes first time).
        matches = find_all(ui(), ["Panadol", "بانادول"], skip_input=True)
        xy = max(matches, key=lambda p: p[1]) if matches else None
    if xy:
        adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
        time.sleep(9)
        check_alive("state font200 detail")
        shot("state-font200-detail")
        back()
    else:
        WARN.append("states: no product card tappable at 200% font scale")
    restart()
    xy = find(ui(), ['resource-id="nav-more"', 'resource-id="yp-tab-more"', "الإعدادات", "Settings"])
    if xy:
        adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
        time.sleep(4)
        shot("state-font200-settings")
    adb("shell", "settings", "put", "system", "font_scale", "1.0")
    restart()

    # The two name rows the walk never reached. The alternatives list and the interactions search
    # both draw a catalogue name straight out of the index, and the interactions row had no line
    # limit at all until 8ab0ebcf, so a long name wrapped until the card gave up. Both screens rest
    # on an empty state until there is a query, which is why the earlier passes never photographed a
    # row: typing is the only way in. "panadol" is the query whose rows carry the longest trade names
    # in the index; "Melanoxidil" is the one whose name still carries the extractor's "(print: ..."
    # note, which is the text cleanTradeName exists to strip.
    for label, tool_tag, field, query in [
        ("state-alt-long-name", 'resource-id="yp-tool-alternatives"',
         ['Search by drug name', 'ابحث باسم الدواء'], "panadol"),
        ("state-alt-print-junk", 'resource-id="yp-tool-alternatives"',
         ['Search by drug name', 'ابحث باسم الدواء'], "Melanoxidil"),
        ("state-interactions-long-name", 'resource-id="yp-tool-interact"',
         ['Medicine name', 'اسم الدواء'], "panadol"),
    ]:
        restart()
        if not tap([tool_tag], label, tries=6):
            shot("missing-" + label)
            continue
        time.sleep(5)
        if not type_into(query, expect=query):
            WARN.append("states: the search field never took %r for %s (no field, no focus, or the "
                        "text did not land)" % (query, label))
            shot("missing-" + label)
            continue
        shot(label)
        check_alive(label)


def main():
    # Each pass reads the app's own marks out of logcat at the end. Without this the Arabic pass
    # would also carry the English pass's lines, and "the last value" would be right only by luck.
    adb("logcat", "-c")
    # The acceptance rule for the offline claim (main, 13 Dec): a fresh install, no cached bundle, and
    # the network off. Airplane mode is the only honest way to prove a page came from the phone, so the
    # whole walk runs with it on. Anything that renders here rendered without a network.
    # Arabic on the device, not through the UI: the walk has never reached the language switch before
    # it finishes, and a locale is what a real Arabic user's phone actually has. This needs root, which
    # the google_apis image allows, and a framework restart for the locale to take.
    if os.environ.get("YP_LOCALE", "").startswith("ar"):
        # The app's language is its own setting ("yp_language" in yp_settings, values english/arabic),
        # not the device locale: an ar-EG phone still draws this app in English. Two attempts, both
        # without tapping through the UI: write the setting the way the app stores it, and if the first
        # screen still comes back English, press the header's language button as the fallback a user
        # would use. A pass that silently renders English is worse than no pass.
        print("== app language: Arabic")
        adb("shell", "am", "force-stop", PKG)
        prefs = ('<?xml version="1.0" encoding="utf-8" standalone="yes" ?>'
                 '<map><string name="yp_language">arabic</string></map>')
        adb("shell", "run-as", PKG, "mkdir", "-p", "shared_prefs")
        adb_in(prefs, "shell", "run-as", PKG, "tee", "shared_prefs/yp_settings.xml")
        got = adb("shell", "run-as", PKG, "cat", "shared_prefs/yp_settings.xml")
        print("  yp_settings now: " + " ".join(got.split())[:140])
        if "arabic" not in got:
            WARN.append("the language setting did not land on the device")

    print("== network off")
    adb("shell", "cmd", "connectivity", "airplane-mode", "enable")
    adb("shell", "svc", "wifi", "disable")
    adb("shell", "svc", "data", "disable")
    time.sleep(3)
    print("  airplane mode: " + ("on" if "1" in adb("shell", "settings", "get", "global", "airplane_mode_on") else "NOT ON"))

    def is_arabic(xml):
        return any("\u0600" <= ch <= "\u06FF" for ch in xml)

    print("== launch")
    # -W makes the platform report its own launch numbers: WaitTime is until the activity is
    # visible, TotalTime is until it has drawn its first frame. Both are milliseconds.
    launch = adb("shell", "am", "start", "-W", "-n", PKG + "/com.younes.ypharma.MainActivity")
    with open(os.path.join(OUT, "launch-am-start-W.txt"), "w") as f:
        f.write(launch)
    print("  " + " ".join(l for l in launch.splitlines() if "Time:" in l or "Status:" in l))
    time.sleep(9)
    check_alive("launch")
    xml = shot("launch")
    if os.environ.get("YP_LOCALE", "").startswith("ar") and not is_arabic(xml):
        print("  still English; pressing the header language button")
        tap(["ع"], "the language button")
        time.sleep(4)
        xml = shot("launch-ar-fallback")
        if not is_arabic(xml):
            die("the Arabic pass rendered an English screen even after the language button")

    # The first run lands on splash then login. Guest browsing is a real path through the app, and it
    # is the only one available here: no account belongs on a runner.
    if find(xml, ["ضيف", "Guest", "guest", "زائر"]):
        print("== continue as guest")
        tap(["ضيف", "Guest", "guest", "زائر"], "guest entry")
        time.sleep(6)
        check_alive("guest entry")
        shot("home")

    print("== search")
    if tap(["Trade name", "Medicine name", "ابحث", "Search", "بحث"], "the search field"):
        adb("shell", "input", "text", "panadol")
        time.sleep(6)
        check_alive("typing a query")
        xml = shot("search-results")
        if "panadol" not in xml.lower() and "panadol" not in ui().lower():
            WARN.append("the results screen does not mention the query; it may be the empty or error state")
        else:
            # The first node that mentions the query is the input field itself, so tapping "panadol"
            # only put the cursor back in the box (run 49160005077). The suggestion rows are the
            # thing to open, and they carry the full trade name.
            print("== open a suggestion")
            opened = False
            for label in ("Panadol Extra", "Panadol Migraine", "Panadol"):
                xy = find(ui(), [label])
                if xy:
                    adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
                    opened = True
                    break
            if opened:
                time.sleep(6)
                check_alive("opening a suggestion")
                shot("results")
                # A suggestion opens the result list, not the product: the card is one more tap. The
                # acceptance rule wants a rendered product page, so the walk takes that tap.
                # No BACK here: with the keyboard already gone, BACK leaves the app, and run
                # 49172859976 spent five steps photographing the launcher. uiautomator still reports a
                # card the keyboard overlaps, so the tap does not need the keyboard dismissed.
                # The card is the lowest match on screen: the field and the header are above it.
                # By identity, not by words: the card carries yp-result-card as a resource-id in a
                # debug build (testTagsAsResourceId), so no rule about node order can pick the field.
                matches = find_all(ui(), ['resource-id="yp-result-card"'])
                xy = matches[0] if matches else None
                if xy is None:
                    WARN.append("no node carried yp-result-card; falling back to the lowest text match")
                    matches = find_all(ui(), ["Panadol Extra", "Panadol"], skip_input=True)
                    xy = max(matches, key=lambda p: p[1]) if matches else None
                if xy:
                    adb("shell", "input", "tap", str(xy[0]), str(xy[1]))
                    time.sleep(7)
                    check_alive("opening a product page")
                detail_xml = shot("detail")
                # The page must be the product, not an apology. This is the assertion the offline
                # claim stands on.
                if "Unable to load" in detail_xml or "connection failed" in detail_xml.lower():
                    die("the product page asked the network with airplane mode on")
                if "panadol" not in detail_xml.lower():
                    WARN.append("the detail page does not mention the product name")
                back()
                time.sleep(2)
                shot("back-from-detail")
            else:
                WARN.append("no suggestion row could be tapped")
            # Back from the product page lands on the result list, which carries no tool cards, so
            # every run photographed four "missing-" steps. The bottom bar on home is not the tagged
            # YpBottomNav (the UI tree has no yp-tab-* ids on it), so the walk goes home the way a user
            # does: press back until the home screen is in front, recognised by its tool cards.
            # Back from the product page returns to the result list, and back again returns to a home
            # screen still showing that query's results - the tool cards are not there until the query
            # is gone. Pressing back further leaves the app (run 49202814224 photographed the launcher).
            # A fresh start is the only deterministic way to the tool grid, and it costs one launch.
            adb("shell", "am", "force-stop", PKG)
            time.sleep(2)
            adb("shell", "am", "start", "-n", PKG + "/com.younes.ypharma.MainActivity")
            time.sleep(14)
            check_alive("restart for the tool screens")
            if not find(ui(), ['resource-id="yp-tool-dose"']):
                WARN.append("the tool cards are not on the home screen after the restart")

    print("== tools")
    for name, needles in (
        ("dose-calculator", ['resource-id="yp-tool-dose"', "حساب الجرعة", "Dose", "جرعة"]),
        ("interactions", ['resource-id="yp-tool-interact"', "التداخلات", "Interact", "تداخل"]),
        ("alternatives", ['resource-id="yp-tool-alternatives"', "البدائل", "Alternativ", "بديل"]),
    ):
        step(name, needles, wait=6)
        back()

    print("== settings")
    # The home bar is HomeBottomNav, whose ids are nav-<route>, and the Settings route is "more" - the
    # needle said yp-tab-settings and matched nothing. Its label was not a usable fallback either: the
    # text node sat outside the bar's clip with bounds [0,0][0,0], which find() skips by design (run
    # 49210006941 photographed the home screen nine times as 10-missing-settings). Both bars now name
    # their tappable node, so the words work too; the ids are here so the tap does not depend on them.
    step("settings", ['resource-id="nav-more"', 'resource-id="yp-tab-more"', "Settings", "الإعدادات", "إعدادات"], wait=4)

    # The app carries its own language switch (the glyph in the header), so the Arabic pass does not
    # need the device locale changed and a reboot: one tap, and the same screens are re-walked right
    # to left. The owner's rule is that Arabic mode is Arabic only, so this also proves the switch
    # leaves no mixed-language screen behind.
    print("== arabic pass")
    back()
    if tap(["ع", "AR", "العربية"], "the language button"):
        time.sleep(3)
        shot("home-ar")
        step("dose-calculator-ar", ['resource-id="yp-tool-dose"', "حساب", "Dose", "جرعة"], wait=5)
        back()
        step("interactions-ar", ['resource-id="yp-tool-interact"', "التداخل", "Interact", "تداخل"], wait=5)
        back()
        step("alternatives-ar", ['resource-id="yp-tool-alternatives"', "البدائل", "Alternativ", "بديل"], wait=5)

    # The states the main walk never reaches. A frame here is evidence for the review, not a gate:
    # a step that cannot find its control is a WARN, and nothing in this section can fail the job.
    try:
        capture_states()
    except Exception as e:
        WARN.append("states: %r" % (e,))

    print("== the app's own marks")
    marks = adb("logcat", "-d", "-s", "YpPerf:I")
    with open(os.path.join(OUT, "perf-marks.txt"), "w") as f:
        f.write(marks)
    print(marks.strip() or "  no YpPerf lines")
    # The three intervals the owner judges the app by, taken at the tap: the app logs a pair's
    # duration as "span <name> <ms>ms". The last value for a name is the one to quote; earlier ones
    # are the same interval earlier in the same walk.
    # Every span the app logged, in the order it logged them, plus the counts that go with them. The
    # three headline intervals are marked so a reader can find them without reading the whole list.
    headline = ("type-to-first-row", "suggestion-to-results", "result-to-detail")
    for name, ms in re.findall(r"span (\S+) ([0-9.]+)ms", marks):
        print("  PERF%s %s = %s ms" % (" *" if name in headline else "", name, ms))
    for name, n in re.findall(r"value (\S+) (\d+)", marks):
        print("  PERF  %s = %s" % (name, n))
    if not re.search(r"span ", marks):
        print("  no span logged")

    print("== crash buffer")
    crash = adb("logcat", "-d", "-b", "crash", "-t", "400")
    with open(os.path.join(OUT, "logcat-crash.txt"), "w") as f:
        f.write(crash)
    if PKG in crash:
        die("the crash buffer holds an entry for " + PKG + "; see logcat-crash.txt")

    print("OK: %d states photographed" % N[0])
    if WARN:
        print("WARNINGS (%d):" % len(WARN))
        for w in WARN:
            print("  - " + w)


if __name__ == "__main__":
    main()

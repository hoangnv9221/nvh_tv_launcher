"""The top-right bar is Network, Settings and (on TVs that have it) Signal, with the Settings dropdown's rows.

The bar used to be Inputs, Wi-Fi, Settings and the "Theme and wallpaper" (look) button. This fork keeps
two buttons, Network and Settings, plus Signal where the TV has it; the Inputs pill is hidden by default
(its list is a row in the Settings dropdown) and the look button is gone. Settings opens a dropdown whose
last row is System settings, so the TV's own settings page is one press away after the launcher's rows.

Each hop gets its own assertion, as in test_icon_only_inputs.py:
- both activity_main.xml files (res/layout and res/layout-iw, the Hebrew one) hold btnWifi, btnSettings and
  btnSignal, and no btnLook;
- config.xml turns show_inputs_pill off;
- MainActivity's showGearMenu() adds its rows in the order Holiday theme, Wallpaper, Inputs, Launcher
  settings, System settings;
- the popup layouts that hold those rows (popup_inputs.xml, popup_cards.xml) give @+id/rows to a MenuRows;
- the system_settings string is defined in values/ and values-vi/.

Run from the repository root: python3 -m unittest tests.test_top_bar_buttons -v
"""
from pathlib import Path
import re
import unittest


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "launcher" / "app" / "src" / "main" / "res"
JAVA = ROOT / "launcher" / "app" / "src" / "main" / "java" / "com" / "gathin" / "tvhome"


def read(path):
    """Text of a repo file, or empty if it does not exist yet (each test then fails with its own message)."""
    return path.read_text(encoding="utf-8") if path.is_file() else ""


LAYOUTS = {
    "layout": read(RES / "layout" / "activity_main.xml"),
    "layout-iw": read(RES / "layout-iw" / "activity_main.xml"),
}
CONFIG_XML = read(RES / "values" / "config.xml")
MAIN = read(JAVA / "MainActivity.java")
POPUPS = {
    "popup_inputs.xml": read(RES / "layout" / "popup_inputs.xml"),
    "popup_cards.xml": read(RES / "layout" / "popup_cards.xml"),
}
STRINGS = {
    "values": read(RES / "values" / "nvh.xml"),
    "values-vi": read(RES / "values-vi" / "nvh.xml"),
}


def gear_menu_body(text):
    """The text of MainActivity.showGearMenu(), whatever its parameters, braces matched; "" if the method is not there."""
    start = re.search(r"void\s+showGearMenu\s*\([^)]*\)\s*\{", text)
    if not start:
        return ""
    depth = 0
    for index in range(start.end() - 1, len(text)):
        if text[index] == "{":
            depth += 1
        elif text[index] == "}":
            depth -= 1
            if depth == 0:
                return text[start.end():index]
    return ""


def gear_menu_string_ids(body):
    """The R.string ids passed as the title of each addSettingsMenuRow(rows, popup, title, ...) call, in order."""
    return re.findall(r"addSettingsMenuRow\s*\(\s*rows\s*,\s*popup\s*,\s*R\.string\.(\w+)", body)


def element_with_id(xml, view_id):
    """The tag name of the XML element whose attributes set android:id to view_id, or "" if none does."""
    for match in re.finditer(r"<([\w.]+)(\s[^>]*)>", xml):
        if re.search(r'android:id="@\+id/%s"' % re.escape(view_id), match.group(2)):
            return match.group(1)
    return ""


class TestTopBarButtons(unittest.TestCase):

    def test_both_layouts_have_network_settings_and_signal_buttons(self):
        for folder, layout in LAYOUTS.items():
            for view_id in ("btnWifi", "btnSettings", "btnSignal"):
                with self.subTest(layout=folder, view=view_id):
                    self.assertIn(f'android:id="@+id/{view_id}"', layout,
                                  f"{folder}/activity_main.xml must define {view_id}")

    def test_no_layout_still_has_the_look_button(self):
        for folder, layout in LAYOUTS.items():
            with self.subTest(layout=folder):
                self.assertNotIn("btnLook", layout, f"{folder}/activity_main.xml must not define btnLook")
                self.assertNotIn("@string/look", layout, f"{folder}/activity_main.xml must not use @string/look")

    def test_config_hides_the_inputs_pill(self):
        self.assertRegex(CONFIG_XML, r'<bool name="show_inputs_pill">\s*false\s*</bool>',
                         "config.xml must set show_inputs_pill to false")

    def test_settings_dropdown_order(self):
        body = gear_menu_body(MAIN)
        self.assertTrue(body, "MainActivity must define showGearMenu()")
        self.assertEqual(
            gear_menu_string_ids(body),
            ["holiday_label", "wallpaper_label", "inputs", "launcher_settings", "system_settings"],
            "showGearMenu() must add Holiday theme, Wallpaper, Inputs, Launcher settings, then System settings, in that order")

    def test_menu_popups_use_menu_rows_for_rows(self):
        for name, xml in POPUPS.items():
            with self.subTest(layout=name):
                self.assertTrue(xml, f"res/layout/{name} must exist")
                self.assertEqual(element_with_id(xml, "rows"), "com.gathin.tvhome.MenuRows",
                                 f"{name}: the element with @+id/rows must be com.gathin.tvhome.MenuRows")

    def test_system_settings_string_in_default_and_vietnamese(self):
        for folder, text in STRINGS.items():
            with self.subTest(folder=folder):
                self.assertRegex(text, r'<string\s+name="system_settings"[^>]*>[^<]+</string>',
                                 f"{folder}/nvh.xml must define system_settings")


if __name__ == "__main__":
    unittest.main()

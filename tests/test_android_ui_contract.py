"""Source-level regression checks. These do not replace on-device UI tests."""
import re
import unittest
from pathlib import Path
from xml.etree import ElementTree as ET

SRC = Path(__file__).resolve().parents[1] / 'android/app/src/main'
JAVA = SRC / 'java/com/securelink'


class AndroidUiContract(unittest.TestCase):
    def test_picker_does_not_hide_single_choice_list_with_message_panel(self):
        activity = (JAVA / 'ui/MainActivity.kt').read_text()
        dialog = activity.split('val names = browsers.map', 1)[1].split('// Testador manual', 1)[0]
        self.assertIn('.setSingleChoiceItems(names, checkedItem)', dialog)
        self.assertNotIn('.setMessage(', dialog)
        self.assertNotIn('coerceAtLeast(0)', dialog)

    def test_alert_payload_has_no_fixed_language(self):
        for file in ('MainActivity.kt', 'LinkInterceptorActivity.kt'):
            self.assertNotIn('it.messagePt', (JAVA / 'ui' / file).read_text(), file)

    def test_each_android_engine_reason_has_translations(self):
        engine = (JAVA / 'core/KotlinUrlAnalyzer.kt').read_text()
        codes = set(re.findall(r'Reason\(\s*"([a-z_0-9]+)"', engine))
        self.assertIn('typosquatting', codes)
        for folder in ('values', 'values-pt-rBR'):
            root = ET.parse(SRC / 'res' / folder / 'strings.xml').getroot()
            missing = {'reason_' + c for c in codes} - {node.attrib['name'] for node in root}
            self.assertFalse(missing, f'{folder}: {sorted(missing)}')

    def test_alert_buttons_have_distinct_theme_colors(self):
        ns = '{http://schemas.android.com/apk/res/android}'
        app = '{http://schemas.android.com/apk/res-auto}'
        root = ET.parse(SRC / 'res/layout/activity_verdict.xml').getroot()
        attrs = {node.get(ns + 'id'): node.attrib for node in root.iter()}
        for ident, token in (('btnOpenOfficial', 'success'), ('btnOpenAnyway', 'caution_action'),
                             ('btnCancel', 'calm_action')):
            self.assertEqual(attrs['@+id/' + ident].get(app + 'backgroundTint'), '@color/' + token)


if __name__ == '__main__':
    unittest.main()

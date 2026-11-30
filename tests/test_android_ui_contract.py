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

    def test_domain_suggestion_shares_only_host_and_stays_opt_in(self):
        activity = (JAVA / 'ui/MainActivity.kt').read_text()
        self.assertIn('DomainSuggestion.host(BrowserHelper.normalizeUrl(url))', activity)
        self.assertIn('Intent.ACTION_SEND', activity)
        self.assertIn('Intent.createChooser(share', activity)
        self.assertIn('putExtra(Intent.EXTRA_TEXT, host)', activity)
        self.assertNotIn('putExtra(Intent.EXTRA_TEXT, url)', activity)
        suggestion = (JAVA / 'core/DomainSuggestion.kt').read_text()
        for reserved in ('example', 'invalid', 'test', 'onion', 'xn--'):
            self.assertIn(reserved, suggestion)
        self.assertIn('parseServerAuthority()', suggestion)
        self.assertIn('rawUserInfo != null', suggestion)
        for folder in ('values', 'values-pt-rBR'):
            root = ET.parse(SRC / 'res' / folder / 'strings.xml').getroot()
            names = {node.attrib['name'] for node in root}
            self.assertTrue({'suggest_domain', 'suggest_domain_preview', 'suggest_domain_share'} <= names, folder)
        layout = (SRC / 'res/layout/activity_main.xml').read_text()
        self.assertIn('@+id/btnSuggestDomain', layout)
        self.assertIn('android:visibility="gone"', layout)


if __name__ == '__main__':
    unittest.main()

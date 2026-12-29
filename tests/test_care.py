import unittest
from pathlib import Path
SRC = Path(__file__).resolve().parents[1]/'android/app/src/main'
class Care(unittest.TestCase):
    def test_consent_and_local_share(self):
        main = (SRC/'java/com/securelink/ui/MainActivity.kt').read_text()
        self.assertIn('AlertSettings.setEnabled(this, false)', main)
        self.assertIn('ACTION_NOTIFICATION_LISTENER_SETTINGS', main)
        self.assertIn('testLink(text, false)',main)
        self.assertNotIn('scheduleBlocklistUpdate()', (SRC/'java/com/securelink/SecureLinkApplication.kt').read_text())
        self.assertNotIn('coerceToText',main)
    def test_display_is_not_an_untrusted_url(self):
        verdict = (SRC/'java/com/securelink/ui/VerdictActivity.kt').read_text()
        self.assertNotIn('tvUrl.text = originalUrl',verdict)
        self.assertIn('displayUrl(originalUrl)',verdict)
        self.assertIn('openInTargetBrowser(applicationContext, originalUrl)',verdict)

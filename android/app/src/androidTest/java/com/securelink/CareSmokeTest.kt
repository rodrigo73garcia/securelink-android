package com.securelink

import android.content.Intent
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.securelink.ui.MainActivity
import com.securelink.alerts.AlertSettings
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CareSmokeTest {
    @Test fun numberChangeWarningAndHelpWithoutBrowser() {
        val app = ApplicationProvider.getApplicationContext<android.content.Context>()
        val intent = Intent(app, MainActivity::class.java).setAction(Intent.ACTION_SEND)
            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Mãe, troquei de número. Faz um Pix para mim?")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(intent).use { activity ->
            var warned = false
            for (attempt in 1..100) {
                activity.onActivity {
                    warned = it.findViewById<TextView>(R.id.tvTestResult).text.contains(it.getString(R.string.care_number))
                }
                if (warned) break
                Thread.sleep(100)
            }
            assertTrue(warned)
            activity.onActivity {
                assertFalse(AlertSettings.enabled(it))
                it.findViewById<android.view.View>(R.id.careHelp).performClick()
                val panel = it.findViewById<TextView>(R.id.careSteps)
                assertEquals(android.view.View.VISIBLE, panel.visibility)
                assertEquals(it.getString(R.string.care_steps), panel.text.toString())
            }
        }
    }

    @Test fun sharedTextIsCheckedWithoutGrantingNotificationAccess() {
        val app = ApplicationProvider.getApplicationContext<android.content.Context>()
        val share = Intent(app, MainActivity::class.java).setAction(Intent.ACTION_SEND)
            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Bom dia" + "\u200B".repeat(100))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(share).use { activity ->
            var report = ""
            for (attempt in 1..100) {
                activity.onActivity { report = it.findViewById<TextView>(R.id.tvTestResult).text.toString() }
                if ("100" in report) break
                Thread.sleep(100)
            }
            assertTrue(report, "100" in report)
            activity.onActivity {
                assertFalse(AlertSettings.enabled(it))
                it.findViewById<android.view.View>(R.id.btnClear).performClick()
                assertTrue(it.findViewById<TextView>(R.id.tvTestResult).text.isEmpty())
                assertTrue(it.findViewById<TextView>(R.id.etTestUrl).text.isEmpty())
            }
        }
    }
}

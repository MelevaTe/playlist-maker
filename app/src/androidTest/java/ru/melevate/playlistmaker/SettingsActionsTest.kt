package ru.melevate.playlistmaker

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.melevate.playlistmaker.ui.SettingsScreen

@RunWith(AndroidJUnit4::class)
class SettingsActionsTest {
    @get:Rule val rule = createComposeRule()

    @Test fun settingsLaunchExpectedExternalActionsWithResourceValues() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sent = mutableListOf<Intent>()
        val recorder = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) {
                sent += intent
            }
        }
        rule.setContent {
            CompositionLocalProvider(LocalContext provides recorder) {
                SettingsScreen(dark = false, onThemeChange = {})
            }
        }
        rule.onNodeWithText(context.getString(R.string.share_app)).performClick()
        rule.onNodeWithText(context.getString(R.string.contact_developers)).performClick()
        rule.onNodeWithText(context.getString(R.string.user_agreement)).performClick()

        rule.runOnIdle {
            val (chooser, mail, agreement) = sent
            assertEquals(Intent.ACTION_CHOOSER, chooser.action)
            assertEquals(context.getString(R.string.share_title), chooser.getCharSequenceExtra(Intent.EXTRA_TITLE))
            @Suppress("DEPRECATION")
            val share = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
            assertEquals(Intent.ACTION_SEND, share.action)
            assertEquals("text/plain", share.type)
            assertEquals(context.getString(R.string.share_text), share.getStringExtra(Intent.EXTRA_TEXT))

            assertEquals(Intent.ACTION_SENDTO, mail.action)
            assertEquals("mailto", mail.data?.scheme)
            assertEquals(context.getString(R.string.support_email), mail.data?.schemeSpecificPart)
            assertArrayEquals(arrayOf(context.getString(R.string.support_email)), mail.getStringArrayExtra(Intent.EXTRA_EMAIL))
            assertEquals(context.getString(R.string.email_subject), mail.getStringExtra(Intent.EXTRA_SUBJECT))
            assertEquals(context.getString(R.string.email_body), mail.getStringExtra(Intent.EXTRA_TEXT))

            assertEquals(Intent.ACTION_VIEW, agreement.action)
            assertEquals(context.getString(R.string.agreement_url), agreement.dataString)
        }
    }
}

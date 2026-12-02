package ru.melevate.playlistmaker.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.melevate.playlistmaker.R

@Composable
internal fun SettingsScreen(dark: Boolean, onThemeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.share_text)
    val shareTitle = stringResource(R.string.share_title)
    val email = stringResource(R.string.support_email)
    val subject = stringResource(R.string.email_subject)
    val message = stringResource(R.string.email_body)
    val agreement = stringResource(R.string.agreement_url)
    fun launch(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(context, R.string.no_intent_handler, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(dark, role = Role.Switch, onValueChange = onThemeChange)
                .heightIn(min = 61.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.dark_theme), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = dark, onCheckedChange = null)
        }
        SettingsRow(R.string.share_app, R.drawable.figma_share) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
            launch(Intent.createChooser(send, shareTitle))
        }
        SettingsRow(R.string.contact_developers, R.drawable.figma_support) {
            launch(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null))
                .putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                .putExtra(Intent.EXTRA_SUBJECT, subject)
                .putExtra(Intent.EXTRA_TEXT, message))
        }
        SettingsRow(R.string.user_agreement, R.drawable.figma_chevron) {
            launch(Intent(Intent.ACTION_VIEW, Uri.parse(agreement)))
        }
    }
}

@Composable
private fun SettingsRow(label: Int, icon: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 61.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FrameIcon(icon)
    }
}

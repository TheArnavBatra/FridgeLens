package com.cs407.fridgelens.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.auth.Account
import com.cs407.fridgelens.data.settings.Appearance
import com.cs407.fridgelens.data.settings.ReminderSettings
import com.cs407.fridgelens.notifications.ExpiryNotifier
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PillChip
import com.cs407.fridgelens.ui.components.RunwaySwitch
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.WarnText

/**
 * Reminder settings (AC-20), light or dark appearance, and the signed-in account. Signing out sends
 * FridgeLensApp back to the Welcome screen; this account's data stays on the
 * phone for when it signs back in.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineMedium,
            color = InkDeep
        )
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RemindersSection(
                    settings = reminders,
                    onEnabledChange = viewModel::setRemindersEnabled,
                    onDaysChange = viewModel::setDaysAhead
                )
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppearanceSection(selected = appearance, onSelect = viewModel::setAppearance)
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AccountSection(account = account, onSignOut = viewModel::signOut)
            }
        }
    }
}

@Composable
private fun RemindersSection(
    settings: ReminderSettings,
    onEnabledChange: (Boolean) -> Unit,
    onDaysChange: (Int) -> Unit
) {
    val context = LocalContext.current
    var canNotify by remember { mutableStateOf(ExpiryNotifier.canNotify(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        canNotify = granted
        if (granted) onEnabledChange(true)
    }
    val needsPermission = !canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun toggle(on: Boolean) {
        // Android 13+ asks the user once before any notification can show.
        if (on && needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onEnabledChange(on)
        }
    }

    Text(stringResource(R.string.settings_reminders_title), style = MaterialTheme.typography.titleLarge)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = settings.enabled, role = Role.Switch, onValueChange = ::toggle),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_reminders_switch), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.settings_reminders_switch_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // The whole row handles the tap, so the switch itself takes no click.
        RunwaySwitch(checked = settings.enabled, onCheckedChange = null)
    }

    if (settings.enabled && needsPermission) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_reminders_blocked),
                style = MaterialTheme.typography.bodyMedium,
                color = WarnText,
                modifier = Modifier.weight(1f)
            )
            LinkButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Text(stringResource(R.string.settings_reminders_allow))
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.settings_reminders_days_title),
        style = MaterialTheme.typography.titleSmall,
        color = if (settings.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReminderSettings.DAYS_AHEAD_CHOICES.forEach { days ->
            PillChip(
                selected = settings.daysAhead == days,
                onClick = { onDaysChange(days) },
                enabled = settings.enabled,
                label = pluralStringResource(R.plurals.settings_reminders_days, days, days)
            )
        }
    }
}

/** Follow the phone, or always light or dark. The app changes as soon as one is tapped. */
@Composable
private fun AppearanceSection(selected: Appearance, onSelect: (Appearance) -> Unit) {
    Text(stringResource(R.string.settings_appearance_title), style = MaterialTheme.typography.titleLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Appearance.entries.forEach { choice ->
            PillChip(
                selected = choice == selected,
                onClick = { onSelect(choice) },
                label = stringResource(
                    when (choice) {
                        Appearance.System -> R.string.settings_appearance_system
                        Appearance.Light -> R.string.settings_appearance_light
                        Appearance.Dark -> R.string.settings_appearance_dark
                    }
                )
            )
        }
    }
}

@Composable
private fun AccountSection(account: Account?, onSignOut: () -> Unit) {
    Text(stringResource(R.string.settings_account_title), style = MaterialTheme.typography.titleLarge)
    account?.name?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    account?.email?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    GhostButton(
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.settings_sign_out))
    }
}

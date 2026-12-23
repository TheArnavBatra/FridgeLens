package com.cs407.fridgelens

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.lifecycleScope
import com.cs407.fridgelens.data.settings.Appearance
import com.cs407.fridgelens.data.settings.AppearanceStore
import com.cs407.fridgelens.notifications.ExpiryReminders
import com.cs407.fridgelens.notifications.ReminderTarget
import com.cs407.fridgelens.notifications.reminderTarget
import com.cs407.fridgelens.ui.theme.AppPalette
import com.cs407.fridgelens.ui.theme.Backdrop
import com.cs407.fridgelens.ui.theme.FridgeLensTheme
import kotlinx.coroutines.launch

/** The app's only activity. Compose draws everything; the daily reminder check is scheduled on start. */
class MainActivity : ComponentActivity() {
    /** Set when the app is opened from a reminder, until the UI has navigated there. */
    private var reminderTarget by mutableStateOf<ReminderTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light or dark before the first frame, then again whenever the choice in Settings changes.
        // A change to the phone's own dark setting restarts the activity, which lands here again.
        val appearance = AppearanceStore.get(this).appearance
        applyAppearance(appearance.value)
        lifecycleScope.launch { appearance.collect(::applyAppearance) }
        ExpiryReminders.schedule(this)
        // A recreated activity (rotation) sees the same launch intent again; it was handled already.
        if (savedInstanceState == null) reminderTarget = intent.reminderTarget()
        setContent {
            FridgeLensTheme {
                FridgeLensApp(
                    reminderTarget = reminderTarget,
                    onReminderTargetHandled = { reminderTarget = null }
                )
            }
        }
    }

    /** Switches the palette, the system bar icons and the window behind the UI to light or dark. */
    private fun applyAppearance(appearance: Appearance) {
        val systemIsDark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = appearance.isDark(systemIsDark)
        AppPalette.isDark = dark
        val bars = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        window.setBackgroundDrawable(ColorDrawable(Backdrop.toArgb()))
    }

    /** A reminder tapped while the app is already open or in the background. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.reminderTarget()?.let { reminderTarget = it }
    }
}

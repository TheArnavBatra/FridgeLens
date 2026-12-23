package com.cs407.fridgelens.ui.screens.fridge

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.cs407.fridgelens.R
import com.cs407.fridgelens.ui.components.Dot
import com.cs407.fridgelens.ui.components.Well
import com.cs407.fridgelens.ui.theme.Attention
import com.cs407.fridgelens.ui.theme.AttentionTint

/** Tells the user that changes made while offline are saved here and will upload later. */
@Composable
fun OfflineSyncBanner(count: Int, modifier: Modifier = Modifier) {
    // Waiting, not broken: a quiet amber note rather than an alarm.
    Well(
        background = AttentionTint,
        padding = 14.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(Attention, size = 10.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = pluralStringResource(R.plurals.sync_offline_waiting, count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

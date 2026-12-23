package com.cs407.fridgelens.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.model.DateCandidate
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.ui.theme.InkDeep
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** How item dates are written everywhere in the app, e.g. "Nov 2, 2026". */
val itemDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

/** The name of a date kind: "Best by", "Use by", "Sell by", or just "Date" when the label did not say. */
@StringRes
fun DateKind.labelRes(): Int = when (this) {
    DateKind.BEST_BY -> R.string.date_kind_best_by
    DateKind.USE_BY -> R.string.date_kind_use_by
    DateKind.SELL_BY -> R.string.date_kind_sell_by
    DateKind.UNKNOWN -> R.string.date_kind_unknown
}

/** "Best by · Nov 2, 2026": the date with what it means in front. */
@Composable
fun dateWithKind(date: LocalDate, kind: DateKind): String = stringResource(
    R.string.scan_date_candidate,
    stringResource(kind.labelRes()),
    date.format(itemDateFormatter)
)

/**
 * A date the scanner found on the label, with the text it was read from so the
 * user can check it. Tappable when [onClick] is given.
 */
@Composable
fun DateCandidateCard(
    candidate: DateCandidate,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    GlassCard(modifier = modifier.fillMaxWidth(), onClick = onClick, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateWithKind(candidate.date, candidate.kind),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDeep
                )
                Text(
                    text = stringResource(R.string.scan_date_source, candidate.rawText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onClick != null) {
                Icon(
                    imageVector = RunwayIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

package com.cs407.fridgelens.ui.screens.conflict

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.Well
import com.cs407.fridgelens.ui.components.dateWithKind
import java.time.LocalDate

/**
 * Shows the conflict dialog over whatever screen is open, when two phones saved different
 * versions of one item. Lives at the app shell, not on one tab, so it appears wherever the user is.
 */
@Composable
fun ItemConflictHost(
    modifier: Modifier = Modifier,
    viewModel: ItemConflictViewModel = viewModel(factory = ItemConflictViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    state?.let {
        ItemConflictDialog(
            state = it,
            onKeepMine = viewModel::keepMine,
            onKeepTheirs = viewModel::keepTheirs,
            onDecideLater = viewModel::decideLater,
            modifier = modifier
        )
    }
}

/** Both versions of the item, one under the other, with the choice to keep either one (AC-43). */
@Composable
fun ItemConflictDialog(
    state: ItemConflictUiState,
    onKeepMine: () -> Unit,
    onKeepTheirs: () -> Unit,
    onDecideLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mine = state.case.local
    val theirs = state.case.remote
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDecideLater,
        title = { Text(stringResource(R.string.conflict_title, mine.name)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.conflict_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                VersionPanel(stringResource(R.string.conflict_mine_heading), mine, other = theirs)
                VersionPanel(stringResource(R.string.conflict_theirs_heading), theirs, other = mine)
                if (state.failed) {
                    Text(
                        text = stringResource(R.string.conflict_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                LinkButton(onClick = onDecideLater, enabled = !state.isWorking) {
                    Text(stringResource(R.string.conflict_decide_later))
                }
            }
        },
        confirmButton = {
            PrimaryButton(onClick = onKeepMine, enabled = !state.isWorking, small = true) {
                Text(stringResource(R.string.conflict_keep_mine))
            }
        },
        dismissButton = {
            GhostButton(onClick = onKeepTheirs, enabled = !state.isWorking, small = true) {
                Text(stringResource(R.string.conflict_keep_theirs))
            }
        }
    )
}

/** One version's fields. A field that differs from [other] is bold, so the change stands out. */
@Composable
private fun VersionPanel(heading: String, item: ItemEntity, other: ItemEntity) {
    val none = stringResource(R.string.conflict_value_none)
    Well(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
        Text(text = heading, style = MaterialTheme.typography.titleSmall)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            Field(stringResource(R.string.conflict_field_name), item.name, item.name != other.name)
            Field(
                stringResource(R.string.item_detail_date_label),
                dateWithKind(LocalDate.ofEpochDay(item.expiresOn), item.dateKind.toDateKind()),
                item.expiresOn != other.expiresOn || item.dateKind != other.dateKind
            )
            Field(
                stringResource(R.string.item_detail_location_label),
                item.location.ifBlank { none },
                item.location != other.location
            )
            Field(stringResource(R.string.conflict_field_quantity), item.quantity.toString(), item.quantity != other.quantity)
            Field(
                stringResource(R.string.conflict_field_status),
                stringResource(item.status.statusLabelRes()),
                item.status != other.status
            )
        }
    }
}

@Composable
private fun Field(label: String, value: String, differs: Boolean) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (differs) FontWeight.Bold else FontWeight.Normal
        )
    }
}

private fun String.toDateKind(): DateKind = DateKind.entries.firstOrNull { it.name == this } ?: DateKind.UNKNOWN

private fun String.statusLabelRes(): Int = when (this) {
    ItemEntity.STATUS_USED -> R.string.conflict_status_used
    ItemEntity.STATUS_DISCARDED -> R.string.conflict_status_discarded
    else -> R.string.conflict_status_active
}

package com.cs407.fridgelens.ui.screens.itemdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.model.FridgeItem
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.RowDivider
import com.cs407.fridgelens.ui.components.dateWithKind
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.WarnText
import com.cs407.fridgelens.ui.screens.fridge.ExpiryChip

/** One item with its details, and buttons to mark it used or discarded. */
@Composable
fun ItemDetailScreen(
    itemId: String,
    onClose: () -> Unit,
    onUpdated: (ItemAction) -> Unit,
    onEdit: (FridgeItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ItemDetailViewModel = viewModel(
        key = itemId,
        factory = ItemDetailViewModel.factory(itemId)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // The user's own change goes back to the Fridge to be confirmed; a roommate's just closes.
    LaunchedEffect(uiState.outcome) {
        uiState.outcome?.let(onUpdated)
    }
    LaunchedEffect(uiState.isGone) {
        if (uiState.isGone) onClose()
    }

    val item = uiState.item ?: return
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.headlineMedium,
                color = InkDeep,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            ExpiryChip(item)
        }
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailLine(R.string.item_detail_date_label, dateWithKind(item.expiresOn, item.dateKind))
                if (item.location.isNotBlank()) {
                    RowDivider()
                    DetailLine(R.string.item_detail_location_label, item.location)
                }
                RowDivider()
                DetailLine(R.string.item_quantity_label, item.quantity.toString())
                RowDivider()
                DetailLine(R.string.item_detail_added_by_label, item.addedBy)
                RowDivider()
                DetailLine(
                    R.string.item_detail_visibility_label,
                    stringResource(
                        if (item.shared) R.string.item_detail_shared else R.string.item_detail_private
                    )
                )
            }
        }

        if (uiState.updateFailed) {
            Text(
                text = stringResource(R.string.item_detail_update_error),
                style = MaterialTheme.typography.bodyMedium,
                color = WarnText
            )
        }

        // With one unit left, Mark used does the same thing.
        if (item.quantity > 1) {
            GhostButton(
                onClick = viewModel::useOne,
                enabled = !uiState.isUpdating,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.item_detail_use_one))
            }
        }
        PrimaryButton(
            onClick = viewModel::markUsed,
            enabled = !uiState.isUpdating,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.item_detail_mark_used))
        }
        GhostButton(
            onClick = viewModel::markDiscarded,
            enabled = !uiState.isUpdating,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.item_detail_mark_discarded))
        }
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            LinkButton(onClick = { onEdit(item) }, enabled = !uiState.isUpdating) {
                Text(stringResource(R.string.item_detail_edit))
            }
            LinkButton(onClick = onClose) {
                Text(stringResource(R.string.auth_back))
            }
        }
    }
}

@Composable
private fun DetailLine(label: Int, value: String) {
    Column {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = InkDeep)
    }
}

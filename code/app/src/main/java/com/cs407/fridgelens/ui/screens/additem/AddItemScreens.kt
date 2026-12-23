package com.cs407.fridgelens.ui.screens.additem

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.model.DateKind
import com.cs407.fridgelens.ui.components.DateCandidateCard
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PillChip
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.RunwaySwitch
import com.cs407.fridgelens.ui.components.itemDateFormatter
import com.cs407.fridgelens.ui.components.labelRes
import com.cs407.fridgelens.ui.components.runwayTextFieldColors
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.WarnText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val locationSuggestions = listOf(
    R.string.location_top_shelf,
    R.string.location_middle_shelf,
    R.string.location_door,
    R.string.location_crisper,
    R.string.location_freezer,
    R.string.location_pantry
)

/** Chip text for what the date means: "Not sure" rather than "Date" while the user has not said. */
@StringRes
private fun DateKind.chipLabelRes(): Int =
    if (this == DateKind.UNKNOWN) R.string.item_kind_unknown else labelRes()

/** Shown when the label had more than one date: pick the one that says when it expires. */
@Composable
fun WhichDateScreen(
    viewModel: AddItemViewModel,
    onPicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.which_date_title),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDeep
            )
            Text(
                text = stringResource(R.string.which_date_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )
        }
        items(uiState.dateCandidates) { candidate ->
            DateCandidateCard(
                candidate = candidate,
                onClick = {
                    viewModel.selectCandidate(candidate)
                    onPicked()
                }
            )
        }
        item {
            GhostButton(
                onClick = {
                    viewModel.clearDate()
                    onPicked()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.which_date_none))
            }
        }
    }
}

/** Check and fix what the scan read, then save. */
@Composable
fun ConfirmItemScreen(
    viewModel: AddItemViewModel,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    ItemFormScreen(
        title = R.string.confirm_item_title,
        body = R.string.confirm_item_body,
        viewModel = viewModel,
        onSaved = onSaved,
        onCancel = onCancel,
        modifier = modifier
    )
}

/** The same form with nothing filled in, for items that have no label to scan. */
@Composable
fun ManualEntryScreen(
    viewModel: AddItemViewModel,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    ItemFormScreen(
        title = R.string.manual_entry_title,
        body = R.string.manual_entry_body,
        viewModel = viewModel,
        onSaved = onSaved,
        onCancel = onCancel,
        modifier = modifier
    )
}

/** The same form filled in with an item that is already in the fridge. */
@Composable
fun EditItemScreen(
    viewModel: AddItemViewModel,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    ItemFormScreen(
        title = R.string.edit_item_title,
        body = R.string.edit_item_body,
        viewModel = viewModel,
        onSaved = onSaved,
        onCancel = onCancel,
        modifier = modifier
    )
}

@Composable
private fun ItemFormScreen(
    @StringRes title: Int,
    @StringRes body: Int,
    viewModel: AddItemViewModel,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) {
            onSaved()
            viewModel.onSavedHandled()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkDeep
                )
                Text(
                    text = stringResource(body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                colors = runwayTextFieldColors(),
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.item_name_label)) },
                isError = uiState.nameError,
                supportingText = if (uiState.nameError) {
                    { Text(stringResource(R.string.item_name_error)) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            DateField(
                date = uiState.expiresOn,
                isError = uiState.dateError,
                onDateChange = viewModel::onDateChange
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.item_date_kind_label),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    DateKind.entries.forEach { kind ->
                        PillChip(
                            selected = uiState.dateKind == kind,
                            onClick = { viewModel.onDateKindChange(kind) },
                            label = stringResource(kind.chipLabelRes())
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.location,
                    onValueChange = viewModel::onLocationChange,
                    colors = runwayTextFieldColors(),
                    label = { Text(stringResource(R.string.item_location_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    locationSuggestions.forEach { suggestion ->
                        val text = stringResource(suggestion)
                        PillChip(
                            selected = uiState.location == text,
                            onClick = { viewModel.onLocationChange(text) },
                            label = text
                        )
                    }
                }
            }

            QuantityRow(
                quantity = uiState.quantity,
                onChange = viewModel::onQuantityChange
            )

            // Who can see an item is chosen when it is added, so an edit leaves it alone.
            if (!uiState.isEditing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.item_shared_label),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(R.string.item_shared_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RunwaySwitch(checked = uiState.shared, onCheckedChange = viewModel::onSharedChange)
                }
            }
            }
            }
        }

        if (uiState.saveFailed) {
            Text(
                text = stringResource(R.string.item_save_error),
                style = MaterialTheme.typography.bodyMedium,
                color = WarnText,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GhostButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.item_cancel))
            }
            PrimaryButton(
                onClick = viewModel::save,
                enabled = !uiState.isSaving,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.item_save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    date: LocalDate?,
    isError: Boolean,
    onDateChange: (LocalDate) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        GhostButton(
            onClick = { showPicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = date?.format(itemDateFormatter) ?: stringResource(R.string.item_date_pick)
            )
        }
        if (isError) {
            Text(
                text = stringResource(R.string.item_date_error),
                style = MaterialTheme.typography.bodySmall,
                color = WarnText
            )
        }
    }

    if (showPicker) {
        // The picker works in UTC milliseconds, so convert both ways in UTC.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                LinkButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showPicker = false
                    }
                ) {
                    Text(stringResource(R.string.item_date_ok))
                }
            },
            dismissButton = {
                LinkButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.item_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun QuantityRow(quantity: Int, onChange: (Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.item_quantity_label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        GhostButton(
            onClick = { onChange(quantity - 1) },
            small = true,
            enabled = quantity > AddItemViewModel.MIN_QUANTITY
        ) {
            Text(stringResource(R.string.item_quantity_less))
        }
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        GhostButton(
            onClick = { onChange(quantity + 1) },
            small = true,
            enabled = quantity < AddItemViewModel.MAX_QUANTITY
        ) {
            Text(stringResource(R.string.item_quantity_more))
        }
    }
}

package com.cs407.fridgelens.ui.screens.fridge

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.model.FridgeItem
import com.cs407.fridgelens.data.model.Urgency
import com.cs407.fridgelens.notifications.ExpiryNotifier
import com.cs407.fridgelens.notifications.ExpiryReminders
import com.cs407.fridgelens.ui.components.Badge
import com.cs407.fridgelens.ui.components.BadgeTone
import com.cs407.fridgelens.ui.components.Dot
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PillChip
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.RunwayIcons
import com.cs407.fridgelens.ui.components.SegmentedControl
import com.cs407.fridgelens.ui.components.Well
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.Warn
import com.cs407.fridgelens.ui.theme.Paper
import com.cs407.fridgelens.ui.theme.OnInk
import com.cs407.fridgelens.ui.screens.itemdetail.ItemAction
import kotlinx.coroutines.launch

@Composable
fun FridgeScreen(
    itemAction: ItemAction?,
    onItemActionShown: () -> Unit,
    onScanClick: () -> Unit,
    onAddManuallyClick: () -> Unit,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FridgeViewModel = viewModel(factory = FridgeViewModel.Factory),
    syncStatus: SyncStatusViewModel = viewModel(factory = SyncStatusViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val waitingOffline by syncStatus.waitingOffline.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    // Confirm what was just done on the detail screen and leave Undo up for a while.
    LaunchedEffect(itemAction) {
        val action = itemAction ?: return@LaunchedEffect
        // Clear it first so coming back to this screen later doesn't show it again, and
        // show the message from the screen's own scope so clearing it doesn't cancel it.
        onItemActionShown()
        scope.launch {
            val message = resources.getString(
                if (action.kind == ItemAction.Kind.Used) R.string.item_marked_used
                else R.string.item_marked_discarded,
                action.itemName
            )
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = resources.getString(R.string.item_undo),
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(action.itemId)
        }
    }

    LaunchedEffect(uiState.restoreFailed) {
        if (uiState.restoreFailed) {
            viewModel.onRestoreErrorShown()
            scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.item_undo_failed)) }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.nav_fridge),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDeep,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp)
            )
            FilterRow(
                selected = uiState.filter,
                onSelect = viewModel::setFilter,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (waitingOffline > 0) {
                OfflineSyncBanner(
                    count = waitingOffline,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
                )
            }
            when {
                uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                uiState.noMatches -> NoMatchingItems(
                    filter = uiState.filter,
                    onShowAll = { viewModel.setFilter(FridgeFilter.All) }
                )
                uiState.isEmpty -> EmptyFridge(onScanClick = onScanClick, onAddManuallyClick = onAddManuallyClick)
                else -> FridgeList(uiState, onItemClick)
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomStart)
                // Leave the corner free for the add button.
                .padding(start = 16.dp, end = 88.dp, bottom = 16.dp)
        )
        FloatingActionButton(
            onClick = onAddManuallyClick,
            containerColor = InkDeep,
            contentColor = OnInk,
            shape = CircleShape,
            // Cards are the only thing that floats, so the button sits flat.
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.fridge_add_manually)
            )
        }
    }
}

@Composable
private fun FilterRow(
    selected: FridgeFilter,
    onSelect: (FridgeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedControl(modifier = modifier) {
        FridgeFilter.entries.forEach { filter ->
            PillChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = stringResource(filter.label),
                inSegmented = true
            )
        }
    }
}

@Composable
private fun FridgeList(uiState: FridgeUiState, onItemClick: (String) -> Unit) {
    LazyColumn(
        // Extra room at the bottom so the add button never covers the last item.
        contentPadding = PaddingValues(
            start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (uiState.expiringSoonCount > 0) {
            item { ExpiringSoonBanner(uiState.expiringSoonCount) }
        }
        uiState.sections.forEach { (urgency, items) ->
            item(key = "header-$urgency") {
                Text(
                    text = stringResource(urgency.label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 12.dp)
                )
            }
            items(items, key = { it.id }) { item ->
                FridgeItemRow(item, onClick = { onItemClick(item.id) })
            }
        }
    }
}

@Composable
private fun ExpiringSoonBanner(count: Int) {
    val context = LocalContext.current
    var canNotify by remember { mutableStateOf(ExpiryNotifier.canNotify(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        canNotify = granted
        if (granted) ExpiryReminders.checkNow(context)
    }

    // Something needs the user, so it gets the warning dot and a card of its own.
    GlassCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Dot(Warn, modifier = Modifier.padding(top = 7.dp), size = 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pluralStringResource(R.plurals.fridge_expiring_soon_title, count, count),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDeep
                )
                Text(
                    text = stringResource(R.string.fridge_expiring_soon_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Android 13+ needs the user's OK before any notification can be shown.
                if (!canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    LinkButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        // Pull back the button's own padding so the text lines up with the title.
                        modifier = Modifier
                            .align(Alignment.Start)
                            .offset(x = (-12).dp)
                    ) {
                        Text(stringResource(R.string.fridge_reminders_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun FridgeItemRow(item: FridgeItem, onClick: () -> Unit) {
    Well(
        onClick = onClick,
        background = Paper.copy(alpha = 0.78f),
        padding = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDeep
                )
                Text(
                    text = if (item.location.isBlank()) {
                        stringResource(R.string.fridge_item_subtitle_no_location, item.addedBy)
                    } else {
                        stringResource(R.string.fridge_item_subtitle, item.addedBy, item.location)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ExpiryChip(item)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = RunwayIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun ExpiryChip(item: FridgeItem) {
    val days = item.daysUntilExpiry()
    val text = when {
        days < 0 -> stringResource(R.string.expiry_expired)
        days == 0L -> stringResource(R.string.expiry_today)
        days == 1L -> stringResource(R.string.expiry_tomorrow)
        else -> pluralStringResource(R.plurals.expiry_in_days, days.toInt(), days)
    }
    // Red is only for what needs the user now: expired or about to be.
    val tone = when (item.urgency()) {
        Urgency.Expired, Urgency.UseSoon -> BadgeTone.Warn
        Urgency.ThisWeek -> BadgeTone.Attention
        Urgency.Later -> BadgeTone.Neutral
    }
    Badge(text = text, tone = tone)
}

@Composable
private fun EmptyFridge(onScanClick: () -> Unit, onAddManuallyClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 28.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.fridge_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDeep
                )
                Text(
                    text = stringResource(R.string.fridge_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                PrimaryButton(onClick = onScanClick) {
                    Text(stringResource(R.string.fridge_empty_scan))
                }
                GhostButton(
                    onClick = onAddManuallyClick,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(stringResource(R.string.fridge_empty_add_manually))
                }
            }
        }
    }
}

/** The fridge has items, just none under the chosen filter: say so and offer All (AC-44). */
@Composable
private fun NoMatchingItems(filter: FridgeFilter, onShowAll: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 28.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(
                        if (filter == FridgeFilter.Mine) R.string.fridge_no_mine_title
                        else R.string.fridge_no_shared_title
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDeep,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(
                        if (filter == FridgeFilter.Mine) R.string.fridge_no_mine_body
                        else R.string.fridge_no_shared_body
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                PrimaryButton(onClick = onShowAll) {
                    Text(stringResource(R.string.fridge_show_all))
                }
            }
        }
    }
}

private val FridgeFilter.label: Int
    get() = when (this) {
        FridgeFilter.All -> R.string.filter_all
        FridgeFilter.Mine -> R.string.filter_mine
        FridgeFilter.Shared -> R.string.filter_shared
    }

private val Urgency.label: Int
    get() = when (this) {
        Urgency.Expired -> R.string.section_expired
        Urgency.UseSoon -> R.string.section_use_soon
        Urgency.ThisWeek -> R.string.section_this_week
        Urgency.Later -> R.string.section_later
    }

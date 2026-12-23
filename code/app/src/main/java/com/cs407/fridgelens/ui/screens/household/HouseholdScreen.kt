package com.cs407.fridgelens.ui.screens.household

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.SampleData
import com.cs407.fridgelens.data.model.ActivityAction
import com.cs407.fridgelens.data.model.ActivityEvent
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.ui.components.ButtonSpinner
import com.cs407.fridgelens.ui.components.DestructiveButton
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.screens.household.ActivityTimeText.Label
import com.cs407.fridgelens.ui.theme.FridgeLensTheme
import com.cs407.fridgelens.ui.theme.HairlineSoft
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.Paper
import com.cs407.fridgelens.ui.theme.WarnText
import kotlinx.coroutines.delay

@Composable
fun HouseholdScreen(
    viewModel: HouseholdViewModel,
    onInviteClick: () -> Unit,
    onSetupClick: () -> Unit,
    onLeft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val leaveState by viewModel.leaveState.collectAsStateWithLifecycle()

    // Watched here, not in the household's content, which goes away the moment the user has left.
    LaunchedEffect(leaveState.left) {
        if (leaveState.left) {
            viewModel.consumeLeft()
            onLeft()
        }
    }
    when (val state = uiState) {
        HouseholdUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        HouseholdUiState.None -> NoHouseholdContent(onSetupClick = onSetupClick, modifier = modifier)
        is HouseholdUiState.Present -> HouseholdContent(
            household = state.household,
            activity = state.activity,
            currentUid = state.currentUid,
            leaveState = leaveState,
            onInviteClick = onInviteClick,
            onSetupClick = onSetupClick,
            onLeaveConfirmed = viewModel::leaveHousehold,
            modifier = modifier
        )
    }
}

@Composable
private fun NoHouseholdContent(onSetupClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 28.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.household_none_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkDeep,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.household_none_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                PrimaryButton(onClick = onSetupClick, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.household_switch_button))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseholdContent(
    household: Household,
    activity: List<ActivityEvent>,
    currentUid: String?,
    leaveState: LeaveHouseholdUiState,
    onInviteClick: () -> Unit,
    onSetupClick: () -> Unit,
    onLeaveConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmingLeave by rememberSaveable { mutableStateOf(false) }
    if (confirmingLeave) {
        LeaveHouseholdDialog(
            householdName = household.name,
            onConfirm = {
                confirmingLeave = false
                onLeaveConfirmed()
            },
            onDismiss = { confirmingLeave = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = household.name,
            style = MaterialTheme.typography.headlineMedium,
            color = InkDeep
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            household.members.forEach { member -> MemberChip(member.displayName) }
        }

        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            Text(
                text = stringResource(R.string.invite_code_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = household.inviteCode,
                style = MaterialTheme.typography.headlineSmall,
                color = InkDeep,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )
            PrimaryButton(onClick = onInviteClick, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.household_invite_button))
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
            Text(
                text = stringResource(R.string.household_activity_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkDeep
            )
            ActivityFeed(
                events = activity,
                currentUid = currentUid,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        GhostButton(
            onClick = onSetupClick,
            enabled = !leaveState.isLeaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.household_switch_button))
        }

        DestructiveButton(
            onClick = { confirmingLeave = true },
            enabled = !leaveState.isLeaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (leaveState.isLeaving) ButtonSpinner() else Text(stringResource(R.string.household_leave_button))
        }
        leaveState.error?.let { error ->
            Text(
                text = stringResource(
                    when (error) {
                        LeaveHouseholdError.Network -> R.string.household_leave_error_network
                        LeaveHouseholdError.Generic -> R.string.household_leave_error_generic
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = WarnText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Asks before leaving, and says what happens to the items (AC-41). */
@Composable
private fun LeaveHouseholdDialog(householdName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.household_leave_title, householdName)) },
        text = { Text(stringResource(R.string.household_leave_body)) },
        confirmButton = {
            DestructiveButton(onClick = onConfirm, small = true) {
                Text(stringResource(R.string.household_leave_confirm))
            }
        },
        dismissButton = {
            LinkButton(onClick = onDismiss) { Text(stringResource(R.string.household_leave_cancel)) }
        }
    )
}

/** Who did what, newest first. The list is short (at most the feed limit), so it sits inside the tab's scroll. */
@Composable
private fun ActivityFeed(events: List<ActivityEvent>, currentUid: String?, modifier: Modifier = Modifier) {
    if (events.isEmpty()) {
        Text(
            text = stringResource(R.string.household_activity_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    // Re-read the clock every minute so "Just now" turns into "3 minutes ago" while the tab stays open.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(CLOCK_TICK_MS)
            value = System.currentTimeMillis()
        }
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        events.forEach { event ->
            ActivityRow(event = event, isMe = event.actorUid == currentUid, now = now)
        }
    }
}

@Composable
private fun ActivityRow(event: ActivityEvent, isMe: Boolean, now: Long) {
    val actor = when {
        isMe -> stringResource(R.string.activity_you)
        event.actorName.isNotBlank() -> event.actorName
        else -> stringResource(R.string.activity_someone)
    }
    val line = when (event.action) {
        ActivityAction.ADDED -> R.string.activity_added
        ActivityAction.USED -> R.string.activity_used
        ActivityAction.DISCARDED -> R.string.activity_discarded
    }
    Column {
        Text(
            text = stringResource(line, actor, event.itemName),
            style = MaterialTheme.typography.titleMedium,
            color = InkDeep
        )
        Text(
            text = timeText(ActivityTimeText.label(event.createdAt, now)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun timeText(label: Label): String = when (label) {
    Label.JustNow -> stringResource(R.string.activity_just_now)
    is Label.MinutesAgo -> pluralStringResource(R.plurals.activity_minutes_ago, label.minutes, label.minutes)
    is Label.Today -> stringResource(R.string.activity_today, label.time)
    is Label.Yesterday -> stringResource(R.string.activity_yesterday, label.time)
    is Label.OnDate -> label.date
}

private const val CLOCK_TICK_MS = 60_000L

/** A roommate: initial in a soft circle, then their name. */
@Composable
private fun MemberChip(name: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Paper.copy(alpha = 0.7f))
            .border(1.dp, InkDeep.copy(alpha = 0.08f), CircleShape)
            .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(HairlineSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                color = InkDeep
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(text = name, style = MaterialTheme.typography.titleSmall, color = InkDeep)
    }
}

@Preview(showBackground = true)
@Composable
private fun HouseholdPreview() {
    FridgeLensTheme {
        HouseholdContent(
            household = SampleData.household(),
            activity = SampleData.activity(),
            currentUid = "u1",
            leaveState = LeaveHouseholdUiState(),
            onInviteClick = {},
            onSetupClick = {},
            onLeaveConfirmed = {}
        )
    }
}

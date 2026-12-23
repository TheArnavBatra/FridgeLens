package com.cs407.fridgelens.ui.screens.insights

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.insights.InsightsSummary
import com.cs407.fridgelens.data.insights.ThrownOutName
import com.cs407.fridgelens.data.insights.WeekCounts
import com.cs407.fridgelens.data.insights.WeekSummary
import com.cs407.fridgelens.ui.components.Dot
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.LinkButton
import com.cs407.fridgelens.ui.components.RunwayBackdrop
import com.cs407.fridgelens.ui.components.RunwayIcons
import com.cs407.fridgelens.ui.components.Well
import com.cs407.fridgelens.ui.theme.Attention
import com.cs407.fridgelens.ui.theme.AttentionTint
import com.cs407.fridgelens.ui.theme.Charcoal
import com.cs407.fridgelens.ui.theme.FridgeLensTheme
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.Primary
import com.cs407.fridgelens.ui.theme.Stone
import com.cs407.fridgelens.ui.theme.SuccessText
import com.cs407.fridgelens.ui.theme.SuccessTint
import com.cs407.fridgelens.ui.theme.Warn
import com.cs407.fridgelens.ui.theme.Paper
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Weekly dashboard (AC-23 to AC-26): how much of this week's food was used
 * rather than thrown out, the last four weeks side by side, what gets thrown
 * out most, and what is past its date right now.
 */
@Composable
fun InsightsScreen(
    onOpenFridge: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = viewModel(factory = InsightsViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    InsightsContent(uiState = uiState, onOpenFridge = onOpenFridge, modifier = modifier)
}

@Composable
fun InsightsContent(
    uiState: InsightsUiState,
    onOpenFridge: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.nav_insights),
            style = MaterialTheme.typography.headlineMedium,
            color = InkDeep,
            modifier = Modifier.semantics { heading() }
        )
        when (uiState) {
            InsightsUiState.Loading -> Box(
                Modifier.fillMaxWidth().padding(48.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            is InsightsUiState.Empty -> {
                PastDateCard(uiState.pastDateInFridge, onOpenFridge)
                EmptyInsights()
            }

            is InsightsUiState.Ready -> {
                val summary = uiState.summary
                // What can be acted on today comes first.
                PastDateCard(summary.pastDateInFridge, onOpenFridge)
                HeroCard(summary)
                SinceThrownOutCard(summary.daysSinceThrownOut)
                WeeksChart(summary.weeks)
                MostThrownOut(summary.mostThrownOut)
            }
        }
    }
}

// --- Colors -----------------------------------------------------------------

/**
 * Chart colors: the accent blue for food used and a muted stone for food thrown
 * out (red is saved for things that need action). They differ in lightness as
 * well as hue, so they still read apart without color. The better and worse
 * colors tint the small arrows next to last week's comparison.
 */
private data class ChartColors(val used: Color, val thrownOut: Color, val better: Color, val worse: Color)

private fun chartColors() = ChartColors(
    used = Primary,
    thrownOut = Stone,
    better = SuccessText,
    worse = Charcoal
)

/** Grows the charts in once when they first appear. */
@Composable
private fun rememberGrowIn(): Float {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing)) }
    return progress.value
}

private val shortDate = DateTimeFormatter.ofPattern("MMM d")

// --- Hero: share used this week ---------------------------------------------

@Composable
private fun HeroCard(summary: InsightsSummary) {
    val thisWeek = summary.thisWeek
    val lastWeek = summary.lastWeek
    val colors = chartColors()
    val start = summary.weeks.lastOrNull()?.start ?: LocalDate.now()
    InsightsCard {
        Text(
            stringResource(R.string.insights_week_range, start.format(shortDate), start.plusDays(6).format(shortDate)),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (thisWeek.finished == 0) {
            Text(stringResource(R.string.insights_nothing_finished_yet), style = MaterialTheme.typography.titleMedium)
            return@InsightsCard
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(R.string.insights_of, thisWeek.used, thisWeek.finished),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.padding(bottom = 6.dp)) {
                Text(
                    pluralStringResource(R.plurals.insights_items_used_up, thisWeek.finished),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    pluralStringResource(R.plurals.insights_thrown_out_count, thisWeek.thrownOut, thisWeek.thrownOut),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val now = thisWeek.usedPercent
        val before = lastWeek.usedPercent
        if (now != null && before != null) {
            Delta(
                change = now - before,
                upIsGood = true,
                text = pluralStringResource(
                    when {
                        now > before -> R.plurals.insights_better_than_last_week
                        now < before -> R.plurals.insights_worse_than_last_week
                        else -> R.plurals.insights_same_as_last_week
                    },
                    lastWeek.finished,
                    lastWeek.used,
                    lastWeek.finished
                )
            )
        }
        Spacer(Modifier.height(4.dp))
        SplitBar(used = thisWeek.used, thrownOut = thisWeek.thrownOut, colors = colors)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendKey(colors.used, stringResource(R.string.insights_legend_used, thisWeek.used))
            LegendKey(colors.thrownOut, stringResource(R.string.insights_legend_thrown_out, thisWeek.thrownOut))
        }
        if (thisWeek.used > 0) {
            Text(
                pluralStringResource(R.plurals.insights_used_before_date, thisWeek.used, thisWeek.usedInTime, thisWeek.used),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** One whole split into used and thrown out: a thin bar, 2dp gap between the parts. */
@Composable
private fun SplitBar(used: Int, thrownOut: Int, colors: ChartColors) {
    val grow = rememberGrowIn()
    val total = (used + thrownOut).coerceAtLeast(1)
    val description = stringResource(R.string.insights_split_description, used, thrownOut)
    Box(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        Row(
            Modifier
                .fillMaxWidth(grow.coerceAtLeast(0.001f))
                .fillMaxHeight()
                .clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (used > 0) Box(Modifier.weight(used.toFloat() / total).fillMaxHeight().background(colors.used))
            if (thrownOut > 0) Box(Modifier.weight(thrownOut.toFloat() / total).fillMaxHeight().background(colors.thrownOut))
        }
    }
}

@Composable
private fun LegendKey(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Better or worse than last week: an arrow in the status color, words in text color. */
@Composable
private fun Delta(change: Int, upIsGood: Boolean, text: String) {
    val colors = chartColors()
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (change != 0) {
            val better = (change > 0) == upIsGood
            Icon(
                imageVector = if (change > 0) RunwayIcons.ArrowUp else RunwayIcons.ArrowDown,
                contentDescription = stringResource(if (better) R.string.insights_better else R.string.insights_worse),
                tint = if (better) colors.better else colors.worse,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// --- Days since something was thrown out --------------------------------------

@Composable
private fun SinceThrownOutCard(days: Int?) {
    InsightsCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // A check when it has been a while; a quiet amber dot on the day something went in the bin.
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (days == 0) AttentionTint else SuccessTint),
                contentAlignment = Alignment.Center
            ) {
                if (days == 0) {
                    Dot(Attention, size = 10.dp)
                } else {
                    Icon(
                        RunwayIcons.Check,
                        contentDescription = null,
                        tint = SuccessText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                when (days) {
                    null -> stringResource(R.string.insights_no_waste_four_weeks)
                    0 -> stringResource(R.string.insights_thrown_out_today)
                    else -> pluralStringResource(R.plurals.insights_days_since_thrown_out, days, days)
                },
                style = MaterialTheme.typography.titleMedium,
                color = InkDeep
            )
        }
    }
}

// --- Four weeks ---------------------------------------------------------------

/** Stacked columns, one per week: used at the base, thrown out on top. Tap a week for its numbers. */
@Composable
private fun WeeksChart(weeks: List<WeekSummary>) {
    if (weeks.isEmpty()) return
    val colors = chartColors()
    val grow = rememberGrowIn()
    var selected by rememberSaveable(weeks.size) { mutableIntStateOf(weeks.lastIndex) }
    val tallest = weeks.maxOf { it.counts.finished }.coerceAtLeast(1)
    val plotHeight = 140.dp

    InsightsCard {
        Text(stringResource(R.string.insights_four_weeks), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.insights_four_weeks_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendKey(colors.used, stringResource(R.string.insights_used))
            LegendKey(colors.thrownOut, stringResource(R.string.insights_thrown_out))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            weeks.forEachIndexed { index, week ->
                val label = weekLabel(week, isThisWeek = index == weeks.lastIndex)
                val description = stringResource(
                    R.string.insights_week_description, label, week.counts.used, week.counts.thrownOut
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .selectable(selected = index == selected, role = Role.Tab) { selected = index }
                        .background(if (index == selected) Paper.copy(alpha = 0.85f) else Color.Transparent)
                        .then(
                            if (index == selected) {
                                Modifier.border(1.5.dp, InkDeep, MaterialTheme.shapes.medium)
                            } else Modifier
                        )
                        .padding(vertical = 8.dp)
                        .clearAndSetSemantics { contentDescription = description }
                ) {
                    Text(
                        week.counts.finished.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (index == selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (index == selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(
                        Modifier.height(plotHeight).width(24.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        val usedHeight = plotHeight * (week.counts.used.toFloat() / tallest) * grow
                        val thrownHeight = plotHeight * (week.counts.thrownOut.toFloat() / tallest) * grow
                        // Thrown out sits on top, so it gets the rounded end unless it is empty.
                        if (week.counts.thrownOut > 0) {
                            ColumnSegment(thrownHeight, colors.thrownOut, roundedTop = true)
                            if (week.counts.used > 0) Spacer(Modifier.height(2.dp))
                        }
                        if (week.counts.used > 0) {
                            ColumnSegment(usedHeight, colors.used, roundedTop = week.counts.thrownOut == 0)
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
        val pick = weeks[selected.coerceIn(weeks.indices)]
        Text(
            stringResource(
                R.string.insights_week_detail,
                weekLabel(pick, isThisWeek = selected == weeks.lastIndex),
                pick.counts.used,
                pick.counts.thrownOut
            ),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun ColumnSegment(height: Dp, color: Color, roundedTop: Boolean) {
    val shape = if (roundedTop) RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp) else RoundedCornerShape(0.dp)
    Box(Modifier.fillMaxWidth().height(height).clip(shape).background(color))
}

@Composable
private fun weekLabel(week: WeekSummary, isThisWeek: Boolean): String =
    if (isThisWeek) stringResource(R.string.insights_this_week) else week.start.format(shortDate)

// --- Past their date ------------------------------------------------------------

@Composable
private fun PastDateCard(count: Int, onOpenFridge: () -> Unit) {
    if (count == 0) return
    // Something needs the user, so it gets the warning dot and a card of its own.
    InsightsCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(Warn, size = 10.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    pluralStringResource(R.plurals.insights_past_date, count, count),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDeep
                )
                Text(
                    stringResource(R.string.insights_past_date_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinkButton(onClick = onOpenFridge) { Text(stringResource(R.string.insights_open_fridge)) }
        }
    }
}

// --- Thrown out most ------------------------------------------------------------

@Composable
private fun MostThrownOut(names: List<ThrownOutName>) {
    val colors = chartColors()
    val grow = rememberGrowIn()
    InsightsCard {
        Text(stringResource(R.string.insights_most_thrown_out), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.insights_last_four_weeks),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (names.isEmpty()) {
            Text(stringResource(R.string.insights_nothing_thrown_out), style = MaterialTheme.typography.bodyMedium)
            return@InsightsCard
        }
        val most = names.maxOf { it.times }
        names.forEach { entry ->
            val times = pluralStringResource(R.plurals.insights_times, entry.times, entry.times)
            val lasts = entry.typicalDays?.let { days ->
                if (days == 0) stringResource(R.string.insights_lasts_under_a_day)
                else pluralStringResource(R.plurals.insights_lasts_days, days, days)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clearAndSetSemantics { contentDescription = listOfNotNull(entry.name, times, lasts).joinToString(", ") },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(Modifier.fillMaxWidth()) {
                    Text(entry.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(times, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(
                    Modifier
                        .fillMaxWidth((entry.times.toFloat() / most) * grow.coerceAtLeast(0.001f))
                        .height(10.dp)
                        // Square where the bar starts, rounded at the value end.
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(colors.thrownOut)
                )
                lasts?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        // One concrete suggestion, for the item wasted most, when it is a pattern and not a one-off.
        names.first().takeIf { it.times >= 2 }?.let { top ->
            Well(
                modifier = Modifier.fillMaxWidth(),
                background = Primary.copy(alpha = 0.07f),
                padding = 14.dp
            ) {
                Text(
                    stringResource(R.string.insights_tip, top.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Charcoal
                )
            }
        }
    }
}

// --- Empty and shared pieces ----------------------------------------------------

@Composable
private fun EmptyInsights() {
    GlassCard(modifier = Modifier.fillMaxWidth(), padding = 28.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.insights_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkDeep
            )
            Text(
                stringResource(R.string.insights_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InsightsCard(
    padding: Dp = 20.dp,
    body: @Composable ColumnScope.() -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), padding = padding) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = body)
    }
}

// --- Previews -------------------------------------------------------------------

private val previewSummary = InsightsSummary(
    weeks = listOf(
        WeekSummary(LocalDate.of(2026, 10, 19), WeekCounts(used = 3, thrownOut = 3, usedInTime = 2)),
        WeekSummary(LocalDate.of(2026, 10, 26), WeekCounts(used = 5, thrownOut = 2, usedInTime = 4)),
        WeekSummary(LocalDate.of(2026, 11, 2), WeekCounts(used = 4, thrownOut = 3, usedInTime = 3)),
        WeekSummary(LocalDate.of(2026, 11, 9), WeekCounts(used = 6, thrownOut = 1, usedInTime = 5)),
    ),
    mostThrownOut = listOf(ThrownOutName("Spinach", 3, 4), ThrownOutName("Milk", 2, 9), ThrownOutName("Bread", 1, 6)),
    pastDateInFridge = 2,
    daysSinceThrownOut = 1,
    hasHistory = true
)

@Preview(showBackground = true, heightDp = 1500)
@Composable
private fun InsightsPreview() {
    FridgeLensTheme {
        RunwayBackdrop { InsightsContent(InsightsUiState.Ready(previewSummary), onOpenFridge = {}) }
    }
}

@Preview(showBackground = true)
@Composable
private fun InsightsEmptyPreview() {
    FridgeLensTheme {
        RunwayBackdrop { InsightsContent(InsightsUiState.Empty(pastDateInFridge = 1), onOpenFridge = {}) }
    }
}

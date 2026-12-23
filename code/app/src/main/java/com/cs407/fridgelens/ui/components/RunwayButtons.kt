package com.cs407.fridgelens.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cs407.fridgelens.ui.theme.HairlineSoft
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.Primary
import com.cs407.fridgelens.ui.theme.Steel
import com.cs407.fridgelens.ui.theme.Stone
import com.cs407.fridgelens.ui.theme.Warn
import com.cs407.fridgelens.ui.theme.WarnText
import com.cs407.fridgelens.ui.theme.Paper
import com.cs407.fridgelens.ui.theme.OnInk

/** Presses shrink slightly, like a physical pill. */
@Composable
private fun Modifier.pressScale(source: InteractionSource, pressedScale: Float = 0.97f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "pressScale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun RunwayButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    small: Boolean,
    container: Color,
    content: Color,
    border: Color,
    label: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val textStyle = MaterialTheme.typography.labelLarge.let { if (small) it.copy(fontSize = 13.sp) else it }
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = if (small) 36.dp else 44.dp)
            .pressScale(source),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = HairlineSoft,
            disabledContentColor = Steel
        ),
        elevation = null,
        border = BorderStroke(2.dp, if (enabled) border else HairlineSoft),
        contentPadding = PaddingValues(horizontal = if (small) 16.dp else 22.dp),
        interactionSource = source
    ) {
        ProvideTextStyle(textStyle) { label() }
    }
}

/** The one main action on a card. Ink fill with contrasting text. */
@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
    content: @Composable RowScope.() -> Unit
) = RunwayButton(
    onClick, modifier, enabled, small,
    container = InkDeep, content = OnInk, border = InkDeep, label = content
)

/** The second action next to a primary one. Frosted white with a soft outline. */
@Composable
fun GhostButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
    content: @Composable RowScope.() -> Unit
) = RunwayButton(
    onClick, modifier, enabled, small,
    container = Paper.copy(alpha = 0.55f), content = InkDeep,
    border = InkDeep.copy(alpha = 0.12f), label = content
)

/** A ghost button for destructive actions, the only other place red appears on a button. */
@Composable
fun DestructiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
    content: @Composable RowScope.() -> Unit
) = RunwayButton(
    onClick, modifier, enabled, small,
    container = Paper.copy(alpha = 0.55f), content = WarnText,
    border = Warn.copy(alpha = 0.3f), label = content
)

/** A quiet text action in the accent blue. */
@Composable
fun LinkButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    TextButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 44.dp)
            .pressScale(source),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(contentColor = Primary, disabledContentColor = Stone),
        contentPadding = PaddingValues(horizontal = 12.dp),
        interactionSource = source
    ) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
    }
}

/** A small spinner that takes the button's text color, so it shows on ink as well as on white. */
@Composable
fun ButtonSpinner(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier.size(18.dp),
        strokeWidth = 2.dp,
        color = LocalContentColor.current
    )
}

/**
 * A selectable pill: ink when chosen, frosted white when not. Set [inSegmented]
 * for chips that sit inside a [SegmentedControl], which draws the outline instead.
 */
@Composable
fun PillChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    inSegmented: Boolean = false
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = modifier,
        enabled = enabled,
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = if (inSegmented) Color.Transparent else Paper.copy(alpha = 0.55f),
            labelColor = InkDeep,
            selectedContainerColor = InkDeep,
            selectedLabelColor = OnInk,
            disabledContainerColor = if (inSegmented) Color.Transparent else Paper.copy(alpha = 0.55f),
            disabledLabelColor = Stone,
            disabledSelectedContainerColor = HairlineSoft
        ),
        border = if (inSegmented) null else BorderStroke(
            1.dp,
            if (selected && enabled) InkDeep else InkDeep.copy(alpha = 0.12f)
        )
    )
}

/** A frosted capsule holding a short row of [PillChip]s with `inSegmented = true`. */
@Composable
fun SegmentedControl(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .glass(CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        content = content
    )
}

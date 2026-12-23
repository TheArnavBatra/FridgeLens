package com.cs407.fridgelens.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cs407.fridgelens.ui.theme.Attention
import com.cs407.fridgelens.ui.theme.AttentionText
import com.cs407.fridgelens.ui.theme.AttentionTint
import com.cs407.fridgelens.ui.theme.Charcoal
import com.cs407.fridgelens.ui.theme.InfoTint
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.NeutralTint
import com.cs407.fridgelens.ui.theme.PrimaryDeep
import com.cs407.fridgelens.ui.theme.SuccessText
import com.cs407.fridgelens.ui.theme.SuccessTint
import com.cs407.fridgelens.ui.theme.WarnText
import com.cs407.fridgelens.ui.theme.WarnTint
import com.cs407.fridgelens.ui.theme.Paper
import com.cs407.fridgelens.ui.theme.GlassEdge
import com.cs407.fridgelens.ui.theme.Shadow

private val CardShape = RoundedCornerShape(24.dp)
private val WellShape = RoundedCornerShape(16.dp)

/**
 * A frosted panel floating over the page backdrop. Every card in the app is one
 * of these; text and controls inside it stay solid. Pass [onClick] to make the
 * whole card a button.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .glass(CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

/** The glass look as a modifier, for capsules and other custom shapes. */
fun Modifier.glass(shape: Shape): Modifier = this
    .shadow(
        elevation = 10.dp,
        shape = shape,
        ambientColor = Shadow.copy(alpha = 0.08f),
        spotColor = Shadow.copy(alpha = 0.14f)
    )
    .clip(shape)
    .background(Paper.copy(alpha = 0.78f))
    .border(1.dp, GlassEdge, shape)

/** A quieter inner panel for quotes, proposals and list rows inside or beside cards. */
@Composable
fun Well(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    background: Color = Paper.copy(alpha = 0.7f),
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(WellShape)
            .background(background)
            .border(1.dp, InkDeep.copy(alpha = 0.06f), WellShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

/** A small filled circle, 8dp by default. */
@Composable
fun Dot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(modifier.size(size).clip(CircleShape).background(color))
}

enum class BadgeTone { Info, Neutral, Attention, Warn, Success }

/** A status pill. Always carries a word, so color is never the only signal. */
@Composable
fun Badge(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
    dot: Boolean = false
) {
    val (container, content) = when (tone) {
        BadgeTone.Info -> InfoTint to PrimaryDeep
        BadgeTone.Neutral -> NeutralTint to Charcoal
        BadgeTone.Attention -> AttentionTint to AttentionText
        BadgeTone.Warn -> WarnTint to WarnText
        BadgeTone.Success -> SuccessTint to SuccessText
    }
    Row(
        modifier = modifier
            .height(26.dp)
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (dot && tone == BadgeTone.Attention) Dot(Attention)
        Text(text, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
    }
}

/** A thin rule between rows inside a card. */
@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

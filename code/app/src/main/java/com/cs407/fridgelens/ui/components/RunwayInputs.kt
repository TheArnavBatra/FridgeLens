package com.cs407.fridgelens.ui.components

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.cs407.fridgelens.ui.theme.Focus
import com.cs407.fridgelens.ui.theme.Hairline
import com.cs407.fridgelens.ui.theme.HairlineSoft
import com.cs407.fridgelens.ui.theme.Ink
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.Steel
import com.cs407.fridgelens.ui.theme.Stone
import com.cs407.fridgelens.ui.theme.Warn
import com.cs407.fridgelens.ui.theme.WarnText
import com.cs407.fridgelens.ui.theme.Paper
import com.cs407.fridgelens.ui.theme.OnInk

/** Paper fields with a hairline border, a blue focus ring and red only for errors. */
@Composable
fun runwayTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Ink,
    unfocusedTextColor = Ink,
    disabledTextColor = Stone,
    errorTextColor = Ink,
    focusedContainerColor = Paper,
    unfocusedContainerColor = Paper,
    disabledContainerColor = HairlineSoft.copy(alpha = 0.4f),
    errorContainerColor = Paper,
    cursorColor = InkDeep,
    errorCursorColor = Warn,
    focusedBorderColor = Focus,
    unfocusedBorderColor = Hairline,
    disabledBorderColor = HairlineSoft,
    errorBorderColor = Warn,
    focusedLabelColor = InkDeep,
    unfocusedLabelColor = Steel,
    disabledLabelColor = Stone,
    errorLabelColor = WarnText,
    focusedSupportingTextColor = Steel,
    unfocusedSupportingTextColor = Steel,
    errorSupportingTextColor = WarnText,
    focusedTrailingIconColor = Steel,
    unfocusedTrailingIconColor = Steel,
    errorTrailingIconColor = WarnText
)

/** A 44dp ink-when-on switch. */
@Composable
fun RunwaySwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = OnInk,
            checkedTrackColor = InkDeep,
            checkedBorderColor = InkDeep,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Hairline,
            uncheckedBorderColor = Hairline,
            disabledCheckedThumbColor = OnInk,
            disabledCheckedTrackColor = Stone,
            disabledCheckedBorderColor = Stone,
            disabledUncheckedThumbColor = Color.White,
            disabledUncheckedTrackColor = HairlineSoft,
            disabledUncheckedBorderColor = HairlineSoft
        )
    )
}

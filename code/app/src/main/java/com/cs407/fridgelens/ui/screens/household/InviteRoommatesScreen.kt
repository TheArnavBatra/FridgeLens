package com.cs407.fridgelens.ui.screens.household

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.SampleData
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.ui.components.GhostButton
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.RowDivider
import com.cs407.fridgelens.ui.theme.FridgeLensTheme
import com.cs407.fridgelens.ui.theme.InkDeep
import kotlinx.coroutines.launch

@Composable
fun InviteRoommatesScreen(
    household: Household,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMessage = stringResource(R.string.invite_copied)
    val codeLabel = stringResource(R.string.invite_code_label)
    val shareText = stringResource(R.string.invite_share_text, household.inviteCode)
    val shareTitle = stringResource(R.string.invite_share_chooser)

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        // The app-level Scaffold already applies the system insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.invite_title),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDeep
            )
            Text(
                text = stringResource(R.string.invite_subtitle, household.name),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 28.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = codeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = household.inviteCode,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 6.sp,
                        color = InkDeep,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GhostButton(
                    onClick = {
                        scope.launch {
                            clipboard.setClipEntry(
                                ClipEntry(ClipData.newPlainText(codeLabel, household.inviteCode))
                            )
                            snackbarHostState.showSnackbar(copiedMessage)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Text(
                        text = stringResource(R.string.invite_copy),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                GhostButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(send, shareTitle))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Text(
                        text = stringResource(R.string.invite_share),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
                Text(
                    text = stringResource(R.string.invite_members_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDeep
                )
                household.members.forEachIndexed { index, member ->
                    if (index > 0) RowDivider(Modifier.padding(vertical = 10.dp))
                    Text(
                        text = member.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkDeep,
                        modifier = Modifier.padding(top = if (index == 0) 10.dp else 0.dp)
                    )
                }
            }

            PrimaryButton(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text(stringResource(R.string.invite_continue))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InviteRoommatesPreview() {
    FridgeLensTheme {
        InviteRoommatesScreen(household = SampleData.household(), onContinue = {})
    }
}

package com.cs407.fridgelens.ui.screens.household

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.InviteCode
import com.cs407.fridgelens.data.model.Household
import com.cs407.fridgelens.ui.components.ButtonSpinner
import com.cs407.fridgelens.ui.components.GlassCard
import com.cs407.fridgelens.ui.components.PrimaryButton
import com.cs407.fridgelens.ui.components.runwayTextFieldColors
import com.cs407.fridgelens.ui.theme.FridgeLensTheme
import com.cs407.fridgelens.ui.theme.InkDeep
import com.cs407.fridgelens.ui.theme.WarnText

@Composable
fun HouseholdSetupScreen(
    onHouseholdReady: (Household) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HouseholdSetupViewModel = viewModel(factory = HouseholdSetupViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.created) {
        uiState.created?.let { household ->
            viewModel.consumeCreated()
            onHouseholdReady(household)
        }
    }

    HouseholdSetupContent(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onCodeChange = viewModel::onCodeChange,
        onCreate = viewModel::createHousehold,
        onJoin = viewModel::joinHousehold,
        modifier = modifier
    )
}

@Composable
private fun HouseholdSetupContent(
    uiState: HouseholdSetupUiState,
    onNameChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.household_setup_title),
            style = MaterialTheme.typography.headlineMedium,
            color = InkDeep
        )
        Text(
            text = stringResource(R.string.household_setup_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val bannerError = when (uiState.error) {
            HouseholdSetupError.Network -> R.string.household_error_network
            HouseholdSetupError.Generic -> R.string.household_error_generic
            else -> null
        }
        if (bannerError != null) {
            Text(
                text = stringResource(bannerError),
                style = MaterialTheme.typography.bodyMedium,
                color = WarnText
            )
        }

        SetupCard(title = stringResource(R.string.household_create_title)) {
            OutlinedTextField(
                colors = runwayTextFieldColors(),
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.household_name_label)) },
                singleLine = true,
                enabled = !uiState.isLoading,
                isError = uiState.error == HouseholdSetupError.BlankName,
                supportingText = {
                    if (uiState.error == HouseholdSetupError.BlankName) {
                        Text(stringResource(R.string.household_error_blank_name))
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )
            LoadingButton(
                text = stringResource(R.string.household_create_button),
                isLoading = uiState.isLoading,
                onClick = onCreate
            )
        }

        SetupCard(title = stringResource(R.string.household_join_title)) {
            OutlinedTextField(
                colors = runwayTextFieldColors(),
                value = uiState.code,
                onValueChange = onCodeChange,
                label = { Text(stringResource(R.string.household_code_label)) },
                singleLine = true,
                enabled = !uiState.isLoading,
                isError = uiState.error == HouseholdSetupError.InvalidCode ||
                    uiState.error == HouseholdSetupError.CodeNotFound,
                supportingText = {
                    when (uiState.error) {
                        HouseholdSetupError.InvalidCode ->
                            Text(stringResource(R.string.household_error_code_length, InviteCode.LENGTH))
                        HouseholdSetupError.CodeNotFound ->
                            Text(stringResource(R.string.household_error_invalid_code))
                        else -> Unit
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii
                ),
                modifier = Modifier.fillMaxWidth()
            )
            LoadingButton(
                text = stringResource(R.string.household_join_button),
                isLoading = uiState.isLoading,
                onClick = onJoin
            )
        }
    }
}

@Composable
private fun SetupCard(title: String, content: @Composable () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), padding = 24.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = InkDeep)
            content()
        }
    }
}

@Composable
private fun LoadingButton(text: String, isLoading: Boolean, onClick: () -> Unit) {
    PrimaryButton(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isLoading) {
            ButtonSpinner()
        } else {
            Text(text)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HouseholdSetupPreview() {
    FridgeLensTheme {
        HouseholdSetupContent(
            uiState = HouseholdSetupUiState(),
            onNameChange = {},
            onCodeChange = {},
            onCreate = {},
            onJoin = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HouseholdSetupErrorPreview() {
    FridgeLensTheme {
        HouseholdSetupContent(
            uiState = HouseholdSetupUiState(code = "KX7", error = HouseholdSetupError.InvalidCode),
            onNameChange = {},
            onCodeChange = {},
            onCreate = {},
            onJoin = {}
        )
    }
}

package com.cs407.fridgelens.ui.screens.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cs407.fridgelens.data.insights.InsightsRepository
import com.cs407.fridgelens.data.insights.InsightsSummary
import com.cs407.fridgelens.data.insights.RoomInsightsRepository
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface InsightsUiState {
    data object Loading : InsightsUiState

    /** Nothing used or thrown out in the last four weeks (AC-26). */
    data class Empty(val pastDateInFridge: Int) : InsightsUiState

    data class Ready(val summary: InsightsSummary) : InsightsUiState
}

/** The weekly dashboard on the Insights tab (AC-23 to AC-26). */
class InsightsViewModel(repository: InsightsRepository) : ViewModel() {

    val uiState: StateFlow<InsightsUiState> = repository.observeSummary()
        .map { summary ->
            if (summary.hasHistory) InsightsUiState.Ready(summary)
            else InsightsUiState.Empty(summary.pastDateInFridge)
        }
        // Stops a few seconds after leaving the tab, so coming back recounts from today.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState.Loading)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = requireNotNull(this[APPLICATION_KEY])
                InsightsViewModel(RoomInsightsRepository(FridgeLensDatabase.get(app).itemDao()))
            }
        }
    }
}

package com.cs407.fridgelens.ui.screens.insights

import com.cs407.fridgelens.data.insights.InsightsRepository
import com.cs407.fridgelens.data.insights.InsightsSummary
import com.cs407.fridgelens.data.insights.WeekCounts
import com.cs407.fridgelens.data.insights.WeekSummary
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModelTest {

    private val summaries = MutableStateFlow(InsightsSummary())
    private val repository = object : InsightsRepository {
        override fun observeSummary() = summaries
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = InsightsViewModel(repository).also {
        it.uiState.launchIn(CoroutineScope(UnconfinedTestDispatcher()))
    }

    @Test
    fun noHistory_showsTheEmptyState_withItemsPastTheirDate() {
        summaries.value = InsightsSummary(pastDateInFridge = 2, hasHistory = false)
        assertEquals(InsightsUiState.Empty(pastDateInFridge = 2), viewModel().uiState.value)
    }

    @Test
    fun withHistory_showsTheSummary_andUpdatesWhenItemsChange() {
        val vm = viewModel()
        val week = LocalDate.of(2026, 11, 9)
        val first = InsightsSummary(weeks = listOf(WeekSummary(week, WeekCounts(used = 1))), hasHistory = true)
        summaries.value = first
        assertEquals(InsightsUiState.Ready(first), vm.uiState.value)

        val second = first.copy(weeks = listOf(WeekSummary(week, WeekCounts(used = 1, thrownOut = 1))))
        summaries.value = second
        assertEquals(InsightsUiState.Ready(second), vm.uiState.value)
    }
}

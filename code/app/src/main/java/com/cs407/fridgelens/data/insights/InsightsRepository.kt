package com.cs407.fridgelens.data.insights

import com.cs407.fridgelens.data.local.ItemDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId

/** The Insights summary, kept up to date as items change. */
interface InsightsRepository {
    fun observeSummary(): Flow<InsightsSummary>
}

/** Reads every item on this phone (used and discarded included) from Room. */
class RoomInsightsRepository(
    private val dao: ItemDao,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
) : InsightsRepository {

    override fun observeSummary(): Flow<InsightsSummary> =
        dao.observeAll().map { items -> InsightsCalculator.summarize(items, today(), zone()) }
}

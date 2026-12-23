package com.cs407.fridgelens.data.activity

import android.content.Context
import com.cs407.fridgelens.data.local.ActivityDao
import com.cs407.fridgelens.data.local.ActivityEntity
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import com.cs407.fridgelens.data.model.ActivityAction
import com.cs407.fridgelens.data.model.ActivityEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The household's recent activity for the Household tab (AC-17). Room is the
 * source: this phone's events are recorded there by [ActivityRecorder], and
 * roommates' events arrive through the activity sync.
 */
interface ActivityRepository {
    /** The newest events first. */
    fun observeRecent(): Flow<List<ActivityEvent>>
}

/** [ActivityRepository] backed by Room. */
class RoomActivityRepository(
    private val dao: ActivityDao,
    private val limit: Int = FEED_LIMIT
) : ActivityRepository {

    override fun observeRecent(): Flow<List<ActivityEvent>> =
        dao.observeRecent(limit).map { rows -> rows.mapNotNull(ActivityEntity::toActivityEvent) }

    companion object {
        /** How many events the feed shows. Fewer than the sync keeps, so the tab stays short. */
        const val FEED_LIMIT = 50

        fun create(context: Context): RoomActivityRepository =
            RoomActivityRepository(FridgeLensDatabase.get(context).activityDao())
    }
}

/** The event for a Room row, or null when the action is one this version of the app does not know. */
fun ActivityEntity.toActivityEvent(): ActivityEvent? {
    val action = when (action) {
        ActivityEntity.ACTION_ADDED -> ActivityAction.ADDED
        ActivityEntity.ACTION_USED -> ActivityAction.USED
        ActivityEntity.ACTION_DISCARDED -> ActivityAction.DISCARDED
        else -> return null
    }
    return ActivityEvent(
        id = id,
        householdId = householdId,
        actorUid = actorUid,
        actorName = actorName,
        action = action,
        itemId = itemId,
        itemName = itemName,
        createdAt = createdAt
    )
}

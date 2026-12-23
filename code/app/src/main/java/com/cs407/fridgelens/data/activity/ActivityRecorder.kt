package com.cs407.fridgelens.data.activity

import com.cs407.fridgelens.data.local.ActivityDao
import com.cs407.fridgelens.data.local.ActivityEntity
import com.google.firebase.auth.FirebaseAuth
import java.util.UUID

/** The member who made a change. */
data class Actor(val uid: String, val name: String)

/** Whoever is signed in right now, or null when nobody is. */
fun signedInActor(): Actor? {
    val user = FirebaseAuth.getInstance().currentUser ?: return null
    val name = user.displayName?.takeIf { it.isNotBlank() }
        ?: user.email?.substringBefore('@')
        ?: ""
    return Actor(user.uid, name)
}

/**
 * Writes one activity event to Room each time an item is added, used or
 * discarded, so the Household tab can list them (AC-17). Events start
 * PENDING and [com.cs407.fridgelens.data.sync.ActivitySync] uploads them.
 */
class ActivityRecorder(
    private val dao: ActivityDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) {
    /**
     * Records that [actor] did [action] to the item. Does nothing when nobody
     * is signed in, because an event with no member would be rejected by the server.
     */
    suspend fun record(action: String, itemId: String, itemName: String, householdId: String?, actor: Actor?) {
        if (actor == null) return
        dao.upsert(
            ActivityEntity(
                id = newId(),
                householdId = householdId,
                actorUid = actor.uid,
                actorName = actor.name,
                action = action,
                itemId = itemId,
                itemName = itemName,
                createdAt = now()
            )
        )
    }
}

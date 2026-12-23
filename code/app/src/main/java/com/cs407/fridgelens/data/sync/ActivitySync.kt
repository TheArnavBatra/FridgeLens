package com.cs407.fridgelens.data.sync

import android.content.Context
import android.util.Log
import com.cs407.fridgelens.data.local.ActivityDao
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import com.cs407.fridgelens.data.remote.FirestorePaths
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Keeps Room and `households/{id}/activity` in step, the way [ItemSync] does
 * for items: events recorded on this phone are uploaded, and roommates'
 * events are downloaded into Room, so the Household tab can list them (AC-17).
 *
 * An event's document id is its Room id, so uploading it again after a lost
 * connection overwrites the same document instead of adding a second one.
 */
class ActivitySync(
    private val db: FirebaseFirestore,
    private val dao: ActivityDao,
) {
    private var scope: CoroutineScope? = null

    /** Starts uploading and downloading for [householdId], replacing any earlier run. */
    @Synchronized
    fun start(householdId: String) {
        stop()
        val runScope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scope = it }
        runScope.launch {
            // After joining a different household, the old one's feed no longer belongs here.
            dao.deleteOfOtherHouseholds(householdId)
            // Upload now, and again whenever a new event is waiting.
            launch { dao.observePending().collectLatest { syncPending(householdId) } }
            launch { pull(householdId) }
        }
    }

    /** Stops both directions, for sign-out or leaving the household. */
    @Synchronized
    fun stop() {
        scope?.cancel()
        scope = null
    }

    /** Uploads every event that is waiting, then marks it synced. */
    suspend fun syncPending(householdId: String) {
        dao.assignHousehold(householdId)
        val pending = dao.pendingSync().filter { it.householdId == householdId }
        for (event in pending) {
            try {
                // Offline, this waits for the server; the write stays queued meanwhile.
                db.document("${FirestorePaths.activity(householdId)}/${event.id}")
                    .set(ActivityMapper.toData(event, householdId))
                    .await()
                dao.markSynced(event.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not upload activity ${event.id}", e)
            }
        }
    }

    private suspend fun pull(householdId: String) {
        callbackFlow {
            // Only the newest events: the feed never shows more, and the collection keeps growing.
            val registration = db.collection(FirestorePaths.activity(householdId))
                .orderBy(ActivityMapper.CREATED_AT, Query.Direction.DESCENDING)
                .limit(FEED_SIZE)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) close(error) else if (snapshot != null) trySend(snapshot)
                }
            awaitClose { registration.remove() }
        }
            .catch { Log.w(TAG, "Activity listener stopped", it) }
            // Not collectLatest: a snapshot lists only what changed, so none may be skipped.
            .collect { applySnapshot(it) }
    }

    private suspend fun applySnapshot(snapshot: QuerySnapshot) {
        for (change in snapshot.documentChanges) {
            val doc = change.document
            // An event that scrolled out of the newest page is simply no longer in the feed.
            if (change.type == DocumentChange.Type.REMOVED) {
                dao.delete(doc.id)
                continue
            }
            // Our own write, not yet confirmed by the server: Room already has it.
            if (doc.metadata.hasPendingWrites()) continue
            val remote = ActivityMapper.fromData(doc.id, doc.data) ?: continue
            dao.upsert(remote)
        }
    }

    companion object {
        private const val TAG = "ActivitySync"

        /** How many of the newest events are kept in step with Firestore. */
        const val FEED_SIZE = 100L

        fun create(context: Context): ActivitySync = ActivitySync(
            db = FirebaseFirestore.getInstance(),
            dao = FridgeLensDatabase.get(context).activityDao(),
        )
    }
}

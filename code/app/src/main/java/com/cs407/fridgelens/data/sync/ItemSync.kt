package com.cs407.fridgelens.data.sync

import android.content.Context
import android.util.Log
import com.cs407.fridgelens.data.connectivity.AndroidConnectivityMonitor
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import com.cs407.fridgelens.data.local.ItemDao
import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.remote.FirestorePaths
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Keeps Room and `households/{id}/items` in step. Room stays what the UI reads:
 * local writes leave a row PENDING and are uploaded here; changes from
 * roommates are downloaded into Room as SYNCED.
 *
 * An upload first checks that no roommate saved the item since this phone last
 * matched it (see [ItemConflict]). If one did and says something different, the
 * edit stays PENDING and goes to [conflicts] for the user to settle (AC-43).
 *
 * Items marked not shared stay on the device. Items made before the user had a
 * household are adopted into the first household that syncs.
 */
class ItemSync(
    private val db: FirebaseFirestore,
    private val dao: ItemDao,
    private val isOnline: Flow<Boolean>,
    private val conflicts: ItemConflictInbox = ItemConflictInbox.shared,
) {
    private var scope: CoroutineScope? = null

    /** Starts uploading and downloading for [householdId], replacing any earlier run. */
    @Synchronized
    fun start(householdId: String) {
        stop()
        val runScope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { scope = it }
        runScope.launch {
            // After joining a different household, its roommates' items replace the old one's.
            dao.deleteSharedOfOtherHouseholds(householdId)
            // Upload now, whenever a local write leaves something pending, and when the phone reconnects.
            launch {
                combine(dao.observePendingShared(), isOnline) { _, online -> online }
                    .collectLatest { online -> if (online) syncPending(householdId) }
            }
            launch { pull(householdId) }
        }
    }

    /** Stops both directions, for sign-out or leaving the household. */
    @Synchronized
    fun stop() {
        scope?.cancel()
        scope = null
        // Conflicts belong to this account's household; the next start finds any that are still there.
        conflicts.clear()
    }

    /** Uploads every shared item that is waiting, then marks it synced. */
    suspend fun syncPending(householdId: String) {
        dao.assignHousehold(householdId)
        val pending = dao.pendingSync().filter { it.shared && it.householdId == householdId }
        for (item in pending) upload(householdId, item)
    }

    private suspend fun upload(householdId: String, item: ItemEntity) {
        val ref = db.document("${FirestorePaths.items(householdId)}/${item.id}")
        val version = UUID.randomUUID().toString()
        try {
            // The transaction may run more than once, so it only reads and writes Firestore.
            val check = db.runTransaction { transaction ->
                val check = ItemConflict.checkUpload(item, transaction.get(ref).toEntity())
                if (check is ItemConflict.UploadCheck.Write) {
                    val data = ItemMapper.toData(item, householdId) +
                        (ItemMapper.UPDATED_AT to FieldValue.serverTimestamp()) +
                        (ItemMapper.VERSION to version)
                    transaction.set(ref, data)
                }
                check
            }.await()

            // Not cancellable: this write re-triggers the upload loop, which would otherwise
            // cancel it and leave the row on a version that no longer matches the document.
            withContext(NonCancellable) {
                when (check) {
                    is ItemConflict.UploadCheck.Write -> {
                        dao.markUploaded(item.id, version, item.updatedAt)
                        conflicts.remove(item.id)
                    }
                    is ItemConflict.UploadCheck.AlreadyCurrent -> {
                        dao.markUploaded(item.id, check.version, item.updatedAt)
                        conflicts.remove(item.id)
                    }
                    is ItemConflict.UploadCheck.Conflict -> {
                        // Show the latest edit, which may be newer than the one just checked.
                        val latest = dao.getById(item.id)
                        if (latest != null && latest.syncState == ItemEntity.SYNC_PENDING) {
                            conflicts.put(ItemConflictCase(local = latest, remote = check.remote))
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline or a failed check: the row stays PENDING and is tried again on reconnect.
            Log.w(TAG, "Could not upload item ${item.id}", e)
        }
    }

    private suspend fun pull(householdId: String) {
        callbackFlow {
            val registration = db.collection(FirestorePaths.items(householdId))
                .addSnapshotListener { snapshot, error ->
                    if (error != null) close(error) else if (snapshot != null) trySend(snapshot)
                }
            awaitClose { registration.remove() }
        }
            .catch { Log.w(TAG, "Item listener stopped", it) }
            // Not collectLatest: a snapshot lists only what changed, so none may be skipped.
            .collect { applySnapshot(it) }
    }

    private suspend fun applySnapshot(snapshot: QuerySnapshot) {
        for (change in snapshot.documentChanges) {
            val doc = change.document
            if (change.type == DocumentChange.Type.REMOVED) {
                dao.delete(doc.id)
                continue
            }
            val remote = doc.toEntity() ?: continue
            val local = dao.getById(remote.id)
            // A row with an edit waiting is left alone: the upload decides whether it clashes.
            if (ItemConflict.downloadReplaces(local)) {
                dao.upsert(remote.copy(photoPath = local?.photoPath))
            }
        }
    }

    /** The Room row for this document, or null when it does not exist or lacks a required field. */
    private fun DocumentSnapshot.toEntity(): ItemEntity? {
        val data = data ?: return null
        val updatedAt = getTimestamp(ItemMapper.UPDATED_AT)?.toDate()?.time ?: return null
        return ItemMapper.fromData(id, data, updatedAt)
    }

    companion object {
        private const val TAG = "ItemSync"

        fun create(context: Context): ItemSync = ItemSync(
            db = FirebaseFirestore.getInstance(),
            dao = FridgeLensDatabase.get(context).itemDao(),
            isOnline = AndroidConnectivityMonitor(context).isOnline,
        )
    }
}

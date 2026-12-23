package com.cs407.fridgelens.data.sync

import com.cs407.fridgelens.data.local.ItemEntity

/**
 * One item changed on two phones: [local] is this phone's edit, which has not uploaded yet, and
 * [remote] is the roommate's version now in Firestore. [remote] carries that document's version.
 */
data class ItemConflictCase(val local: ItemEntity, val remote: ItemEntity)

/**
 * The rule for simultaneous edits to one item (AC-43). Nothing here touches Room or Firestore, so
 * the sync and the tests can both use it.
 *
 * Every upload writes a new `version` to the item's document. A row remembers the version it was
 * last in step with ([ItemEntity.baseVersion]). Before uploading, the sync reads the document: if
 * its version is still the row's, nobody else changed the item and the upload goes ahead. If it is
 * different, a roommate saved first. When both versions say the same thing the row just catches up,
 * otherwise the user chooses. Each item is checked on its own, so editing different items never asks.
 */
object ItemConflict {

    /** What to do with a pending row about to be uploaded. */
    sealed interface UploadCheck {
        /** Nobody else changed the item (or it is new): upload it. */
        data object Write : UploadCheck

        /** A roommate saved first but the two versions say the same: nothing to upload, just note [version]. */
        data class AlreadyCurrent(val version: String?) : UploadCheck

        /** A roommate saved a different version first: ask which to keep. */
        data class Conflict(val remote: ItemEntity) : UploadCheck
    }

    /**
     * Decides what to do with [local], a row waiting to upload, given the item's current document
     * as [remote] (with its version in [ItemEntity.baseVersion]), or null when it has none yet.
     * Two missing versions count as equal, so items synced before versions existed never clash.
     */
    fun checkUpload(local: ItemEntity, remote: ItemEntity?): UploadCheck = when {
        remote == null -> UploadCheck.Write
        remote.baseVersion == local.baseVersion -> UploadCheck.Write
        sameContent(local, remote) -> UploadCheck.AlreadyCurrent(remote.baseVersion)
        else -> UploadCheck.Conflict(remote)
    }

    /**
     * Whether a downloaded item may replace the local row: when there is no local copy, or the
     * local copy has nothing waiting to upload. A row with an edit waiting is never overwritten
     * here, because that is the edit the user may be asked about.
     */
    fun downloadReplaces(local: ItemEntity?): Boolean =
        local == null || local.syncState == ItemEntity.SYNC_SYNCED

    /** Whether two rows say the same thing about the item, ignoring ids, times, versions and sync state. */
    fun sameContent(a: ItemEntity, b: ItemEntity): Boolean =
        a.name == b.name &&
            a.expiresOn == b.expiresOn &&
            a.dateKind == b.dateKind &&
            a.location == b.location &&
            a.quantity == b.quantity &&
            a.usedUnits == b.usedUnits &&
            a.status == b.status
}

package com.cs407.fridgelens.data.sync

import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.sync.ItemConflict.UploadCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemConflictTest {

    private fun item(
        id: String = "milk",
        name: String = "Milk",
        quantity: Int = 1,
        baseVersion: String? = "v1",
        syncState: String = ItemEntity.SYNC_PENDING,
    ) = ItemEntity(
        id = id,
        name = name,
        expiresOn = 20_400L,
        addedByName = "Arnav",
        location = "Door",
        quantity = quantity,
        createdAt = 1_000L,
        updatedAt = 2_000L,
        syncState = syncState,
        baseVersion = baseVersion,
    )

    @Test
    fun anItemWithNoDocumentYetIsUploaded() {
        assertEquals(UploadCheck.Write, ItemConflict.checkUpload(item(baseVersion = null), remote = null))
    }

    @Test
    fun anEditIsUploadedWhenNobodyElseSavedTheItem() {
        val local = item(name = "Oat milk", baseVersion = "v1")
        val remote = item(baseVersion = "v1", syncState = ItemEntity.SYNC_SYNCED)

        assertEquals(UploadCheck.Write, ItemConflict.checkUpload(local, remote))
    }

    @Test
    fun aRoommatesDifferentSaveIsAConflict() {
        val local = item(name = "Oat milk", baseVersion = "v1")
        val remote = item(name = "Soy milk", baseVersion = "v2", syncState = ItemEntity.SYNC_SYNCED)

        assertEquals(UploadCheck.Conflict(remote), ItemConflict.checkUpload(local, remote))
    }

    @Test
    fun aRoommatesSaveOfTheSameThingIsNotAConflict() {
        val local = item(quantity = 2, baseVersion = "v1")
        val remote = item(quantity = 2, baseVersion = "v2", syncState = ItemEntity.SYNC_SYNCED)

        assertEquals(UploadCheck.AlreadyCurrent("v2"), ItemConflict.checkUpload(local, remote))
    }

    @Test
    fun anUploadThatAlreadyWentThroughIsNotAConflict() {
        // The upload reached Firestore but the phone never noted the new version: same content, new version.
        val local = item(name = "Oat milk", baseVersion = "v1")
        val remote = item(name = "Oat milk", baseVersion = "mine", syncState = ItemEntity.SYNC_SYNCED)

        assertEquals(UploadCheck.AlreadyCurrent("mine"), ItemConflict.checkUpload(local, remote))
    }

    @Test
    fun itemsWithoutVersionsNeverClash() {
        val local = item(name = "Oat milk", baseVersion = null)
        val remote = item(name = "Soy milk", baseVersion = null, syncState = ItemEntity.SYNC_SYNCED)

        assertEquals(UploadCheck.Write, ItemConflict.checkUpload(local, remote))
    }

    @Test
    fun aVersionedSaveOverAnUnversionedRowIsAConflict() {
        val local = item(name = "Oat milk", baseVersion = null)
        val remote = item(name = "Soy milk", baseVersion = "v2", syncState = ItemEntity.SYNC_SYNCED)

        assertEquals(UploadCheck.Conflict(remote), ItemConflict.checkUpload(local, remote))
    }

    @Test
    fun differentItemsAreCheckedOnTheirOwn() {
        // Phone A saved the milk; this phone edited the milk and, separately, some eggs.
        val milk = item(id = "milk", name = "Oat milk", baseVersion = "v1")
        val milkOnServer = item(id = "milk", name = "Soy milk", baseVersion = "v2")
        val eggs = item(id = "eggs", name = "Eggs", quantity = 6, baseVersion = "e1")
        val eggsOnServer = item(id = "eggs", name = "Eggs", quantity = 12, baseVersion = "e1")

        assertTrue(ItemConflict.checkUpload(milk, milkOnServer) is UploadCheck.Conflict)
        assertEquals(UploadCheck.Write, ItemConflict.checkUpload(eggs, eggsOnServer))
    }

    @Test
    fun contentIgnoresTimesVersionsAndSyncState() {
        val a = item(baseVersion = "v1", syncState = ItemEntity.SYNC_PENDING)
        val b = item(baseVersion = "v9", syncState = ItemEntity.SYNC_SYNCED).copy(updatedAt = 9_999L, photoPath = "/p.jpg")

        assertTrue(ItemConflict.sameContent(a, b))
    }

    @Test
    fun contentDiffersInEveryFieldTheUserCanChange() {
        val base = item()
        listOf(
            base.copy(name = "Cream"),
            base.copy(expiresOn = 20_401L),
            base.copy(dateKind = ItemEntity.DATE_KIND_USE_BY),
            base.copy(location = "Top shelf"),
            base.copy(quantity = 2),
            base.copy(usedUnits = 1),
            base.copy(status = ItemEntity.STATUS_USED),
        ).forEach { assertFalse(it.toString(), ItemConflict.sameContent(base, it)) }
    }

    @Test
    fun aDownloadReplacesAMissingOrSyncedRow() {
        assertTrue(ItemConflict.downloadReplaces(null))
        assertTrue(ItemConflict.downloadReplaces(item(syncState = ItemEntity.SYNC_SYNCED)))
    }

    @Test
    fun aDownloadNeverReplacesAnEditThatIsWaiting() {
        assertFalse(ItemConflict.downloadReplaces(item(syncState = ItemEntity.SYNC_PENDING)))
    }
}

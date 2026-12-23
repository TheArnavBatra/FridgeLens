package com.cs407.fridgelens.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Two accounts on one phone keep separate fridges, and nothing is lost by switching. */
@RunWith(AndroidJUnit4::class)
class PerAccountDatabaseTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alice = "test-alice-" + UUID.randomUUID()
    private val bob = "test-bob-" + UUID.randomUUID()

    @After
    fun tearDown() {
        listOf(alice, bob).forEach { uid ->
            FridgeLensDatabase.forUser(context, uid).close()
            context.deleteDatabase(FridgeLensDatabase.fileName(uid))
        }
    }

    private fun item(id: String, shared: Boolean) = ItemEntity(
        id = id,
        name = id,
        expiresOn = 20_000,
        addedByName = "Test",
        location = "Fridge",
        shared = shared,
        createdAt = 1_000L,
        updatedAt = 1_000L
    )

    @Test
    fun eachAccountHasItsOwnFridge_andKeepsItAcrossSwitches() = runBlocking {
        val aliceDb = FridgeLensDatabase.forUser(context, alice)
        aliceDb.itemDao().upsert(item("alice-private", shared = false))
        aliceDb.itemDao().upsert(item("alice-pending", shared = true))

        // Bob signs in on the same phone: he sees none of Alice's items.
        val bobDb = FridgeLensDatabase.forUser(context, bob)
        assertNotSame(aliceDb, bobDb)
        assertTrue(bobDb.itemDao().observeAll().first().isEmpty())
        bobDb.itemDao().upsert(item("bob-milk", shared = true))

        // Alice comes back: her private item and her not-yet-uploaded item are still there.
        val aliceAgain = FridgeLensDatabase.forUser(context, alice)
        assertSame(aliceDb, aliceAgain)
        assertEquals(
            setOf("alice-private", "alice-pending"),
            aliceAgain.itemDao().observeAll().first().map { it.id }.toSet()
        )
        assertEquals(1, aliceAgain.itemDao().pendingSync().count { it.shared })
    }
}

package com.cs407.fridgelens.notifications

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.cs407.fridgelens.data.account.CurrentAccount
import com.cs407.fridgelens.data.local.FridgeLensDatabase
import com.cs407.fridgelens.data.local.ItemEntity
import com.cs407.fridgelens.data.settings.ReminderSettings
import com.cs407.fridgelens.data.settings.ReminderStore
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Runs the real worker against a real Room database (AC-18), using a
 * test-only account's database so the phone's own fridge is left alone.
 */
@RunWith(AndroidJUnit4::class)
class ExpiryCheckWorkerTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    // A test-only account, so the phone's real fridge is never touched.
    private val dao = FridgeLensDatabase.forUser(context, TEST_UID).itemDao()
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val store by lazy { ReminderStore.get(context) }
    private val today = LocalDate.now()
    private val testId = "expiry-check-worker-test"

    @Before
    fun setUp() = runBlocking {
        CurrentAccount.uid = { TEST_UID }
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        dao.upsert(
            ItemEntity(
                id = testId,
                name = "Test yogurt",
                expiresOn = today.plusDays(1).toEpochDay(),
                addedByName = "Test",
                location = "Top shelf",
                shared = false,
                createdAt = 0L,
                updatedAt = 0L
            )
        )
        store.setEnabled(true)
        store.setDaysAhead(ReminderSettings.DEFAULT_DAYS_AHEAD)
        notifications.cancelAll()
    }

    @After
    fun tearDown() = runBlocking {
        CurrentAccount.uid = { FirebaseAuth.getInstance().currentUser?.uid }
        dao.delete(testId)
        store.setEnabled(true)
        store.setDaysAhead(ReminderSettings.DEFAULT_DAYS_AHEAD)
        notifications.cancelAll()
    }

    /**
     * Posting and cancelling reach the system a moment later, so wait up to
     * two seconds for the expected number of reminders before comparing.
     * Checking for none waits a fixed half second, so a late post still fails.
     */
    private fun shownCount(expected: Int): Int {
        if (expected == 0) Thread.sleep(500)
        val deadline = System.currentTimeMillis() + 2_000
        while (notifications.activeNotifications.size != expected && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
        }
        return notifications.activeNotifications.size
    }

    private fun run(force: Boolean): ListenableWorker.Result = runBlocking {
        TestListenableWorkerBuilder<ExpiryCheckWorker>(context)
            .setInputData(workDataOf(ExpiryCheckWorker.KEY_FORCE to force))
            .build()
            .doWork()
    }

    @Test
    fun itemFromRoom_isReminded_onlyOncePerDay() = runBlocking {
        store.setLastRemindedOn(today.minusDays(1))

        assertEquals(ListenableWorker.Result.success(), run(force = false))
        assertEquals(1, shownCount(1))
        assertEquals(today, store.lastRemindedOn())

        // The same day's second daily run must not post again.
        notifications.cancelAll()
        assertEquals(0, shownCount(0))
        run(force = false)
        assertEquals(0, shownCount(0))
    }

    @Test
    fun checkTheUserAskedFor_postsEvenIfAlreadyRemindedToday() = runBlocking {
        store.setLastRemindedOn(today)
        run(force = true)
        assertEquals(1, shownCount(1))
    }

    @Test
    fun nothingDue_postsNothing() = runBlocking {
        dao.delete(testId)
        store.setLastRemindedOn(today.minusDays(1))
        run(force = true)
        assertEquals(0, shownCount(0))
    }

    @Test
    fun remindersTurnedOff_postNothing() = runBlocking {
        store.setEnabled(false)
        run(force = true)
        assertEquals(0, shownCount(0))
    }

    @Test
    fun daysChosenInSettings_decideWhichItemsAreReminded() = runBlocking {
        dao.upsert(dao.getById(testId)!!.copy(expiresOn = today.plusDays(3).toEpochDay()))

        run(force = true)
        assertEquals("3 days away is outside the default 2", 0, shownCount(0))

        store.setDaysAhead(3)
        run(force = true)
        assertEquals(1, shownCount(1))
    }

    @Test
    fun signedOut_noReminderEvenThoughItemsStayOnThePhone() = runBlocking {
        CurrentAccount.uid = { null }
        run(force = true)
        assertEquals(0, shownCount(0))
    }

    private companion object {
        const val TEST_UID = "expiry-check-worker-test"
    }
}

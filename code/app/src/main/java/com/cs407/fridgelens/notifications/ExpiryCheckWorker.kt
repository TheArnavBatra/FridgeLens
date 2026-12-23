package com.cs407.fridgelens.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cs407.fridgelens.data.account.CurrentAccount
import com.cs407.fridgelens.data.inventory.RoomItemRepository
import com.cs407.fridgelens.data.settings.ReminderStore
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Runs once a day in the background, finds items in the Fridge list that
 * expire within the days chosen in Settings (two by default), and posts the
 * reminder (AC-18, AC-20). The daily run posts
 * at most one reminder per day; a check the user asks for (see
 * [ExpiryReminders.checkNow]) always posts so they see the result straight away.
 */
class ExpiryCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Signed out keeps the items on the phone, but nobody should be reminded about them.
        if (CurrentAccount.uid() == null) {
            ExpiryNotifier.notify(applicationContext, emptyList())
            return Result.success()
        }

        val store = ReminderStore.get(applicationContext)
        val settings = store.settings.first()
        if (!settings.enabled) {
            // Turned off in Settings (AC-20): also take down a reminder that is still showing.
            ExpiryNotifier.notify(applicationContext, emptyList())
            return Result.success()
        }

        val today = LocalDate.now()
        val items = RoomItemRepository.create(applicationContext)
            .observeActive()
            .first()
        val urgent = ExpiryReminderText.itemsToRemind(items, today, settings.daysAhead)

        val force = inputData.getBoolean(KEY_FORCE, false)
        if (!ExpiryReminderText.shouldPost(urgent.size, store.lastRemindedOn(), today, force)) {
            // Nothing due clears an old reminder about items that are gone now.
            if (urgent.isEmpty()) ExpiryNotifier.notify(applicationContext, urgent)
            return Result.success()
        }

        if (ExpiryNotifier.notify(applicationContext, urgent)) store.setLastRemindedOn(today)
        return Result.success()
    }

    companion object {
        const val KEY_FORCE = "force"
    }
}

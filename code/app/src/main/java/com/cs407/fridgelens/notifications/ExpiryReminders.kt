package com.cs407.fridgelens.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Schedules the daily expiry check with WorkManager. */
object ExpiryReminders {

    private const val DAILY_WORK = "expiry_check_daily"
    private const val NOW_WORK = "expiry_check_now"

    /** 9 AM is early enough to plan the day's meals around what needs using. */
    private val reminderTime: LocalTime = LocalTime.of(9, 0)

    /** Safe to call on every launch; an existing schedule is kept. */
    fun schedule(context: Context) {
        val delay = ExpiryReminderText.delayUntil(reminderTime, LocalDateTime.now())
        val request = PeriodicWorkRequestBuilder<ExpiryCheckWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay.toMinutes(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /**
     * Runs the check right away, used after the user turns reminders on so they see one immediately.
     * It skips the once-a-day limit, since the user asked for it.
     */
    fun checkNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<ExpiryCheckWorker>()
            .setInputData(workDataOf(ExpiryCheckWorker.KEY_FORCE to true))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NOW_WORK, ExistingWorkPolicy.REPLACE, request)
    }
}

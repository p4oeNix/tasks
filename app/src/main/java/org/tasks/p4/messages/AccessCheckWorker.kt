package org.tasks.p4.messages

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.tasks.analytics.Firebase
import org.tasks.injection.BaseWorker

/** Checks once a day that the reminders can still be shown on time. */
@HiltWorker
class AccessCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    firebase: Firebase,
    private val messages: ImportantMessages,
) : BaseWorker(context, workerParams, firebase) {

    override suspend fun run(): Result {
        messages.notifyIfNeeded()
        return Result.success()
    }
}

package org.tasks.p4.drive

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import org.tasks.analytics.Firebase
import org.tasks.injection.BaseWorker

/** Makes the automatic copies when the phone has an Internet connection. */
@HiltWorker
class DriveCopyWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    firebase: Firebase,
    private val copies: DriveCopies,
) : BaseWorker(context, workerParams, firebase) {

    override suspend fun run(): Result {
        if (copies.runAutomatic()) {
            return Result.retry()
        }
        copies.schedule()
        return Result.success()
    }
}

package lk.kdu.ac.mc.edureachcensus.sync // Package declaration for background sync classes

import android.content.Context // Import for accessing application context
import androidx.work.CoroutineWorker // Import for coroutine-based background workers
import androidx.work.WorkerParameters // Import for worker configuration parameters
import lk.kdu.ac.mc.edureachcensus.repository.EduReachRepository // Import the data repository
import lk.kdu.ac.mc.edureachcensus.utils.NetworkUtils // Import utility for network checks

/**
 * Worker class responsible for synchronizing data with the server in the background.
 * Extends CoroutineWorker to perform asynchronous operations safely.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    // Initialize the repository using the application context
    private val repository = EduReachRepository(context)

    // The main execution block of the worker
    override suspend fun doWork(): Result {
        return try {
            // Check if there is an active internet connection before syncing
            if (NetworkUtils.isNetworkAvailable(applicationContext)) {
                // Call the repository method to synchronize all pending surveys
                repository.syncAllSurveys()
                // Return success if the operation completed without exceptions
                Result.success()
            } else {
                // If no network, tell WorkManager to retry this task later
                Result.retry()
            }
        } catch (e: Exception) {
            // If an unexpected error occurs, mark the task as failed
            Result.failure()
        }
    }
}

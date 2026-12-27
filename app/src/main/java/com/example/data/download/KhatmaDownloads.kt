package com.example.data.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.model.Reciter
import java.io.IOException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class KhatmaDownloads(private val context: Context) {
    private val work get() = WorkManager.getInstance(context)
    private val files = SurahDownloadManager.get(context)
    private fun key(id: String) = "khatma-download-$id"

    val sizes: Map<String, List<Long>> by lazy {
        context.assets.open("khatma-sizes.txt").bufferedReader().useLines { lines ->
            lines.associate { row ->
                val fields = row.split(' ')
                fields.first() to fields.drop(1).map(String::toLong).also { require(it.size == 114) }
            }
        }
    }
    fun remaining(id: String) = sizes[id]?.let { files.remainingBytes(id, it) } ?: 0L
    fun available() = context.filesDir.usableSpace
    fun jobs(id: String) = work.getWorkInfosForUniqueWorkFlow(key(id))

    fun start(reciter: Reciter): Boolean {
        val remaining = remaining(reciter.id)
        if (remaining + RESERVE_BYTES > available()) return false
        val request = OneTimeWorkRequestBuilder<KhatmaDownloadWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf("id" to reciter.id, "name" to reciter.name, "url" to reciter.serverUrl))
            .build()
        work.enqueueUniqueWork(key(reciter.id), ExistingWorkPolicy.KEEP, request)
        return true
    }

    fun pause(id: String) {
        val stop = work.cancelUniqueWork(key(id))
        stop.result.addListener({ files.stopBatchFile(id) }, java.util.concurrent.Executor { it.run() })
    }

    companion object { const val RESERVE_BYTES = 20_000_000L }
}

class KhatmaDownloadWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        batchLock.withLock { download() }
    }

    private companion object { val batchLock = Mutex() }

    private suspend fun download(): Result {
        val id = inputData.getString("id") ?: return Result.failure()
        val name = inputData.getString("name") ?: return Result.failure()
        val url = inputData.getString("url") ?: return Result.failure()
        val reciter = Reciter(id = id, name = name, nationality = "", serverUrl = url)
        val files = SurahDownloadManager.get(ctx)
        val batches = KhatmaDownloads(ctx)
        val expected = batches.sizes[id] ?: return Result.failure()
        val pending = missingSurahs { files.isDownloaded(id, it) }
        if (pending.isEmpty()) return Result.success()
        if (batches.remaining(id) + KhatmaDownloads.RESERVE_BYTES > batches.available()) {
            return Result.failure(workDataOf("noSpace" to true))
        }

        try { setForeground(notification(name, 114 - pending.size)) } catch (_: Exception) {}
        val failed = mutableListOf<Int>()
        var completed = 114 - pending.size
        for (n in pending) {
            if (isStopped) return Result.retry()
            if (expected[n - 1] + KhatmaDownloads.RESERVE_BYTES > batches.available()) {
                return Result.failure(workDataOf("noSpace" to true))
            }
            setProgress(workDataOf("surah" to n))
            try {
                files.fetch(reciter, n, paused = { isStopped }, fromBatch = true)
                completed++
                if (completed % 4 == 0) {
                    try { setForeground(notification(name, completed)) } catch (_: Exception) {}
                }
            } catch (_: DownloadSpaceException) {
                return Result.failure(workDataOf("noSpace" to true))
            } catch (e: HttpDownloadException) {
                if ((e.code >= 500 || e.code == 429) && runAttemptCount < 3) return Result.retry()
                failed += n
            } catch (_: IOException) {
                // The next WorkManager attempt sees only what's still missing. No completed file is fetched again.
                if (isStopped || runAttemptCount < 3) return Result.retry()
                failed += n
            }
        }
        return if (failed.isEmpty()) Result.success() else Result.failure(workDataOf("failed" to failed.toIntArray()))
    }

    private fun notification(name: String, completed: Int): ForegroundInfo {
        val channel = "khatma_download"
        val manager = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel(channel, "تنزيل الختمة", NotificationManager.IMPORTANCE_LOW)
        )
        val notification = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("جارٍ تنزيل الختمة")
            .setContentText("$name • $completed من 114")
            .setProgress(114, completed, false)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .build()
        val notificationId = 26_310 + (inputData.getString("id").orEmpty().hashCode() and 0x7fff)
        return if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(notificationId, notification)
    }
}

internal fun missingSurahs(downloaded: (Int) -> Boolean): List<Int> = (1..114).filterNot(downloaded)

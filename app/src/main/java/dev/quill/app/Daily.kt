package dev.quill.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Tiny settings store (daily quote on/off and the hour). */
class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("quill", Context.MODE_PRIVATE)
    var dailyOn: Boolean
        get() = sp.getBoolean("daily_on", false)
        set(v) { sp.edit().putBoolean("daily_on", v).apply() }
    var hour: Int
        get() = sp.getInt("daily_hour", 9)
        set(v) { sp.edit().putInt("daily_hour", v.coerceIn(0, 23)).apply() }
    var sortName: String
        get() = sp.getString("sort", "NEWEST") ?: "NEWEST"
        set(v) { sp.edit().putString("sort", v).apply() }
    var cardStyle: String
        get() = sp.getString("card_style", "DARK") ?: "DARK"
        set(v) { sp.edit().putString("card_style", v).apply() }
}

/** Picks a random quote from the library once a day and shows it as a notification. */
class DailyWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val q = QuillDb.get(applicationContext).dao().random() ?: return Result.success()
        Notify.show(applicationContext, q)
        return Result.success()
    }
}

object Daily {
    private const val NAME = "daily_quote"

    fun schedule(ctx: Context, hour: Int) {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val delay = next.timeInMillis - now.timeInMillis
        val req = PeriodicWorkRequestBuilder<DailyWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(ctx.applicationContext)
            .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx.applicationContext).cancelUniqueWork(NAME)
    }
}

object Notify {
    private const val CHANNEL = "daily_quote"

    @SuppressLint("MissingPermission")
    fun show(ctx: Context, q: Quote) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Daily quote", NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(ctx, MainActivity::class.java).apply {
            putExtra("quote_id", q.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, q.id.toInt(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val who = attribution(q)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(if (who.isEmpty()) "Quote of the day" else who)
            .setContentText(q.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(q.text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(1, n)
    }
}

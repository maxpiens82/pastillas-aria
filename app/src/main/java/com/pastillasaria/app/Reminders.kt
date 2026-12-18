package com.pastillasaria.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDateTime

object Reminders {
    const val CHANNEL = "tomas"
    const val NOTIF_ID = 1
    const val TEST_ID = 2
    private const val COLOR = 0xFFE8735A.toInt()

    /** Minutos después de la hora en que se vuelve a avisar si no se marcó. */
    private val OFFSETS = listOf(0L, 30L, 60L, 120L, 180L)

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            val ch = NotificationChannel(CHANNEL, "Pastillas de Arya", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisos para darle la pastilla a Arya"
                enableVibration(true)
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun alarmIntent(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, AlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun nextAlarm(doses: List<Dose>, given: Map<Int, Long>, now: LocalDateTime): LocalDateTime? =
        doses.filter { !given.containsKey(it.index) }.flatMap { d ->
            val next = doses.getOrNull(d.index + 1)?.time
            OFFSETS.map { d.time.plusMinutes(it) }
                .filter { t -> t.isAfter(now) && (next == null || t.isBefore(next)) }
        }.minOrNull()

    /** Programa la próxima alarma (una sola a la vez). */
    fun reschedule(ctx: Context) {
        val store = Store(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(ctx)
        am.cancel(pi)
        val cfg = store.config() ?: return
        val doses = Schedule.build(cfg)
        val at = nextAlarm(doses, store.given(), LocalDateTime.now().plusSeconds(30)) ?: return
        val ms = at.toMillis()
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        }
    }

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun givenAction(ctx: Context, index: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, 1000 + index,
        Intent(ctx, GivenReceiver::class.java).putExtra("index", index),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    @SuppressLint("MissingPermission")
    fun notifyDose(ctx: Context, dose: Dose, total: Int, late: Boolean) {
        if (!canNotify(ctx)) return
        ensureChannel(ctx)
        val title = if (late) "⏰ Arya todavía no tomó la pastilla" else "💊 Hora de la pastilla de Arya"
        val text = "Dale ½ pastilla de Ocladerm. Después tocá «Ya se la di»."
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_paw)
            .setColor(COLOR)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$text\nToma ${dose.index + 1} de $total."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .addAction(0, "Ya se la di ✓", givenAction(ctx, dose.index))
            .build()
        NotificationManagerCompat.from(ctx).notify(NOTIF_ID, n)
    }

    @SuppressLint("MissingPermission")
    fun testNotification(ctx: Context) {
        if (!canNotify(ctx)) return
        ensureChannel(ctx)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_paw)
            .setColor(COLOR)
            .setContentTitle("🐾 ¡Así se ven los avisos!")
            .setContentText("Cuando sea la hora te llega uno así.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Cuando sea la hora te llega uno así. Le das la pastilla a Arya y tocás «Ya se la di». Probá tocarlo ahora."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .addAction(0, "Ya se la di ✓", givenAction(ctx, -1))
            .build()
        NotificationManagerCompat.from(ctx).notify(TEST_ID, n)
    }

    fun cancelNotifications(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(NOTIF_ID)
        NotificationManagerCompat.from(ctx).cancel(TEST_ID)
    }

    fun canNotify(ctx: Context): Boolean {
        val perm = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return perm && NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    fun openNotificationSettings(ctx: Context) {
        val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }.onFailure { openAppSettings(ctx) }
    }

    fun openAppSettings(ctx: Context) {
        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }
    }

    fun batteryOk(ctx: Context): Boolean =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    @SuppressLint("BatteryLife")
    fun requestBattery(ctx: Context) {
        val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + ctx.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(i) }.onFailure { openAppSettings(ctx) }
    }
}

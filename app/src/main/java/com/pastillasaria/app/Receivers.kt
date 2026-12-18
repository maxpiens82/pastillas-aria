package com.pastillasaria.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDateTime

/** Suena la alarma: si hay una toma pendiente, avisa. Después programa la siguiente. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val store = Store(ctx)
        val cfg = store.config() ?: return
        val doses = Schedule.build(cfg)
        val given = store.given()
        val now = LocalDateTime.now().plusMinutes(1)
        val idx = doses.indices.firstOrNull {
            val s = Schedule.status(doses, it, given, now)
            s == Status.DUE || s == Status.LATE
        }
        if (idx != null) {
            val late = java.time.Duration.between(doses[idx].time, now).toMinutes() > 20
            Reminders.notifyDose(ctx, doses[idx], doses.size, late)
        }
        Reminders.reschedule(ctx)
    }
}

/** Botón «Ya se la di» de la notificación. */
class GivenReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val i = intent.getIntExtra("index", -1)
        if (i >= 0) Store(ctx).markGiven(i)
        Reminders.cancelNotifications(ctx)
        Reminders.reschedule(ctx)
    }
}

/** Después de reiniciar el teléfono o cambiar la hora, vuelve a programar los avisos. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Reminders.reschedule(ctx)
    }
}

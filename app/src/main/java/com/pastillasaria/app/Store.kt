package com.pastillasaria.app

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

class Store(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("aria", Context.MODE_PRIVATE)

    val onboarded: Boolean get() = p.getBoolean("onboarded", false)
    fun setOnboarded(v: Boolean) {
        p.edit().putBoolean("onboarded", v).commit()
    }

    fun config(): Config? {
        val sd = p.getString("startDate", null) ?: return null
        val min = p.getInt("morningMin", 8 * 60)
        return Config(
            startDate = LocalDate.parse(sd),
            startSlot = runCatching { Slot.valueOf(p.getString("startSlot", "MORNING")!!) }.getOrDefault(Slot.MORNING),
            morning = LocalTime.of(min / 60, min % 60),
            weekdays = (p.getString("weekdays", "1,4") ?: "1,4").split(",").filter { it.isNotBlank() }.map { it.trim().toInt() },
        )
    }

    fun saveConfig(c: Config) {
        p.edit()
            .putString("startDate", c.startDate.toString())
            .putString("startSlot", c.startSlot.name)
            .putInt("morningMin", c.morning.hour * 60 + c.morning.minute)
            .putString("weekdays", c.weekdays.joinToString(","))
            .commit()
    }

    fun given(): Map<Int, Long> {
        val o = runCatching { JSONObject(p.getString("given", "{}")!!) }.getOrElse { JSONObject() }
        val m = mutableMapOf<Int, Long>()
        o.keys().forEach { k -> m[k.toInt()] = o.getLong(k) }
        return m
    }

    fun saveGiven(m: Map<Int, Long>) {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k.toString(), v) }
        p.edit().putString("given", o.toString()).commit()
    }

    fun markGiven(i: Int, at: Long = System.currentTimeMillis()) = saveGiven(given() + (i to at))
    fun unmark(i: Int) = saveGiven(given() - i)
}

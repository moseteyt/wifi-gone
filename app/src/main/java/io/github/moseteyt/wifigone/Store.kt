package io.github.moseteyt.wifigone

import android.content.Context
import android.content.SharedPreferences

/** What the app remembers: the settings and where it was. Nothing about which networks. */
class Store(context: Context) {
    val prefs: SharedPreferences = context.getSharedPreferences("wifi-gone", Context.MODE_PRIVATE)

    var watching: Boolean
        get() = prefs.getBoolean("watching", false)
        set(value) = prefs.edit().putBoolean("watching", value).apply()

    var delaySeconds: Int
        get() = prefs.getInt("delay", 20)
        set(value) = prefs.edit().putInt("delay", value).apply()

    var tellBack: Boolean
        get() = prefs.getBoolean("tell_back", false)
        set(value) = prefs.edit().putBoolean("tell_back", value).apply()

    var tellSwitchedOff: Boolean
        get() = prefs.getBoolean("tell_switched_off", false)
        set(value) = prefs.edit().putBoolean("tell_switched_off", value).apply()

    val rules get() = Rules(delaySeconds * 1_000L, tellBack, tellSwitchedOff)

    var state: State
        get() = State(
            Phase.entries.firstOrNull { it.name == prefs.getString("phase", null) } ?: Phase.AWAY,
            prefs.getLong("lost_at", 0),
            prefs.getBoolean("told", false),
        )
        set(value) = prefs.edit()
            .putString("phase", value.phase.name).putLong("lost_at", value.lostAt).putBoolean("told", value.told).apply()
}

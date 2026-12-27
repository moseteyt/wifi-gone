package io.github.moseteyt.wifigone

import android.app.Activity
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.content.res.Configuration
import android.net.wifi.WifiManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.view.View
import android.widget.Switch
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** Takes the Wi-Fi away from a real (emulated) phone and watches what the app says. */
@RunWith(AndroidJUnit4::class)
class WifiGoneTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val store = Store(context)
    private lateinit var activity: Activity

    @Before
    fun fresh() {
        shell("mkdir -p $SHOTS")
        wifi(true)
        if (Build.VERSION.SDK_INT >= 33) shell("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
        shell("dumpsys deviceidle whitelist +${context.packageName}")
        context.getSystemService(NotificationManager::class.java).cancelAll()
        store.prefs.edit().clear().commit()
        store.delaySeconds = 0
    }

    @After
    fun tidyUp() {
        WatchService.ask(context, WatchService.ACTION_STOP)
        wifi(true)
    }

    @Test
    fun warnsWhenTheWifiGoesAndWhenItIsBack() {
        store.tellSwitchedOff = true // The only way to lose it in an emulator is to switch it off.
        open()
        instrumentation.runOnMainSync { activity.findViewById<Switch>(R.id.tell_back).performClick() }
        assertTrue(store.tellBack)
        startOnWifi()
        shot("on")

        wifi(false)
        waitFor("the warning") { alert() == context.getString(R.string.gone_title) }
        assertEquals(Phase.AWAY, store.state.phase)
        waitFor("the screen to say so") { text(R.id.status) == context.getString(R.string.status_away) }
        shell("cmd statusbar expand-notifications")
        shot("gone")
        shell("cmd statusbar collapse")

        wifi(true)
        waitFor("the good news", seconds = 90) { alert() == context.getString(R.string.back_title) }
        waitFor("the screen to say so") { text(R.id.status) == context.getString(R.string.status_on) }

        click(R.id.toggle)
        waitFor("the watch to stop") { !store.watching && notices().none { it.id == Notices.ID_WATCH } }
    }

    @Test
    fun saysNothingWhenItIsSwitchedOffByHand() {
        open()
        startOnWifi()
        wifi(false)
        waitFor("the app to notice") { store.state.phase == Phase.AWAY }
        Thread.sleep(2_000)
        assertEquals(null, alert())
        assertTrue(!store.state.told)
    }

    @Test
    fun theTestWarningIsShown() {
        open()
        click(R.id.test)
        waitFor("the test warning") { alert() == context.getString(R.string.test_title) }
    }

    @Test
    fun keepsTheSettingsWhenTheScreenTurns() {
        open()
        instrumentation.runOnMainSync {
            activity.findViewById<Switch>(R.id.tell_switched_off).performClick()
            activity.recreate()
        }
        instrumentation.waitForIdleSync()
        assertTrue(store.tellSwitchedOff)
        assertEquals("the wait has not changed by itself", 0, store.delaySeconds)
    }

    @Test
    fun speaksSpanish() {
        assumeTrue("Android can only change the language of one app since version 13", Build.VERSION.SDK_INT >= 33)
        val spanish = context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(Locale("es")) })
        shell("cmd locale set-app-locales ${context.packageName} --locales es-ES")
        try {
            open()
            click(R.id.toggle)
            waitFor("the Spanish “on Wi-Fi”", seconds = 90) { text(R.id.status) == spanish.getString(R.string.status_on) }
            shot("on-es")
        } finally {
            shell("cmd locale set-app-locales ${context.packageName} --locales en-US")
        }
    }

    // ---- Tools ------------------------------------------------------------------------------

    private fun wifi(on: Boolean) {
        if (Build.VERSION.SDK_INT >= 28) shell("svc wifi ${if (on) "enable" else "disable"}")
        else @Suppress("DEPRECATION") assertTrue(context.getSystemService(WifiManager::class.java).setWifiEnabled(on))
    }

    private fun startOnWifi() {
        click(R.id.toggle)
        waitFor("the watch to start on Wi-Fi", seconds = 90) { store.watching && store.state.phase == Phase.ON }
        waitFor("the screen to say so") { text(R.id.status) == context.getString(R.string.status_on) }
    }

    private fun open() {
        activity = instrumentation.startActivitySync(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
    }

    private fun click(id: Int) = instrumentation.runOnMainSync { activity.findViewById<View>(id).performClick() }

    private fun text(id: Int): String {
        var text = ""
        instrumentation.runOnMainSync { text = activity.findViewById<TextView>(id).text.toString() }
        return text
    }

    private fun notices() = context.getSystemService(NotificationManager::class.java).activeNotifications

    private fun alert(): String? =
        notices().firstOrNull { it.id == Notices.ID_ALERT }?.notification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()

    private fun waitFor(what: String, seconds: Int = 20, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + seconds * 1_000
        while (!condition()) {
            if (System.currentTimeMillis() > end) throw AssertionError("Waited $seconds s for $what. State: ${store.state}, alert: ${alert()}")
            Thread.sleep(100)
        }
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .bufferedReader().use { it.readText() }

    private fun shot(name: String) {
        Thread.sleep(3_000)
        shell("screencap -p $SHOTS/$name.png")
    }

    private companion object {
        const val SHOTS = "/data/local/tmp/shots"
    }
}

package io.github.moseteyt.wifigone

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity(), SharedPreferences.OnSharedPreferenceChangeListener {
    private lateinit var store: Store
    private lateinit var notices: Notices

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        notices = Notices(this)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.toggle).setOnClickListener {
            if (store.watching) WatchService.ask(this, WatchService.ACTION_STOP) else allowNotifications(REQUEST_START)
        }
        findViewById<Button>(R.id.test).setOnClickListener { allowNotifications(REQUEST_TEST) }
        findViewById<Button>(R.id.sound).setOnClickListener { openSound() }
        findViewById<Button>(R.id.fix_notices).setOnClickListener {
            go(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
        findViewById<Button>(R.id.fix_battery).setOnClickListener { askForBattery() }
        setUpDelay()
        findViewById<Switch>(R.id.tell_back).apply {
            isChecked = store.tellBack
            setOnCheckedChangeListener { _, on -> store.tellBack = on }
        }
        findViewById<Switch>(R.id.tell_switched_off).apply {
            isChecked = store.tellSwitchedOff
            setOnCheckedChangeListener { _, on -> store.tellSwitchedOff = on }
        }
    }

    override fun onResume() {
        super.onResume()
        store.prefs.registerOnSharedPreferenceChangeListener(this)
        // If the system killed the watch (some brands do), opening the app brings it back.
        if (store.watching) WatchService.ask(this, WatchService.ACTION_RESUME)
        show()
    }

    override fun onPause() {
        store.prefs.unregisterOnSharedPreferenceChangeListener(this)
        super.onPause()
    }

    override fun onSharedPreferenceChanged(prefs: SharedPreferences, key: String?) = show()

    private fun show() {
        val watching = store.watching
        val phase = store.state.phase
        findViewById<TextView>(R.id.status).setIfNew(if (watching) notices.title(phase) else getString(R.string.status_stopped))
        findViewById<TextView>(R.id.detail).setIfNew(
            getString(
                when {
                    !watching -> R.string.detail_stopped
                    phase == Phase.ON -> R.string.detail_on
                    phase == Phase.LOST -> R.string.detail_lost
                    else -> R.string.detail_away
                },
            ),
        )
        findViewById<View>(R.id.status_card).setBackgroundResource(
            if (!watching) R.drawable.card_off else if (phase == Phase.ON) R.drawable.card_ok else R.drawable.card_alert,
        )
        findViewById<Button>(R.id.toggle).setText(if (watching) R.string.stop else R.string.start)
        val battery = !getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        findViewById<View>(R.id.notices_card).visibility = visibleIf(watching && notices.blocked())
        findViewById<View>(R.id.battery_card).visibility = visibleIf(watching && battery)
    }

    private fun visibleIf(yes: Boolean) = if (yes) View.VISIBLE else View.GONE

    /** Setting the same text again would make a screen reader repeat it. */
    private fun TextView.setIfNew(value: String) {
        if (text.toString() != value) text = value
    }

    private fun setUpDelay() {
        val seconds = resources.getIntArray(R.array.delay_seconds)
        findViewById<Spinner>(R.id.delay).apply {
            adapter = ArrayAdapter.createFromResource(this@MainActivity, R.array.delay_names, android.R.layout.simple_spinner_item)
                .apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            setSelection(seconds.indexOf(store.delaySeconds).coerceAtLeast(0))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    store.delaySeconds = seconds[position]
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
    }

    private fun allowNotifications(request: Int) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) proceed(request)
        else requestPermissions(arrayOf(permission), request)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        proceed(requestCode)
    }

    private fun proceed(request: Int) {
        if (request == REQUEST_START) WatchService.ask(this, WatchService.ACTION_START) else notices.test()
        // Refused: say it now instead of failing in silence the day it matters.
        if (notices.blocked()) findViewById<View>(R.id.notices_card).visibility = View.VISIBLE
    }

    private fun openSound() = go(
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, Notices.ALERT),
    )

    @SuppressLint("BatteryLife") // Watching without a pause is all this app does, and the user starts it.
    private fun askForBattery() = go(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.fromParts("package", packageName, null)),
    )

    private fun go(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        }
    }

    private companion object {
        const val REQUEST_START = 1
        const val REQUEST_TEST = 2
    }
}

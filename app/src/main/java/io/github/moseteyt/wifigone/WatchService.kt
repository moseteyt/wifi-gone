package io.github.moseteyt.wifigone

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager

/** Listens to the Wi-Fi. The decisions are in Rules.kt; this only carries them out. */
class WatchService : Service() {
    private lateinit var store: Store
    private lateinit var notices: Notices
    private lateinit var awake: PowerManager.WakeLock
    private lateinit var connectivity: ConnectivityManager
    private val handler = Handler(Looper.getMainLooper())
    private val due = Runnable { dispatch(Event.Due(now(), switchedOff())) }
    private val networks = mutableSetOf<Network>()

    private val wifi = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            networks += network
            dispatch(Event.Found)
        }

        override fun onLost(network: Network) {
            networks -= network
            if (networks.isEmpty()) dispatch(Event.Lost(now()))
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        notices = Notices(this)
        awake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WifiGone:wait")
            .apply { setReferenceCounted(false) }
        connectivity = getSystemService(ConnectivityManager::class.java)
        connectivity.registerNetworkCallback(
            NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) // Not a camera or a printer.
                .build(),
            wifi,
            handler,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        enterForeground()
        when (intent?.action) {
            ACTION_STOP -> {
                store.watching = false
                return leave()
            }
            // After turning the phone on, the Wi-Fi takes a while: that is not losing it.
            ACTION_START, ACTION_BOOT -> {
                if (intent.action == ACTION_START) store.watching = true
                store.state = State(if (networks.isEmpty()) Phase.AWAY else Phase.ON)
            }
        }
        if (!store.watching) return leave()
        // If the system killed the watch while on Wi-Fi and it is no longer there, it was lost meanwhile.
        if (networks.isEmpty()) dispatch(Event.Lost(now())) else dispatch(Event.Found)
        return START_STICKY
    }

    private fun dispatch(event: Event) {
        if (!store.watching) return
        val step = step(store.state, event, store.rules)
        store.state = step.state
        handler.removeCallbacks(due)
        if (step.checkAt != null) {
            // The processor must stay on, or the wait would last until somebody turns the screen on.
            val wait = (step.checkAt - now()).coerceIn(0, LONGEST_WAIT_MS)
            awake.acquire(wait + 5_000)
            handler.postDelayed(due, wait)
        } else {
            // Let the notification go out before the phone falls asleep.
            if (awake.isHeld) awake.acquire(2_000)
        }
        when (step.tell) {
            Tell.GONE -> notices.gone(mobileData())
            Tell.BACK -> notices.back()
            null -> if (event == Event.Found) notices.clearAlert()
        }
        notices.update(step.state.phase)
    }

    private fun switchedOff(): Boolean = getSystemService(WifiManager::class.java).wifiState
        .let { it == WifiManager.WIFI_STATE_DISABLED || it == WifiManager.WIFI_STATE_DISABLING }

    private fun mobileData(): Boolean = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        ?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

    private fun enterForeground() {
        val notice = notices.watching(store.state.phase)
        if (Build.VERSION.SDK_INT >= 34) startForeground(Notices.ID_WATCH, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(Notices.ID_WATCH, notice)
    }

    private fun leave(): Int {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        connectivity.unregisterNetworkCallback(wifi)
        handler.removeCallbacksAndMessages(null)
        if (awake.isHeld) awake.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun now() = System.currentTimeMillis()

    companion object {
        const val ACTION_START = "start"
        const val ACTION_STOP = "stop"
        const val ACTION_BOOT = "boot"
        const val ACTION_RESUME = "resume"
        const val LONGEST_WAIT_MS = 10 * 60_000L

        fun ask(context: Context, action: String) {
            context.startForegroundService(Intent(context, WatchService::class.java).setAction(action))
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Store(context).watching) return
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> WatchService.ask(context, WatchService.ACTION_BOOT)
            Intent.ACTION_MY_PACKAGE_REPLACED -> WatchService.ask(context, WatchService.ACTION_RESUME)
        }
    }
}

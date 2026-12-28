package `is`.jens.padel

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.garmin.android.connectiq.ConnectIQ
import com.garmin.android.connectiq.IQApp
import com.garmin.android.connectiq.IQDevice

/** One update from the watch: the full point log, so any single message is enough to catch up. */
data class Update(
    val id: Long, val firstServer: Int, val points: String, val elapsed: Long, val heartRate: Int,
    /** Which phone setup started this match; 0 if started on the watch. */
    val setupId: Long, val golden: Int, val need: Int,
)

/** Talks to the watch app through Garmin Connect. Callbacks are delivered on the main thread. */
class WatchLink(private val context: Context, private val message: () -> Map<String, Any>, private val onStatus: (String) -> Unit, private val onUpdate: (Update) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private val iq = ConnectIQ.getInstance(context, ConnectIQ.IQConnectType.WIRELESS)
    private val app = IQApp("ef9b2310fe4c4ca7a56cce1acaa706d6")
    private var ready = false
    private var devices = emptyList<IQDevice>()

    fun start() = iq.initialize(context, true, object : ConnectIQ.ConnectIQListener {
        override fun onSdkReady() { main.post { ready = true; attach() } }
        override fun onInitializeError(status: ConnectIQ.IQSdkErrorStatus) = status("Garmin Connect: $status")
        override fun onSdkShutDown() { ready = false }
    })

    private fun attach() = guarded {
        devices = iq.knownDevices.orEmpty()
        if (devices.isEmpty()) status("No watch paired in Garmin Connect")
        devices.forEach { d ->
            iq.registerForDeviceEvents(d) { dev, s ->
                status("${dev.friendlyName}: ${s.name.lowercase().replace('_', ' ')}")
                if (s == IQDevice.IQDeviceStatus.CONNECTED) main.post { sync() }
            }
            iq.registerForAppEvents(d, app) { _, _, data, _ -> data.orEmpty().forEach(::receive) }
        }
        sync()
    }

    /** Sends names, colours and any unconfirmed setup; the watch answers with the current match. */
    fun sync() {
        if (!ready) return
        devices.forEach { d -> guarded { iq.sendMessage(d, app, message()) { _, _, s -> Log.i(TAG, "sync: $s") } } }
    }

    /** Asks the watch to open the app; it shows a prompt there. */
    fun openOnWatch() {
        if (!ready) return
        devices.forEach { d -> guarded { iq.openApplication(d, app) { _, _, s -> Log.i(TAG, "open: $s") } } }
    }

    private fun receive(o: Any?) {
        val m = o as? Map<*, *> ?: return
        fun num(k: String) = (m[k] as? Number)?.toLong() ?: 0L
        val pts = m["pts"] as? String ?: return
        val u = Update(num("id"), num("fs").toInt(), pts, num("el"), num("hr").toInt(),
            num("sid"), (m["gold"] as? Number)?.toInt() ?: 3, (m["need"] as? Number)?.toInt() ?: 2)
        main.post { onUpdate(u) }
    }

    fun stop() { if (ready) guarded { iq.unregisterAllForEvents(); iq.shutdown(context) }; ready = false }

    private fun status(s: String) { main.post { onStatus(s) } }
    private fun guarded(block: () -> Unit) = try { block() } catch (e: Exception) {
        Log.w(TAG, e); status("Watch link error: ${e.javaClass.simpleName}")
    }
    private companion object { const val TAG = "PadelLink" }
}

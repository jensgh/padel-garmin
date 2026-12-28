package `is`.jens.padel

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("padel", MODE_PRIVATE) }
    private var update by mutableStateOf<Update?>(null)
    private var receivedAt by mutableLongStateOf(0L)
    private var status by mutableStateOf("Connecting to Garmin Connect…")
    private var setup by mutableStateOf(Setup())
    private var recent by mutableStateOf(emptyList<String>())
    /** Id of a match set up here that the watch has not confirmed yet, else 0. */
    private var pending by mutableLongStateOf(0L)
    private var link: WatchLink? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsets.Type.systemBars())
        }
        setup = Setup.load(prefs)
        recent = prefs.getString("recent", "")!!.split("\n").filter { it.isNotBlank() }
        pending = prefs.getLong("pending", 0)
        prefs.getString("pts", null)?.let { // last known score, until the watch answers
            update = Update(prefs.getLong("id", 0), prefs.getInt("fs", 0), it, prefs.getLong("el", 0), 0,
                prefs.getLong("sid", 0), prefs.getInt("mgold", 3), prefs.getInt("mneed", 2))
        }
        link = WatchLink(this, ::message, { status = it }, ::onUpdate).also { it.start() }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Ball, onPrimary = Ink, surface = Ink, background = Ink)) {
                var editing by remember { mutableStateOf(update == null) }
                val u = update
                BackHandler(enabled = editing && u != null) { editing = false }
                if (editing) {
                    val running = u != null && remember(u) { Match(u.firstServer, u.points, u.golden, u.need).winner == -1 }
                    SetupScreen(setup, recent, running, canClose = u != null, onClose = { editing = false },
                        onSave = { apply(it); link?.sync(); editing = false },
                        onStart = { start(it); editing = false })
                } else {
                    Scoreboard(u, receivedAt, status, pending != 0L, setup, { link?.sync() }, { editing = true })
                }
            }
        }
    }

    private fun message(): Map<String, Any> = buildMap {
        put("names", setup.names)
        put("c0", setup.colors[0]); put("c1", setup.colors[1])
        if (pending != 0L) {
            put("sid", pending.toInt()); put("srv", setup.server)
            put("gold", setup.golden); put("need", setup.need)
        }
    }

    private fun apply(s: Setup) {
        setup = s
        s.save(prefs)
        recent = (s.names.drop(2).filter { it.isNotBlank() } + recent).distinct().take(12)
        prefs.edit().putString("recent", recent.joinToString("\n")).apply()
    }

    private fun start(s: Setup) {
        apply(s)
        pending = System.currentTimeMillis() / 1000
        prefs.edit().putLong("pending", pending).apply()
        show(Update(pending, s.server / 2, if (s.server % 2 == 1) "s" else "", 0, 0, pending, s.golden, s.need))
        receivedAt = 0
        link?.openOnWatch()
        link?.sync()
    }

    private fun onUpdate(u: Update) {
        if (pending != 0L) {
            // Still the old match: the watch missed the new setup, so send it again.
            if (u.setupId != pending && u.id <= pending) { link?.sync(); return }
            pending = 0
            prefs.edit().putLong("pending", 0).apply()
        }
        receivedAt = SystemClock.elapsedRealtime()
        show(u)
    }

    private fun show(u: Update) {
        update = u
        prefs.edit().putLong("id", u.id).putInt("fs", u.firstServer).putString("pts", u.points).putLong("el", u.elapsed)
            .putLong("sid", u.setupId).putInt("mgold", u.golden).putInt("mneed", u.need).apply()
    }

    override fun onResume() { super.onResume(); link?.sync() }
    override fun onDestroy() { link?.stop(); super.onDestroy() }
}

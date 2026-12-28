package `is`.jens.padel

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val Ball = Color(0xFFD4E157)
val Ink = Color(0xFF0A0E14)
val Panel = Color(0xFF171D27)
val Muted = Color(0xFF93A0B4)

/** Made to be read from a few metres away: points, games and who serves. Tap for the controls. */
@Composable
fun Scoreboard(u: Update?, receivedAt: Long, status: String, waiting: Boolean, setup: Setup, onSync: () -> Unit, onSetup: () -> Unit) {
    val m = remember(u) { Match(u?.firstServer ?: 0, u?.points ?: "", u?.golden ?: 3, u?.need ?: 2) }
    var flipped by remember { mutableStateOf(false) }
    var controls by remember { mutableStateOf(false) }
    var touched by remember { mutableIntStateOf(0) }
    LaunchedEffect(controls, touched) { if (controls) { delay(6000); controls = false } }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { while (true) { now = SystemClock.elapsedRealtime(); delay(1000) } }
    // The watch reports at least every 15 s, so a long silence means the link is down.
    val live = receivedAt != 0L && now - receivedAt < 40_000

    var dismissed by remember(u?.id, u?.points) { mutableStateOf(false) }
    if (m.winner != -1 && !dismissed) {
        Victory(m, setup, onClose = { dismissed = true }, onNewMatch = onSetup)
        return
    }

    Box(Modifier.fillMaxSize().background(Ink).displayCutoutPadding().padding(6.dp)
        .clickable(remember { MutableInteractionSource() }, indication = null) { controls = !controls }) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp)) {
            (if (flipped) listOf(1, 0) else listOf(0, 1)).forEachIndexed { side, t -> TeamCard(m, t, side == 0, setup, Modifier.weight(1f)) }
        }
        if (!live && !waiting) Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp).size(12.dp).background(Color(0xFFFF5252), CircleShape))
        Banner(m, waiting, setup, Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
        AnimatedVisibility(controls, Modifier.align(Alignment.Center), enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.clip(CircleShape).background(Color.Black.copy(0.85f)).padding(12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Text(if (live) "Watch connected" else status, Modifier.padding(horizontal = 10.dp).widthIn(max = 260.dp), color = Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Pill("Reconnect") { touched++; onSync() }
                Pill("Swap sides") { touched++; flipped = !flipped }
                Pill("Match setup", Ink, Ball, onSetup)
            }
        }
    }
}

@Composable
private fun Banner(m: Match, waiting: Boolean, setup: Setup, modifier: Modifier) {
    val text = when {
        waiting -> "Open Padel Score on your watch"
        m.winner != -1 -> "Winner: ${setup.team(m.winner)}"
        m.changeEnds -> "Change ends"
        m.label == "GOLD" -> "Golden point"
        m.label == "TB" -> "Tie-break"
        m.label.startsWith("D") -> "Deuce ${m.label.drop(1)}"
        else -> ""
    }
    // Only for a moment, so it does not cover the score.
    var shown by remember { mutableStateOf("") }
    LaunchedEffect(text) { shown = text; if (!waiting) { delay(6000); shown = "" } }
    AnimatedContent(shown, modifier, transitionSpec = { fadeIn() + scaleIn(initialScale = 0.8f) togetherWith fadeOut() }, label = "banner") {
        if (it.isNotEmpty()) Text(it, Modifier.clip(CircleShape).background(Ball).padding(horizontal = 28.dp, vertical = 8.dp),
            color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

@Composable
private fun TeamCard(m: Match, t: Int, left: Boolean, setup: Setup, modifier: Modifier) {
    val base = teamColor(setup.colors[t])
    val serving = m.winner == -1 && m.server == t
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxHeight().clip(shape)
        .background(Brush.verticalGradient(listOf(lerp(base, Ink, 0.4f), lerp(base, Ink, 0.7f))))
        .border(4.dp, if (serving) Ball else Color.Transparent, shape).padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().weight(0.27f), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            val games = @Composable { BigText("${m.games[t]}", "0", Color.White, Modifier.fillMaxHeight().width(70.dp)) }
            if (!left) games()
            Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp), if (left) Alignment.Start else Alignment.End) {
                val name = if (serving) setup.player(t, m.serverPlayer).ifBlank { setup.team(t) } else setup.team(t)
                Row(Modifier.clip(CircleShape).background(if (serving) Ball else Color.Transparent).padding(horizontal = if (serving) 16.dp else 0.dp, vertical = 2.dp),
                    Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    if (serving) Box(Modifier.size(16.dp).background(Ink, CircleShape))
                    Text(name, color = if (serving) Ink else Color.White, fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.padding(horizontal = 4.dp), Arrangement.spacedBy(8.dp)) { // sets won
                    repeat(m.need) { Box(Modifier.size(20.dp).background(if (it < m.sets[t]) Color.White else Color.White.copy(0.22f), CircleShape)) }
                }
            }
            if (left) games()
        }
        AnimatedContent(m.pointText(t), Modifier.weight(0.73f).fillMaxWidth(), transitionSpec = { fadeIn() + scaleIn(initialScale = 0.85f) togetherWith fadeOut() }, label = "points") {
            BigText(it, "40", Color.White, Modifier.fillMaxSize())
        }
    }
}

/** Draws text as large as the space allows. Shorter texts keep the size that [reference] would get. */
@Composable
private fun BigText(text: String, reference: String, color: Color, modifier: Modifier) {
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.DEFAULT, 900, false) } }
    Canvas(modifier.semantics { contentDescription = text }) {
        fun bounds(s: String) = Rect().also { paint.textSize = 100f; paint.getTextBounds(s, 0, s.length, it) }
        fun fit(b: Rect) = minOf(size.width / b.width(), size.height / b.height())
        val b = bounds(text)
        val scale = minOf(fit(b), fit(bounds(reference)))
        paint.textSize = 100f * scale
        paint.color = android.graphics.Color.argb(color.alpha, color.red, color.green, color.blue)
        drawIntoCanvas { it.nativeCanvas.drawText(text, size.width / 2 - b.exactCenterX() * scale, size.height / 2 - b.exactCenterY() * scale, paint) }
    }
}

@Composable
fun Pill(text: String, color: Color = Color.White, background: Color = Panel, onClick: (() -> Unit)? = null) =
    Text(text, Modifier.clip(CircleShape).background(background).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 16.dp, vertical = 8.dp), color = color, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)

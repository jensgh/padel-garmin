package `is`.jens.padel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun Victory(m: Match, setup: Setup, onClose: () -> Unit, onNewMatch: () -> Unit) {
    val w = m.winner
    val base = teamColor(setup.colors[w])
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 180f)) }
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(lerp(base, Ink, 0.5f), Ink)))) {
        Fireworks(listOf(base, Ball, Color.White, Color(0xFFFFC107)))
        Column(Modifier.align(Alignment.Center), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            Text("\uD83C\uDFC6", Modifier.scale(pop.value), fontSize = 110.sp, lineHeight = 130.sp)
            Text(setup.team(w), color = Color.White, fontSize = 52.sp, lineHeight = 58.sp, fontWeight = FontWeight.Black, maxLines = 1)
            val players = (0..1).map { setup.player(w, it) }.filter { it.isNotBlank() }
            Text(if (players.isEmpty()) "Winners!" else players.joinToString(" & "), color = Ball, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
                m.setScores.forEach { (a, b) -> Pill(if (w == 0) "$a–$b" else "$b–$a") }
            }
        }
        Row(Modifier.align(Alignment.BottomEnd).safeDrawingPadding().padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Pill("Scoreboard", onClick = onClose)
            Pill("New match", Ink, Ball, onNewMatch)
        }
    }
}

private class Burst(val at: Float, val x: Float, val y: Float, val size: Float, val color: Color, val sparks: List<Offset>)

/** Bursts for 20 seconds, then stops drawing. */
@Composable
private fun Fireworks(colors: List<Color>) {
    val bursts = remember {
        val r = Random(System.nanoTime())
        List(48) { i ->
            Burst(i * 0.38f + r.nextFloat() * 0.3f, 0.05f + r.nextFloat() * 0.9f, 0.08f + r.nextFloat() * 0.6f, 0.18f + r.nextFloat() * 0.2f, colors[r.nextInt(colors.size)],
                List(36) { val a = r.nextFloat() * 2 * PI.toFloat(); val d = 0.35f + r.nextFloat() * 0.65f; Offset(cos(a) * d, sin(a) * d) })
        }
    }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (time < 20f) withFrameNanos { time = (it - start) / 1e9f }
    }
    Canvas(Modifier.fillMaxSize()) {
        bursts.forEach { b ->
            val t = (time - b.at) / 1.5f
            if (t <= 0f || t >= 1f) return@forEach
            val reach = (1 - (1 - t) * (1 - t) * (1 - t)) * b.size * size.height
            val origin = Offset(b.x * size.width, b.y * size.height + t * t * size.height * 0.09f)
            b.sparks.forEach { s ->
                drawLine(b.color.copy(alpha = (1 - t) * 0.9f), origin + s * (reach * 0.86f), origin + s * reach, strokeWidth = 5.dp.toPx() * (1 - t * 0.6f), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }
}

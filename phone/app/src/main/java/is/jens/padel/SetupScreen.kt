package `is`.jens.padel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SetupScreen(
    initial: Setup, recent: List<String>, running: Boolean, canClose: Boolean,
    onClose: () -> Unit, onSave: (Setup) -> Unit, onStart: (Setup) -> Unit,
) {
    var s by remember { mutableStateOf(initial) }
    var confirm by remember { mutableStateOf(false) }
    val clean = { s.copy(names = s.names.map { it.trim() }) }
    fun name(i: Int, v: String) { s = s.copy(names = s.names.toMutableList().also { it[i] = v.take(10) }) }

    Column(Modifier.fillMaxSize().background(Ink).safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text("Match setup", Modifier.weight(1f), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            if (canClose) Pill("Cancel", onClick = onClose)
            if (running) Pill("Save names only") { onSave(clean()) }
            Pill("Start new match", Ink, Ball) { if (running) confirm = true else onStart(clean()) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (t in 0..1) Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Panel).padding(14.dp), Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Team ${t + 1}", Modifier.weight(1f), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Palette.forEach { c ->
                            Box(Modifier.size(28.dp).clip(CircleShape).background(teamColor(c))
                                .border(3.dp, if (s.colors[t] == c) Color.White else Color.Transparent, CircleShape)
                                .clickable { s = s.copy(colors = s.colors.toMutableList().also { it[t] = c }) })
                        }
                    }
                    Field("Team name", s.names[t], Modifier.fillMaxWidth()) { name(t, it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in 0..1) Field("Player ${i + 1}", s.player(t, i), Modifier.weight(1f)) { name(2 + t * 2 + i, it) }
                    }
                }
            }
            val unused = recent.filter { it !in s.names }
            val empty = (2..5).firstOrNull { s.names[it].isBlank() }
            if (unused.isNotEmpty() && empty != null) Options("Recent players", unused, -1) { name(empty, unused[it]) }
            Options("Serves first", List(4) { i -> s.player(i / 2, i % 2).ifBlank { "${s.team(i / 2)}: ${s.playerName(i / 2, i % 2)}" } }, s.server) { s = s.copy(server = it) }
            Options("Match", listOf("1 set", "Best of 3"), s.need - 1) { s = s.copy(need = it + 1) }
            val rules = listOf(3, 1, 0)
            Options("Deuce", listOf("Golden at 3rd deuce", "Golden at 1st deuce", "Always advantage"), rules.indexOf(s.golden)) { s = s.copy(golden = rules[it]) }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, containerColor = Panel,
        title = { Text("Start a new match?") }, text = { Text("The current score will be replaced on the phone and the watch.") },
        confirmButton = { TextButton({ onStart(clean()) }) { Text("Start") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } })
}

@Composable
private fun Field(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, modifier, label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Options(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.width(120.dp), color = Muted, fontSize = 15.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, o -> Pill(o, if (i == selected) Ink else Color.White, if (i == selected) Ball else Panel) { onSelect(i) } }
        }
    }

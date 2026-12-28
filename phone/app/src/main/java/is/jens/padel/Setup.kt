package `is`.jens.padel

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color

/** Team colours to choose from. */
val Palette = listOf(0x2979FF, 0xFF5252, 0x00BFA5, 0xFF9100, 0xAB6BFF, 0xEC407A)
fun teamColor(rgb: Int) = Color(0xFF000000.toInt() or rgb)

/** Everything chosen on the match setup screen. */
data class Setup(
    /** Team 1, team 2, team 1's two players, team 2's two players. */
    val names: List<String> = List(6) { "" },
    val colors: List<Int> = listOf(Palette[0], Palette[1]),
    /** First server: 0-1 are team 1's players, 2-3 team 2's. */
    val server: Int = 0,
    /** Which deuce is the golden point; 0 = always advantage. */
    val golden: Int = 3,
    val need: Int = 2,
) {
    fun team(t: Int) = names[t].ifBlank { "Team ${t + 1}" }
    /** The name as entered; may be blank. */
    fun player(t: Int, i: Int) = names[2 + t * 2 + i]
    /** The name to show: "Player 1" or "Player 2" when none was entered. */
    fun playerName(t: Int, i: Int) = player(t, i).ifBlank { "Player ${i + 1}" }

    fun save(p: SharedPreferences) = p.edit().apply {
        names.forEachIndexed { i, n -> putString("name$i", n) }
        putInt("c0", colors[0]); putInt("c1", colors[1])
        putInt("srv", server); putInt("gold", golden); putInt("need", need)
    }.apply()

    companion object {
        fun load(p: SharedPreferences) = Setup(
            List(6) { p.getString("name$it", "")!! },
            listOf(p.getInt("c0", Palette[0]), p.getInt("c1", Palette[1])),
            p.getInt("srv", 0), p.getInt("gold", 3), p.getInt("need", 2),
        )
    }
}

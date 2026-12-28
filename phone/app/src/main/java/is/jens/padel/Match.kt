package `is`.jens.padel

/**
 * Padel scoring with a tie-break at 6-6. Teams are numbered 0 and 1.
 * [golden] is the deuce that is a golden point (0 = always advantage); [need] is the sets needed to win.
 */
class Match(val firstServer: Int, log: String, val golden: Int = 3, val need: Int = 2) {
    val points = intArrayOf(0, 0)
    val games = intArrayOf(0, 0)
    val sets = intArrayOf(0, 0)
    val setScores = mutableListOf<Pair<Int, Int>>()
    val pointsWon = intArrayOf(0, 0)
    var winner = -1; private set
    var changeEnds = false; private set
    private var played = 0
    private val swap = intArrayOf(0, 0)

    init { log.forEach { if (it == 's') swapServer() else add(if (it == '0') 0 else 1) } }

    val tieBreak get() = games[0] == 6 && games[1] == 6
    private val deuceZone get() = !tieBreak && points[0] >= 3 && points[1] >= 3
    /** Service turns so far; in a tie-break the serve moves after point 1, then every 2. */
    private val turn get() = played + if (tieBreak) (points.sum() + 1) / 2 else 0
    val server get() = (firstServer + turn) % 2
    /** Which partner of the serving team serves: 0 or 1. */
    val serverPlayer get() = (turn / 2 + swap[server]) % 2
    val serveSide get() = if (points.sum() % 2 == 0) "right" else "left"

    private fun swapServer() { if (winner == -1) swap[server] = 1 - swap[server] }

    private fun add(t: Int) {
        if (winner != -1) return
        val o = 1 - t
        val tb = tieBreak
        points[t]++; pointsWon[t]++
        changeEnds = tb && points.sum() % 6 == 0
        val lead = points[t] - points[o]
        if (if (tb) points[t] >= 7 && lead >= 2 else points[t] >= 4 && (lead >= 2 || lead == 1 && golden > 0 && points[o] >= golden + 2)) winGame(t, tb)
    }

    private fun winGame(t: Int, tb: Boolean) {
        points.fill(0)
        games[t]++
        played++
        changeEnds = games.sum() % 2 == 1
        if (tb || games[t] >= 6 && games[t] - games[1 - t] >= 2) {
            setScores += games[0] to games[1]
            sets[t]++
            games.fill(0)
            if (sets[t] == need) { winner = t; changeEnds = false }
        }
    }

    fun pointText(t: Int) = when {
        tieBreak -> points[t].toString()
        deuceZone -> if (points[t] > points[1 - t]) "AD" else "40"
        else -> listOf("0", "15", "30", "40")[points[t]]
    }

    val label get() = when {
        winner != -1 -> "END"
        tieBreak -> "TB"
        !deuceZone -> ""
        points[0] != points[1] -> "AD"
        golden > 0 && points[0] >= golden + 2 -> "GOLD"
        else -> "D${points[0] - 2}"
    }

    fun describe() = listOf("${sets[0]}-${sets[1]}", "${games[0]}-${games[1]}", "${pointText(0)}-${pointText(1)}",
        server, serverPlayer, label, winner, setScores.joinToString(",") { "${it.first}-${it.second}" }).joinToString(";")
}

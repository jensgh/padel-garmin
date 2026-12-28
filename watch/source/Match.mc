import Toybox.Lang;

// Teams are numbered 0 and 1.
enum { EV_POINT, EV_GAME, EV_SET, EV_MATCH }

//! Padel scoring with a tie-break at 6-6.
//! The point log is the only stored state; everything else is derived from it.
class Match {
    public var firstServer as Number;
    //! Which deuce is the golden point; 0 = always play advantage.
    public var golden as Number;
    //! Sets needed to win the match.
    public var need as Number;
    //! "0"/"1" = point for that team, "s" = the serving team's other player serves.
    public var log as String = "";
    public var p as Array<Number> = [0, 0] as Array<Number>;
    public var g as Array<Number> = [0, 0] as Array<Number>;
    public var sets as Array<Number> = [0, 0] as Array<Number>;
    public var setScores as String = "";
    public var winner as Number = -1;
    public var lastEvent as Number = EV_POINT;
    public var changeEnds as Boolean = false;
    private var _played as Number = 0;
    private var _swap as Array<Number> = [0, 0] as Array<Number>;

    function initialize(first as Number, points as String, goldenDeuce as Number, setsToWin as Number) {
        golden = goldenDeuce;
        need = setsToWin;
        firstServer = first;
        var chars = points.toCharArray();
        for (var i = 0; i < chars.size(); i++) {
            if (chars[i] == 's') { swapServer(); } else { add(chars[i] == '0' ? 0 : 1); }
        }
    }

    function isTieBreak() as Boolean {
        return g[0] == 6 && g[1] == 6;
    }

    //! Returns false when the match is already over.
    function add(t as Number) as Boolean {
        if (winner != -1) { return false; }
        log += t;
        var o = 1 - t;
        var tb = isTieBreak();
        p[t] += 1;
        lastEvent = EV_POINT;
        changeEnds = tb && (p[0] + p[1]) % 6 == 0;
        var lead = p[t] - p[o];
        var won = tb ? (p[t] >= 7 && lead >= 2)
                     : (p[t] >= 4 && (lead >= 2 || (lead == 1 && golden > 0 && p[o] >= golden + 2)));
        if (won) { winGame(t, tb); }
        return true;
    }

    private function winGame(t as Number, tb as Boolean) as Void {
        p = [0, 0] as Array<Number>;
        g[t] += 1;
        _played += 1;
        lastEvent = EV_GAME;
        changeEnds = (g[0] + g[1]) % 2 == 1;
        if (tb || (g[t] >= 6 && g[t] - g[1 - t] >= 2)) {
            setScores += (setScores.length() > 0 ? "," : "") + g[0] + "-" + g[1];
            sets[t] += 1;
            g = [0, 0] as Array<Number>;
            lastEvent = EV_SET;
            if (sets[t] == need) {
                winner = t;
                lastEvent = EV_MATCH;
                changeEnds = false;
            }
        }
    }

    function server() as Number {
        return (firstServer + turn()) % 2;
    }

    //! Which partner of the serving team serves: 0 or 1.
    function serverPlayer() as Number {
        return (turn() / 2 + _swap[server()]) % 2;
    }

    function swapServer() as Void {
        if (winner != -1) { return; }
        _swap[server()] = 1 - _swap[server()];
        log += "s";
    }

    //! Service turns so far; in a tie-break the serve moves after point 1, then every 2.
    private function turn() as Number {
        return _played + (isTieBreak() ? (p[0] + p[1] + 1) / 2 : 0);
    }

    function pointText(t as Number) as String {
        if (isTieBreak()) { return p[t].toString(); }
        if (p[0] >= 3 && p[1] >= 3) {
            return p[t] > p[1 - t] ? "AD" : "40";
        }
        return (["0", "15", "30", "40"] as Array<String>)[p[t]];
    }

    function label() as String {
        if (winner != -1) { return "END"; }
        if (isTieBreak()) { return "TB"; }
        if (p[0] >= 3 && p[1] >= 3) {
            if (p[0] != p[1]) { return "AD"; }
            return golden > 0 && p[0] >= golden + 2 ? "GOLD" : "D" + (p[0] - 2);
        }
        return "";
    }

    //! The match with its last entry removed.
    function undone() as Match {
        return new Match(firstServer, log.length() > 0 ? log.substring(0, log.length() - 1) as String : "", golden, need);
    }

    function describe() as String {
        return firstServer + "," + golden + "," + need + ";" + log + ";" + sets[0] + "-" + sets[1] + ";" + g[0] + "-" + g[1] + ";"
            + pointText(0) + "-" + pointText(1) + ";" + server() + ";" + serverPlayer() + ";" + label() + ";" + winner + ";" + setScores;
    }
}

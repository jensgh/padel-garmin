import Toybox.Lang;
import Toybox.Test;

//! Compares everything after the point log, since extra points after a win are dropped.
(:test)
function testSharedVectors(logger as Test.Logger) as Boolean {
    for (var i = 0; i < TEST_VECTORS.size(); i++) {
        var v = TEST_VECTORS[i];
        var rest = v.substring(6, v.length()) as String;
        var cut = rest.find(";") as Number;
        var m = new Match(digit(v, 0), rest.substring(0, cut) as String, digit(v, 2), digit(v, 4));
        var got = m.describe();
        var gotRest = got.substring(6, got.length()) as String;
        var a = rest.substring(cut, rest.length()) as String;
        var b = gotRest.substring(gotRest.find(";") as Number, gotRest.length()) as String;
        if (!a.equals(b)) {
            logger.error("vector " + i + ": want " + a + " got " + b);
            return false;
        }
    }
    return true;
}

(:test)
function testUndo(logger as Test.Logger) as Boolean {
    var before = new Match(0, "000", 3, 2);
    var after = new Match(0, "0000", 3, 2);
    return after.g[0] == 1 && after.undone().describe().equals(before.describe())
        && new Match(1, "", 3, 2).undone().log.length() == 0;
}

(:debug)
function digit(s as String, i as Number) as Number {
    return (s.substring(i, i + 1) as String).toNumber() as Number;
}

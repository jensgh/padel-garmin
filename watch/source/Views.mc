import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;
import Toybox.System;
import Toybox.Timer;
import Toybox.WatchUi;

class StartDelegate extends WatchUi.Menu2InputDelegate {
    function initialize() { Menu2InputDelegate.initialize(); }

    function onSelect(item as WatchUi.MenuItem) as Void {
        var id = item.getId();
        if (id == :resume) { app().resumeMatch(); }
        else { app().startMatch(id as Number, 0); }
        WatchUi.switchToView(new MatchView(), new MatchDelegate(), WatchUi.SLIDE_LEFT);
    }
}

class MatchView extends WatchUi.View {
    private var _timer as Timer.Timer = new Timer.Timer();
    private var _party as Timer.Timer = new Timer.Timer();
    private var _partying as Boolean = false;
    private var _frame as Number = 0;

    function initialize() { View.initialize(); }
    function onShow() as Void { _timer.start(method(:onTick), 1000, true); }
    function onHide() as Void { _timer.stop(); _party.stop(); _partying = false; }

    //! Fast redraws while the fireworks run.
    function onFrame() as Void {
        _frame += 1;
        if (_frame > 120) { _party.stop(); }
        WatchUi.requestUpdate();
    }

    function onTick() as Void {
        (app().link as PhoneLink).tick();
        WatchUi.requestUpdate();
    }

    function onUpdate(dc as Graphics.Dc) as Void {
        var m = app().match;
        if (m == null) { return; }
        var w = dc.getWidth();
        var h = dc.getHeight();
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
        dc.clear();
        dc.setAntiAlias(true);
        if (m.winner != -1) {
            if (!_partying) {
                _partying = true;
                _frame = 0;
                _party.start(method(:onFrame), 100, true);
            }
            drawVictory(dc, m);
            return;
        }
        if (_partying) { _party.stop(); _partying = false; }
        drawTeam(dc, m, 1);
        drawTeam(dc, m, 0);

        var a = app();
        var status = statusText(m);
        if (status.length() > 0) {
            var bw = dc.getTextWidthInPixels(status, Graphics.FONT_XTINY) + w / 10;
            var bh = h * 11 / 100;
            dc.setColor(0xD4E157, Graphics.COLOR_TRANSPARENT);
            dc.fillRoundedRectangle((w - bw) / 2, (h - bh) / 2, bw, bh, bh / 2);
            dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_TRANSPARENT);
            text(dc, w / 2, h / 2, Graphics.FONT_XTINY, status);
        } else {
            var e = a.elapsed();
            var hr = a.heartRate();
            dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
            text(dc, w / 2, h / 2, Graphics.FONT_XTINY,
                (e / 3600) + ":" + ((e / 60) % 60).format("%02d") + (hr > 0 ? "   " + hr + " bpm" : ""));
        }
        dc.setColor((a.link as PhoneLink).ok ? 0x00E676 : 0x555555, Graphics.COLOR_TRANSPARENT);
        dc.fillCircle(w * 7 / 100, h / 2, w / 70);
    }

    private function drawVictory(dc as Graphics.Dc, m as Match) as Void {
        var w = dc.getWidth();
        var c = w / 2;
        var color = app().teamColor(m.winner);
        if (_frame <= 120) { drawFireworks(dc, color); }

        // Trophy: handles, cup, stem and base.
        dc.setColor(0xFFC107, Graphics.COLOR_TRANSPARENT);
        dc.setPenWidth(w / 45);
        dc.drawCircle(c - w * 12 / 100, w * 26 / 100, w * 6 / 100);
        dc.drawCircle(c + w * 12 / 100, w * 26 / 100, w * 6 / 100);
        dc.fillPolygon([[c - w * 13 / 100, w * 17 / 100], [c + w * 13 / 100, w * 17 / 100], [c + w * 10 / 100, w * 33 / 100],
            [c + w * 3 / 100, w * 40 / 100], [c - w * 3 / 100, w * 40 / 100], [c - w * 10 / 100, w * 33 / 100]] as Array<Graphics.Point2D>);
        dc.fillRectangle(c - w * 2 / 100, w * 39 / 100, w * 4 / 100, w * 7 / 100);
        dc.fillRoundedRectangle(c - w * 9 / 100, w * 45 / 100, w * 18 / 100, w * 4 / 100, w / 100);

        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        text(dc, c, w * 59 / 100, Graphics.FONT_MEDIUM, app().teamName(m.winner));
        dc.setColor(0xD4E157, Graphics.COLOR_TRANSPARENT);
        text(dc, c, w * 71 / 100, Graphics.FONT_XTINY, "WINNER!");
        dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        text(dc, c, w * 81 / 100, Graphics.FONT_XTINY, m.setScores);
        dc.setColor(color, Graphics.COLOR_TRANSPARENT);
        dc.setPenWidth(w * 25 / 1000);
        dc.drawCircle(c, c, w * 485 / 1000);
    }

    //! Three overlapping bursts; each lives 15 frames and then moves somewhere else.
    private function drawFireworks(dc as Graphics.Dc, color as Number) as Void {
        var w = dc.getWidth();
        var colors = [color, 0xD4E157, 0xFFFFFF, 0xFF5252, 0x40C4FF] as Array<Number>;
        for (var b = 0; b < 3; b++) {
            var f = _frame + b * 5;
            var n = f / 15 * 3 + b;
            var age = f % 15;
            var a0 = n * 137 % 360;
            var x = w / 2 + (Math.cos(Math.toRadians(a0)) * w * 0.3).toNumber();
            var y = w / 2 + (Math.sin(Math.toRadians(a0)) * w * 0.3).toNumber();
            dc.setColor(colors[n % 5], Graphics.COLOR_TRANSPARENT);
            for (var i = 0; i < 12; i++) {
                var a = Math.toRadians(i * 30 + n * 7);
                var r = w * (age + 1) / 80;
                dc.fillCircle(x + (Math.cos(a) * r).toNumber(), y + (Math.sin(a) * r).toNumber(), 1 + (15 - age) * w / 3000);
            }
        }
    }

    private function statusText(m as Match) as String {
        var l = m.label();
        if (m.changeEnds) { return "CHANGE ENDS"; }
        if (l.equals("GOLD")) { return "GOLDEN POINT"; }
        if (l.equals("TB")) { return "TIE-BREAK"; }
        if (l.length() > 1 && l.substring(0, 1).equals("D")) { return "DEUCE " + l.substring(1, l.length()); }
        return "";
    }

    //! Team 2 is on top, team 1 below, mirrored around the middle.
    private function drawTeam(dc as Graphics.Dc, m as Match, t as Number) as Void {
        var w = dc.getWidth();
        var h = dc.getHeight();
        var dir = t == 1 ? -1 : 1;
        var y = h / 2 + dir * h * 23 / 100;
        var nameY = h / 2 + dir * h * 40 / 100;
        var color = app().teamColor(t);

        dc.setColor(color, Graphics.COLOR_TRANSPARENT);
        dc.setPenWidth(w * 25 / 1000);
        dc.drawArc(w / 2, h / 2, w * 485 / 1000, Graphics.ARC_COUNTER_CLOCKWISE, t == 1 ? 15 : 195, t == 1 ? 165 : 345);

        var serving = m.winner == -1 && m.server() == t;
        var name = serving ? app().playerName(t, m.serverPlayer()) : "";
        if (name.length() == 0) { name = app().teamName(t); }
        var half = dc.getTextWidthInPixels(name, Graphics.FONT_XTINY) / 2;
        dc.setColor(serving ? 0xD4E157 : Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        text(dc, w / 2, nameY, Graphics.FONT_XTINY, name);
        if (serving) { dc.fillCircle(w / 2 - half - w * 4 / 100, nameY, w / 50); }

        var s = m.pointText(t);
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        text(dc, w / 2, y, s.equals("AD") ? Graphics.FONT_LARGE : Graphics.FONT_NUMBER_MEDIUM, s);

        // Games on the right, sets won as dots on the left.
        dc.setColor(color, Graphics.COLOR_TRANSPARENT);
        text(dc, w * 81 / 100, y, Graphics.FONT_LARGE, m.g[t].toString());
        for (var i = 0; i < m.need; i++) {
            var x = w * 19 / 100 + (2 * i - (m.need - 1)) * w * 3 / 100;
            dc.setColor(i < m.sets[t] ? color : 0x444444, Graphics.COLOR_TRANSPARENT);
            dc.fillCircle(x, y, w * 2 / 100);
        }
    }

    private function text(dc as Graphics.Dc, x as Number, y as Number, font as Graphics.FontDefinition, s as String) as Void {
        dc.drawText(x, y, font, s, Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
    }
}

//! Tap top half: point for team 2. Bottom half: point for team 1.
//! Lower button: undo. Upper button: menu. Swipes do nothing, so sleeves can't undo.
class MatchDelegate extends WatchUi.InputDelegate {
    function initialize() { InputDelegate.initialize(); }

    function onTap(evt as WatchUi.ClickEvent) as Boolean {
        var y = evt.getCoordinates()[1];
        var h = System.getDeviceSettings().screenHeight;
        if (y < h * 45 / 100) { app().point(1); }
        else if (y > h * 55 / 100) { app().point(0); }
        return true;
    }

    function onSwipe(evt as WatchUi.SwipeEvent) as Boolean { return true; }

    function onKey(evt as WatchUi.KeyEvent) as Boolean {
        var key = evt.getKey();
        if (key == WatchUi.KEY_ESC) { app().undo(); return true; }
        if (key == WatchUi.KEY_ENTER) {
            var menu = new WatchUi.Menu2({:title => "Match"});
            menu.addItem(new WatchUi.MenuItem("Continue", null, :go, null));
            menu.addItem(new WatchUi.MenuItem("Undo point", null, :undo, null));
            menu.addItem(new WatchUi.MenuItem("Swap server", "Partner serves instead", :swap, null));
            menu.addItem(new WatchUi.MenuItem("Save & exit", "Score can be resumed", :save, null));
            menu.addItem(new WatchUi.MenuItem("Discard & exit", "Deletes score and activity", :discard, null));
            WatchUi.pushView(menu, new MatchMenuDelegate(), WatchUi.SLIDE_UP);
            return true;
        }
        return false;
    }
}

class MatchMenuDelegate extends WatchUi.Menu2InputDelegate {
    function initialize() { Menu2InputDelegate.initialize(); }

    function onSelect(item as WatchUi.MenuItem) as Void {
        var id = item.getId();
        if (id == :save || id == :discard) {
            var a = app();
            var m = a.match;
            a.endRecording(id == :save);
            if (id == :discard || (m != null && m.winner != -1)) { a.clearSaved(); }
            System.exit();
        }
        if (id == :undo) { app().undo(); }
        if (id == :swap) { app().swapServer(); }
        WatchUi.popView(WatchUi.SLIDE_DOWN);
    }
}

import Toybox.Activity;
import Toybox.ActivityRecording;
import Toybox.Application;
import Toybox.Application.Storage;
import Toybox.Attention;
import Toybox.Communications;
import Toybox.Lang;
import Toybox.Sensor;
import Toybox.Time;
import Toybox.WatchUi;

class PadelApp extends Application.AppBase {
    public var match as Match?;
    public var link as PhoneLink?;
    private var _start as Number = 0;
    //! Id of the phone setup this match came from; 0 when started on the watch.
    private var _setup as Number = 0;
    private var _session as ActivityRecording.Session?;

    function initialize() { AppBase.initialize(); }

    function onStart(state as Dictionary?) as Void {
        link = new PhoneLink(method(:buildMessage));
        Communications.registerForPhoneAppMessages(method(:onPhone));
        Sensor.setEnabledSensors([Sensor.SENSOR_HEARTRATE] as Array<Sensor.SensorType>);
    }

    //! Keep the recording if the app is closed without choosing Save or Discard.
    function onStop(state as Dictionary?) as Void { endRecording(true); }

    function getInitialView() as [Views] or [Views, InputDelegates] {
        return [startMenu(), new StartDelegate()];
    }

    //! Item ids are :resume or the first server: 0-1 team 1, 2-3 team 2.
    function startMenu() as WatchUi.Menu2 {
        var menu = new WatchUi.Menu2({:title => "First serve"});
        if (Storage.getValue("pts") != null) {
            menu.addItem(new WatchUi.MenuItem("Resume match", null, :resume, null));
        }
        for (var t = 0; t < 2; t++) {
            for (var i = 0; i < 2; i++) {
                var n = playerName(t, i);
                if (n.length() > 0) {
                    menu.addItem(new WatchUi.MenuItem(n, teamName(t), t * 2 + i, null));
                } else if (i == 0) {
                    menu.addItem(new WatchUi.MenuItem(teamName(t), "New match", t * 2, null));
                }
            }
        }
        return menu;
    }

    //! Names come from the phone: [team 1, team 2, two players of team 1, two of team 2].
    private function nameAt(i as Number) as String {
        var n = Storage.getValue("names");
        if (!(n instanceof Array) || n.size() != 6) { return ""; }
        var s = n[i].toString();
        return s.length() > 10 ? s.substring(0, 10) as String : s;
    }

    function stored(key as String, fallback as Number) as Number {
        var v = Storage.getValue(key);
        return v instanceof Number ? v : fallback;
    }

    function teamColor(t as Number) as Number {
        return t == 0 ? stored("c0", 0x2979FF) : stored("c1", 0xFF5252);
    }

    function teamName(t as Number) as String {
        var s = nameAt(t);
        return s.length() > 0 ? s : "Team " + (t + 1);
    }

    function playerName(t as Number, i as Number) as String { return nameAt(2 + t * 2 + i); }

    function swapServer() as Void {
        if (match == null) { return; }
        (match as Match).swapServer();
        changed();
    }

    function startMatch(player as Number, setup as Number) as Void {
        match = new Match(player / 2, player % 2 == 1 ? "s" : "", stored("gold", 3), stored("need", 2));
        _setup = setup;
        _start = Time.now().value();
        beginRecording();
        changed();
    }

    function resumeMatch() as Void {
        match = new Match(Storage.getValue("first") as Number, Storage.getValue("pts") as String, stored("gold", 3), stored("need", 2));
        _setup = stored("sid", 0);
        _start = Storage.getValue("start") as Number;
        beginRecording();
        changed();
    }

    function point(team as Number) as Void {
        var m = match;
        if (m == null || !m.add(team)) { return; }
        var pulses = m.lastEvent == EV_POINT ? team + 1 : m.lastEvent + 2;
        buzz(pulses, m.lastEvent == EV_POINT ? 120 : 300);
        changed();
    }

    function undo() as Void {
        var m = match;
        if (m == null || m.log.length() == 0) { return; }
        match = m.undone();
        buzz(1, 500);
        changed();
    }

    function elapsed() as Number { return Time.now().value() - _start; }

    function heartRate() as Number {
        var info = Activity.getActivityInfo();
        var hr = info != null ? info.currentHeartRate : null;
        return hr != null ? hr : 0;
    }

    function buildMessage() as Dictionary? {
        var m = match;
        if (m == null) { return null; }
        return { "v" => 1, "id" => _start, "fs" => m.firstServer, "pts" => m.log,
                 "sid" => _setup, "gold" => m.golden, "need" => m.need,
                 "el" => elapsed(), "hr" => heartRate() };
    }

    //! The phone sends names and colours, plus a new match setup until we confirm it. We answer with the score.
    function onPhone(msg as Communications.PhoneAppMessage) as Void {
        var data = msg.data;
        if (!(data instanceof Dictionary)) { return; }
        var names = data["names"];
        if (names instanceof Array && names.size() == 6) {
            Storage.setValue("names", names as Array<Application.PropertyValueType>);
        }
        keep(data, "c0");
        keep(data, "c1");
        var sid = data["sid"];
        var srv = data["srv"];
        var waiting = match == null;
        // Ignore a setup that is older than the match being played.
        if (sid instanceof Number && srv instanceof Number && sid != stored("sid", 0) && (waiting || sid > _start)) {
            keep(data, "gold");
            keep(data, "need");
            startMatch(srv, sid);
            buzz(2, 200);
            if (waiting) { WatchUi.switchToView(new MatchView(), new MatchDelegate(), WatchUi.SLIDE_LEFT); }
        } else if (match != null) {
            (link as PhoneLink).send();
            WatchUi.requestUpdate();
        } else {
            WatchUi.switchToView(startMenu(), new StartDelegate(), WatchUi.SLIDE_IMMEDIATE);
        }
    }

    private function keep(data as Dictionary, key as String) as Void {
        var v = data[key];
        if (v instanceof Number) { Storage.setValue(key, v); }
    }

    function endRecording(save as Boolean) as Void {
        var s = _session;
        if (s == null) { return; }
        _session = null;
        s.stop();
        if (save) { s.save(); } else { s.discard(); }
    }

    function clearSaved() as Void { Storage.deleteValue("pts"); }

    private function beginRecording() as Void {
        if (_session != null) { return; }
        var s = ActivityRecording.createSession({
            :name => "Padel", :sport => Activity.SPORT_RACKET, :subSport => Activity.SUB_SPORT_PADEL });
        s.start();
        _session = s;
    }

    private function changed() as Void {
        var m = match as Match;
        Storage.setValue("first", m.firstServer);
        Storage.setValue("start", _start);
        Storage.setValue("pts", m.log);
        if (_setup != 0) { Storage.setValue("sid", _setup); }
        Storage.setValue("gold", m.golden);
        Storage.setValue("need", m.need);
        (link as PhoneLink).send();
        WatchUi.requestUpdate();
    }

    private function buzz(count as Number, ms as Number) as Void {
        var v = [] as Array<Attention.VibeProfile>;
        for (var i = 0; i < count && i < 4; i++) {
            v.add(new Attention.VibeProfile(100, ms));
            v.add(new Attention.VibeProfile(0, 120));
        }
        Attention.vibrate(v);
    }
}

function app() as PadelApp { return Application.getApp() as PadelApp; }

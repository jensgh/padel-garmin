import Toybox.Communications;
import Toybox.Lang;

//! Sends the whole match on every change. Only one message is in flight at a
//! time; newer changes replace older ones, and failures are retried from tick().
class PhoneLink extends Communications.ConnectionListener {
    public var ok as Boolean = false;
    private var _build as Method() as Dictionary?;
    private var _busy as Boolean = false;
    private var _dirty as Boolean = false;
    private var _age as Number = 0;

    function initialize(build as Method() as Dictionary?) {
        ConnectionListener.initialize();
        _build = build;
    }

    function send() as Void {
        _dirty = true;
        if (!_busy) { flush(); }
    }

    private function flush() as Void {
        var msg = _build.invoke();
        if (msg == null) { return; }
        _dirty = false;
        _busy = true;
        _age = 0;
        Communications.transmit(msg as Dictionary<String, String or Number>, null, self);
    }

    function onComplete() as Void {
        ok = true;
        _busy = false;
        if (_dirty) { flush(); }
    }

    function onError() as Void {
        ok = false;
        _busy = false;
        _dirty = true;
    }

    //! Call once a second.
    function tick() as Void {
        _age += 1;
        if (_busy && _age > 10) { _busy = false; _dirty = true; ok = false; }
        if (!_busy && ((_dirty && _age >= 3) || _age >= 15)) { flush(); }
    }
}

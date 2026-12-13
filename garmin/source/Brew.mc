// Tea Timer for Garmin
// Copyright (C) 2026 Jon Solberg
// GNU General Public License v3.0 or later. See LICENSE.

import Toybox.Attention;
import Toybox.Graphics;
import Toybox.Lang;
import Toybox.System;
import Toybox.Timer;
import Toybox.WatchUi;

// The countdown for one tea. START brews / pauses, UP and DOWN add or take
// 30 seconds (before brewing this changes the tea's saved time), MENU
// restores the default time. When the tea is ready the watch buzzes and
// beeps until you press a button.
class BrewView extends WatchUi.View {

    enum { READY, RUNNING, PAUSED, DONE }

    var tea;
    var state = READY;
    var stopAsked = false;   // set by the "Stop the timer?" confirmation
    hidden var _remaining;   // ms
    hidden var _total;       // ms, for the ring
    hidden var _endAt = 0;   // System.getTimer() when it runs out
    hidden var _timer = null;
    hidden var _alarms = 0;
    hidden var _round;

    const STEP = 30;
    const MIN = 30;
    const MAX = 20 * 60;

    function initialize(i) {
        View.initialize();
        tea = i;
        _total = Teas.seconds(i) * 1000;
        _remaining = _total;
        _round = System.getDeviceSettings().screenShape == System.SCREEN_SHAPE_ROUND;
    }

    function onShow() {
        if (stopAsked) {
            // back from the confirmation with "yes": leave the timer
            stopAsked = false;
            WatchUi.popView(WatchUi.SLIDE_RIGHT);
            return;
        }
        if (_timer == null) {
            _timer = new Timer.Timer();
            _timer.start(method(:tick), 500, true);
        }
    }

    function onHide() {
        if (_timer != null) {
            _timer.stop();
            _timer = null;
        }
    }

    function remaining() {
        if (state == RUNNING) {
            return _endAt - System.getTimer();
        }
        return _remaining;
    }

    function tick() as Void {
        if (state == RUNNING && remaining() <= 0) {
            state = DONE;
            _remaining = 0;
            _alarms = 0;
            alarm();
        } else if (state == DONE) {
            // ring again every 5 seconds, for up to a minute
            _alarms++;
            if (_alarms % 10 == 0 && _alarms <= 120) {
                alarm();
            }
        }
        WatchUi.requestUpdate();
    }

    hidden function alarm() {
        if (Attention has :vibrate) {
            Attention.vibrate([new Attention.VibeProfile(100, 400), new Attention.VibeProfile(0, 200),
                new Attention.VibeProfile(100, 400)]);
        }
        if (Attention has :playTone) {
            Attention.playTone(Attention.TONE_ALARM);
        }
        if (Attention has :backlight) {
            try {
                Attention.backlight(true);
            } catch (e) {
                // some watches refuse the backlight at night
            }
        }
    }

    // START
    function toggle() {
        if (state == READY) {
            _total = _remaining;
            _endAt = System.getTimer() + _remaining;
            state = RUNNING;
        } else if (state == RUNNING) {
            _remaining = remaining();
            state = PAUSED;
        } else if (state == PAUSED) {
            _endAt = System.getTimer() + _remaining;
            state = RUNNING;
        } else {
            reset();
        }
        WatchUi.requestUpdate();
    }

    // UP / DOWN: +-30 s
    function adjust(sign) {
        if (state == READY) {
            var s = Teas.seconds(tea) + sign * STEP;
            if (s < MIN) { s = MIN; }
            if (s > MAX) { s = MAX; }
            Teas.setSeconds(tea, s);
            _remaining = s * 1000;
            _total = _remaining;
        } else if (state == RUNNING || state == PAUSED) {
            var r = remaining() + sign * STEP * 1000;
            if (r < 5000) { r = 5000; }
            if (state == RUNNING) {
                _endAt = System.getTimer() + r;
            } else {
                _remaining = r;
            }
            if (r > _total) {
                _total = r;
            }
        }
        WatchUi.requestUpdate();
    }

    function reset() {
        state = READY;
        _remaining = Teas.seconds(tea) * 1000;
        _total = _remaining;
        WatchUi.requestUpdate();
    }

    function onUpdate(dc) {
        var w = dc.getWidth();
        var h = dc.getHeight();
        dc.setColor(Theme.bg, Theme.bg);
        dc.clear();
        var t = Theme.top(h);

        // ring: the part of the brewing time that is left
        if (_round && t == 0 && state != READY) {
            var frac = _total > 0 ? remaining().toFloat() / _total : 0.0;
            if (frac < 0) { frac = 0.0; }
            dc.setPenWidth(w / 30 + 2);
            dc.setColor(Theme.green, Graphics.COLOR_TRANSPARENT);
            dc.drawCircle(w / 2, h / 2, w / 2 - w / 30);
            if (frac > 0.003) {
                dc.setColor(Theme.accent, Graphics.COLOR_TRANSPARENT);
                if (frac >= 0.997) {
                    dc.drawCircle(w / 2, h / 2, w / 2 - w / 30);
                } else {
                    dc.drawArc(w / 2, h / 2, w / 2 - w / 30, Graphics.ARC_CLOCKWISE, 90, 90 - 360 * frac);
                }
            }
            dc.setPenWidth(1);
        }

        var nameY = (t > 0) ? h * (t + 0.05) : h * 0.24;
        dc.setColor(Theme.accent, Graphics.COLOR_TRANSPARENT);
        dc.drawText(w / 2, nameY, Graphics.FONT_SMALL, Teas.name(tea),
            Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);

        var midY = (t > 0) ? h * (t + 0.88) / 2 : h * 0.5;
        dc.setColor(Theme.fg, Graphics.COLOR_TRANSPARENT);
        if (state == DONE) {
            dc.drawText(w / 2, midY, Graphics.FONT_MEDIUM, WatchUi.loadResource(Rez.Strings.Ready),
                Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
        } else {
            var ms = remaining();
            var s = (ms + 999) / 1000;   // round up: 0:01 until it is really done
            dc.drawText(w / 2, midY, Graphics.FONT_NUMBER_HOT, Teas.clock(s),
                Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
        }

        var temp = Teas.temp(tea);
        var line = temp;
        if (state == READY && Teas.changed(tea)) {
            line = (temp.equals("") ? "" : temp + " · ") + WatchUi.loadResource(Rez.Strings.Changed);
        }
        dc.setColor(Theme.dim, Graphics.COLOR_TRANSPARENT);
        dc.drawText(w / 2, (t > 0) ? h * 0.78 : h * 0.72, Graphics.FONT_XTINY, line,
            Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);

        var hint = null;
        if (state == READY) {
            hint = Rez.Strings.HintReady;
        } else if (state == RUNNING) {
            hint = Rez.Strings.HintRunning;
        } else if (state == PAUSED) {
            hint = Rez.Strings.HintPaused;
        }
        if (hint != null) {
            dc.drawText(w / 2, (t > 0) ? h * 0.9 : h * 0.83, Graphics.FONT_XTINY, WatchUi.loadResource(hint),
                Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER);
        }
    }
}

class BrewDelegate extends WatchUi.BehaviorDelegate {

    hidden var _view;

    function initialize(view) {
        BehaviorDelegate.initialize();
        _view = view;
    }

    function onSelect() {
        _view.toggle();
        return true;
    }

    function onPreviousPage() {
        _view.adjust(1);
        return true;
    }

    function onNextPage() {
        _view.adjust(-1);
        return true;
    }

    // MENU / hold UP before brewing: back to the default time
    function onMenu() {
        if (_view.state == BrewView.READY && Teas.changed(_view.tea)) {
            Teas.reset(_view.tea);
            _view.reset();
        }
        return true;
    }

    function onBack() {
        var s = _view.state;
        if (s == BrewView.RUNNING || s == BrewView.PAUSED) {
            WatchUi.pushView(new WatchUi.Confirmation(WatchUi.loadResource(Rez.Strings.StopTimer)),
                new StopDelegate(_view), WatchUi.SLIDE_IMMEDIATE);
            return true;
        }
        WatchUi.popView(WatchUi.SLIDE_RIGHT);
        return true;
    }
}

class StopDelegate extends WatchUi.ConfirmationDelegate {

    hidden var _view;

    function initialize(view) {
        ConfirmationDelegate.initialize();
        _view = view;
    }

    // The confirmation closes itself; the timer leaves in its onShow.
    function onResponse(response) {
        _view.stopAsked = (response == WatchUi.CONFIRM_YES);
        return true;
    }
}

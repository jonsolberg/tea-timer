// Tea Timer for Garmin
// Copyright (C) 2026 Jon Solberg
// GNU General Public License v3.0 or later. See LICENSE.

import Toybox.Application;
import Toybox.Lang;
import Toybox.WatchUi;

// The teas, with the same default times and temperatures as the Android
// app (Tea.java). Changed times are kept per tea, like on the phone.
module Teas {

    // [id, name resource, seconds, °C (0 = none)]
    var ALL = [
        ["white", Rez.Strings.TeaWhite, 240, 80],
        ["green", Rez.Strings.TeaGreen, 150, 80],
        ["sencha", Rez.Strings.TeaSencha, 90, 70],
        ["jasmine", Rez.Strings.TeaJasmine, 180, 80],
        ["oolong", Rez.Strings.TeaOolong, 210, 90],
        ["black", Rez.Strings.TeaBlack, 240, 95],
        ["earl_grey", Rez.Strings.TeaEarlGrey, 240, 95],
        ["darjeeling", Rez.Strings.TeaDarjeeling, 180, 90],
        ["puerh", Rez.Strings.TeaPuerh, 240, 95],
        ["rooibos", Rez.Strings.TeaRooibos, 360, 100],
        ["herbal", Rez.Strings.TeaHerbal, 360, 100],
        ["custom", Rez.Strings.TeaCustom, 180, 0]
    ];

    var custom = {};   // id -> seconds
    var last = 5;      // black tea

    function load() {
        var c = Application.Storage.getValue("times");
        custom = (c instanceof Lang.Dictionary) ? c : {};
        var l = Application.Storage.getValue("last");
        last = (l instanceof Lang.Number && l >= 0 && l < ALL.size()) ? l : 5;
    }

    function save() {
        Application.Storage.setValue("times", custom);
        Application.Storage.setValue("last", last);
    }

    function name(i) {
        return WatchUi.loadResource(ALL[i][1]);
    }

    function seconds(i) {
        var s = custom[ALL[i][0]];
        return (s instanceof Lang.Number) ? s : ALL[i][2];
    }

    function changed(i) {
        return custom[ALL[i][0]] instanceof Lang.Number;
    }

    function setSeconds(i, s) {
        if (s == ALL[i][2]) {
            custom.remove(ALL[i][0]);
        } else {
            custom.put(ALL[i][0], s);
        }
        save();
    }

    function reset(i) {
        custom.remove(ALL[i][0]);
        save();
    }

    function temp(i) {
        var c = ALL[i][3];
        return c > 0 ? c.toString() + " °C" : "";
    }

    // "4:00 · 95 °C"
    function label(i) {
        var t = temp(i);
        return clock(seconds(i)) + (t.equals("") ? "" : " · " + t);
    }

    function clock(s) {
        if (s < 0) {
            s = 0;
        }
        return (s / 60).toString() + ":" + (s % 60).format("%02d");
    }

    function listView() {
        var names = new [ALL.size()];
        var subs = new [ALL.size()];
        for (var i = 0; i < ALL.size(); i++) {
            names[i] = name(i);
            subs[i] = label(i);
        }
        var v = new PickList(WatchUi.loadResource(Rez.Strings.AppName), names, subs);
        v.index = last;
        return v;
    }

    // Times may have changed in the timer: rebuild the second lines.
    function refresh(v) {
        for (var i = 0; i < ALL.size(); i++) {
            v.subs[i] = label(i);
        }
    }
}

// Opens the timer for the tea picked in the list.
class TeaPicker {

    function initialize() {
    }

    function onPicked(tag, index) {
        if (index < 0) {
            return;
        }
        Teas.last = index;
        Teas.save();
        var v = new BrewView(index);
        WatchUi.pushView(v, new BrewDelegate(v), WatchUi.SLIDE_LEFT);
    }
}

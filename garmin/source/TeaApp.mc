// Tea Timer for Garmin
// Copyright (C) 2026 Jon Solberg
//
// This program is free software: you can redistribute it and/or modify
// it under the terms of the GNU General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version.
//
// This program is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
// GNU General Public License for more details.
//
// You should have received a copy of the GNU General Public License
// along with this program. If not, see <https://www.gnu.org/licenses/>.

import Toybox.Application;
import Toybox.Lang;
import Toybox.WatchUi;

class TeaApp extends Application.AppBase {

    function initialize() {
        AppBase.initialize();
    }

    function onStart(state) {
        Teas.load();
        Theme.apply();
    }

    function onStop(state) {
        Teas.save();
    }

    // Starts on the tea list, on the tea used last.
    function getInitialView() {
        var v = Teas.listView();
        return [v, new PickListDelegate(v, new TeaPicker(), :tea)];
    }
}

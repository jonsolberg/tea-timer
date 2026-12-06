package se.jonsolberg.teatimer;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Auto, light or dark. Auto follows the phone; light and dark override the night mode the
 * resources are picked by (values/ or values-night/) for every screen of the app.
 *
 * Part of Tea Timer. Copyright (C) 2026 Jon Solberg
 * Licensed under the GNU General Public License v3 or later.
 */
final class ThemePref {
    static final String AUTO = "auto", LIGHT = "light", DARK = "dark";
    private static final String PREFS = "theme", KEY = "mode";

    private ThemePref() {}

    static String get(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, AUTO);
    }

    static void set(Context c, String mode) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode).apply();
    }

    /** Use from attachBaseContext: a context whose night mode follows the choice. */
    static Context wrap(Context base) {
        String mode = get(base);
        if (AUTO.equals(mode)) return base;
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (DARK.equals(mode) ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return base.createConfigurationContext(conf);
    }
}

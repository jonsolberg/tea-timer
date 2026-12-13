package se.jonsolberg.teatimer;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;

import java.util.Locale;

/**
 * Theme (auto, light or dark) and language (phone, English or Swedish). "Auto" and "phone"
 * follow the phone; the others override the configuration that resources are picked by,
 * for every screen of the app and for its notifications.
 *
 * Part of Tea Timer. Copyright (C) 2026 Jon Solberg
 * Licensed under the GNU General Public License v3 or later.
 */
final class ThemePref {
    static final String AUTO = "auto", LIGHT = "light", DARK = "dark";
    static final String LANG_PHONE = "", LANG_EN = "en", LANG_SV = "sv";
    private static final String PREFS = "theme", KEY = "mode", KEY_LANG = "lang";

    private ThemePref() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static String get(Context c) {
        return prefs(c).getString(KEY, AUTO);
    }

    static void set(Context c, String mode) {
        prefs(c).edit().putString(KEY, mode).apply();
    }

    static String lang(Context c) {
        return prefs(c).getString(KEY_LANG, LANG_PHONE);
    }

    static void setLang(Context c, String lang) {
        prefs(c).edit().putString(KEY_LANG, lang).apply();
    }

    /** Use from attachBaseContext (or before building texts): theme and language applied. */
    static Context wrap(Context base) {
        String mode = get(base);
        String lang = lang(base);
        if (AUTO.equals(mode) && LANG_PHONE.equals(lang)) return base;
        Configuration conf = new Configuration(base.getResources().getConfiguration());
        if (!AUTO.equals(mode)) {
            conf.uiMode = (conf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                    | (DARK.equals(mode) ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        }
        if (!LANG_PHONE.equals(lang)) {
            conf.setLocales(new LocaleList(new Locale(lang)));
        }
        return base.createConfigurationContext(conf);
    }
}

package se.jonsolberg.teatimer;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import java.util.Locale;

/**
 * The one screen: app bar (theme, ⋮ menu), timer card and a 3 x 4 grid of teas.
 *
 * Part of Tea Timer. Copyright (C) 2026 Jon Solberg
 * Licensed under the GNU General Public License v3 or later.
 */
public class MainActivity extends Activity {
    private static final int COLUMNS = 3;

    private TimerStore store;
    private TextView teaName, teaTemp, timeText, status, snackbar;
    private Button startPause;
    private ImageButton resetButton;
    private LinearLayout teaList;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            render();
            handler.postDelayed(this, 200);
        }
    };
    private final Runnable hideSnackbar = () -> snackbar.animate().alpha(0f).setDuration(200)
            .withEndAction(() -> snackbar.setVisibility(View.GONE));

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(ThemePref.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (savedInstanceState == null) UpdateChecker.start(this);
        store = new TimerStore(this);
        Notifications.ensureChannels(this);

        teaName = findViewById(R.id.teaName);
        teaTemp = findViewById(R.id.teaTemp);
        timeText = findViewById(R.id.time);
        status = findViewById(R.id.status);
        startPause = findViewById(R.id.startPause);
        resetButton = findViewById(R.id.reset);
        teaList = findViewById(R.id.teaList);
        snackbar = findViewById(R.id.snackbar);

        startPause.setOnClickListener(v -> {
            if (AlarmService.isRinging()) {
                AlarmService.stop(this);
            } else if (store.isRunning()) {
                TimerController.pause(this);
            } else {
                TimerController.start(this);
            }
            render();
        });
        findViewById(R.id.minus).setOnClickListener(v -> {
            TimerController.adjust(this, -30_000);
            render();
        });
        findViewById(R.id.plus).setOnClickListener(v -> {
            TimerController.adjust(this, 30_000);
            render();
        });
        resetButton.setOnClickListener(v -> {
            TimerController.reset(this);
            render();
        });

        ImageButton themeBtn = findViewById(R.id.themeBtn);
        String mode = ThemePref.get(this);
        themeBtn.setImageResource(ThemePref.DARK.equals(mode) ? R.drawable.ic_theme_dark
                : ThemePref.LIGHT.equals(mode) ? R.drawable.ic_theme_light : R.drawable.ic_theme_auto);
        themeBtn.setOnClickListener(this::showThemeMenu);
        findViewById(R.id.moreBtn).setOnClickListener(this::showMoreMenu);

        askForNotificationPermission();
        askForFullScreenPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildTeaList();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    // ---- App bar menus ----

    private void showThemeMenu(View anchor) {
        String cur = ThemePref.get(this);
        new TeaMenu(this)
                .check(R.string.theme_auto, ThemePref.AUTO.equals(cur), () -> applyTheme(ThemePref.AUTO))
                .check(R.string.theme_light, ThemePref.LIGHT.equals(cur), () -> applyTheme(ThemePref.LIGHT))
                .check(R.string.theme_dark, ThemePref.DARK.equals(cur), () -> applyTheme(ThemePref.DARK))
                .showAt(anchor);
    }

    private void applyTheme(String mode) {
        if (mode.equals(ThemePref.get(this))) return;
        ThemePref.set(this, mode);
        recreate();
    }

    private void showMoreMenu(View anchor) {
        new TeaMenu(this)
                .sub(R.string.language, () -> showLanguageMenu(anchor))
                .item(R.string.about, this::showAbout)
                .showAt(anchor);
    }

    private void showLanguageMenu(View anchor) {
        String cur = ThemePref.lang(this);
        new TeaMenu(this)
                .check(R.string.language_phone, ThemePref.LANG_PHONE.equals(cur),
                        () -> setLanguage(ThemePref.LANG_PHONE))
                .check("English", ThemePref.LANG_EN.equals(cur), () -> setLanguage(ThemePref.LANG_EN))
                .check("Svenska", ThemePref.LANG_SV.equals(cur), () -> setLanguage(ThemePref.LANG_SV))
                .showAt(anchor);
    }

    private void setLanguage(String lang) {
        if (lang.equals(ThemePref.lang(this))) return;
        ThemePref.setLang(this, lang);
        // Channel names in the phone's notification settings follow the new language too.
        Notifications.ensureChannels(this);
        recreate();
    }

    private void showAbout() {
        View v = getLayoutInflater().inflate(R.layout.dialog_about, null);
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        ((TextView) v.findViewById(R.id.aboutVersion)).setText(getString(R.string.version, version));
        v.findViewById(R.id.beer).setOnClickListener(b -> openUrl("https://ko-fi.com/jonsolberg"));
        v.findViewById(R.id.github).setOnClickListener(b -> openUrl("https://github.com/jonsolberg/tea-timer"));
        v.findViewById(R.id.site).setOnClickListener(b -> openUrl("https://jonsolberg.se:8080/"));
        new TeaDialog(this).view(v).negative(R.string.close, null).show();
    }

    // ---- Permissions ----

    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    /** Android 14+: the "Tea is ready" screen over the lock screen needs this permission. */
    private void askForFullScreenPermission() {
        if (Build.VERSION.SDK_INT < 34) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm.canUseFullScreenIntent()) return;
        SharedPreferences prefs = getSharedPreferences("ui", MODE_PRIVATE);
        if (prefs.getBoolean("askedFullScreen", false)) return;
        prefs.edit().putBoolean("askedFullScreen", true).apply();
        new TeaDialog(this)
                .title(R.string.fullscreen_title)
                .message(R.string.fullscreen_text)
                .positive(R.string.fullscreen_allow, () -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:" + getPackageName())));
                    } catch (RuntimeException ignored) {
                    }
                })
                .negative(R.string.not_now, null)
                .show();
    }

    // ---- Timer card ----

    private void render() {
        long now = System.currentTimeMillis();
        Tea tea = store.tea();
        teaName.setText(tea.nameRes);
        teaTemp.setText(tea.temp.isEmpty() ? getString(R.string.long_press_custom)
                : getString(R.string.water_temp, tea.temp));

        boolean running = store.isRunning();
        long rem = store.remaining(now);

        // Safety net in case the alarm was lost (e.g. after a reboot).
        if (running && rem == 0 && now - store.endAt() > 3000) {
            TimerController.finish(this, false);
            running = false;
        }

        boolean ready = !running && store.finishedAt() > 0;
        boolean paused = !running && store.isPaused();
        if (!running) rem = store.pausedRemaining();

        timeText.setText(format(ready ? 0 : rem));
        timeText.setTextColor(getColor(ready || (running && rem == 0) ? R.color.accent : R.color.text));

        boolean alarm = AlarmService.isRinging();
        // Blink "Your tea is ready!" while the alarm rings.
        status.setAlpha(alarm && (now / 500) % 2 == 1 ? 0.35f : 1f);

        if (running) {
            status.setText(rem == 0 ? R.string.ready_status : R.string.steeping);
        } else if (ready) {
            status.setText(R.string.ready_status);
        } else if (paused) {
            status.setText(R.string.paused);
        } else {
            status.setText("");
        }

        startPause.setText(alarm ? R.string.stop_alarm
                : running ? R.string.pause : paused ? R.string.resume : R.string.start);
        resetButton.setVisibility(running || paused || ready || rem != store.durationMs()
                ? View.VISIBLE : View.INVISIBLE);

        if (running) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    // ---- Tea grid ----

    private void buildTeaList() {
        teaList.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        String selected = store.teaId();
        LinearLayout row = null;
        for (int i = 0; i < Tea.ALL.length; i++) {
            if (i % COLUMNS == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                teaList.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            }
            Tea t = Tea.ALL[i];
            View tile = inflater.inflate(R.layout.item_tea, row, false);
            boolean on = t.id.equals(selected);
            TextView name = tile.findViewById(R.id.name);
            name.setText(t.nameRes);
            if (on) name.setTypeface(null, android.graphics.Typeface.BOLD);
            TextView info = tile.findViewById(R.id.info);
            String time = format(store.secondsFor(t) * 1000L);
            info.setText(t.temp.isEmpty() ? time : time + " · " + t.temp);
            if (store.hasCustom(t) && !t.isCustom()) info.setTextColor(getColor(R.color.accent));
            tile.setBackgroundResource(on ? R.drawable.tea_item_selected : R.drawable.tea_item);
            tile.setOnClickListener(v -> onTeaTapped(t));
            tile.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                editTime(t);
                return true;
            });
            row.addView(tile);
        }
    }

    private void onTeaTapped(Tea t) {
        if (store.isRunning()) {
            showSnackbar(R.string.switch_blocked);
            return;
        }
        if (t.isCustom()) {
            editTime(t);
            return;
        }
        TimerController.select(this, t);
        buildTeaList();
        render();
    }

    private void editTime(Tea t) {
        if (store.isRunning() && t.id.equals(store.teaId())) {
            showSnackbar(R.string.switch_blocked);
            return;
        }
        int current = store.secondsFor(t);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);

        NumberPicker minutes = new NumberPicker(this);
        minutes.setMinValue(0);
        minutes.setMaxValue(30);
        minutes.setValue(Math.min(30, current / 60));

        String[] secLabels = new String[12];
        for (int i = 0; i < secLabels.length; i++) {
            secLabels[i] = String.format(Locale.ROOT, "%02d", i * 5);
        }
        NumberPicker seconds = new NumberPicker(this);
        seconds.setMinValue(0);
        seconds.setMaxValue(secLabels.length - 1);
        seconds.setDisplayedValues(secLabels);
        seconds.setValue((current % 60) / 5);

        if (Build.VERSION.SDK_INT >= 29) {
            for (NumberPicker p : new NumberPicker[]{minutes, seconds}) {
                p.setTextColor(getColor(R.color.text));
                p.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
                        22, getResources().getDisplayMetrics()));
            }
        }

        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        TextView colon = new TextView(this);
        colon.setText(":");
        colon.setTextSize(28);
        colon.setTextColor(getColor(R.color.text));
        colon.setPadding(pad, 0, pad, 0);

        box.addView(minutes);
        box.addView(colon);
        box.addView(seconds);

        TeaDialog d = new TeaDialog(this)
                .title(getString(R.string.set_time_for, getString(t.nameRes)))
                .view(box)
                .positive(R.string.ok, () -> {
                    int secs = Math.max(5, minutes.getValue() * 60 + seconds.getValue() * 5);
                    store.setCustomSeconds(t, secs);
                    if (!store.isRunning() && (t.isCustom() || t.id.equals(store.teaId()))) {
                        TimerController.select(this, t);
                    }
                    buildTeaList();
                    render();
                })
                .negative(R.string.cancel, null);

        if (!t.isCustom() && store.hasCustom(t)) {
            d.neutral(R.string.restore_default, () -> {
                store.clearCustom(t);
                if (!store.isRunning() && t.id.equals(store.teaId())) {
                    TimerController.select(this, t);
                }
                buildTeaList();
                render();
            });
        }
        d.show();
    }

    // ---- Helpers ----

    private void showSnackbar(int res) {
        handler.removeCallbacks(hideSnackbar);
        snackbar.animate().cancel();
        snackbar.setText(res);
        snackbar.setAlpha(0f);
        snackbar.setVisibility(View.VISIBLE);
        snackbar.animate().alpha(1f).setDuration(150);
        handler.postDelayed(hideSnackbar, 2500);
    }

    private static String format(long ms) {
        long s = (ms + 999) / 1000;
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException ignored) {
        }
    }
}

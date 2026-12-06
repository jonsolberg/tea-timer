package se.jonsolberg.teatimer;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {
    private TimerStore store;
    private TextView teaName, teaTemp, timeText, status;
    private Button startPause, resetButton;
    private LinearLayout teaList;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            render();
            handler.postDelayed(this, 200);
        }
    };

    @Override
    protected void attachBaseContext(android.content.Context base) {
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
        findViewById(R.id.beer).setOnClickListener(v -> openUrl("https://ko-fi.com/jonsolberg"));
        findViewById(R.id.github).setOnClickListener(v -> openUrl("https://github.com/jonsolberg/tea-timer"));
        findViewById(R.id.site).setOnClickListener(v -> openUrl("https://jonsolberg.se:8080/"));
        setupTheme();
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
        new AlertDialog.Builder(this)
                .setTitle(R.string.fullscreen_title)
                .setMessage(R.string.fullscreen_text)
                .setPositiveButton(R.string.fullscreen_allow, (d, w) -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:" + getPackageName())));
                    } catch (RuntimeException ignored) {
                    }
                })
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    private void render() {
        long now = System.currentTimeMillis();
        Tea tea = store.tea();
        teaName.setText(tea.nameRes);
        teaTemp.setText(tea.temp.isEmpty() ? "" : getString(R.string.water_temp, tea.temp));
        teaTemp.setVisibility(tea.temp.isEmpty() ? View.GONE : View.VISIBLE);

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

    private void buildTeaList() {
        teaList.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        String selected = store.teaId();
        for (Tea t : Tea.ALL) {
            View row = inflater.inflate(R.layout.item_tea, teaList, false);
            ((TextView) row.findViewById(R.id.name)).setText(t.nameRes);
            ((TextView) row.findViewById(R.id.temp)).setText(t.temp);
            TextView time = row.findViewById(R.id.time);
            time.setText(format(store.secondsFor(t) * 1000L));
            if (store.hasCustom(t) && !t.isCustom()) time.setTextColor(getColor(R.color.accent));
            row.setBackgroundResource(t.id.equals(selected)
                    ? R.drawable.tea_item_selected : R.drawable.tea_item);
            row.setOnClickListener(v -> onTeaTapped(t));
            row.setOnLongClickListener(v -> {
                editTime(t);
                return true;
            });
            teaList.addView(row);
        }
    }

    private void onTeaTapped(Tea t) {
        if (store.isRunning()) {
            Toast.makeText(this, R.string.switch_blocked, Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, R.string.switch_blocked, Toast.LENGTH_SHORT).show();
            return;
        }
        int current = store.secondsFor(t);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, 0);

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

        TextView colon = new TextView(this);
        colon.setText(":");
        colon.setTextSize(28);
        colon.setPadding(pad, 0, pad, 0);

        box.addView(minutes);
        box.addView(colon);
        box.addView(seconds);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(getString(R.string.set_time_for, getString(t.nameRes)))
                .setView(box)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    int secs = Math.max(5, minutes.getValue() * 60 + seconds.getValue() * 5);
                    store.setCustomSeconds(t, secs);
                    if (!store.isRunning() && (t.isCustom() || t.id.equals(store.teaId()))) {
                        TimerController.select(this, t);
                    }
                    buildTeaList();
                    render();
                })
                .setNegativeButton(android.R.string.cancel, null);

        if (!t.isCustom() && store.hasCustom(t)) {
            b.setNeutralButton(R.string.restore_default, (d, w) -> {
                store.clearCustom(t);
                if (!store.isRunning() && t.id.equals(store.teaId())) {
                    TimerController.select(this, t);
                }
                buildTeaList();
                render();
            });
        }
        b.show();
    }

    private static String format(long ms) {
        long s = (ms + 999) / 1000;
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (android.content.ActivityNotFoundException ignored) { }
    }

    /** Auto, light or dark: the chosen one is filled; a change redraws the app at once. */
    private void setupTheme() {
        String cur = ThemePref.get(this);
        int[] ids = {R.id.themeAuto, R.id.themeLight, R.id.themeDark};
        String[] modes = {ThemePref.AUTO, ThemePref.LIGHT, ThemePref.DARK};
        for (int i = 0; i < ids.length; i++) {
            Button b = findViewById(ids[i]);
            boolean on = modes[i].equals(cur);
            b.setBackgroundResource(on ? R.drawable.btn_primary : R.drawable.btn_text);
            b.setTextColor(getColor(on ? R.color.on_accent : R.color.text));
            b.setTypeface(null, on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            final String mode = modes[i];
            b.setOnClickListener(v -> {
                if (mode.equals(ThemePref.get(this))) return;
                v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                ThemePref.set(this, mode);
                recreate();
            });
        }
    }
}

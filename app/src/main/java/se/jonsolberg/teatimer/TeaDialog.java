package se.jonsolberg.teatimer;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * A dialog in the app's own look (colours, rounded card, buttons) for both themes,
 * instead of the system's grey AlertDialog.
 *
 * Part of Tea Timer. Copyright (C) 2026 Jon Solberg
 * Licensed under the GNU General Public License v3 or later.
 */
final class TeaDialog {
    private final Activity activity;
    private final Dialog dialog;
    private final View root;

    TeaDialog(Activity activity) {
        this.activity = activity;
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        root = LayoutInflater.from(activity).inflate(R.layout.dialog_tea, null);
        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = activity.getResources().getDisplayMetrics().widthPixels;
            float dp = activity.getResources().getDisplayMetrics().density;
            w.setLayout(Math.min(width - Math.round(48 * dp), Math.round(420 * dp)),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    TeaDialog title(CharSequence t) {
        TextView v = root.findViewById(R.id.dlgTitle);
        v.setText(t);
        v.setVisibility(View.VISIBLE);
        return this;
    }

    TeaDialog title(int res) {
        return title(activity.getString(res));
    }

    TeaDialog message(CharSequence m) {
        TextView v = root.findViewById(R.id.dlgMessage);
        v.setText(m);
        v.setVisibility(View.VISIBLE);
        return this;
    }

    TeaDialog message(int res) {
        return message(activity.getString(res));
    }

    TeaDialog view(View content) {
        FrameLayout box = root.findViewById(R.id.dlgContent);
        box.addView(content);
        box.setVisibility(View.VISIBLE);
        return this;
    }

    /** Filled main button, at the right. */
    TeaDialog positive(CharSequence text, Runnable action) {
        return button(R.id.dlgPositive, text, action);
    }

    TeaDialog positive(int res, Runnable action) {
        return positive(activity.getString(res), action);
    }

    TeaDialog negative(CharSequence text, Runnable action) {
        return button(R.id.dlgNegative, text, action);
    }

    TeaDialog negative(int res, Runnable action) {
        return negative(activity.getString(res), action);
    }

    /** Extra text button at the left, e.g. "Default". */
    TeaDialog neutral(CharSequence text, Runnable action) {
        return button(R.id.dlgNeutral, text, action);
    }

    TeaDialog neutral(int res, Runnable action) {
        return neutral(activity.getString(res), action);
    }

    TeaDialog cancelable(boolean c) {
        dialog.setCancelable(c);
        dialog.setCanceledOnTouchOutside(c);
        return this;
    }

    void dismiss() {
        dialog.dismiss();
    }

    private TeaDialog button(int id, CharSequence text, Runnable action) {
        Button b = root.findViewById(id);
        b.setText(text);
        b.setVisibility(View.VISIBLE);
        root.findViewById(R.id.dlgButtons).setVisibility(View.VISIBLE);
        b.setOnClickListener(v -> {
            dialog.dismiss();
            if (action != null) action.run();
        });
        return this;
    }

    void show() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        dialog.show();
    }
}

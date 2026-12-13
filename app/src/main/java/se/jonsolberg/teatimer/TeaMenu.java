package se.jonsolberg.teatimer;

import android.app.Activity;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * A drop-down menu in the app's own look, opened from a toolbar button. Items can show a
 * check mark (for the chosen theme or language) or an arrow (for a submenu).
 *
 * Part of Tea Timer. Copyright (C) 2026 Jon Solberg
 * Licensed under the GNU General Public License v3 or later.
 */
final class TeaMenu {
    private static final class Item {
        final CharSequence text;
        final boolean checked, more;
        final Runnable action;

        Item(CharSequence text, boolean checked, boolean more, Runnable action) {
            this.text = text;
            this.checked = checked;
            this.more = more;
            this.action = action;
        }
    }

    private final Activity activity;
    private final List<Item> items = new ArrayList<>();

    TeaMenu(Activity activity) {
        this.activity = activity;
    }

    TeaMenu item(CharSequence text, Runnable action) {
        items.add(new Item(text, false, false, action));
        return this;
    }

    TeaMenu item(int res, Runnable action) {
        return item(activity.getString(res), action);
    }

    TeaMenu check(CharSequence text, boolean checked, Runnable action) {
        items.add(new Item(text, checked, false, action));
        return this;
    }

    TeaMenu check(int res, boolean checked, Runnable action) {
        return check(activity.getString(res), checked, action);
    }

    TeaMenu sub(int res, Runnable action) {
        items.add(new Item(activity.getString(res), false, true, action));
        return this;
    }

    void showAt(View anchor) {
        LayoutInflater inf = LayoutInflater.from(activity);
        LinearLayout list = (LinearLayout) inf.inflate(R.layout.menu_tea, null);
        PopupWindow pw = new PopupWindow(list, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        for (Item it : items) {
            View row = inf.inflate(R.layout.menu_item, list, false);
            ((TextView) row.findViewById(R.id.menuText)).setText(it.text);
            TextView end = row.findViewById(R.id.menuEnd);
            if (it.checked) {
                end.setText("✓");
                end.setVisibility(View.VISIBLE);
                ((TextView) row.findViewById(R.id.menuText)).setTextColor(activity.getColor(R.color.accent));
            } else if (it.more) {
                end.setText("›");
                end.setTextColor(activity.getColor(R.color.muted));
                end.setVisibility(View.VISIBLE);
            }
            row.setOnClickListener(v -> {
                pw.dismiss();
                if (it.action != null) anchor.post(it.action);
            });
            list.addView(row);
        }
        // The rounded card is the window background, so the shadow follows its corners.
        pw.setBackgroundDrawable(activity.getDrawable(R.drawable.menu_bg));
        pw.setOutsideTouchable(true);
        pw.setElevation(10 * activity.getResources().getDisplayMetrics().density);
        pw.setAnimationStyle(android.R.style.Animation_Dialog);
        pw.showAsDropDown(anchor, 0, 0, Gravity.END);
    }
}

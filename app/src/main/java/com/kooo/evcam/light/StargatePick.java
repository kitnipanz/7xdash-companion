package com.kooo.evcam.light;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kooo.evcam.R;
import com.kooo.evcam.input.ShortcutAction;
import com.kooo.evcam.ui.CamDialogs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The "Play on Stargate" action (shortcuts, Macro pad, automation): choosing which design it
 * plays, naming it in lists, and finding the design when it runs.
 *
 * <p>The choice is a design key: {@code s:<saved id>} for one of My designs, or a ready-made key
 * ({@code m:NAME} moving, {@code p:NAME} still, see {@link StargateUi#READY_MADE}).
 */
public final class StargatePick {

    private static final long TICK_MS = 100;

    private StargatePick() {
    }

    /** The design a choice names, or null when it was deleted. */
    public static StargateAnimation resolve(Context context, String choice) {
        try {
            if (choice.startsWith("s:")) {
                StargateDesigns.Saved s = StargateDesigns.get(context, Long.parseLong(choice.substring(2)));
                return s == null ? null : s.animation;
            }
            if (choice.startsWith("m:") || choice.startsWith("p:")) {
                return StargateUi.readyMade(choice);
            }
        } catch (IllegalArgumentException ignored) {
            // A key from an older version; treated as gone
        }
        return null;
    }

    /** The design's name, or null when it was deleted. */
    public static String name(Context context, String choice) {
        try {
            if (choice.startsWith("s:")) {
                StargateDesigns.Saved s = StargateDesigns.get(context, Long.parseLong(choice.substring(2)));
                return s == null ? null : s.name;
            }
            if (choice.startsWith("m:") || choice.startsWith("p:")) {
                return StargateUi.readyMadeName(context, choice);
            }
        } catch (IllegalArgumentException ignored) {
            // As above
        }
        return null;
    }

    /** "Stargate: Hearts" for a Stargate key, null for any other action. */
    public static String label(Context context, String actionKey) {
        if (ShortcutAction.fromKey(actionKey) != ShortcutAction.STARGATE_PLAY) {
            return null;
        }
        String n = name(context, ShortcutAction.choice(actionKey));
        return context.getString(R.string.stargate_play_named,
                n == null ? context.getString(R.string.stargate_design_missing) : n);
    }

    /** Runs a Stargate key: plays the design on the curtain. */
    public static void play(Context context, String actionKey) {
        StargateAnimation a = resolve(context, ShortcutAction.choice(actionKey));
        if (a == null) {
            com.kooo.evcam.ui.Notice.makeText(context, R.string.stargate_design_missing,
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        // Failures are shown by StargateCurtain itself
        StargateCurtain.paint(context, a, (ok, line) -> {
        });
    }

    /**
     * Runs a Stargate key as a toggle: when this design is already on the curtain, stops it (the
     * curtain goes back to the car's own); otherwise plays it, replacing any other design.
     */
    public static void toggle(Context context, String actionKey) {
        StargateAnimation a = resolve(context, ShortcutAction.choice(actionKey));
        if (a != null && StargateCurtain.isPlaying() && same(StargateCurtain.painted(context), a)) {
            StargateCurtain.forget(context);
            return;
        }
        play(context, actionKey);
    }

    private static boolean same(StargateAnimation x, StargateAnimation y) {
        return x != null && y != null && x.saveFrames().equals(y.saveFrames());
    }

    // ================================================================= choosing

    private static final class Row {
        final String choice;
        final String name;
        final StargateAnimation anim;

        Row(String choice, String name, StargateAnimation anim) {
            this.choice = choice;
            this.name = name;
            this.anim = anim;
        }
    }

    /**
     * Asks which design the action should play: My designs, then the ready-made ones, each with
     * its name and a moving preview. Hands back the stored action key and the line to show for it.
     */
    public static void choose(Activity activity, BiConsumer<String, String> chosen) {
        Context c = activity;
        List<Row> mine = new ArrayList<>();
        for (StargateDesigns.Saved s : StargateDesigns.list(c)) {
            mine.add(new Row("s:" + s.id, s.name, s.animation));
        }
        List<Row> ready = new ArrayList<>();
        for (String key : StargateUi.READY_MADE) {
            ready.add(new Row(key, StargateUi.readyMadeName(c, key), StargateUi.readyMade(key)));
        }

        Handler main = new Handler(Looper.getMainLooper());
        List<StargateBarView> bars = new ArrayList<>();
        List<StargateAnimation> anims = new ArrayList<>();
        AlertDialog[] shown = new AlertDialog[1];

        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = StargateUi.dp(c, 20);
        list.setPadding(pad, StargateUi.dp(c, 8), pad, StargateUi.dp(c, 8));

        heading(list, c.getString(R.string.stargate_studio_my_designs));
        if (mine.isEmpty()) {
            TextView none = new TextView(c);
            none.setText(R.string.stargate_pick_none_saved);
            none.setTextAppearance(R.style.TextAppearance_Cam_Caption);
            none.setTextColor(c.getColor(R.color.text_tertiary));
            none.setPadding(0, 0, 0, StargateUi.dp(c, 8));
            list.addView(none);
        }
        BiConsumer<Row, View> add = (row, v) -> {
            v.setOnClickListener(x -> {
                if (shown[0] != null) {
                    shown[0].dismiss();
                }
                String key = ShortcutAction.keyWith(ShortcutAction.STARGATE_PLAY, row.choice);
                chosen.accept(key, label(c, key));
            });
            list.addView(v);
        };
        for (Row r : mine) {
            add.accept(r, row(c, r, bars, anims));
        }
        heading(list, c.getString(R.string.stargate_library_ready_made));
        for (Row r : ready) {
            add.accept(r, row(c, r, bars, anims));
        }

        ScrollView scroll = new ScrollView(c);
        scroll.addView(list);

        long[] step = {0};
        Runnable tick = new Runnable() {
            @Override
            public void run() {
                step[0]++;
                for (int i = 0; i < bars.size(); i++) {
                    StargateAnimation a = anims.get(i);
                    long every = Math.max(1, a.frameMs / TICK_MS);
                    bars.get(i).setFrame(a.frames.get((int) ((step[0] / every) % a.size())));
                }
                main.postDelayed(this, TICK_MS);
            }
        };

        shown[0] = CamDialogs.show(new MaterialAlertDialogBuilder(activity, R.style.Theme_Cam_MaterialAlertDialog)
                .setTitle(R.string.stargate_pick_title)
                .setView(scroll)
                .setNegativeButton(android.R.string.cancel, null)
                .setOnDismissListener(d -> main.removeCallbacksAndMessages(null)));
        if (shown[0] != null && shown[0].getWindow() != null) {
            shown[0].getWindow().setLayout(Math.round(c.getResources().getDisplayMetrics().widthPixels * 0.7f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        main.post(tick);
    }

    private static void heading(LinearLayout list, String text) {
        Context c = list.getContext();
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextAppearance(R.style.TextAppearance_Cam_Body);
        t.setTextColor(c.getColor(R.color.text_secondary));
        t.setPadding(0, StargateUi.dp(c, 12), 0, StargateUi.dp(c, 6));
        list.addView(t);
    }

    /** Moving preview, then the name and "Still" / "12 frames". */
    private static View row(Context c, Row r, List<StargateBarView> bars, List<StargateAnimation> anims) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int v = StargateUi.dp(c, 8);
        row.setPadding(StargateUi.dp(c, 8), v, StargateUi.dp(c, 8), v);
        row.setClickable(true);
        TypedValue ripple = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);

        StargateBarView bar = new StargateBarView(c);
        bar.setFrame(r.anim.frames.get(0));
        if (r.anim.isAnimated()) {
            bars.add(bar);
            anims.add(r.anim);
        }
        row.addView(bar, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 3f));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(StargateUi.dp(c, 16), 0, 0, 0);
        TextView name = new TextView(c);
        name.setText(r.name);
        name.setTextAppearance(R.style.TextAppearance_Cam_Body);
        name.setTextColor(c.getColor(R.color.text_primary));
        texts.addView(name);
        TextView kind = new TextView(c);
        kind.setText(StargateUi.kind(c, r.anim));
        kind.setTextAppearance(R.style.TextAppearance_Cam_Caption);
        kind.setTextColor(c.getColor(R.color.text_secondary));
        texts.addView(kind);
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f));
        return row;
    }
}

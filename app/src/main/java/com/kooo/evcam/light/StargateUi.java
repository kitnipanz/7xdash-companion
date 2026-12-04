package com.kooo.evcam.light;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.kooo.evcam.R;

/** Buttons and labels shared by the Stargate library and editor, so both look the same. */
final class StargateUi {

    private StargateUi() {
    }

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** A choice in a toggle group: the chosen one solid orange with white text. */
    static MaterialButton toggle(Context c, MaterialButtonToggleGroup group, String label) {
        MaterialButton b = new MaterialButton(c, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setId(View.generateViewId());
        b.setText(label);
        b.setAllCaps(false);
        int[][] states = {{android.R.attr.state_checked}, {}};
        b.setBackgroundTintList(new ColorStateList(states,
                new int[]{c.getColor(R.color.energy), Color.TRANSPARENT}));
        b.setTextColor(new ColorStateList(states,
                new int[]{Color.WHITE, c.getColor(R.color.text_primary)}));
        group.addView(b, new LinearLayout.LayoutParams(0, dp(c, 56), 1f));
        return b;
    }

    /** A choice outside a toggle group (rows of them): the chosen one solid orange with white text. */
    static MaterialButton choice(Context c, String label) {
        MaterialButton b = new MaterialButton(c, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setId(View.generateViewId());
        b.setText(label);
        b.setAllCaps(false);
        b.setCheckable(true);
        b.setMaxLines(2);
        int[][] states = {{android.R.attr.state_checked}, {}};
        b.setBackgroundTintList(new ColorStateList(states,
                new int[]{c.getColor(R.color.energy), Color.TRANSPARENT}));
        b.setTextColor(new ColorStateList(states,
                new int[]{Color.WHITE, c.getColor(R.color.text_primary)}));
        return b;
    }

    /** A plain rail-style button. */
    static MaterialButton plain(Context c, String label) {
        MaterialButton b = new MaterialButton(new ContextThemeWrapper(c, R.style.ThemeOverlay_Cam_RailSmall),
                null, com.google.android.material.R.attr.materialButtonStyle);
        b.setText(label);
        b.setAllCaps(false);
        return b;
    }

    /** The main action on a screen: solid orange, white text. */
    static void primary(Context c, MaterialButton b) {
        b.setBackgroundTintList(ColorStateList.valueOf(c.getColor(R.color.energy)));
        b.setTextColor(Color.WHITE);
        b.setIconTint(ColorStateList.valueOf(Color.WHITE));
    }

    static String movingLabel(Context c, StargateAnimation.Moving m) {
        switch (m) {
            case ARROWS_LEFT:
                return c.getString(R.string.stargate_moving_arrows_left);
            case ARROWS_RIGHT:
                return c.getString(R.string.stargate_moving_arrows_right);
            case WAVE:
                return c.getString(R.string.stargate_moving_wave);
            case SCANNER:
                return c.getString(R.string.stargate_moving_scanner);
            case TWINKLE:
            default:
                return c.getString(R.string.stargate_moving_twinkle);
        }
    }

    static String patternLabel(Context c, StargateFrame.Pattern p) {
        switch (p) {
            case CHEVRONS_LEFT:
                return c.getString(R.string.stargate_pattern_chevrons_left);
            case CHEVRONS_RIGHT:
                return c.getString(R.string.stargate_pattern_chevrons_right);
            case WAVE:
                return c.getString(R.string.stargate_pattern_wave);
            case HEARTS:
                return c.getString(R.string.stargate_pattern_hearts);
            case STARS:
                return c.getString(R.string.stargate_pattern_stars);
            case SPARKLE:
                return c.getString(R.string.stargate_pattern_sparkle);
            case BARS:
                return c.getString(R.string.stargate_pattern_bars);
            case CHECKER:
                return c.getString(R.string.stargate_pattern_checker);
            case FRAME:
                return c.getString(R.string.stargate_pattern_frame);
            case ALL_ON:
                return c.getString(R.string.stargate_pattern_all_on);
            case TEST_FIRST_DOT:
                return c.getString(R.string.stargate_pattern_test_first_dot);
            case TEST_LEFT_COLUMN:
                return c.getString(R.string.stargate_pattern_test_left_column);
            case TEST_TOP_ROW:
                return c.getString(R.string.stargate_pattern_test_top_row);
            case TEST_LEFT_HALF:
            default:
                return c.getString(R.string.stargate_pattern_test_left_half);
        }
    }

    // ================================================================= ready-made designs

    /** Ready-made designs, by key: "m:NAME" for a moving one, "p:NAME" for a still pattern. */
    static final String[] READY_MADE = {
            "m:ARROWS_RIGHT", "m:ARROWS_LEFT", "m:WAVE", "m:SCANNER", "m:TWINKLE",
            "p:CHEVRONS_RIGHT", "p:CHEVRONS_LEFT", "p:WAVE", "p:HEARTS", "p:STARS",
            "p:SPARKLE", "p:BARS", "p:CHECKER", "p:FRAME", "p:ALL_ON",
    };

    static StargateAnimation readyMade(String key) {
        if (key.startsWith("m:")) {
            return StargateAnimation.moving(StargateAnimation.Moving.valueOf(key.substring(2)));
        }
        return StargateAnimation.still(StargateFrame.pattern(StargateFrame.Pattern.valueOf(key.substring(2))));
    }

    static String readyMadeName(Context c, String key) {
        if (key.startsWith("m:")) {
            return movingLabel(c, StargateAnimation.Moving.valueOf(key.substring(2)));
        }
        return patternLabel(c, StargateFrame.Pattern.valueOf(key.substring(2)));
    }

    /** "Still" or "12 frames". */
    static String kind(Context c, StargateAnimation a) {
        return a.isAnimated() ? c.getString(R.string.stargate_kind_frames, a.size())
                : c.getString(R.string.stargate_kind_still);
    }
}

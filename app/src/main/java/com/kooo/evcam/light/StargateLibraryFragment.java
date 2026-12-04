package com.kooo.evcam.light;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.kooo.evcam.MainActivity;
import com.kooo.evcam.R;
import com.kooo.evcam.telemetry.Telemetry;
import com.kooo.evcam.ui.CamDialogs;

import java.util.ArrayList;
import java.util.List;

/**
 * The Stargate page: what is on the curtain now, then your designs and the ready-made ones as
 * cards with a moving preview. Tap a card to edit it in {@link StargateEditorFragment}; Send shows
 * it on the car straight away; ⋮ has Duplicate and Delete. The car test sits folded at the bottom.
 */
public class StargateLibraryFragment extends Fragment {

    private static final int COLUMNS = 3;
    private static final long TICK_MS = 100;
    /** The byte orders in the car test, the likelier ones first. */
    private static final StargateFrame.Layout[] LAYOUTS = {
            StargateFrame.Layout.ROWS, StargateFrame.Layout.ROWS_ONE,
            StargateFrame.Layout.COLOR, StargateFrame.Layout.ROW_BITS_PADDED,
            StargateFrame.Layout.COLUMN_BITS, StargateFrame.Layout.COLUMN_BITS_MSB,
            StargateFrame.Layout.ROW_BITS, StargateFrame.Layout.ROW_BITS_LSB,
            StargateFrame.Layout.COLUMNS, StargateFrame.Layout.COLUMNS_ONE,
            StargateFrame.Layout.RGB, StargateFrame.Layout.RGB565,
            StargateFrame.Layout.PNG,
    };
    private static final int LAYOUTS_PER_ROW = 4;

    /** The car test's plain picture: words across the curtain. */
    private static final String HELLO = "HELLO 7X";
    private static final StargateFrame.Pattern[] TESTS = {
            StargateFrame.Pattern.TEST_FIRST_DOT, StargateFrame.Pattern.TEST_LEFT_COLUMN,
            StargateFrame.Pattern.TEST_TOP_ROW, StargateFrame.Pattern.TEST_LEFT_HALF,
    };

    private final Handler main = new Handler(Looper.getMainLooper());
    private View root;
    private StargateBarView painted;
    private TextView paintedLine;
    private TextView status;
    private SwitchMaterial hold;

    /** Previews that move, ticked together. */
    private final List<Thumb> thumbs = new ArrayList<>();
    private Thumb paintedThumb;
    private long step;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            step++;
            for (Thumb t : thumbs) {
                long every = Math.max(1, t.anim.frameMs / TICK_MS);
                t.bar.setFrame(t.anim.frames.get((int) ((step / every) % t.anim.size())));
            }
            main.postDelayed(this, TICK_MS);
        }
    };

    private static final class Thumb {
        final StargateBarView bar;
        final StargateAnimation anim;

        Thumb(StargateBarView bar, StargateAnimation anim) {
            this.bar = bar;
            this.anim = anim;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stargate_library, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        Telemetry.get().keepCore(requireContext().getApplicationContext());
        painted = view.findViewById(R.id.sl_painted);
        paintedLine = view.findViewById(R.id.sl_painted_line);
        status = view.findViewById(R.id.sl_status);
        hold = view.findViewById(R.id.sl_hold);

        view.findViewById(R.id.sl_back).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openPage(MainActivity.PAGE_HOME);
            }
        });
        hold.setOnCheckedChangeListener((b, on) -> {
            if (!b.isPressed()) {
                return;
            }
            if (on) {
                StargateAnimation p = StargateCurtain.painted(requireContext());
                if (p == null) {
                    b.setChecked(false);
                    say(getString(R.string.stargate_studio_hold_nothing));
                    return;
                }
                StargateCurtain.hold(requireContext());
                say(getString(p.isAnimated() ? R.string.stargate_studio_hold_animation
                        : R.string.stargate_studio_holding));
            } else {
                StargateCurtain.stopHold();
            }
        });
        view.findViewById(R.id.sl_stop).setOnClickListener(v -> {
            StargateCurtain.forget(requireContext());
            hold.setChecked(false);
            say(getString(R.string.stargate_studio_stopped));
            showPainted();
        });

        MaterialButton testToggle = view.findViewById(R.id.sl_test_toggle);
        View test = view.findViewById(R.id.sl_test);
        testToggle.setOnClickListener(v -> {
            boolean show = test.getVisibility() != View.VISIBLE;
            test.setVisibility(show ? View.VISIBLE : View.GONE);
            testToggle.setText(show ? R.string.stargate_library_test_hide : R.string.stargate_library_test_show);
        });
        buildTest();

        if (!StargateCurtain.installed(requireContext())) {
            say(getString(R.string.stargate_studio_no_service));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Designs may have changed in the editor
        refresh();
    }

    private void refresh() {
        thumbs.clear();
        paintedThumb = null;
        buildMine();
        buildReady();
        showPainted();
        hold.setChecked(StargateCurtain.isHolding());
        main.removeCallbacks(tick);
        main.post(tick);
    }

    @Override
    public void onPause() {
        main.removeCallbacks(tick);
        super.onPause();
    }

    private void say(String line) {
        status.setText(line);
        status.setVisibility(line == null || line.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ================================================================= cards

    private void buildMine() {
        LinearLayout box = root.findViewById(R.id.sl_mine);
        List<View> cards = new ArrayList<>();
        cards.add(newCard());
        for (StargateDesigns.Saved s : StargateDesigns.list(requireContext())) {
            Bundle args = new Bundle();
            args.putLong(StargateEditorFragment.ARG_ID, s.id);
            cards.add(card(s.animation, s.name, args, v -> mineMenu(v, s)));
        }
        grid(box, cards);
    }

    private void buildReady() {
        LinearLayout box = root.findViewById(R.id.sl_ready);
        List<View> cards = new ArrayList<>();
        for (String key : StargateUi.READY_MADE) {
            Bundle args = new Bundle();
            args.putString(StargateEditorFragment.ARG_READY, key);
            StargateAnimation a = StargateUi.readyMade(key);
            String name = StargateUi.readyMadeName(requireContext(), key);
            cards.add(card(a, name, args, v -> readyMenu(v, a, name)));
        }
        grid(box, cards);
    }

    /** Lays the cards out in rows of {@link #COLUMNS}. */
    private void grid(LinearLayout box, List<View> cards) {
        box.removeAllViews();
        Context c = requireContext();
        int gap = StargateUi.dp(c, 12);
        for (int i = 0; i < cards.size(); i += COLUMNS) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int k = 0; k < COLUMNS; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (k > 0) {
                    lp.setMarginStart(gap);
                }
                View card = i + k < cards.size() ? cards.get(i + k) : new View(c);
                row.addView(card, lp);
            }
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = gap;
            box.addView(row, rowLp);
        }
    }

    private LinearLayout cardFrame() {
        Context c = requireContext();
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_pref_row_static);
        int pad = StargateUi.dp(c, 14);
        card.setPadding(pad, pad, pad, pad);
        card.setClickable(true);
        TypedValue ripple = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        card.setForeground(c.getDrawable(ripple.resourceId));
        return card;
    }

    /** One design: moving preview, name, kind; tap to edit, Send, ⋮. */
    private View card(StargateAnimation a, String name, Bundle editArgs, View.OnClickListener menu) {
        Context c = requireContext();
        LinearLayout card = cardFrame();
        StargateBarView bar = new StargateBarView(c);
        bar.setFrame(a.frames.get(0));
        if (a.isAnimated()) {
            thumbs.add(new Thumb(bar, a));
        }
        card.addView(bar);

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, StargateUi.dp(c, 10), 0, 0);
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(c);
        title.setText(name);
        title.setTextAppearance(R.style.TextAppearance_Cam_Body);
        title.setTextColor(c.getColor(R.color.text_primary));
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(title);
        TextView kind = new TextView(c);
        kind.setText(StargateUi.kind(c, a));
        kind.setTextAppearance(R.style.TextAppearance_Cam_Caption);
        kind.setTextColor(c.getColor(R.color.text_secondary));
        texts.addView(kind);
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton send = StargateUi.plain(c, getString(R.string.stargate_send));
        StargateUi.primary(c, send);
        send.setOnClickListener(v -> send(a, name));
        row.addView(send, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                StargateUi.dp(c, 48)));
        MaterialButton more = StargateUi.plain(c, "⋮");
        more.setContentDescription(getString(R.string.stargate_library_more));
        more.setOnClickListener(menu);
        LinearLayout.LayoutParams moreLp = new LinearLayout.LayoutParams(StargateUi.dp(c, 56), StargateUi.dp(c, 48));
        moreLp.setMarginStart(StargateUi.dp(c, 8));
        row.addView(more, moreLp);
        card.addView(row);

        card.setOnClickListener(v -> openEditor(editArgs));
        return card;
    }

    private View newCard() {
        Context c = requireContext();
        LinearLayout card = cardFrame();
        card.setGravity(Gravity.CENTER);
        TextView plus = new TextView(c);
        plus.setText("+");
        plus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
        plus.setTextColor(c.getColor(R.color.energy));
        plus.setGravity(Gravity.CENTER);
        card.addView(plus);
        TextView label = new TextView(c);
        label.setText(R.string.stargate_library_new);
        label.setTextAppearance(R.style.TextAppearance_Cam_Body);
        label.setTextColor(c.getColor(R.color.energy_text));
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        label.setGravity(Gravity.CENTER);
        card.addView(label);
        card.setMinimumHeight(StargateUi.dp(c, 120));
        card.setOnClickListener(v -> openEditor(new Bundle()));
        return card;
    }

    private void openEditor(Bundle args) {
        Fragment parent = getParentFragment();
        if (parent instanceof StargatePageFragment) {
            ((StargatePageFragment) parent).openEditor(args);
        }
    }

    // ================================================================= menus

    private void mineMenu(View anchor, StargateDesigns.Saved s) {
        PopupMenu m = new PopupMenu(requireContext(), anchor);
        m.getMenu().add(0, 1, 0, R.string.stargate_library_edit);
        m.getMenu().add(0, 2, 1, R.string.stargate_library_duplicate);
        m.getMenu().add(0, 3, 2, R.string.stargate_studio_delete);
        m.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                Bundle args = new Bundle();
                args.putLong(StargateEditorFragment.ARG_ID, s.id);
                openEditor(args);
            } else if (item.getItemId() == 2) {
                StargateDesigns.save(requireContext(), getString(R.string.stargate_editor_copy_name, s.name), s.animation);
                say(getString(R.string.stargate_library_duplicated, s.name));
                refresh();
            } else {
                confirmDelete(s);
            }
            return true;
        });
        m.show();
    }

    private void readyMenu(View anchor, StargateAnimation a, String name) {
        PopupMenu m = new PopupMenu(requireContext(), anchor);
        m.getMenu().add(0, 1, 0, R.string.stargate_library_copy_to_mine);
        m.setOnMenuItemClickListener(item -> {
            StargateDesigns.save(requireContext(), getString(R.string.stargate_editor_copy_name, name), a);
            say(getString(R.string.stargate_library_duplicated, name));
            refresh();
            return true;
        });
        m.show();
    }

    private void confirmDelete(StargateDesigns.Saved s) {
        CamDialogs.showDestructive(new MaterialAlertDialogBuilder(requireContext(), R.style.Theme_Cam_MaterialAlertDialog)
                .setTitle(getString(R.string.stargate_studio_delete_title, s.name))
                .setMessage(R.string.stargate_studio_delete_message)
                .setPositiveButton(R.string.stargate_studio_delete, (d, w) -> {
                    StargateDesigns.delete(requireContext(), s.id);
                    say(getString(R.string.stargate_studio_deleted, s.name));
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null));
    }

    // ================================================================= car

    private void send(StargateAnimation a, String name) {
        say(getString(R.string.stargate_library_sending, name));
        StargateCurtain.paint(requireContext(), a, (ok, line) -> {
            if (isAdded()) {
                say(line);
                if (ok) {
                    showPainted();
                }
            }
        });
    }

    private void showPainted() {
        if (paintedThumb != null) {
            thumbs.remove(paintedThumb);
            paintedThumb = null;
        }
        StargateAnimation a = StargateCurtain.painted(requireContext());
        long at = StargateCurtain.paintedAt(requireContext());
        if (a == null || at == 0) {
            painted.setFrame(null);
            paintedLine.setText(R.string.stargate_studio_nothing_sent);
            return;
        }
        painted.setFrame(a.frames.get(0));
        if (a.isAnimated()) {
            paintedThumb = new Thumb(painted, a);
            thumbs.add(paintedThumb);
        }
        CharSequence when = DateUtils.getRelativeTimeSpanString(at, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
        paintedLine.setText(a.isAnimated()
                ? getString(StargateCurtain.isPlaying() ? R.string.stargate_studio_playing_since
                : R.string.stargate_studio_played_at, a.size(), when)
                : getString(R.string.stargate_studio_painted_at, when));
    }

    private void buildTest() {
        Context c = requireContext();
        LinearLayout layouts = root.findViewById(R.id.sl_layout);
        StargateFrame.Layout chosenLayout = StargateCurtain.layout(c);
        java.util.List<MaterialButton> layoutButtons = new java.util.ArrayList<>();
        LinearLayout layoutRow = null;
        for (int i = 0; i < LAYOUTS.length; i++) {
            StargateFrame.Layout l = LAYOUTS[i];
            if (i % LAYOUTS_PER_ROW == 0) {
                layoutRow = new LinearLayout(c);
                layoutRow.setOrientation(LinearLayout.HORIZONTAL);
                layouts.addView(layoutRow, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            MaterialButton b = StargateUi.choice(c, layoutLabel(l));
            b.setChecked(l == chosenLayout);
            layoutButtons.add(b);
            b.setOnClickListener(v -> {
                // one of them is always chosen: a tap on the chosen one keeps it
                for (MaterialButton other : layoutButtons) {
                    other.setChecked(other == b);
                }
                StargateCurtain.setLayout(requireContext(), l);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, StargateUi.dp(c, 56), 1f);
            lp.setMarginEnd(StargateUi.dp(c, 6));
            layoutRow.addView(b, lp);
        }
        // the last row keeps the same button width as the others
        for (int i = LAYOUTS.length; i % LAYOUTS_PER_ROW != 0; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
            lp.setMarginEnd(StargateUi.dp(c, 6));
            layoutRow.addView(new View(c), lp);
        }
        MaterialButtonToggleGroup acts = root.findViewById(R.id.sl_act);
        StargateCurtain.Act chosenAct = StargateCurtain.act(c);
        for (StargateCurtain.Act a : StargateCurtain.Act.values()) {
            MaterialButton b = StargateUi.toggle(c, acts, actLabel(a));
            if (a == chosenAct) {
                acts.check(b.getId());
            }
            b.setOnClickListener(v -> StargateCurtain.setAct(requireContext(), a));
        }
        // The name given to the car's service: 7xDash's, the container's it runs in, or none
        MaterialButtonToggleGroup names = root.findViewById(R.id.sl_as);
        StargateCurtain.As chosenAs = StargateCurtain.registerAs(c);
        String host = StargateCurtain.hostPackage(c);
        for (StargateCurtain.As a : StargateCurtain.As.values()) {
            MaterialButton b = StargateUi.toggle(c, names, asLabel(a, host));
            if (a == chosenAs) {
                names.check(b.getId());
            }
            b.setOnClickListener(v -> StargateCurtain.setRegisterAs(requireContext(), a));
        }
        LinearLayout tests = root.findViewById(R.id.sl_tests);
        // A picture nobody can miss: the single-dot tests are nearly all dark
        MaterialButton hello = StargateUi.plain(c, HELLO);
        hello.setOnClickListener(v -> send(StargateAnimation.still(StargateFrame.text(HELLO, 2)), HELLO));
        LinearLayout.LayoutParams helloLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, StargateUi.dp(c, 52));
        helloLp.setMarginEnd(StargateUi.dp(c, 10));
        tests.addView(hello, helloLp);
        for (StargateFrame.Pattern p : TESTS) {
            String label = StargateUi.patternLabel(c, p);
            MaterialButton b = StargateUi.plain(c, label);
            b.setOnClickListener(v -> send(StargateAnimation.still(StargateFrame.pattern(p)), label));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, StargateUi.dp(c, 52));
            lp.setMarginEnd(StargateUi.dp(c, 10));
            tests.addView(b, lp);
        }
    }

    private String layoutLabel(StargateFrame.Layout l) {
        switch (l) {
            case COLUMNS:
                return getString(R.string.stargate_studio_layout_columns);
            case COLUMN_BITS:
                return getString(R.string.stargate_studio_layout_column_bits);
            case ROW_BITS:
                return getString(R.string.stargate_studio_layout_row_bits);
            case COLOR:
                return getString(R.string.stargate_studio_layout_color);
            case PNG:
                return getString(R.string.stargate_studio_layout_png);
            case ROWS_ONE:
                return getString(R.string.stargate_studio_layout_rows_one);
            case COLUMNS_ONE:
                return getString(R.string.stargate_studio_layout_columns_one);
            case ROW_BITS_LSB:
                return getString(R.string.stargate_studio_layout_row_bits_lsb);
            case ROW_BITS_PADDED:
                return getString(R.string.stargate_studio_layout_row_bits_padded);
            case COLUMN_BITS_MSB:
                return getString(R.string.stargate_studio_layout_column_bits_msb);
            case RGB:
                return getString(R.string.stargate_studio_layout_rgb);
            case RGB565:
                return getString(R.string.stargate_studio_layout_rgb565);
            case ROWS:
            default:
                return getString(R.string.stargate_studio_layout_rows);
        }
    }

    private String asLabel(StargateCurtain.As a, String host) {
        switch (a) {
            case HOST:
                return host == null ? getString(R.string.stargate_studio_as_host_none)
                        : getString(R.string.stargate_studio_as_host, host);
            case SKIP:
                return getString(R.string.stargate_studio_as_skip);
            case APP:
            default:
                return getString(R.string.stargate_studio_as_app);
        }
    }

    private String actLabel(StargateCurtain.Act a) {
        switch (a) {
            case START:
                return getString(R.string.stargate_studio_act_start);
            case NONE:
                return getString(R.string.stargate_studio_act_none);
            case PREVIEW:
            default:
                return getString(R.string.stargate_studio_act_preview);
        }
    }
}

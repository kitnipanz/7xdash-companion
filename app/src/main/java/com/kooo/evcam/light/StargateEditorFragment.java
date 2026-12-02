package com.kooo.evcam.light;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.kooo.evcam.R;
import com.kooo.evcam.telemetry.Telemetry;

import java.util.ArrayDeque;

/**
 * Edits one Stargate design: draw dots, type text, add and arrange frames, play it, send it to the
 * car. Changes save by themselves to My designs (a ready-made design becomes your own copy on the
 * first change), so leaving never loses anything.
 *
 * <p>Arguments: {@link #ARG_ID} a saved design, {@link #ARG_READY} a ready-made one, or neither
 * for a new blank design.
 */
public class StargateEditorFragment extends Fragment {

    static final String ARG_ID = "id";
    static final String ARG_READY = "ready";

    private static final int MAX_UNDO = 40;
    private static final long SAVE_AFTER_MS = 700;

    private final Handler main = new Handler(Looper.getMainLooper());

    private View root;
    private int dp;

    private EditText name;
    private TextView saved;
    private TextView status;
    private MaterialButton undoButton;
    private MaterialButton redoButton;
    private StargateBarView preview;
    private StargateEditorView grid;
    private SeekBar pan;
    private View textPanel;
    private MaterialButton textToggle;
    private EditText message;
    private TextView count;
    private TextView framesTitle;
    private MaterialButton playButton;
    private LinearLayout strip;
    private HorizontalScrollView stripScroll;
    private MaterialButtonToggleGroup speedGroup;
    private final int[] speedIds = new int[StargateAnimation.SPEEDS.length];

    private StargateAnimation anim = StargateAnimation.still(new StargateFrame());
    private int current;
    private int size = 1;
    /** The saved design this is, or -1 until the first change saves it. */
    private long savedId = -1;
    private boolean dirty;
    /** Typing in the text panel: Undo goes back to before the typing, not one letter. */
    private boolean typing;
    /** Changing the text panel from code; not the user typing. */
    private boolean settingText;

    private final ArrayDeque<Snapshot> undo = new ArrayDeque<>();
    private final ArrayDeque<Snapshot> redo = new ArrayDeque<>();

    private boolean playing;
    private final Runnable playTick = new Runnable() {
        @Override
        public void run() {
            if (!playing) {
                return;
            }
            current = (current + 1) % anim.size();
            showFrame();
            main.postDelayed(this, anim.frameMs);
        }
    };
    private final Runnable saveSoon = this::saveNow;

    private static final class Snapshot {
        final StargateAnimation anim;
        final int current;

        Snapshot(StargateAnimation anim, int current) {
            this.anim = anim;
            this.current = current;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stargate_editor, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        dp = StargateUi.dp(requireContext(), 1);
        Telemetry.get().keepCore(requireContext().getApplicationContext());

        name = view.findViewById(R.id.se_name);
        saved = view.findViewById(R.id.se_saved);
        status = view.findViewById(R.id.se_status);
        undoButton = view.findViewById(R.id.se_undo);
        redoButton = view.findViewById(R.id.se_redo);
        preview = view.findViewById(R.id.se_preview);
        grid = view.findViewById(R.id.se_grid);
        pan = view.findViewById(R.id.se_pan);
        textPanel = view.findViewById(R.id.se_text_panel);
        textToggle = view.findViewById(R.id.se_text_toggle);
        message = view.findViewById(R.id.se_message);
        count = view.findViewById(R.id.se_count);
        framesTitle = view.findViewById(R.id.se_frames_title);
        playButton = view.findViewById(R.id.se_play);
        strip = view.findViewById(R.id.se_strip);
        stripScroll = view.findViewById(R.id.se_strip_scroll);
        speedGroup = view.findViewById(R.id.se_speed);

        loadArguments();

        view.findViewById(R.id.se_back).setOnClickListener(v -> back());
        undoButton.setOnClickListener(v -> undo());
        redoButton.setOnClickListener(v -> redo());
        MaterialButton send = view.findViewById(R.id.se_send);
        StargateUi.primary(requireContext(), send);
        send.setOnClickListener(v -> send());
        name.addTextChangedListener(watcher(() -> {
            if (!settingText) {
                changed();
            }
        }));

        buildTools();
        buildText();
        buildFrames();
        showFrame();
        showSaved();
    }

    @Override
    public void onStop() {
        stopPlaying();
        saveNow();
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        main.removeCallbacksAndMessages(null);
        super.onDestroyView();
    }

    // ================================================================= open, save

    private void loadArguments() {
        Bundle a = getArguments() == null ? new Bundle() : getArguments();
        settingText = true;
        if (a.containsKey(ARG_ID)) {
            StargateDesigns.Saved s = StargateDesigns.get(requireContext(), a.getLong(ARG_ID));
            if (s != null) {
                anim = s.animation.copy();
                savedId = s.id;
                name.setText(s.name);
            }
        } else if (a.containsKey(ARG_READY)) {
            String key = a.getString(ARG_READY);
            anim = StargateUi.readyMade(key);
            // Your copy of it, saved on the first change
            name.setText(getString(R.string.stargate_editor_copy_name, StargateUi.readyMadeName(requireContext(), key)));
        } else {
            name.setText(getString(R.string.stargate_studio_default_name,
                    StargateDesigns.list(requireContext()).size() + 1));
        }
        settingText = false;
    }

    /** Something changed: save shortly (typing and drawing don't save every dot). */
    private void changed() {
        dirty = true;
        showSaved();
        main.removeCallbacks(saveSoon);
        main.postDelayed(saveSoon, SAVE_AFTER_MS);
    }

    private void saveNow() {
        main.removeCallbacks(saveSoon);
        if (!dirty || getContext() == null) {
            return;
        }
        String n = name.getText().toString().trim();
        if (n.isEmpty()) {
            n = getString(R.string.stargate_studio_default_name, StargateDesigns.list(requireContext()).size() + 1);
        }
        if (savedId < 0 || !StargateDesigns.update(requireContext(), savedId, n, anim)) {
            savedId = StargateDesigns.save(requireContext(), n, anim);
        }
        dirty = false;
        showSaved();
    }

    private void showSaved() {
        if (dirty) {
            saved.setText(R.string.stargate_editor_saving);
        } else if (savedId >= 0) {
            saved.setText(R.string.stargate_editor_saved);
        } else {
            saved.setText(R.string.stargate_editor_not_saved);
        }
    }

    private void back() {
        saveNow();
        Fragment parent = getParentFragment();
        if (parent instanceof StargatePageFragment) {
            ((StargatePageFragment) parent).closeEditor();
        }
    }

    private void send() {
        stopPlaying();
        saveNow();
        say(getString(R.string.stargate_studio_sending));
        StargateCurtain.paint(requireContext(), anim, (ok, line) -> {
            if (isAdded()) {
                say(line);
            }
        });
    }

    private void say(String line) {
        status.setText(line);
        status.setVisibility(line == null || line.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ================================================================= undo

    /** Call before a change, so Undo can go back to here. */
    private void remember() {
        undo.push(new Snapshot(anim.copy(), current));
        while (undo.size() > MAX_UNDO) {
            undo.removeLast();
        }
        redo.clear();
        undoButton.setEnabled(true);
        redoButton.setEnabled(false);
    }

    private void undo() {
        if (undo.isEmpty()) {
            return;
        }
        stopPlaying();
        typing = false;
        redo.push(new Snapshot(anim.copy(), current));
        restore(undo.pop());
    }

    private void redo() {
        if (redo.isEmpty()) {
            return;
        }
        stopPlaying();
        typing = false;
        undo.push(new Snapshot(anim.copy(), current));
        restore(redo.pop());
    }

    private void restore(Snapshot s) {
        anim = s.anim;
        current = s.current;
        undoButton.setEnabled(!undo.isEmpty());
        redoButton.setEnabled(!redo.isEmpty());
        selectSpeed();
        showFrame();
        changed();
    }

    // ================================================================= draw

    private void buildTools() {
        MaterialButtonToggleGroup tools = root.findViewById(R.id.se_tool);
        MaterialButton pen = StargateUi.toggle(requireContext(), tools, getString(R.string.stargate_studio_pen));
        MaterialButton eraser = StargateUi.toggle(requireContext(), tools, getString(R.string.stargate_studio_eraser));
        tools.check(pen.getId());
        tools.addOnButtonCheckedListener((g, id, checked) -> {
            if (checked) {
                grid.setErase(id == eraser.getId());
            }
        });

        grid.setListener(new StargateEditorView.Listener() {
            @Override
            public void beforeStroke() {
                stopPlaying();
                typing = false;
                remember();
            }

            @Override
            public void changed() {
                preview.invalidate();
                refreshStripCell();
                StargateEditorFragment.this.changed();
            }
        });

        root.findViewById(R.id.se_invert).setOnClickListener(v -> {
            stopPlaying();
            typing = false;
            remember();
            StargateFrame f = frame();
            for (int x = 0; x < StargateFrame.WIDTH; x++) {
                for (int y = 0; y < StargateFrame.HEIGHT; y++) {
                    f.set(x, y, !f.get(x, y));
                }
            }
            showFrame();
            changed();
        });
        root.findViewById(R.id.se_clear).setOnClickListener(v -> {
            stopPlaying();
            typing = false;
            remember();
            anim.frames.set(current, new StargateFrame());
            showFrame();
            changed();
        });

        pan.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                grid.setStart(progress);
                preview.setWindow(grid.start(), grid.visibleColumns());
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        preview.setColumnListener(x -> pan.setProgress(x - grid.visibleColumns() / 2));
        grid.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            pan.setMax(StargateFrame.WIDTH - grid.visibleColumns());
            preview.setWindow(grid.start(), grid.visibleColumns());
        });
    }

    // ================================================================= text

    private void buildText() {
        textToggle.addOnCheckedChangeListener((b, on) -> {
            textPanel.setVisibility(on ? View.VISIBLE : View.GONE);
            typing = false;
            if (on) {
                message.requestFocus();
            }
        });
        message.addTextChangedListener(watcher(() -> {
            if (!settingText) {
                typeOnFrame();
            }
        }));
        insertOn(R.id.se_heart, StargateFrame.HEART);
        insertOn(R.id.se_star, StargateFrame.STAR);
        insertOn(R.id.se_diamond, StargateFrame.DIAMOND);
        insertOn(R.id.se_dot, StargateFrame.DOT);

        MaterialButtonToggleGroup sizes = root.findViewById(R.id.se_size);
        int[] ids = new int[StargateFrame.MAX_SIZE + 1];
        for (int s = StargateFrame.MIN_SIZE; s <= StargateFrame.MAX_SIZE; s++) {
            ids[s] = StargateUi.toggle(requireContext(), sizes, s + "  ≤" + StargateFrame.maxChars(s)).getId();
        }
        sizes.check(ids[size]);
        sizes.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) {
                return;
            }
            for (int s = StargateFrame.MIN_SIZE; s <= StargateFrame.MAX_SIZE; s++) {
                if (ids[s] == id) {
                    size = s;
                }
            }
            showCount();
            if (!message.getText().toString().isEmpty()) {
                typeOnFrame();
            }
        });
        root.findViewById(R.id.se_scroll_text).setOnClickListener(v -> makeScroll());
        showCount();
    }

    private void insertOn(int id, char symbol) {
        root.findViewById(id).setOnClickListener(v -> {
            int at = Math.max(0, message.getSelectionStart());
            message.getText().insert(at, String.valueOf(symbol));
        });
    }

    private void showCount() {
        String text = message.getText().toString();
        int max = StargateFrame.maxChars(size);
        count.setText(text.length() + "/" + max);
        count.setTextColor(requireContext().getColor(text.length() > max
                ? android.R.color.holo_red_light : R.color.text_secondary));
    }

    /** The typed line becomes this frame's picture. */
    private void typeOnFrame() {
        stopPlaying();
        if (!typing) {
            remember();
            typing = true;
        }
        String text = message.getText().toString();
        showCount();
        for (int i = 0; i < text.length(); i++) {
            if (!StargateFrame.canDraw(text.charAt(i))) {
                say(getString(R.string.stargate_studio_cant_draw, String.valueOf(text.charAt(i))));
                break;
            }
        }
        anim.frames.set(current, StargateFrame.text(text, size));
        showFrame();
        changed();
    }

    private void makeScroll() {
        String text = message.getText().toString().trim();
        if (text.isEmpty()) {
            say(getString(R.string.stargate_studio_scroll_empty));
            return;
        }
        stopPlaying();
        typing = false;
        remember();
        anim = StargateAnimation.scroll(text, size, anim.frameMs);
        current = 0;
        selectSpeed();
        showFrame();
        changed();
        say(getString(R.string.stargate_studio_scroll_made, anim.size()));
    }

    // ================================================================= frames

    private StargateFrame frame() {
        return anim.frames.get(current);
    }

    private void buildFrames() {
        playButton.setOnClickListener(v -> {
            if (playing) {
                stopPlaying();
            } else if (anim.isAnimated()) {
                playing = true;
                showFrame();
                main.postDelayed(playTick, anim.frameMs);
            }
        });
        for (int i = 0; i < StargateAnimation.SPEEDS.length; i++) {
            speedIds[i] = StargateUi.toggle(requireContext(), speedGroup,
                    getString(R.string.stargate_studio_speed_ms, StargateAnimation.SPEEDS[i])).getId();
        }
        selectSpeed();
        speedGroup.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked || settingText) {
                return;
            }
            for (int i = 0; i < speedIds.length; i++) {
                if (speedIds[i] == id && anim.frameMs != StargateAnimation.SPEEDS[i]) {
                    anim.frameMs = StargateAnimation.SPEEDS[i];
                    changed();
                }
            }
        });

        root.findViewById(R.id.se_frame_duplicate).setOnClickListener(v -> addFrame());
        root.findViewById(R.id.se_frame_delete).setOnClickListener(v -> {
            if (anim.size() <= 1) {
                return;
            }
            stopPlaying();
            typing = false;
            remember();
            anim.frames.remove(current);
            current = Math.min(current, anim.size() - 1);
            showFrame();
            changed();
        });
        root.findViewById(R.id.se_frame_left).setOnClickListener(v -> moveFrame(-1));
        root.findViewById(R.id.se_frame_right).setOnClickListener(v -> moveFrame(1));
    }

    /** A copy of this frame goes after it and becomes the one being edited. */
    private void addFrame() {
        if (anim.size() >= StargateAnimation.MAX_FRAMES) {
            say(getString(R.string.stargate_studio_frames_full, StargateAnimation.MAX_FRAMES));
            return;
        }
        stopPlaying();
        typing = false;
        remember();
        anim.frames.add(current + 1, frame().copy());
        current++;
        showFrame();
        changed();
    }

    private void moveFrame(int by) {
        int to = current + by;
        if (to < 0 || to >= anim.size()) {
            return;
        }
        stopPlaying();
        typing = false;
        remember();
        StargateFrame f = anim.frames.remove(current);
        anim.frames.add(to, f);
        current = to;
        showFrame();
        changed();
    }

    private void selectSpeed() {
        int best = 0;
        for (int i = 1; i < StargateAnimation.SPEEDS.length; i++) {
            if (Math.abs(StargateAnimation.SPEEDS[i] - anim.frameMs)
                    < Math.abs(StargateAnimation.SPEEDS[best] - anim.frameMs)) {
                best = i;
            }
        }
        settingText = true;
        speedGroup.check(speedIds[best]);
        settingText = false;
    }

    private void stopPlaying() {
        if (playing) {
            playing = false;
            main.removeCallbacks(playTick);
            showFrame();
        }
    }

    /** Puts the frame being edited in the preview, the grid and the strip. */
    private void showFrame() {
        current = Math.max(0, Math.min(anim.size() - 1, current));
        preview.setFrame(frame());
        grid.setFrame(frame());
        framesTitle.setText(anim.isAnimated()
                ? getString(R.string.stargate_studio_frame_of, current + 1, anim.size())
                : getString(R.string.stargate_editor_one_frame));
        playButton.setEnabled(anim.isAnimated());
        playButton.setText(playing ? R.string.stargate_studio_pause : R.string.stargate_studio_play);
        root.findViewById(R.id.se_frame_delete).setEnabled(anim.size() > 1);
        root.findViewById(R.id.se_frame_left).setEnabled(current > 0);
        root.findViewById(R.id.se_frame_right).setEnabled(current < anim.size() - 1);
        showStrip();
    }

    /** One picture per frame, the one being edited in orange, then a + to add one. */
    private void showStrip() {
        // Frame cells, then the + cell
        if (strip.getChildCount() != anim.size() + 1) {
            strip.removeAllViews();
            for (int i = 0; i < anim.size(); i++) {
                int index = i;
                LinearLayout cell = new LinearLayout(requireContext());
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(4 * dp, 4 * dp, 4 * dp, 4 * dp);
                StargateBarView bar = new StargateBarView(requireContext());
                bar.setShowLogo(false);
                cell.addView(bar, new LinearLayout.LayoutParams(300 * dp, LinearLayout.LayoutParams.WRAP_CONTENT));
                TextView number = new TextView(requireContext());
                number.setText(String.valueOf(i + 1));
                number.setTextAppearance(R.style.TextAppearance_Cam_Caption);
                cell.addView(number);
                cell.setOnClickListener(v -> {
                    stopPlaying();
                    typing = false;
                    current = index;
                    showFrame();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMarginEnd(8 * dp);
                strip.addView(cell, lp);
            }
            MaterialButton add = StargateUi.plain(requireContext(), getString(R.string.stargate_editor_add_frame));
            add.setOnClickListener(v -> addFrame());
            strip.addView(add, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 52 * dp));
        }
        for (int i = 0; i < anim.size(); i++) {
            LinearLayout cell = (LinearLayout) strip.getChildAt(i);
            StargateBarView bar = (StargateBarView) cell.getChildAt(0);
            if (bar.frame() != anim.frames.get(i)) {
                bar.setFrame(anim.frames.get(i));
            }
            boolean on = i == current;
            cell.setBackgroundColor(on ? requireContext().getColor(R.color.energy) : android.graphics.Color.TRANSPARENT);
            ((TextView) cell.getChildAt(1)).setTextColor(on ? android.graphics.Color.WHITE
                    : requireContext().getColor(R.color.text_secondary));
        }
        View chosen = strip.getChildAt(current);
        if (chosen != null) {
            stripScroll.post(() -> {
                int x = stripScroll.getScrollX();
                int w = stripScroll.getWidth();
                if (chosen.getLeft() < x || chosen.getRight() > x + w) {
                    stripScroll.smoothScrollTo(Math.max(0, chosen.getLeft() - w / 3), 0);
                }
            });
        }
    }

    private void refreshStripCell() {
        if (current < strip.getChildCount()) {
            View cell = strip.getChildAt(current);
            if (cell instanceof LinearLayout) {
                ((LinearLayout) cell).getChildAt(0).invalidate();
            }
        }
    }

    private static TextWatcher watcher(Runnable after) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                after.run();
            }
        };
    }
}

package com.kooo.evcam.home;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.kooo.evcam.AppConfig;
import com.kooo.evcam.MainActivity;
import com.kooo.evcam.R;
import com.kooo.evcam.input.MegaphoneService;
import com.kooo.evcam.input.ShortcutAction;
import com.kooo.evcam.input.ShortcutPerformer;
import com.kooo.evcam.overlay.OverlayCoordinator;
import com.kooo.evcam.recording.RecordingCoordinator;
import com.kooo.evcam.storage.AutoLock;
import com.kooo.evcam.zeekr.HudDisplay;
import com.kooo.evcam.zeekr.SideViewPopupService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 7xDash 主页，照极氪 OS 7 的沉浸壁纸桌面排：左边一列小组件（时钟、行车记录），右边壁纸上功能卡片，
 * 每个功能一张。控制栏是每一页都有的那条（{@link SideRail}），不在这里。
 *
 * <p>Responsive: the widget column takes 30% of the width (240–360dp), the cards take as many
 * columns as fit (2–4, each at least {@link #CARD_MIN_WIDTH_DP} wide) and scroll when the rows
 * do not fit. Beta features only get a card when Settings → Interface → Beta features is on.</p>
 *
 * <p>The person picks which cards show and their order ({@link HomeEditActivity}, {@link HomeCardOrder}),
 * and can drag a card to another place right here ({@link HomeCardDrag}).
 * The Customize tile is always last, so the page can be changed even with every card removed.</p>
 *
 * <p>功能本身一行没重写：开关走 {@link ShortcutPerformer}（和贴纸、实体键同一条路），
 * 进页面走 {@link MainActivity#openPage}，设置走各自的分区。这里只排版和显示开 / 关。</p>
 *
 * <p>开关的状态散在各处（设置、服务的静态量），没有一个统一的通知；主页开着时每秒对一次，便宜。</p>
 */
public class HomeFragment extends Fragment {

    public static final String TAG = "home";
    private static final long REFRESH_MS = 1_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Runnable> refreshers = new ArrayList<>();
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    /** 小画面多久换一帧：两帧一秒够看出车在动，又不和录像抢太多。 */
    private static final long PREVIEW_MS = 500L;

    private static final int CARD_MIN_WIDTH_DP = 180;
    private static final int CARD_MIN_HEIGHT_DP = 104;
    private static final int MAX_COLUMNS = 4;
    private static final int MIN_COLUMNS = 2;
    /** Up to this many rows share the height; the wallpaper shows above them (one row's worth). */
    private static final int ROWS_FOR_HEIGHT = 5;
    private static final int WIDGETS_MIN_DP = 240;
    private static final int WIDGETS_MAX_DP = 360;
    private static final float WIDGETS_SHARE = 0.3f;

    private final List<View> cards = new ArrayList<>();
    /** Every card on offer now, in the usual order: id (its title's name), title and icon. */
    private final List<String> cardIds = new ArrayList<>();
    private final List<Integer> cardTitles = new ArrayList<>();
    private final List<Integer> cardIcons = new ArrayList<>();
    private String builtLayout = "";
    private HomeCardDrag drag;
    private int firstBetaCard;
    private LinearLayout grid;
    private View gridScroll;
    private int laidColumns;
    private int laidWidth;
    private int laidHeight;
    /** Beta features as the grid was built; the grid is rebuilt when it changes. */
    private boolean betaShown;

    private AppConfig config;
    private TextView recState;
    private ImageView preview;
    private View previewWait;
    private Bitmap shownFrame;
    private final Runnable previewTick = new Runnable() {
        @Override
        public void run() {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).grabHomePreview(HomeFragment.this::showFrame);
            }
            handler.postDelayed(this, PREVIEW_MS);
        }
    };
    private com.google.android.material.button.MaterialButton recToggle;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        config = new AppConfig(requireContext());
        recState = view.findViewById(R.id.home_rec_state);
        recToggle = view.findViewById(R.id.home_rec_toggle);
        recToggle.setOnClickListener(v -> {
            perform(ShortcutAction.RECORD);
            handler.postDelayed(this::refresh, 300);
        });
        view.findViewById(R.id.home_rec_open).setOnClickListener(v -> page(MainActivity.PAGE_CAMERA));
        // Support 7xDash: the heart on the clock card
        view.findViewById(R.id.home_support).setOnClickListener(v ->
                com.kooo.evcam.settings.SupportDialog.show(requireContext()));
        preview = view.findViewById(R.id.home_rec_preview);
        previewWait = view.findViewById(R.id.home_rec_preview_wait);
        View previewFrame = view.findViewById(R.id.home_rec_preview_frame);
        previewFrame.setClipToOutline(true);
        previewFrame.setOnClickListener(v -> page(MainActivity.PAGE_CAMERA));
        View recCard = view.findViewById(R.id.home_rec_card);
        recCard.setOnClickListener(v -> page(MainActivity.PAGE_CAMERA));
        recCard.setOnLongClickListener(v -> {
            page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_recording");
            return true;
        });
        if (config.isMenuOnRight()) {
            mirror((LinearLayout) view);
        }
        grid = view.findViewById(R.id.home_grid);
        gridScroll = view.findViewById(R.id.home_grid_scroll);
        drag = new HomeCardDrag((android.widget.ScrollView) gridScroll, new HomeCardDrag.Host() {
            @Override
            public List<View> movable() {
                return cards.subList(0, cards.size() - 1);
            }

            @Override
            public void moved(View card, int to) {
                moveCard(card, to);
            }
        });
        View widgets = view.findViewById(R.id.home_widgets);
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> sizeWidgets(widgets, r - l));
        gridScroll.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> v.post(() -> layoutGrid(false)));
        buildGrid();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (grid != null && (betaShown != config.isBetaFeaturesEnabled() || !savedLayout().equals(builtLayout))) {
            buildGrid();
        }
        handler.post(tick);
        handler.post(previewTick);
        // The timed support prompt: after the window has settled, so a dialog that is up keeps focus
        handler.postDelayed(supportPrompt, SUPPORT_PROMPT_DELAY_MS);
    }

    private static final long SUPPORT_PROMPT_DELAY_MS = 2_000L;
    private final Runnable supportPrompt = () -> {
        if (isResumed() && isVisible()) {
            com.kooo.evcam.settings.SupportPrompt.maybeShow(getActivity());
        }
    };

    @Override
    public void onPause() {
        super.onPause();
        if (drag != null) {
            drag.cancel();
        }
        handler.removeCallbacks(tick);
        handler.removeCallbacks(previewTick);
        handler.removeCallbacks(supportPrompt);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (preview != null) {
            preview.setImageDrawable(null);
        }
        if (shownFrame != null) {
            shownFrame.recycle();
            shownFrame = null;
        }
    }

    /** 新的一帧换上去，换下来的那张不再画了，收掉。 */
    private void showFrame(Bitmap frame) {
        if (preview == null || !isAdded()) {
            frame.recycle();
            return;
        }
        preview.setImageBitmap(frame);
        previewWait.setVisibility(View.GONE);
        if (shownFrame != null) {
            shownFrame.recycle();
        }
        shownFrame = frame;
    }

    /**
     * 「侧边菜单位置」选了右边：控制栏、小组件列、卡片区三列倒过来排，控制栏贴右边。
     * 列与列之间的 16dp 缝跟着挪到新的左手边。
     */
    private void mirror(LinearLayout row) {
        List<View> columns = new ArrayList<>();
        for (int i = row.getChildCount() - 1; i >= 0; i--) {
            columns.add(row.getChildAt(i));
        }
        row.removeAllViews();
        int gap = Math.round(16 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < columns.size(); i++) {
            View column = columns.get(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) column.getLayoutParams();
            lp.setMarginStart(i == 0 ? 0 : gap);
            lp.setMarginEnd(0);
            row.addView(column, lp);
        }
    }

    // ---------------- 功能卡片 ----------------

    private void buildGrid() {
        refreshers.clear();
        cards.clear();
        cardIds.clear();
        cardTitles.clear();
        cardIcons.clear();
        betaShown = config.isBetaFeaturesEnabled();
        // 拍照、回看、后视镜头、盲区
        addCard(R.drawable.ic_photo, R.string.home_card_photo,
                R.string.home_card_photo_sub, this::takePhotoHere,
                () -> startActivity(new Intent(requireContext(),
                        com.kooo.evcam.playback.PhotoPlaybackActivity.class)));
        addCard(R.drawable.ic_video, R.string.home_card_videos,
                R.string.home_card_videos_sub, () -> startActivity(new Intent(requireContext(),
                        com.kooo.evcam.zeekr.TimelinePlayerActivity.class)), null);
        addCard(R.drawable.ic_rearview, R.string.home_card_rear,
                R.string.home_card_rear_sub, () -> perform(ShortcutAction.MIRROR),
                () -> page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_rearview"))
                .onOff(() -> config.isRearViewEnabled());
        addCard(R.drawable.ic_blindspot, R.string.home_card_blind,
                R.string.home_card_blind_sub, this::cycleBlindSpot,
                () -> page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_side_mirror"))
                .state(this::blindSpotText, () -> config.isSidePopupEnabled());

        // 即时抓拍、抓拍列表、远程观看、喊话。
        // 即时抓拍和闪远光是同一件事、两种触发：点卡片当场抓；卡片右上角那颗「闪远光」小开关
        // 决定录像时闪一下远光算不算也抓一次。长按卡片看抓拍列表
        addCard(R.drawable.ic_flash, R.string.home_card_capture,
                R.string.home_card_capture_sub, () -> perform(ShortcutAction.INSTANT_CAPTURE),
                this::openCaptures)
                .pill(() -> getString(R.string.home_capture_flash, getString(
                                AutoLock.flashEnabled(requireContext()) ? R.string.home_state_on : R.string.home_state_off)),
                        () -> AutoLock.flashEnabled(requireContext()), this::toggleFlash);
        addCard(R.drawable.ic_play, R.string.rail_captures_list,
                R.string.home_card_saved_sub, this::openCaptures, null);
        addCard(R.drawable.ic_remote, R.string.home_card_remote,
                R.string.home_card_remote_sub, () -> page(MainActivity.PAGE_REMOTE), null);
        addCard(R.drawable.ic_megaphone, R.string.home_rail_megaphone,
                R.string.home_card_megaphone_sub, () -> perform(ShortcutAction.TOGGLE_SPEAK),
                () -> page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_megaphone"))
                .onOff(MegaphoneService::isOpen);

        // Google 云端硬盘、智能贴、快捷键、抬头显示通知
        addCard(R.drawable.ic_drive, R.string.home_card_drive,
                R.string.home_card_drive_sub, () -> page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_drive"), null);
        addCard(R.drawable.ic_sticker, R.string.home_card_sticker,
                R.string.home_card_sticker_sub, () -> startActivity(new Intent(requireContext(),
                        com.kooo.evcam.input.StickerActivity.class)), null);
        // Mood light: tap opens the screen; the pill is the master switch, same as the shortcut
        addCard(R.drawable.ic_light, R.string.home_card_mood_light,
                R.string.home_card_mood_light_sub, () -> startActivity(new Intent(requireContext(),
                        com.kooo.evcam.light.MoodLightActivity.class)), null)
                .pill(() -> getString(config.isMoodLightOn() ? R.string.home_state_on : R.string.home_state_off),
                        () -> config.isMoodLightOn(),
                        () -> com.kooo.evcam.light.GearLight.toggle(requireContext()));
        addCard(R.drawable.ic_shortcut, R.string.home_card_shortcuts,
                R.string.home_card_shortcuts_sub, () -> startActivity(new Intent(requireContext(),
                        com.kooo.evcam.input.ShortcutListActivity.class)), null);
        addCard(R.drawable.ic_hud, R.string.home_card_hud_notice,
                R.string.home_card_hud_notice_sub, this::toggleHudNotices,
                () -> page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_hud"))
                .onOff(() -> config.isHudNotificationsEnabled());

        // Outside speaker: AirPlay audio on the outside speaker too. Hold for its volume on the megaphone page
        addCard(R.drawable.ic_speaker, R.string.home_card_outside_speaker,
                R.string.home_card_outside_speaker_sub, () -> perform(ShortcutAction.OUTSIDE_SPEAKER),
                () -> page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_megaphone"))
                .onOff(com.kooo.evcam.audio.OutsideSpeaker::isOn);
        // Announcements: tap for the floating picker, hold for the list and the Sentry Mode pick
        addCard(R.drawable.ic_announce, R.string.announce_title,
                R.string.home_card_announce_sub, () -> com.kooo.evcam.announce.AnnouncePicker.toggle(requireContext()),
                () -> startActivity(new Intent(requireContext(),
                        com.kooo.evcam.announce.AnnouncementsActivity.class)));
        // Dash panel: speed, gear and four buttons floating over maps or any other app.
        // Tap opens its settings; the pill is the switch, same as the shortcut
        addCard(R.drawable.ic_dash_panel, R.string.home_card_dash_panel,
                R.string.home_card_dash_panel_sub,
                () -> page(MainActivity.PAGE_SETTINGS_PREFIX + "screen_floating"), null)
                .pill(() -> getString(config.isDashPanelEnabled() ? R.string.home_state_on : R.string.home_state_off),
                        () -> config.isDashPanelEnabled(), this::toggleDashPanel);
        // Macro pad: your own buttons floating over any app. Tap to choose them; the pill is the switch
        addCard(R.drawable.ic_macro_pad, R.string.macro_pad_title, R.string.home_card_macro_pad_sub,
                () -> startActivity(new Intent(requireContext(), com.kooo.evcam.input.MacroPadActivity.class)), null)
                .pill(() -> getString(config.isMacroPadEnabled() ? R.string.home_state_on : R.string.home_state_off),
                        () -> config.isMacroPadEnabled(), this::toggleMacroPad);

        // Automation: when something happens on the car, do what the person picked
        addCard(R.drawable.ic_automation, R.string.automation_title, R.string.home_card_automation_sub,
                () -> startActivity(new Intent(requireContext(), com.kooo.evcam.automation.AutomationActivity.class)), null)
                .pill(() -> getString(config.isAutomationOn() ? R.string.home_state_on : R.string.home_state_off),
                        () -> config.isAutomationOn(), this::toggleAutomation);

        // Turn-by-turn navigation on a TomTom map, with battery at arrival. Tap opens it; the
        // state shows the trip (km left · battery at arrival) while there is one
        addCard(R.drawable.ic_navigation, R.string.nav_title, R.string.home_card_nav_sub,
                () -> startActivity(new Intent(requireContext(), com.kooo.evcam.nav.NavigationActivity.class)), null)
                .state(this::navLabel, () -> com.kooo.evcam.nav.TripLine.now(requireContext()) != null);

        // Stable cards stop here. Every card added below is a beta one: the Customize page tabs go by this
        firstBetaCard = cardIds.size();

        // Beta: 停在哪。点卡片当场读一次，长按开扫描窗（手动扫一次、看读到什么）；胶囊开关决定挂 P 时自动读，另一颗决定 3 km/h 以下边开边读柱子上的牌
        if (betaShown) {
            addCard(R.drawable.ic_parking, R.string.home_card_parking,
                    R.string.home_card_parking_sub, () -> perform(ShortcutAction.WHERE_PARKED),
                    () -> com.kooo.evcam.parking.ParkingScanDialog.show(requireContext()))
                    .pill(() -> getString(R.string.home_parking_auto, getString(
                                    config.isParkingAutoEnabled() ? R.string.home_state_on : R.string.home_state_off)),
                            () -> config.isParkingAutoEnabled(), this::toggleParkingAuto)
                    .extraPill(() -> getString(R.string.home_parking_creep, getString(
                                    config.isParkingCreepEnabled() ? R.string.home_state_on : R.string.home_state_off)),
                            () -> config.isParkingCreepEnabled(), this::toggleParkingCreep);
        }

        // Beta: a browser that asks for desktop sites. Tap: full screen; hold: floating
        if (betaShown) {
            addCard(R.drawable.ic_browser, R.string.browser_title, R.string.home_card_browser_sub,
                    () -> com.kooo.evcam.browser.BrowserActivity.open(requireContext()),
                    () -> com.kooo.evcam.browser.BrowserFloat.toggle(requireContext()));
        }


        // Beta: live values and trouble codes through an ELM327 adapter
        if (betaShown) {
            addCard(R.drawable.ic_obd, R.string.obd_title, R.string.home_card_obd_sub,
                    () -> startActivity(new Intent(requireContext(), com.kooo.evcam.obd.ObdActivity.class)), null);
        }
        arrangeCards();
        layoutGrid(true);
        refresh();
    }

    /** What the person chose for this page, to see whether the grid is out of date. */
    private String savedLayout() {
        return config.getHomeCardOrder() + "|" + config.getHomeCardsHidden();
    }

    /** Puts the cards in the person's order without the hidden ones, then the Customize tile. */
    private void arrangeCards() {
        builtLayout = savedLayout();
        Set<String> hidden = new HashSet<>(HomeCardOrder.parse(config.getHomeCardsHidden()));
        List<String> shown = HomeCardOrder.visible(cardIds,
                HomeCardOrder.parse(config.getHomeCardOrder()), hidden);
        List<View> everything = new ArrayList<>(cards);
        cards.clear();
        for (String id : shown) {
            cards.add(everything.get(cardIds.indexOf(id)));
        }
        View tile = LayoutInflater.from(grid.getContext()).inflate(R.layout.item_home_card, grid, false);
        ((ImageView) tile.findViewById(R.id.card_icon)).setImageResource(R.drawable.ic_edit);
        ((TextView) tile.findViewById(R.id.card_title)).setText(R.string.home_edit_title);
        ((TextView) tile.findViewById(R.id.card_sub)).setText(R.string.home_card_customize_sub);
        tile.setOnClickListener(v -> openCustomize());
        cards.add(tile);
    }

    /** A card was dragged: it takes place {@code to}, the ones between shift, the Customize tile stays last. */
    private void moveCard(View card, int to) {
        if (!isAdded() || !cards.remove(card)) {
            return;
        }
        cards.add(Math.min(to, cards.size() - 1), card);
        List<String> shown = new ArrayList<>();
        for (View view : cards.subList(0, cards.size() - 1)) {
            shown.add((String) view.getTag());
        }
        config.setHomeCardOrder(HomeCardOrder.write(
                HomeCardOrder.merged(shown, HomeCardOrder.parse(config.getHomeCardOrder()))));
        builtLayout = savedLayout();
        layoutGrid(true);
    }

    private void openCustomize() {
        int[] titles = new int[cardTitles.size()];
        int[] icons = new int[cardIcons.size()];
        for (int i = 0; i < titles.length; i++) {
            titles[i] = cardTitles.get(i);
            icons[i] = cardIcons.get(i);
        }
        startActivity(new Intent(requireContext(), HomeEditActivity.class)
                .putStringArrayListExtra(HomeEditActivity.EXTRA_IDS, new ArrayList<>(cardIds))
                .putExtra(HomeEditActivity.EXTRA_TITLES, titles)
                .putExtra(HomeEditActivity.EXTRA_ICONS, icons)
                .putExtra(HomeEditActivity.EXTRA_FIRST_BETA, firstBetaCard));
    }

    /** Widget column: 30% of the page, 240–360dp. */
    private void sizeWidgets(View widgets, int pageWidth) {
        if (widgets == null || pageWidth <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int want = Math.round(Math.max(WIDGETS_MIN_DP * density,
                Math.min(WIDGETS_MAX_DP * density, pageWidth * WIDGETS_SHARE)));
        ViewGroup.LayoutParams lp = widgets.getLayoutParams();
        if (lp.width != want) {
            lp.width = want;
            // Not inside this layout pass
            widgets.post(() -> widgets.setLayoutParams(lp));
        }
    }

    /**
     * Put the cards into rows for the space the grid has: as many columns as fit, every row
     * the same height. Rows fill from the bottom and leave the wallpaper above; when they do
     * not fit at their minimum height the grid scrolls.
     */
    private void layoutGrid(boolean force) {
        // posted from a layout change: the page may have been left (Settings opened) before it runs
        if (grid == null || gridScroll == null || !isAdded()) {
            return;
        }
        int width = gridScroll.getWidth();
        int height = gridScroll.getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int gap = getResources().getDimensionPixelSize(R.dimen.gutter) / 2;
        int columns = HomeGrid.columns(width, Math.round(CARD_MIN_WIDTH_DP * density), MIN_COLUMNS, MAX_COLUMNS);
        int rows = HomeGrid.rows(cards.size(), columns);
        int rowHeight = HomeGrid.rowHeight(height, rows, ROWS_FOR_HEIGHT, Math.round(CARD_MIN_HEIGHT_DP * density));
        if (!force && columns == laidColumns && width == laidWidth && height == laidHeight) {
            return;
        }
        laidColumns = columns;
        laidWidth = width;
        laidHeight = height;

        for (View card : cards) {
            if (card.getParent() instanceof ViewGroup) {
                ((ViewGroup) card.getParent()).removeView(card);
            }
        }
        grid.removeAllViews();
        grid.setPadding(0, Math.max(0, height - rows * rowHeight), 0, 0);
        for (int row = 0; row < rows; row++) {
            LinearLayout line = new LinearLayout(grid.getContext());
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int column = 0; column < columns; column++) {
                int at = row * columns + column;
                // Empty slots keep the last row's cards as wide as the ones above
                View cell = at < cards.size() ? cards.get(at) : new View(grid.getContext());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                lp.setMargins(gap, gap, gap, gap);
                line.addView(cell, lp);
            }
            grid.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, rowHeight));
        }
    }

    private Card addCard(int icon, int title, int sub, Runnable onTap, @Nullable Runnable onHold) {
        View view = LayoutInflater.from(grid.getContext()).inflate(R.layout.item_home_card, grid, false);
        ((ImageView) view.findViewById(R.id.card_icon)).setImageResource(icon);
        ((TextView) view.findViewById(R.id.card_title)).setText(title);
        ((TextView) view.findViewById(R.id.card_sub)).setText(sub);
        String card = getResources().getResourceEntryName(title);
        view.setOnClickListener(v -> {
            com.kooo.evcam.analytics.Analytics.event("home_card", "card", card, "gesture", "tap");
            onTap.run();
            handler.postDelayed(this::refresh, 300);
        });
        view.setTag(card);
        drag.attach(view, onHold == null ? null : () -> {
            com.kooo.evcam.analytics.Analytics.event("home_card", "card", card, "gesture", "hold");
            onHold.run();
        });
        cards.add(view);
        cardIds.add(card);
        cardTitles.add(title);
        cardIcons.add(icon);
        return new Card(view);
    }

    private final class Card {
        private final View view;
        private final TextView state;

        Card(View view) {
            this.view = view;
            this.state = view.findViewById(R.id.card_state);
        }

        Card onOff(State on) {
            return state(() -> getString(on.get() ? R.string.home_state_on : R.string.home_state_off), on);
        }

        /**
         * 右上角换成一颗能点的小开关（胶囊）：点它只拨开关，不触发整张卡片。
         * 开着时胶囊是实心橙，关着是灰；卡片本身不跟着点亮（卡片是「动作」，胶囊才是「开关」）。
         */
        Card pill(Label label, State on, Runnable toggle) {
            return pill(state, label, on, toggle);
        }

        /** A second pill left of the first one. */
        Card extraPill(Label label, State on, Runnable toggle) {
            TextView extra = view.findViewById(R.id.card_state_extra);
            extra.setVisibility(View.VISIBLE);
            return pill(extra, label, on, toggle);
        }

        private Card pill(TextView state, Label label, State on, Runnable toggle) {
            state.setClickable(true);
            state.setFocusable(true);
            state.setBackgroundResource(R.drawable.bg_segment);
            int padH = Math.round(10 * getResources().getDisplayMetrics().density);
            int padV = Math.round(3 * getResources().getDisplayMetrics().density);
            state.setPadding(padH, padV, padH, padV);
            state.setOnClickListener(v -> {
                toggle.run();
                handler.postDelayed(HomeFragment.this::refresh, 300);
            });
            refreshers.add(() -> {
                boolean active = on.get();
                state.setText(label.get());
                state.setActivated(active);
                state.setTextColor(ContextCompat.getColor(requireContext(),
                        active ? R.color.on_energy : R.color.text_secondary));
            });
            return this;
        }

        Card state(Label label, State on) {
            refreshers.add(() -> {
                boolean active = on.get();
                state.setText(label.get());
                view.setActivated(active);
                // on is the accent; off steps back so the cards that are on stand out
                state.setTextColor(ContextCompat.getColor(requireContext(),
                        active ? R.color.energy_text : R.color.text_tertiary));
            });
            return this;
        }
    }

    private interface State {
        boolean get();
    }

    private interface Label {
        String get();
    }

    // ---------------- 动作 ----------------

    private void refresh() {
        if (!isAdded()) {
            return;
        }
        for (Runnable refresher : refreshers) {
            refresher.run();
        }
        boolean rec = recording();
        Context context = requireContext();
        recState.setText(rec ? R.string.home_rec_on : R.string.home_rec_off);
        recState.setTextColor(ContextCompat.getColor(context, rec ? R.color.recording_text : R.color.text_primary));
        // 没在录：极氪橙「开始录像」；在录：录制红「停止录像」
        recToggle.setText(rec ? R.string.home_action_stop : R.string.home_action_start);
        recToggle.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, rec ? R.color.recording : R.color.energy)));
        recToggle.setTextColor(ContextCompat.getColor(context, R.color.on_energy));
    }

    /** The trip, "4.4 km · 23%", while there is one; else empty. */
    private String navLabel() {
        com.kooo.evcam.nav.TripLine trip = com.kooo.evcam.nav.TripLine.now(requireContext());
        return trip == null ? "" : trip.text;
    }

    private void toggleAutomation() {
        config.setAutomationOn(!config.isAutomationOn());
        com.kooo.evcam.automation.Automation.reload();
        refresh();
    }

    private void toggleMacroPad() {
        Context context = requireContext();
        if (!com.kooo.evcam.overlay.OverlayCoordinator.setMacroPadEnabled(context, !config.isMacroPadEnabled())) {
            com.kooo.evcam.ui.Notice.makeText(context, R.string.dash_panel_need_overlay,
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void toggleDashPanel() {
        Context context = requireContext();
        if (!com.kooo.evcam.overlay.OverlayCoordinator.setDashPanelEnabled(context, !config.isDashPanelEnabled())) {
            com.kooo.evcam.ui.Notice.makeText(context, R.string.dash_panel_need_overlay,
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private boolean recording() {
        Context context = getContext();
        return context != null && RecordingCoordinator.get(context).isRecordingOrResuming();
    }

    private void perform(ShortcutAction action) {
        ShortcutPerformer.perform(requireContext(), action.key, ShortcutPerformer.FROM_HOME, null);
    }

    /** 拍照卡片：就地拍，留在主页（结果照常弹提示，开着抬头显示通知时也上抬头显示）。 */
    private void takePhotoHere() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).takePhotoHere();
        }
    }

    private void page(String page) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openPage(page);
        }
    }

    /** 盲区：关 → 中控 → 抬头显示 → 两块屏 → 关。没有抬头显示时只有关、中控两档。 */
    private void cycleBlindSpot() {
        Context context = requireContext();
        boolean hud = HudDisplay.find(context) != null;
        if (!config.isSidePopupEnabled()) {
            boolean screenOk = com.kooo.evcam.overlay.OverlayAccess.canDraw(context);
            boolean hudOk = hud && com.kooo.evcam.overlay.OverlayAccess.canDrawOnHud(context);
            setBlindSpotScreens(screenOk || !hudOk, hudOk && !screenOk);
            if (!OverlayCoordinator.setSidePopupEnabled(context, true)) {
                setBlindSpotScreens(false, false);
                com.kooo.evcam.ui.Notice.makeText(context, R.string.msg_need_overlay, Toast.LENGTH_SHORT).show();
            }
            return;
        }
        boolean screen = config.isSidePopupOnScreen();
        boolean onHud = config.isSidePopupOnHud();
        if (hud && screen && !onHud) {
            setBlindSpotScreens(false, true);
        } else if (hud && !screen && onHud) {
            setBlindSpotScreens(true, true);
        } else {
            OverlayCoordinator.setSidePopupEnabled(context, false);
            return;
        }
        SideViewPopupService.applyConfig();
        SideViewPopupService.start(context);
    }

    private void setBlindSpotScreens(boolean screen, boolean hud) {
        config.setSidePopupOnScreen(screen);
        config.setSidePopupOnHud(hud);
    }

    private String blindSpotText() {
        if (!config.isSidePopupEnabled()) {
            return getString(R.string.home_state_off);
        }
        boolean screen = config.isSidePopupOnScreen();
        boolean hud = config.isSidePopupOnHud();
        return getString(screen && hud ? R.string.home_state_screen_hud
                : hud ? R.string.home_state_hud : R.string.home_state_screen);
    }

    /** 闪远光抓拍：打开时把它依赖的「锁定影像」一起打开，不然开关拨了不起作用。 */
    private void openCaptures() {
        startActivity(new Intent(requireContext(), com.kooo.evcam.recording.InstantCapturesActivity.class));
    }

    private void toggleParkingAuto() {
        Context context = requireContext();
        config.setParkingAutoEnabled(!config.isParkingAutoEnabled());
        com.kooo.evcam.parking.WhereParked.get().settingsChanged(context);
    }

    private void toggleParkingCreep() {
        Context context = requireContext();
        config.setParkingCreepEnabled(!config.isParkingCreepEnabled());
        com.kooo.evcam.parking.WhereParked.get().settingsChanged(context);
    }

    private void toggleFlash() {
        Context context = requireContext();
        boolean on = !AutoLock.flashEnabled(context);
        if (on) {
            config.setFootageLockEnabled(true);
        }
        config.setFlashLockEnabled(on);
        AutoLock.get().settingsChanged(context);
    }

    /** 抬头显示通知：7xDash 自己的提示也写到抬头显示上（{@link com.kooo.evcam.hud.HudNotice}）。不要任何权限。 */
    private void toggleHudNotices() {
        Context context = requireContext();
        if (config.isHudNotificationsEnabled()) {
            config.setHudNotificationsEnabled(false);
            return;
        }
        if (HudDisplay.find(context) == null) {
            com.kooo.evcam.ui.Notice.makeText(context, R.string.msg_no_hud, Toast.LENGTH_SHORT).show();
            return;
        }
        config.setHudNotificationsEnabled(true);
        com.kooo.evcam.hud.HudNotice.post(context, getString(R.string.home_card_hud_notice),
                getString(R.string.home_state_on));
    }
}

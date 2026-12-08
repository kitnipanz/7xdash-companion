package com.kooo.evcam.input;

import com.kooo.evcam.R;

/** What a saved button does. The key is what gets stored. */
public enum ShortcutAction {

    RECORD("toggle_recording", R.string.shortcut_action_record, R.drawable.ic_record),
    MIRROR("toggle_mirror", R.string.shortcut_action_mirror, R.drawable.ic_rearview),
    /** Super mirror on the driver HUD: open there, or close it when it is already there. */
    MIRROR_HUD("toggle_mirror_hud", R.string.shortcut_action_mirror_hud, R.drawable.ic_mirror_hud),
    BOTH_MIRRORS("toggle_both_mirrors", R.string.shortcut_action_both_mirrors, R.drawable.ic_mirrors),
    /** Both side cameras on the driver HUD, left at its left edge and right at its right: open there, or close when already there. */
    BOTH_MIRRORS_HUD("toggle_both_mirrors_hud", R.string.shortcut_action_both_mirrors_hud, R.drawable.ic_mirror_hud),
    APP("open_app", R.string.shortcut_action_app, R.drawable.ic_home),
    /** Open the app and minimise it, 60 times half a second apart ({@link AppBounce}); again stops it. */
    APP_BOUNCE("app_bounce", R.string.shortcut_action_app_bounce, R.drawable.ic_refresh),
    DIM("toggle_dim", R.string.shortcut_action_dim, R.drawable.ic_dim),
    HUD("toggle_hud", R.string.shortcut_action_hud, R.drawable.ic_hud),
    SAVE("save_moment", R.string.shortcut_action_save, R.drawable.ic_bookmark),
    LOCK_SAVE("lock_and_save", R.string.shortcut_action_lock_save, R.drawable.ic_lock),
    /** Same as a high-beam flash: lock the moment and save the surround clip to instant captures. */
    INSTANT_CAPTURE("instant_capture", R.string.shortcut_action_instant_capture, R.drawable.ic_flash),
    /** Flip “upload this moment to Google Drive”. Refuses when Drive is not signed in. */
    DRIVE_UPLOAD("toggle_drive_upload", R.string.shortcut_action_drive_upload, R.drawable.ic_drive),
    HOLD_SPEAK("hold_to_speak", R.string.shortcut_action_hold_speak, R.drawable.ic_mic),
    /** One click opens the mic, the next click closes it. For buttons that cannot be held. */
    TOGGLE_SPEAK("click_to_speak", R.string.shortcut_action_toggle_speak, R.drawable.ic_megaphone),
    CABIN_PASSENGER("cabin_passenger", R.string.shortcut_action_cabin, R.drawable.ic_cabin),
    /** Every camera, same as the home Photo card. Does not change page. */
    PHOTO("take_photo", R.string.shortcut_action_photo, R.drawable.ic_photo),
    /** 只拍环视那一路，不换页。 */
    PHOTO_SURROUND("photo_surround", R.string.shortcut_action_photo_surround, R.drawable.ic_surround),
    /** Start or stop the AirPlay receiver. */
    AIRPLAY("toggle_airplay", R.string.shortcut_action_airplay, R.drawable.ic_airplay),
    /** Beta: open or close the floating browser. */
    BROWSER_FLOAT("toggle_browser_float", R.string.shortcut_action_browser, R.drawable.ic_browser),
    /** Turn the cabin equalizer on or off. */
    EQ("toggle_eq", R.string.shortcut_action_eq, R.drawable.ic_eq),
    /** 只拍座舱（前、后座舱），不换页。 */
    PHOTO_CABIN("photo_cabin", R.string.shortcut_action_photo_cabin, R.drawable.ic_camera),
    /** Read the floor and bay signs around the car now, same as shifting into P. */
    WHERE_PARKED("where_parked", R.string.shortcut_action_where_parked, R.drawable.ic_parking),
    /** Beta: play what the head unit plays on the outside speaker, or stop it. */
    OUTSIDE_SPEAKER("toggle_outside_speaker", R.string.shortcut_action_outside_speaker, R.drawable.ic_speaker),
    /** Quit the app, same as Quit app in the drawer: stops recording and stays closed until opened again. */
    QUIT("quit_app", R.string.shortcut_action_quit, R.drawable.ic_power),
    /** Floating picker of announcements; tap one to play it on the picked speakers. */
    ANNOUNCE("announce_picker", R.string.shortcut_action_announce, R.drawable.ic_announce),
    /** Plays one announcement straight away. Stored as {@code announce_play:<announcement id>}. */
    ANNOUNCE_PLAY("announce_play", R.string.shortcut_action_announce_play, R.drawable.ic_play),
    /** Beta: the mood light master switch. Off turns the lights off and stops them following the gear. */
    MOOD_LIGHT("toggle_mood_light", R.string.shortcut_action_mood_light, R.drawable.ic_light),
    /** Rear fog lamp on or off, through the car's body control (BCM_FUNC_LIGHT_REAR_FOG_LAMPS). */
    FOG_LAMP("toggle_fog_lamp", R.string.shortcut_action_fog_lamp, R.drawable.ic_fog),
    /** The car's main volume one step up or down, as the steering wheel button does ({@link com.kooo.evcam.audio.CarVolume}). */
    VOLUME_UP("volume_up", R.string.shortcut_action_volume_up, R.drawable.ic_volume_up),
    VOLUME_DOWN("volume_down", R.string.shortcut_action_volume_down, R.drawable.ic_volume_down),
    /** Media keys for whichever app is playing ({@link com.kooo.evcam.audio.MediaKeys}). */
    MEDIA_PLAY_PAUSE("media_play_pause", R.string.shortcut_action_media_play_pause, R.drawable.ic_media_play_pause),
    MEDIA_NEXT("media_next", R.string.shortcut_action_media_next, R.drawable.ic_media_next),
    MEDIA_PREVIOUS("media_previous", R.string.shortcut_action_media_previous, R.drawable.ic_media_previous),
    /** The floating Dash panel on or off (overlay.DashPanelService). */
    DASH_PANEL("toggle_dash_panel", R.string.shortcut_action_dash_panel, R.drawable.ic_dash_panel),
    /** The floating Macro pad on or off (overlay.MacroPadService). */
    MACRO_PAD("toggle_macro_pad", R.string.shortcut_action_macro_pad, R.drawable.ic_macro_pad),
    // Navigation's map in a floating window over other apps, on / off
    NAV_FLOAT("toggle_nav_float", R.string.shortcut_action_nav_float, R.drawable.ic_float_window),
    /** The map on the HUD one step closer or further out (nav.Navigator#zoomHud), kept for next time. */
    HUD_ZOOM_IN("hud_zoom_in", R.string.shortcut_action_hud_zoom_in, R.drawable.ic_zoom_in),
    HUD_ZOOM_OUT("hud_zoom_out", R.string.shortcut_action_hud_zoom_out, R.drawable.ic_zoom_out),
    /** One button for the HUD map: normal zoom, press again for far out, again for normal (nav.Navigator#toggleHudZoom). */
    HUD_ZOOM_TOGGLE("hud_zoom_toggle", R.string.shortcut_action_hud_zoom_toggle, R.drawable.ic_zoom_out),
    /** The sunroof shade all the way open, all the way closed, or the other way from where it is (automation.SunShade). */
    SUNSHADE_OPEN("sunshade_open", R.string.shortcut_action_sunshade_open, R.drawable.ic_sunshade),
    SUNSHADE_CLOSE("sunshade_close", R.string.shortcut_action_sunshade_close, R.drawable.ic_sunshade),
    SUNSHADE_TOGGLE("sunshade_toggle", R.string.shortcut_action_sunshade_toggle, R.drawable.ic_sunshade),
    /** How heavy the steering wheel feels: one of the three, or the next one round (automation.SteeringFeel). */
    STEERING_LIGHT("steering_light", R.string.shortcut_action_steering_light, R.drawable.ic_steering),
    STEERING_BALANCED("steering_balanced", R.string.shortcut_action_steering_balanced, R.drawable.ic_steering),
    STEERING_HEAVY("steering_heavy", R.string.shortcut_action_steering_heavy, R.drawable.ic_steering),
    STEERING_CYCLE("steering_cycle", R.string.shortcut_action_steering_cycle, R.drawable.ic_steering),
    /**
     * Stargate design on / off: shows it on the light curtain, or stops it when it is already
     * showing. Stored as {@code stargate_play:<design key>} (light.StargatePick#toggle).
     */
    STARGATE_PLAY("stargate_play", R.string.shortcut_action_stargate_play, R.drawable.ic_stargate),
    /** Stops the Stargate design. No longer offered (STARGATE_PLAY toggles); kept for saved buttons. */
    STARGATE_STOP("stargate_stop", R.string.shortcut_action_stargate_stop, R.drawable.ic_stargate);

    /** The tabs actions are picked from, in tab order. */
    public enum Group {
        RECORD(R.string.shortcut_group_record, R.drawable.ic_record),
        CAMERA(R.string.shortcut_group_camera, R.drawable.ic_camera),
        SOUND(R.string.shortcut_group_sound, R.drawable.ic_speaker),
        LIGHTS(R.string.shortcut_group_lights, R.drawable.ic_light),
        CAR(R.string.shortcut_group_car, R.drawable.ic_home);

        public final int labelRes;
        public final int iconRes;

        Group(int labelRes, int iconRes) {
            this.labelRes = labelRes;
            this.iconRes = iconRes;
        }
    }

    public final String key;
    public final int labelRes;
    public final int iconRes;

    ShortcutAction(String key, int labelRes, int iconRes) {
        this.key = key;
        this.labelRes = labelRes;
        this.iconRes = iconRes;
    }

    public Group group() {
        switch (this) {
            case RECORD:
            case SAVE:
            case LOCK_SAVE:
            case INSTANT_CAPTURE:
            case DRIVE_UPLOAD:
                return Group.RECORD;
            case MIRROR:
            case MIRROR_HUD:
            case BOTH_MIRRORS:
            case BOTH_MIRRORS_HUD:
            case CABIN_PASSENGER:
            case PHOTO:
            case PHOTO_SURROUND:
            case PHOTO_CABIN:
                return Group.CAMERA;
            case HOLD_SPEAK:
            case TOGGLE_SPEAK:
            case ANNOUNCE:
            case ANNOUNCE_PLAY:
            case AIRPLAY:
            case EQ:
            case OUTSIDE_SPEAKER:
            case VOLUME_UP:
            case VOLUME_DOWN:
            case MEDIA_PLAY_PAUSE:
            case MEDIA_NEXT:
            case MEDIA_PREVIOUS:
                return Group.SOUND;
            case MOOD_LIGHT:
            case DIM:
            case FOG_LAMP:
            case STARGATE_PLAY:
            case STARGATE_STOP:
                return Group.LIGHTS;
            default:
                return Group.CAR;
        }
    }

    /** The actions on one tab. The picker lists them by name. */
    public static java.util.List<ShortcutAction> in(Group group) {
        java.util.List<ShortcutAction> out = new java.util.ArrayList<>();
        for (ShortcutAction action : values()) {
            if (action.group() == group) {
                out.add(action);
            }
        }
        return out;
    }

    public static ShortcutAction fromKey(String key) {
        if (key == null) {
            return null;
        }
        for (ShortcutAction action : values()) {
            if (action.key.equals(key)) {
                return action;
            }
        }
        if (key.startsWith(ANNOUNCE_PLAY.key + ":")) {
            return ANNOUNCE_PLAY;
        }
        if (key.startsWith(STARGATE_PLAY.key + ":")) {
            return STARGATE_PLAY;
        }
        return null;
    }

    /** Stored key of an action that carries a choice, e.g. which announcement to play. */
    public static String keyWith(ShortcutAction action, String choice) {
        return action.key + ":" + choice;
    }

    /** The choice in a stored key ({@link #keyWith}), or "" when it has none. */
    public static String choice(String key) {
        int colon = key == null ? -1 : key.indexOf(':');
        return colon < 0 ? "" : key.substring(colon + 1);
    }
}

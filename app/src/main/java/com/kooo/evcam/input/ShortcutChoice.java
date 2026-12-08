package com.kooo.evcam.input;

import android.app.Activity;
import android.content.Context;

import java.util.function.BiConsumer;

/**
 * Actions that carry a choice, made when the action is picked (which announcement to play, which
 * Stargate design to show). One place for every picker (buttons, stickers, Macro pad,
 * automation) to ask, so a new one only has to be added here.
 */
public final class ShortcutChoice {

    private ShortcutChoice() {
    }

    /** Whether picking this action asks a follow-up question. */
    public static boolean needsChoice(ShortcutAction action) {
        return action == ShortcutAction.ANNOUNCE_PLAY || action == ShortcutAction.STARGATE_PLAY;
    }

    /** Asks the follow-up, then hands back the stored key and the line to show for it. */
    public static void choose(Activity activity, ShortcutAction action, BiConsumer<String, String> chosen) {
        if (action == ShortcutAction.STARGATE_PLAY) {
            com.kooo.evcam.light.StargatePick.choose(activity, chosen);
        } else {
            com.kooo.evcam.announce.AnnouncePick.choose(activity, chosen);
        }
    }

    /** "Play: Siren", "Stargate: Hearts"; null for an action without a choice. */
    public static String label(Context context, String actionKey) {
        String announce = com.kooo.evcam.announce.AnnouncePick.label(context, actionKey);
        return announce != null ? announce : com.kooo.evcam.light.StargatePick.label(context, actionKey);
    }

    /** What a button shows for this key: the chosen thing's line, else the action's name. */
    public static String buttonLabel(Context context, String actionKey) {
        String chosen = label(context, actionKey);
        if (chosen != null) {
            return chosen;
        }
        ShortcutAction action = ShortcutAction.fromKey(actionKey);
        return action == null ? null : context.getString(action.labelRes);
    }

    /**
     * Whether pickers offer this action here: the Stargate ones only on cars with the light show
     * service (debug builds always, to try them on the emulator).
     */
    public static boolean available(Context context, ShortcutAction action) {
        if (action == ShortcutAction.STARGATE_STOP) {
            // Replaced by the Stargate toggle; buttons that already have it keep working
            return false;
        }
        if (action == ShortcutAction.STARGATE_PLAY) {
            return com.kooo.evcam.light.StargateCurtain.installed(context) || com.kooo.evcam.BuildConfig.DEBUG;
        }
        return true;
    }
}

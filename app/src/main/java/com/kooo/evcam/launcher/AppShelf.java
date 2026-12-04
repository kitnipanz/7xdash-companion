package com.kooo.evcam.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Which apps the 7xDash home screen shows and in what order: pure logic, no Android ({@code AppShelfTest}).
 *
 * <p>Every app is known by its key, {@code package/activity}. The dock is the person's pinned apps in the
 * order they pinned them, saved as keys joined by {@code |}. An app that was pinned and then uninstalled is
 * left out of the dock but stays saved, so it is back in its place if the app comes back.</p>
 */
public final class AppShelf {

    /** Most apps the dock row holds. */
    public static final int DOCK_MAX = 8;

    private static final String SEPARATOR = "|";

    private AppShelf() {
    }

    /** One app that can be opened from the home screen. */
    public static final class App {
        public final String key;
        public final String label;

        public App(String key, String label) {
            this.key = key;
            this.label = label == null ? "" : label;
        }
    }

    public static String key(String packageName, String activityName) {
        return packageName + "/" + activityName;
    }

    public static List<String> parseDock(String saved) {
        List<String> keys = new ArrayList<>();
        if (saved == null || saved.isEmpty()) {
            return keys;
        }
        for (String part : saved.split("\\|")) {
            String key = part.trim();
            if (!key.isEmpty() && !keys.contains(key)) {
                keys.add(key);
            }
        }
        return keys;
    }

    public static String saveDock(List<String> keys) {
        return String.join(SEPARATOR, keys);
    }

    /** True when the dock already holds {@link #DOCK_MAX} apps that are installed now. */
    public static boolean dockFull(List<App> apps, List<String> dock) {
        return dock(apps, dock).size() >= DOCK_MAX;
    }

    /**
     * Pins the app at the end of the dock, or takes it out when it is pinned. A full dock (counting only
     * installed apps) does not change and is returned as it was.
     */
    public static List<String> toggle(List<App> apps, List<String> dock, String key) {
        List<String> next = new ArrayList<>(dock);
        if (next.remove(key)) {
            return next;
        }
        if (dockFull(apps, dock)) {
            return next;
        }
        next.add(key);
        return next;
    }

    /** All apps by name, ignoring case; same names keep a fixed order by key. */
    public static List<App> sorted(List<App> apps) {
        List<App> out = new ArrayList<>(apps);
        Collections.sort(out, (a, b) -> {
            int byLabel = a.label.toLowerCase(Locale.ROOT).compareTo(b.label.toLowerCase(Locale.ROOT));
            return byLabel != 0 ? byLabel : a.key.compareTo(b.key);
        });
        return out;
    }

    /** The pinned apps that are installed, in dock order. */
    public static List<App> dock(List<App> apps, List<String> dock) {
        Map<String, App> byKey = new LinkedHashMap<>();
        for (App app : apps) {
            byKey.put(app.key, app);
        }
        List<App> out = new ArrayList<>();
        for (String key : dock) {
            App app = byKey.get(key);
            if (app != null) {
                out.add(app);
            }
        }
        return out;
    }
}

package com.kooo.evcam.light;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Patterns saved in DRL Studio, kept in the app's preferences, newest first. */
public final class DrlPatterns {

    private static final String PREFS = "drl_studio";
    private static final String KEY = "patterns";
    public static final int MAX = 100;

    public static final class Saved {
        public final long id;
        public final DrlPattern pattern;

        Saved(long id, DrlPattern pattern) {
            this.id = id;
            this.pattern = pattern;
        }
    }

    private DrlPatterns() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Saved> list(Context context) {
        List<Saved> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(context).getString(KEY, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Saved(o.getLong("id"), DrlPattern.fromJson(o.getJSONObject("pattern"))));
            }
        } catch (JSONException ignored) {
            // A damaged list starts again empty rather than breaking the screen
        }
        return out;
    }

    /** Saves a copy on top of the list. Returns its id. */
    public static long save(Context context, DrlPattern pattern) {
        List<Saved> all = list(context);
        long id = System.currentTimeMillis();
        all.add(0, new Saved(id, pattern.copy()));
        while (all.size() > MAX) {
            all.remove(all.size() - 1);
        }
        write(context, all);
        return id;
    }

    /** Replaces a saved pattern, keeping its place. False when it is gone. */
    public static boolean update(Context context, long id, DrlPattern pattern) {
        List<Saved> all = list(context);
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id == id) {
                all.set(i, new Saved(id, pattern.copy()));
                write(context, all);
                return true;
            }
        }
        return false;
    }

    public static Saved get(Context context, long id) {
        for (Saved s : list(context)) {
            if (s.id == id) {
                return s;
            }
        }
        return null;
    }

    public static void delete(Context context, long id) {
        List<Saved> all = list(context);
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id == id) {
                all.remove(i);
                break;
            }
        }
        write(context, all);
    }

    private static void write(Context context, List<Saved> all) {
        JSONArray a = new JSONArray();
        try {
            for (Saved s : all) {
                a.put(new JSONObject().put("id", s.id).put("pattern", s.pattern.toJson()));
            }
        } catch (JSONException e) {
            return;
        }
        prefs(context).edit().putString(KEY, a.toString()).apply();
    }
}

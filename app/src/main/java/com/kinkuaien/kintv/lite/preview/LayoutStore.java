package com.kinkuaien.kintv.lite.preview;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class LayoutStore {
    public static final int VERSION = 1;
    public static final int MAX_FAVORITES = 5;
    private static final String PREFS = "kintv_lite_layout";
    private static final String KEY = "layout";
    private static final String BACKUP = "layout_backup";

    public boolean largeText = true;
    public boolean lowResource = false;
    public boolean simpleMode = false;
    public final List<String> favorites = new ArrayList<>();
    final List<String> recent = new ArrayList<>();
    public String lastPackage = "";

    public static LayoutStore load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        LayoutStore store = parse(read(prefs, KEY));
        if (store == null) {
            store = parse(read(prefs, BACKUP));
        }
        if (store == null) {
            store = new LayoutStore();
        }
        return store;
    }

    boolean pin(String pkg) {
        if (simpleMode || pkg == null || pkg.trim().isEmpty() || favorites.contains(pkg)
                || favorites.size() >= MAX_FAVORITES) return false;
        favorites.add(0, pkg);
        return true;
    }

    private static String read(SharedPreferences prefs, String key) {
        try { return prefs.getString(key, ""); }
        catch (ClassCastException invalid) { return ""; }
    }

    public void save(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String previous = read(prefs, KEY);
        String next = toJson();
        SharedPreferences.Editor editor = prefs.edit().putString(KEY, next);
        if (previous != null && !previous.isEmpty() && parse(previous) != null) {
            editor.putString(BACKUP, previous);
        }
        editor.apply();
    }

    public void reset(Context context) {
        largeText = true;
        lowResource = false;
        simpleMode = false;
        favorites.clear();
        recent.clear();
        lastPackage = "";
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply();
    }

    private String toJson() {
        JSONObject object = new JSONObject();
        try {
            object.put("version", VERSION);
            object.put("largeText", largeText);
            object.put("lowResource", lowResource);
            object.put("simpleMode", simpleMode);
            object.put("recent",new JSONArray(recent));
            object.put("lastPackage", lastPackage == null ? "" : lastPackage);
            JSONArray array = new JSONArray();
            int count = 0;
            for (String item : favorites) {
                if (item == null || item.isEmpty()) {
                    continue;
                }
                array.put(item);
                count++;
                if (count >= MAX_FAVORITES) {
                    break;
                }
            }
            object.put("favorites", array);
        } catch (JSONException ignored) {
            return "";
        }
        return object.toString();
    }

    private static LayoutStore parse(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            JSONObject object = new JSONObject(raw);
            if (object.optInt("version", 0) != VERSION) {
                return null;
            }
            LayoutStore store = new LayoutStore();
            store.largeText = object.optBoolean("largeText", true);
            store.lowResource = object.optBoolean("lowResource", false);
            store.simpleMode = object.optBoolean("simpleMode", false);
            store.lastPackage = object.optString("lastPackage", "");
            if (!store.lastPackage.isEmpty()) store.recent.add(store.lastPackage);
            JSONArray history=object.optJSONArray("recent");
            if (history!=null) for (int i=0;i<history.length() && store.recent.size()<6;i++) {
                String pkg=history.optString(i,"");
                if (!pkg.isEmpty() && !store.recent.contains(pkg)) store.recent.add(pkg);
            }
            JSONArray array = object.optJSONArray("favorites");
            if (array == null) return null;
            for (int i = 0; i < array.length() && store.favorites.size() < MAX_FAVORITES; i++) {
                if (!(array.opt(i) instanceof String)) continue;
                String item = array.optString(i, "").trim();
                if (!item.isEmpty() && !store.favorites.contains(item)) {
                    store.favorites.add(item);
                }
            }
            return store;
        } catch (JSONException error) {
            return null;
        }
    }
}

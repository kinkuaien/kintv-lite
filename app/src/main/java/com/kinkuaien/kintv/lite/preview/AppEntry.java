package com.kinkuaien.kintv.lite.preview;

import android.content.ComponentName;
import android.graphics.drawable.Drawable;

public final class AppEntry {
    public final String packageName;
    public final String label;
    public final ComponentName component;
    public final boolean leanback;
    public Drawable icon;
    boolean systemApp;

    public AppEntry(String packageName, String label, ComponentName component, boolean leanback) {
        this.packageName = packageName;
        this.label = label == null ? packageName : label;
        this.component = component;
        this.leanback = leanback;
    }
}

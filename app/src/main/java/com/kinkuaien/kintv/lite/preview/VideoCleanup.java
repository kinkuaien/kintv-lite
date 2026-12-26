package com.kinkuaien.kintv.lite.preview;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;

final class VideoCleanup {
    private static String pending;
    static boolean enabled(Context c) {
        return Build.VERSION.SDK_INT<34 && c.getSharedPreferences("desktop",0).getBoolean("trimVideo",true);
    }
    static void launched(String pkg) {
        switch(pkg) {
            case "org.smarttube.stable": case "com.netflix.ninja":
            case "com.google.android.youtube.tv": case "com.xx.blbl":
            case "com.xiaodianshi.tv.yst": case "com.ktcp.video":
            case "com.starcor.mango": case "com.gitvdemo.video":
            case "com.newtv.cboxtv": case "com.cibn.tv":
                pending=pkg; break;
            default: pending=null;
        }
    }
    static void trim(Context c) {
        String pkg=pending;
        pending=null;
        if(pkg==null || !enabled(c)) return;
        try { c.getSystemService(ActivityManager.class).killBackgroundProcesses(pkg); }
        catch(SecurityException ignored) {}
    }
}

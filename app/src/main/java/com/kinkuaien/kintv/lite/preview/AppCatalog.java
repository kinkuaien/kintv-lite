package com.kinkuaien.kintv.lite.preview;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 查询已安装应用。只使用系统包管理接口，不引入第三方桌面工程。
 */
public final class AppCatalog {
    private AppCatalog() {
    }

    public static List<AppEntry> load(Context context) {
        List<AppEntry> apps = new ArrayList<>(index(context).values());
        Collections.sort(apps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                if (a.leanback != b.leanback) {
                    return a.leanback ? -1 : 1;
                }
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return apps;
    }

    static Map<String, AppEntry> index(Context context) {
        return index(context, null);
    }

    static Map<String, AppEntry> index(Context context, List<String> favorites) {
        PackageManager pm = context.getPackageManager();
        Map<String, AppEntry> byPackage = new LinkedHashMap<>();
        collect(pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), true, byPackage, favorites);
        collect(pm, new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), false, byPackage, favorites);
        byPackage.remove(context.getPackageName());
        return byPackage;
    }

    static void launch(Context context, AppEntry entry) {
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(entry.leanback ? Intent.CATEGORY_LEANBACK_LAUNCHER : Intent.CATEGORY_LAUNCHER)
                .setComponent(entry.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
        VideoCleanup.launched(entry.packageName);
        remember(context,entry.packageName);
    }

    static void remember(Context context,String pkg) {
        LayoutStore store = LayoutStore.load(context);
        store.recent.remove(pkg);
        store.recent.add(0,pkg);
        if (store.recent.size()>6) store.recent.remove(6);
        if (!pkg.equals(store.lastPackage)) {
            store.lastPackage = pkg;
            store.save(context);
        }
    }

    private static void collect(PackageManager pm, Intent intent, boolean leanback, Map<String, AppEntry> byPackage, List<String> favorites) {
        List<ResolveInfo> infos = pm.queryIntentActivities(intent, 0);
        for (ResolveInfo info : infos) {
            ActivityInfo activity = info.activityInfo;
            if (activity == null || !activity.enabled || !activity.exported || activity.packageName == null) {
                continue;
            }
            if (favorites != null && !favorites.contains(activity.packageName)) continue;
            AppEntry existing = byPackage.get(activity.packageName);
            if (existing != null) {
                continue;
            }
            CharSequence label = info.loadLabel(pm);
            ComponentName component = new ComponentName(activity.packageName, activity.name);
            AppEntry entry=new AppEntry(
                    activity.packageName,
                    label == null ? activity.packageName : label.toString(),
                    component,
                    leanback
            );
            int systemFlags=android.content.pm.ApplicationInfo.FLAG_SYSTEM
                    | android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP;
            entry.systemApp=(activity.applicationInfo.flags & systemFlags)!=0;
            byPackage.put(activity.packageName,entry);
        }
    }
}

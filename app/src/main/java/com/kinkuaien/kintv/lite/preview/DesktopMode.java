package com.kinkuaien.kintv.lite.preview;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

final class DesktopMode {
    private static ComponentName alias(Activity a) {
        return new ComponentName(a, a.getPackageName()+".Desktop");
    }

    static boolean enabled(Activity a) {
        return HomeBridge.active() || a.getPackageManager().getComponentEnabledSetting(alias(a))
                == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    static boolean offerAgain(Activity a) {
        return !enabled(a) && a.getSharedPreferences("desktop",0).getBoolean("returning",false);
    }

    private static Intent home() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    static boolean isHome(Activity a) {
        ComponentName current = home().resolveActivity(a.getPackageManager());
        return current != null && a.getPackageName().equals(current.getPackageName());
    }

    static void choose(Activity a) {
        if (HomeBridge.active() || isHome(a)) { confirmExit(a); return; }
        AlertDialog.Builder dialog = new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("启用极简桌面？")
                .setMessage("请在系统中将 kintv lite 设为默认桌面。设置后按主页键回到这里，首页长按返回键 3 秒可退出。")
                .setNegativeButton("取消",null)
                .setPositiveButton("去设置",(d,i) -> request(a));
        dialog.setNeutralButton("兼容模式",(d,i) -> HomeBridge.setup(a));
        dialog.show();
    }

    private static void setEnabled(Activity a, boolean on) {
        a.getPackageManager().setComponentEnabledSetting(alias(a),on ?
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED :
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
    }

    private static void request(Activity a) {
        setEnabled(a,true);
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = a.getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                try {
                    a.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),31);
                    return;
                } catch (ActivityNotFoundException | SecurityException ignored) {}
            }
        }
        try { a.startActivityForResult(new Intent(Settings.ACTION_HOME_SETTINGS),31); }
        catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(a,"系统未提供桌面选择页，请按主页键查看是否能选择默认桌面",Toast.LENGTH_LONG).show();
        }
    }

    static void checkRequest(Activity a) {
        if (!enabled(a) || isHome(a)) return;
        new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("默认桌面未生效")
                .setMessage("系统仍优先打开其他桌面。可使用主页键兼容模式，或关闭入口继续作为普通应用使用。")
                .setNegativeButton("兼容模式", (d,i) -> HomeBridge.setup(a))
                .setPositiveButton("关闭入口", (d,i) -> setEnabled(a,false)).show();
    }

    static void confirmExit(Activity a) {
        new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("退出极简桌面？")
                .setMessage("退出后由系统选择其他桌面。若出现选择框，请选原生桌面和“始终”。")
                .setNegativeButton("取消",null)
                .setPositiveButton("退出",(d,i) -> exit(a)).show();
    }

    private static void exit(Activity a) {
        boolean other = false;
        for (ResolveInfo item : a.getPackageManager().queryIntentActivities(home(),PackageManager.MATCH_DEFAULT_ONLY)) {
            String pkg = item.activityInfo.packageName;
            if (item.priority >= 0 && !pkg.equals(a.getPackageName()) && !pkg.equals("android")) other = true;
        }
        if (!other) {
            Toast.makeText(a,"未检测到其他可用桌面，已取消退出",Toast.LENGTH_LONG).show();
            return;
        }
        a.getSharedPreferences("desktop",0).edit().putBoolean("returning",true).apply();
        HomeBridge.stop(a);
        setEnabled(a,false);
        try {
            a.startActivity(home());
            a.finishAffinity();
        } catch (ActivityNotFoundException | SecurityException e) {
            setEnabled(a,true);
            Toast.makeText(a,"无法打开系统桌面，已重新启用入口",Toast.LENGTH_LONG).show();
        }
    }
}

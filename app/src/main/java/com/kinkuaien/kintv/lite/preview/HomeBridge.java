package com.kinkuaien.kintv.lite.preview;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
import android.view.KeyEvent;
import android.os.SystemClock;

public final class HomeBridge extends AccessibilityService {
    private static HomeBridge connected;
    private ComponentName target;
    private String targetClass;

    static boolean active() { return connected != null && connected.target != null; }

    static void stop(Context c) {
        c.getSharedPreferences("desktop",0).edit().remove("bridge").remove("direct").apply();
        if (connected != null) {
            connected.target = null;
            connected.disableSelf();
        }
    }

    static void setup(Activity a) {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo r = a.getPackageManager().resolveActivity(home,PackageManager.MATCH_DEFAULT_ONLY);
        if (r == null || r.priority < 0 || r.activityInfo.packageName.equals("android")
                || r.activityInfo.packageName.equals(a.getPackageName())) {
            Toast.makeText(a,"请先确认系统已选择原生桌面",Toast.LENGTH_LONG).show();
            return;
        }
        ComponentName component = new ComponentName(r.activityInfo.packageName,r.activityInfo.name);
        new AlertDialog.Builder(a,android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("启用主页键兼容模式？")
            .setMessage("请在无障碍设置中开启「极简主页」。当原生桌面出现时自动返回这里，可能短暂显示原桌面。只检测桌面窗口切换，不读取屏幕内容。首页长按返回键 3 秒可退出并关闭服务。")
            .setNegativeButton("取消",null)
            .setPositiveButton("去开启",(d,i) -> {
                a.getSharedPreferences("desktop",0).edit().putString("bridge",component.flattenToString()).apply();
                if (connected != null) { connected.configure(); return; }
                try { a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                catch (ActivityNotFoundException | SecurityException e) {
                    Toast.makeText(a,"请从系统设置进入无障碍，开启极简主页",Toast.LENGTH_LONG).show();
                }
            }).show();
    }

    @Override protected void onServiceConnected() {
        connected=this;
        configure();
    }

    private void configure() {
        target=ComponentName.unflattenFromString(getSharedPreferences("desktop",0).getString("bridge",""));
        if (target == null) return;
        try {
            targetClass=getPackageManager().getActivityInfo(target,0).targetActivity;
        } catch (PackageManager.NameNotFoundException e) { stop(this); return; }
        AccessibilityServiceInfo info=getServiceInfo();
        info.packageNames=new String[]{target.getPackageName()};
        int filter = AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        if (getSharedPreferences("desktop",0).getBoolean("direct",false)) info.flags |= filter;
        else info.flags &= ~filter;
        setServiceInfo(info);
    }

    static void direct(boolean enabled) {
        if (!active()) return;
        connected.getSharedPreferences("desktop",0).edit().putBoolean("direct",enabled).apply();
        connected.configure();
    }

    private long lastLaunch;
    private boolean held;

    @Override protected boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode()!=KeyEvent.KEYCODE_HOME || target==null
                || !getSharedPreferences("desktop",0).getBoolean("direct",false)) return false;
        if (event.getAction()==KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount()==0) held=launchHome();
            return held;
        }
        if (event.getAction()!=KeyEvent.ACTION_UP) return false;
        boolean consumed=held;
        held=false;
        return consumed;
    }

    private boolean launchHome() {
        try {
            startActivity(new Intent(this,HomeActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_NO_ANIMATION));
            lastLaunch=SystemClock.uptimeMillis();
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (target == null || event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || !target.getPackageName().equals(String.valueOf(event.getPackageName()))) return;
        String name=String.valueOf(event.getClassName());
        if (!target.getClassName().equals(name) && !name.equals(targetClass)) return;
        if (SystemClock.uptimeMillis()-lastLaunch>450) launchHome();
    }

    @Override public void onInterrupt() {}
    @Override public void onDestroy() {
        if (connected==this) connected=null;
        super.onDestroy();
    }
}

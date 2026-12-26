package com.kinkuaien.kintv.lite.preview;

import android.app.Activity;
import android.content.*;
import android.net.*;
import android.widget.Toast;

final class ClashPlugin {
    static final String ID="com.github.metacubex.clash.meta";
    private static boolean checked;
    static boolean enabled(Context c) {
        return c.getSharedPreferences("plugins",0).getBoolean("clash",true);
    }
    static boolean installed(Context c) {
        return c.getPackageManager().getLaunchIntentForPackage(ID)!=null;
    }
    static boolean vpn(Context c) {
        ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
        for(Network n:cm.getAllNetworks()) {
            NetworkCapabilities cap=cm.getNetworkCapabilities(n);
            if(cap!=null && cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return true;
        }
        return false;
    }
    static void onHome(Activity a) {
        if(checked || !enabled(a) || !installed(a)) return;
        checked=true;
        if(!vpn(a)) request(a,true);
    }
    static void request(Activity a,boolean start) {
        try {
            Intent intent=new Intent(ID+".action."+(start?"START":"STOP")+"_CLASH")
                    .setClassName(ID,"com.github.kr328.clash.ExternalControlActivity");
            a.startActivity(intent);
            a.getSharedPreferences("plugins",0).edit().putBoolean("clash",start).apply();
            checked=true;
        } catch(ActivityNotFoundException | SecurityException e) {
            Toast.makeText(a,"无法控制 Clash Meta，请检查客户端",Toast.LENGTH_LONG).show();
        }
    }
}

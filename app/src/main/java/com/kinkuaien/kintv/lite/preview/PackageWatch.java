package com.kinkuaien.kintv.lite.preview;

import android.content.*;
import android.os.Handler;
import android.os.Looper;

/** Activity-scoped package changes. One update may emit several broadcasts. */
final class PackageWatch extends BroadcastReceiver {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh;

    PackageWatch(Runnable refresh) { this.refresh = refresh; }

    void start(Context context) {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        filter.addDataScheme("package");
        context.registerReceiver(this, filter);
    }

    @Override public void onReceive(Context context, Intent intent) {
        handler.removeCallbacks(refresh);
        handler.postDelayed(refresh, 300);
    }

    void stop(Context context) {
        context.unregisterReceiver(this);
        handler.removeCallbacks(refresh);
    }
}

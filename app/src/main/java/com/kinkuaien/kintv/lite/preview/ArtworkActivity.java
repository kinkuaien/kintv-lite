package com.kinkuaien.kintv.lite.preview;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;

/** Hold artwork across quick switches. Only trim a fully hidden window. */
abstract class ArtworkActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean stopped;
    private boolean released;
    private final Runnable trim = this::trimIfHidden;

    @Override protected void onStart() {
        handler.removeCallbacks(trim);
        stopped = false;
        released = false;
        super.onStart();
    }

    long retentionMillis() { return VideoCleanup.enabled(this) ? 1500 : 10_000; }

    @Override protected void onStop() {
        super.onStop();
        stopped = true;
        if (!isFinishing()) handler.postDelayed(trim, retentionMillis());
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW && level != TRIM_MEMORY_UI_HIDDEN) trimIfHidden();
    }

    @Override public void onLowMemory() {
        super.onLowMemory();
        trimIfHidden();
    }

    private void trimIfHidden() {
        if (!stopped || released || isDestroyed()) return;
        handler.removeCallbacks(trim);
        released = true;
        releaseArtwork();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(trim);
        super.onDestroy();
    }

    abstract void releaseArtwork();
}

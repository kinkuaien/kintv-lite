package com.kinkuaien.kintv.lite.preview;

import android.app.*;
import android.content.Intent;
import android.os.*;
import android.view.*;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** Test-only measurement from Activity key dispatch to first frame submission.
 * Excludes physical remote, system input queues and display scanout. */
final class GridProbe {
    static String run(Instrumentation test) throws Exception {
        if (Build.VERSION.SDK_INT < 26) throw new IllegalStateException("Probe requires API 26+");
        Activity a = test.startActivitySync(new Intent(test.getTargetContext(), HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        test.waitForIdleSync();
        Thread.sleep(800);
        AtomicLong down = new AtomicLong(), cost = new AtomicLong(), first = new AtomicLong();
        CountDownLatch ready = new CountDownLatch(1);
        Window.OnFrameMetricsAvailableListener listener = (window, frame, dropped) -> {
            long t = frame.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP);
            long end = t + frame.getMetric(FrameMetrics.TOTAL_DURATION);
            if (down.get() > 0 && end > down.get() && first.compareAndSet(0,end)) ready.countDown();
        };
        test.runOnMainSync(() -> {
            if (!a.hasWindowFocus() || ((ViewGroup)a.findViewById(R.id.app_list)).getChildCount()==0) return;
            a.getWindow().addOnFrameMetricsAvailableListener(listener, new Handler(Looper.getMainLooper()));
            KeyEvent key = new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DPAD_DOWN);
            down.set(System.nanoTime());
            a.dispatchKeyEvent(key);
            cost.set(System.nanoTime()-down.get());
            a.dispatchKeyEvent(KeyEvent.changeAction(key,KeyEvent.ACTION_UP));
        });
        if (down.get()==0) throw new IllegalStateException("Dismiss dialogs and pin at least one app");
        if (!ready.await(3,TimeUnit.SECONDS)) throw new IllegalStateException("No frame");
        Thread.sleep(400);
        boolean[] ok = {false};
        test.runOnMainSync(() -> {
            ok[0] = a.findViewById(R.id.app_list).hasFocus() && a.findViewById(R.id.app_list).getY()<a.findViewById(R.id.aurora).getHeight()/2;
            a.getWindow().removeOnFrameMetricsAvailableListener(listener);
            a.finish();
        });
        if (!ok[0]) throw new IllegalStateException("App grid did not expand");
        return String.format(Locale.ROOT,"dispatch=%.2f first=%.2f ms\n",cost.get()/1e6,(first.get()-down.get())/1e6);
    }
}

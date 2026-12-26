package com.kinkuaien.kintv.lite.preview;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AppsActivity extends ArtworkActivity {
    private RecyclerView list;
    private String selected;
    private boolean lowResource;
    private final PackageWatch watch = new PackageWatch(this::refresh);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_apps);
        lowResource = LayoutStore.load(this).lowResource;
        ((AuroraView)findViewById(R.id.apps_background)).setPlain(lowResource);
        list = findViewById(R.id.app_list);
        list.setLayoutManager(new GridLayoutManager(this, 5));
    }

    @Override public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (event.getKeyCode()==android.view.KeyEvent.KEYCODE_DPAD_UP
                && event.getAction()==android.view.KeyEvent.ACTION_DOWN) {
            View tile=list.getFocusedChild();
            if (tile==null || tile.focusSearch(View.FOCUS_UP)==null) {
                if (event.getRepeatCount()==0) finish();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override protected void onResume() {
        super.onResume();
        watch.start(this);
        refresh();
    }

    @Override protected void onPause() {
        watch.stop(this);
        super.onPause();
    }

    @Override void releaseArtwork() {
        list.setAdapter(null);
        list.getRecycledViewPool().clear();
    }

    private void refresh() {
        List<Row> rows = new ArrayList<>();
        List<AppEntry> apps = AppCatalog.load(this);
        boolean sawOther = false;
        for (AppEntry entry : apps) {
            if (!entry.leanback && !sawOther) {
                rows.add(Row.header(getString(R.string.section_other)));
                sawOther = true;
            }
            if (entry.leanback && rows.isEmpty()) {
                rows.add(Row.header(getString(R.string.section_tv)));
            }
            rows.add(Row.app(entry));
        }
        list.setAdapter(new AppAdapter(rows, lowResource, new AppAdapter.Listener() {
            @Override
            public void onOpen(AppEntry entry) {
                try {
                    AppCatalog.launch(AppsActivity.this, entry);
                } catch (RuntimeException error) {
                    Toast.makeText(AppsActivity.this, R.string.launch_failed, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onPin(AppEntry entry) {
                LayoutStore store = LayoutStore.load(AppsActivity.this);
                if (store.simpleMode) {
                    Toast.makeText(AppsActivity.this, R.string.simple_locked, Toast.LENGTH_LONG).show();
                    return;
                }
                if (store.favorites.contains(entry.packageName)) {
                    Toast.makeText(AppsActivity.this, entry.label, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (store.favorites.size() >= LayoutStore.MAX_FAVORITES) {
                    new android.app.AlertDialog.Builder(AppsActivity.this, android.R.style.Theme_Material_Dialog_Alert)
                            .setTitle("常用应用已满")
                            .setMessage("最多固定五个应用。请先移除一个，再长按添加。")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("管理常用", (dialog, which) ->
                                    startActivity(new Intent(AppsActivity.this, ManageActivity.class))).show();
                    return;
                }
                if (!store.pin(entry.packageName)) return;
                store.save(AppsActivity.this);
                Toast.makeText(AppsActivity.this, getString(R.string.add_favorite) + "：" + entry.label, Toast.LENGTH_SHORT).show();
            }
        }));
        if (rows.isEmpty()) {
            Toast.makeText(this,"暂未发现可启动的应用",Toast.LENGTH_SHORT).show();
            return;
        }
        int position = 1;
        for (int i=0; i<rows.size(); i++) {
            if (rows.get(i).app != null && rows.get(i).app.packageName.equals(selected)) position=i;
        }
        int target=position;
        list.scrollToPosition(target);
        list.post(() -> {
            View tile = list.getLayoutManager().findViewByPosition(target);
            if (tile != null) tile.requestFocus();
        });
    }

    void remember(String pkg) { selected = pkg; }

    static final class Row {
        final String header;
        final AppEntry app;

        private Row(String header, AppEntry app) {
            this.header = header;
            this.app = app;
        }

        static Row header(String text) {
            return new Row(text, null);
        }

        static Row app(AppEntry app) {
            return new Row(null, app);
        }
    }
}

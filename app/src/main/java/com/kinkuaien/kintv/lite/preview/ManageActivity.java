package com.kinkuaien.kintv.lite.preview;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class ManageActivity extends Activity {
    private final List<String> draft = new ArrayList<>();
    private LayoutStore store;
    private LinearLayout row;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage);
        store = LayoutStore.load(this);
        row = findViewById(R.id.manage_row);
        ArrayList<String> saved = savedInstanceState == null ? null : savedInstanceState.getStringArrayList("draft");
        draft.addAll(saved == null ? store.favorites : saved);
        render();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putStringArrayList("draft", new ArrayList<>(draft));
        super.onSaveInstanceState(state);
    }

    private void render() { render(0); }

    private void render(int focus) {
        row.removeAllViews();
        if (draft.isEmpty()) {
            TextView empty = label(getString(R.string.empty_favorites));
            empty.setFocusable(false);
            row.addView(empty);
            return;
        }
        java.util.Map<String,AppEntry> apps = AppCatalog.index(this, draft);
        for (int i = 0; i < draft.size(); i++) {
            final int index = i;
            AppEntry entry = apps.get(draft.get(i));
            String name = entry == null ? draft.get(i) + "（" + getString(R.string.not_installed) + "）" : entry.label;
            TextView card = label(name);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    move(index, 1);
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    draft.remove(index);
                    render(index);
                    return true;
                }
            });
            row.addView(card);
        }
        row.getChildAt(Math.min(focus, draft.size()-1)).requestFocus();
    }

    private void move(int index, int delta) {
        int next = index + delta;
        if (next < 0 || next >= draft.size()) {
            return;
        }
        String item = draft.remove(index);
        draft.add(next, item);
        render(next);
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setMaxLines(3);
        view.setEllipsize(android.text.TextUtils.TruncateAt.END);
        view.setFocusable(true);
        view.setBackgroundResource(R.drawable.card_bg);
        view.setTextSize(20f);
        view.setPadding(24, 24, 24, 24);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(8, 0, 8, 0);
        view.setLayoutParams(params);
        return view;
    }

    public void saveDraft(View view) {
        if (store.simpleMode) {
            Toast.makeText(this, R.string.simple_locked, Toast.LENGTH_LONG).show();
            return;
        }
        store.favorites.clear();
        store.favorites.addAll(draft);
        store.save(this);
        finish();
    }

    @Override
    public void onBackPressed() {
        finish();
    }
}

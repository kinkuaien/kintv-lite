package com.kinkuaien.kintv.lite.preview;

import android.graphics.drawable.Drawable;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AppAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    static final int HEADER = 0;
    static final int APP = 1;

    interface Listener {
        void onOpen(AppEntry entry);
        void onPin(AppEntry entry);
    }

    private final List<AppsActivity.Row> rows;
    private final Listener listener;
    private final boolean simpleMotion;


    AppAdapter(List<AppsActivity.Row> rows, boolean simpleMotion, Listener listener) {
        this.simpleMotion = simpleMotion;
        this.rows = rows;
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).app == null ? HEADER : APP;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == HEADER) {
            TextView view = new TextView(parent.getContext());
            view.setTextColor(parent.getContext().getColor(R.color.text_dim));
            view.setTextSize(18f);
            view.setPadding(dp(parent, 8), dp(parent, 12), dp(parent, 8), dp(parent, 4));
            view.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            return new RecyclerView.ViewHolder(view) {
            };
        }
        GlassTile tile = new GlassTile(parent.getContext());
        tile.setSimpleMotion(simpleMotion);
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        int margin = Math.round(parent.getResources().getDisplayMetrics().widthPixels * 14f / 960);
        params.setMargins(margin, margin, margin, margin);
        tile.setLayoutParams(params);
        return new RecyclerView.ViewHolder(tile) {
        };
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        AppsActivity.Row row = rows.get(position);
        if (row.app == null) {
            ((TextView) holder.itemView).setText(row.header);
            return;
        }
        final AppEntry entry = row.app;
        GlassTile tile = (GlassTile) holder.itemView;
        tile.setLabel(entry.label);
        tile.setApp(entry);
        tile.setOnFocusChangeListener((v,focused) -> {
            if (focused && v.getContext() instanceof AppsActivity)
                ((AppsActivity)v.getContext()).remember(entry.packageName);
        });
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpen(entry);
            }
        });
        tile.setOnLongClickListener(v -> {
            listener.onPin(entry);
            return true;
        });
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        RecyclerView.LayoutManager manager = recyclerView.getLayoutManager();
        if (manager instanceof GridLayoutManager) {
            ((GridLayoutManager) manager).setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                @Override
                public int getSpanSize(int position) {
                    return getItemViewType(position) == HEADER ? 5 : 1;
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}

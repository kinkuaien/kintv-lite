package com.kinkuaien.kintv.lite.preview;


import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.*;

import android.view.*;
import android.widget.*;
import java.util.*;

final class InputsPanel extends FrameLayout {
    static final float COVER=.70f;
    private final HomeActivity host;
    private final float unit;
    private FrameLayout surface;
    void syncWallpaper(boolean plain) {
        if (plain) surface.setBackgroundColor(0xff111521);
        else surface.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                AuroraView.inputColors()));
    }
    private int selected;
    InputsPanel(HomeActivity host) {
        super(host);
        this.host=host;
        android.util.DisplayMetrics m=getResources().getDisplayMetrics();
        unit=Math.min(m.widthPixels/960f,m.heightPixels/540f);
        setOnClickListener(v->{ if (player==null) host.hideInputs(); });
        setClickable(true);
        setVisibility(INVISIBLE);
        build();
    }

    void focusPort() { row.getChildAt(selected).requestFocus(); }
    boolean playing() { return player!=null; }

    private TvView player;
    private LinearLayout row;
    private TvInputManager manager;

    private int dp(int n) { return Math.round(n*unit); }

    private TextView text(String title,int size,int color) {
        TextView v=new TextView(host);
        v.setText(title);
        v.setTextSize(0,dp(size));
        v.setTextColor(color);
        return v;
    }

    @Override protected void onMeasure(int width,int height) {
        surface.getLayoutParams().height=Math.round(MeasureSpec.getSize(height)*COVER);
        super.onMeasure(width,height);
    }

    private void build() {
        surface=new FrameLayout(host);
        surface.setClickable(true);
        addView(surface,-1,-1);
        LinearLayout page=new LinearLayout(host);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_VERTICAL);
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x14ffffff,0x00000000,0x60040e1b}));
        TextView title=text("信号源",37,Color.WHITE);
        title.setShadowLayer(dp(8),0,dp(2),0x88000000);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(54),0,0,dp(23));
        page.addView(title);
        HorizontalScrollView scroll=new HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        GradientDrawable plate=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x63ffffff,0x258caccc,0x40253c57,0x45ffffff});
        plate.setCornerRadius(dp(26));

        plate.setStroke(dp(1),0x99ffffff);
        scroll.setBackground(plate);
        scroll.setClipToOutline(true);
        row=new LinearLayout(host);
        row.setClipToPadding(false);
        scroll.setPadding(dp(14),0,dp(14),0);
        row.setPadding(0,dp(22),0,dp(22));
        scroll.addView(row);
        LinearLayout.LayoutParams frame=new LinearLayout.LayoutParams(-1,-2);
        frame.setMargins(dp(30),0,dp(30),0);
        page.addView(scroll,frame);
        TextView hint=text("左右选择     ·     确定切换",16,0xd0ffffff);
        hint.setShadowLayer(dp(4),0,dp(1),0xff000000);
        hint.setPadding(dp(54),dp(22),0,0);
        page.addView(hint);
        surface.addView(page,-1,-1);
        TextView back=text("↓   返回主页",15,0xe6ffffff);
        back.setShadowLayer(dp(4),0,dp(1),0xff000000);
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(v->host.hideInputs());
        back.setFocusable(false);
        surface.addView(back,new FrameLayout.LayoutParams(-1,dp(52),Gravity.BOTTOM));
        manager=host.getSystemService(TvInputManager.class);
        if (manager!=null) {
            List<TvInputInfo> ports=new ArrayList<>(manager.getTvInputList());
            ports.sort(Comparator.comparingInt((TvInputInfo i) -> i.getType()==TvInputInfo.TYPE_HDMI ? 0:1).thenComparing(i -> String.valueOf(i.loadLabel(host))));
            for (TvInputInfo port:ports) {
                if (!port.isPassthroughInput() || port.getParentId()!=null || port.isHidden(host)) continue;
                CharSequence label=port.loadCustomLabel(host);
                if (label==null) label=port.loadLabel(host);
                addPort(label.toString(),port.getType()==TvInputInfo.TYPE_HDMI?R.drawable.port_hdmi:R.drawable.home_tv,v -> tune(port));
            }
        }
        if (host.getPackageManager().getLaunchIntentForPackage("com.sony.dtv.tvx")!=null)
            addPort("更多输入",R.drawable.home_tune,v -> host.sendBroadcast(new Intent("com.sony.dtv.tvx.inputselect.intent.action.SHOW")
                    .setPackage("com.sony.dtv.tvx")));
        if (row.getChildCount()==0) addPort("暂无可用接口",R.drawable.home_tv,v -> host.hideInputs());

    }

    private void addPort(String name,int icon,View.OnClickListener click) {
        LinearLayout tile=new LinearLayout(host);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true);
        tile.setOnClickListener(click);
        ImageView glyph=new ImageView(host);
        glyph.setImageResource(icon);
        tile.addView(glyph,dp(43),dp(32));
        TextView label=text(name,16,Color.WHITE);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine();
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(dp(5),dp(8),dp(5),0);
        tile.addView(label,-1,-2);
        GradientDrawable base=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x53354a61,0x9e0d2136});
        base.setCornerRadius(dp(16));
        base.setStroke(dp(1),0x66ffffff);
        tile.setBackground(base);
        GradientDrawable highlight=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xffffffff,0xffe2eefc});
        highlight.setCornerRadius(dp(16));
        highlight.setStroke(dp(1),Color.WHITE);
        tile.setOnFocusChangeListener((v,focused)->{
            if (focused) selected=row.indexOfChild(v);
            tile.setBackground(focused?highlight:base);
            glyph.setColorFilter(focused?0xff2378d6:0xffffffff);
            label.setTextColor(focused?0xff142335:Color.WHITE);
            float scale=focused?1.085f:1;
            tile.animate().scaleX(scale).scaleY(scale).setDuration(140).start();
        });
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(129),dp(102));
        params.setMargins(dp(8),0,dp(8),0);
        row.addView(tile,params);
    }

    private void tune(TvInputInfo port) {
        if (player!=null) return;
        player=new TvView(host);
        player.setCallback(new TvView.TvInputCallback(){
            @Override public void onConnectionFailed(String id) { failed(); }
            @Override public void onDisconnected(String id) { failed(); }
            @Override public void onVideoUnavailable(String id,int reason) {
                if (reason!=TvInputManager.VIDEO_UNAVAILABLE_REASON_TUNING)
                    Toast.makeText(host,"暂无画面，按返回键重新选择",Toast.LENGTH_SHORT).show();
            }
        });
        ((FrameLayout)host.findViewById(R.id.pages)).addView(player,new FrameLayout.LayoutParams(-1,-1));
        try { player.tune(port.getId(),TvContract.buildChannelUriForPassthroughInput(port.getId())); }
        catch (RuntimeException e) { failed(); }
    }
    private void failed() {
        closePlayer();
        Toast.makeText(host,"无法切换，请使用遥控器输入键",Toast.LENGTH_SHORT).show();
    }
    void closePlayer() {
        if (player==null) return;
        player.setCallback(null);
        player.reset();
        ((ViewGroup)player.getParent()).removeView(player);
        player=null;
    }
}

package com.kinkuaien.kintv.lite.preview;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public class SettingsActivity extends Activity {
    private LinearLayout panel, list;
    private TextView title;
    private SharedPreferences prefs;
    private int page, focus;
    private float scale;
    private boolean closing;

    private int px(int size) { return Math.round(size*scale); }

    private GradientDrawable surface(int color,int radius) {
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(px(radius));
        return bg;
    }

    private TextView text(String label,int size,int color) {
        TextView v=new TextView(this);
        v.setText(label);
        v.setTextSize(0,px(size));
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        android.util.DisplayMetrics m=getResources().getDisplayMetrics();
        scale=Math.min(m.widthPixels/960f,m.heightPixels/540f);
        prefs=getSharedPreferences("desktop",0);
        FrameLayout root=new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x33050c18,0x99050c18}));
        root.setOnClickListener(v->onBackPressed());
        panel=new LinearLayout(this);
        panel.setClickable(true);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(px(22),px(24),px(22),px(18));
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xf32e4258,0xf51b2739,0xf6141a26});
        glass.setCornerRadius(px(30));
        glass.setStroke(px(1),0x40ffffff);
        panel.setBackground(glass);
        FrameLayout.LayoutParams frame=new FrameLayout.LayoutParams(px(358),px(482),Gravity.END|Gravity.CENTER_VERTICAL);
        frame.rightMargin=px(28);
        root.addView(panel,frame);
        title=text("",29,Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(px(10),0,0,0);
        panel.addView(title,-1,px(58));
        list=new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        panel.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        TextView foot=text("kintv lite     ·     v"+version(),13,0x99ffffff);
        foot.setPadding(px(10),0,0,0);
        panel.addView(foot,-1,px(26));
        setContentView(root);
        render(0,0);
        if (!LayoutStore.load(this).lowResource) {
            panel.setTranslationX(px(378));
            panel.animate().translationX(0).setDuration(260)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.7f)).start();
        }
    }

    private String version() {
        try { return getPackageManager().getPackageInfo(getPackageName(),0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException ignored) { return ""; }
    }

    private void row(int icon,String label,String value,int tint,Runnable action) {
        LinearLayout item=new LinearLayout(this);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(px(12),0,px(14),0);
        item.setFocusable(true);
        item.setBackground(surface(0x12ffffff,15));
        ImageView badge=new ImageView(this);
        badge.setImageResource(icon);
        badge.setBackground(surface(tint,9));
        int pad=px(5);
        badge.setPadding(pad,pad,pad,pad);
        item.addView(badge,px(31),px(31));
        TextView name=text(label,18,Color.WHITE);
        name.setPadding(px(12),0,0,0);
        item.addView(name,new LinearLayout.LayoutParams(0,-1,1));
        TextView status=text(value,value.equals("›")?26:15,0xbbffffff);
        item.addView(status,-2,-1);
        int index=list.getChildCount();
        item.setOnFocusChangeListener((v,hot)->{
            if (hot) focus=index;
            item.setBackground(surface(hot?0xfff7faff:0x12ffffff,15));
            name.setTextColor(hot?0xff121d2b:Color.WHITE);
            status.setTextColor(hot?0xff445366:0xbbffffff);
        });
        item.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,px(50));
        lp.topMargin=px(8);
        list.addView(item,lp);
    }

    private String state(boolean on) { return on?"开":"关"; }
    private void render(int next,int position) {
        page=next;
        list.removeAllViews();
        LayoutStore s=LayoutStore.load(this);
        int blue=0xff147aff, purple=0xff8560e7, teal=0xff069c98, slate=0xff60748b;
        int tune=R.drawable.home_tune, tv=R.drawable.home_tv, apps=R.drawable.home_apps;
        if (page==0) {
            title.setText("设置");
            row(tv,"壁纸与显示","›",blue,()->render(1,0));
            row(tune,"桌面与遥控器","›",purple,()->render(2,0));
            row(apps,"管理常用应用","›",teal,()->startActivity(new Intent(this,ManageActivity.class)));
            row(R.drawable.home_settings,"电视系统设置","›",slate,()->{
                try { startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS)); }
                catch (ActivityNotFoundException | SecurityException e) {
                    Toast.makeText(this,"无法打开电视设置",Toast.LENGTH_SHORT).show();
                }
            });
            row(apps,"插件管理","›",blue,()->render(5,0));
            row(tune,"恢复默认布局","›",0xffbf624b,()->render(3,0));
        } else if(page==5) {
            title.setText("插件管理");
            boolean available=ClashPlugin.installed(this);
            boolean enabled=ClashPlugin.enabled(this);
            row(tv,"Clash",available?state(enabled):"未安装",blue,()->render(6,0));
            if(android.os.Build.VERSION.SDK_INT<34) row(tune,"视频后台回收",state(VideoCleanup.enabled(this)),teal,()->{
                prefs.edit().putBoolean("trimVideo",!VideoCleanup.enabled(this)).apply(); render(5,1);
            });
        } else if(page==6) {
            title.setText("Clash");
            boolean on=ClashPlugin.enabled(this);
            boolean available=ClashPlugin.installed(this);
            row(tune,"自动启动",state(on),blue,()->{
                if(available) ClashPlugin.request(this,!on);
                else getSharedPreferences("plugins",0).edit().putBoolean("clash",!on).apply();
                render(6,0);
            });
            row(tv,"打开 Clash Meta","›",purple,()->{
                Intent client=getPackageManager().getLaunchIntentForPackage(ClashPlugin.ID);
                if(client!=null) startActivity(client);
                else Toast.makeText(this,"请先安装 Clash Meta",Toast.LENGTH_SHORT).show();
            });
            row(apps,"刷新网络状态","›",teal,()->render(6,2));
            TextView note=text((ClashPlugin.vpn(this)?"系统 VPN 已连接":"系统 VPN 未连接")+"\n切换自动启动时同步请求启动或停止 Clash。分流使用客户端当前配置。",15,0xccffffff);
            note.setPadding(px(10),px(16),px(10),0);
            list.addView(note);
        } else if (page==1) {
            title.setText("壁纸与显示");
            boolean rotate=prefs.getBoolean("rotate",true);
            row(tv,"壁纸轮换",rotate?"每 5 分钟":"关",blue,()->{
                prefs.edit().putBoolean("rotate",!rotate).apply(); render(1,0);
            });
            row(tv,"下一张壁纸","›",teal,()->{ AuroraView.advance(this); finish(); });
            row(tune,"大字模式",state(s.largeText),purple,()->{
                s.largeText=!s.largeText; s.save(this); render(1,2);
            });
            row(tune,"省资源模式",state(s.lowResource),slate,()->{
                s.lowResource=!s.lowResource; s.save(this); render(1,3);
            });
            if (s.lowResource) list.addView(text("省资源模式下暂停显示壁纸",15,0xbbffffff),-1,px(50));
        } else if (page==2) {
            title.setText("桌面与遥控器");
            boolean direct=HomeBridge.active() && prefs.getBoolean("direct",false);
            row(tune,"主页键直达",state(direct),blue,()->{
                if (!HomeBridge.active()) { HomeBridge.setup(this); return; }
                if (direct) { HomeBridge.direct(false); render(2,0); }
                else render(4,0);
            });
            row(tv,"切换默认桌面","›",purple,()->DesktopMode.choose(this));
            row(apps,"简洁模式",state(s.simpleMode),teal,()->{
                s.simpleMode=!s.simpleMode; s.save(this); render(2,2);
            });
        } else {
            boolean reset=page==3;
            title.setText(reset?"恢复默认布局？":"开启主页键直达？");
            TextView note=text(reset?"将清空常用应用和最近记录，重置显示与简洁模式。已安装的应用和默认桌面不变。":"无障碍服务会收到按键事件，只处理主页键，其他按键直接放行。不记录或上传。长按返回键 3 秒可退出桌面。",16,0xddffffff);
            note.setPadding(px(10),px(10),px(10),px(18));
            list.addView(note);
            row(tune,"取消","",slate,this::onBackPressed);
            row(tv,reset?"确认重置":"开启直达","",reset?0xffbf624b:blue,()->{
                if (reset) { s.reset(this); finish(); }
                else { HomeBridge.direct(true); render(2,0); }
            });
            position=1;
        }
        list.getChildAt(position).requestFocus();
    }

    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if (request==31) DesktopMode.checkRequest(this);
    }
    @Override protected void onResume() {
        super.onResume();
        if (page==2 || page==5 || page==6) render(page,focus);
    }
    @Override public void onBackPressed() {
        if (page==6) render(5,0);
        else if (page==4) render(2,0);
        else if (page!=0) render(0,page==3?5:page-1);
        else if (!closing) {
            closing=true;
            panel.animate().translationX(px(390)).setDuration(170).withEndAction(this::finish).start();
        }
    }
    @Override public boolean onKeyDown(int code,KeyEvent event) {
        if (code==KeyEvent.KEYCODE_DPAD_LEFT) { if (event.getRepeatCount()==0) onBackPressed(); return true; }
        return super.onKeyDown(code,event);
    }
}

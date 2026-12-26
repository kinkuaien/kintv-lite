package com.kinkuaien.kintv.lite.preview;

import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.GridLayoutManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeActivity extends ArtworkActivity {

    private final Handler clock = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.CHINA);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("M月d日  EEEE", Locale.CHINA);
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (clockView != null && !lowResource) {
                Date now = new Date();
                clockView.setText(timeFormat.format(now));
                if (dateView != null) {
                    dateView.setText(dateFormat.format(now));
                }
                clock.postDelayed(this, 60000L - now.getTime() % 60000L);
            }
        }
    };

    private final Runnable rotatePhoto=new Runnable() {
        @Override public void run() {
            if (!resumed || lowResource) return;
            AuroraView.advance(HomeActivity.this);
            aurora.refreshPhoto();
            if (showingInputs) inputs.syncWallpaper(lowResource);
            clock.postDelayed(this,300_000L);
        }
    };

    private TextView clockView;
    private TextView dateView;
    private boolean expanded;
    private float unit, startY;
    private AuroraView aurora;
    private android.widget.ImageButton gear;
    private void settingsMenu() {
        startActivity(new Intent(this,SettingsActivity.class));
        overridePendingTransition(0,0);
    }

    private void focusGear() {
        homeColumn=Math.max(0,focusedIndex());
        gear.requestFocus();
    }

    private void leaveGear() {
        View tile=columns.findViewByPosition(homeColumn);
        if (tile!=null) tile.requestFocus();
        else focusLastOrFirst();
    }

    private RecyclerView grid;
    private GridLayoutManager columns;
    private List<AppEntry> apps;
    private int homeColumn;


    private LayoutStore store;
    private boolean lowResource;

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 31) DesktopMode.checkRequest(this);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        homePage=findViewById(R.id.home_page);
        homePage.postDelayed(warmInputs,650);
        packages.start(this);
        if (savedInstanceState == null && DesktopMode.offerAgain(this)) DesktopMode.choose(this);
        clockView = findViewById(R.id.clock);
        dateView = findViewById(R.id.date);

        aurora = findViewById(R.id.aurora);
        gear=new android.widget.ImageButton(this);
        gear.setContentDescription("设置");
        gear.setImageResource(R.drawable.home_settings);
        gear.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        gear.setFocusable(true);
        gear.setOnClickListener(v->settingsMenu());
        gear.setOnFocusChangeListener((v,f)->styleGear(f));
        styleGear(false);
        homePage.addView(gear,1,1);
        grid=new RecyclerView(this);
        grid.setId(R.id.app_list);
        grid.setSaveEnabled(false);
        columns=new GridLayoutManager(this,6) {
            @Override public boolean canScrollVertically() { return expanded; }
        };
        grid.setLayoutManager(columns);
        grid.setClipToPadding(true);
        grid.addItemDecoration(new RecyclerView.ItemDecoration(){
            @Override public void getItemOffsets(android.graphics.Rect out,View child,RecyclerView parent,RecyclerView.State state) {
                int margin=Math.round(8f*(unit>0?unit:getResources().getDisplayMetrics().widthPixels/960f));
                out.set(margin,margin,margin,0);
            }
        });
        grid.setItemAnimator(null);
        grid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        ((android.view.ViewGroup)aurora.getParent()).addView(grid,1,1);
        aurora.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob) -> {
            if (r != orr || b != ob) v.post(this::layoutHome);
        });
    }

    private void styleGear(boolean focused) {
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bg.setColor(focused?0xfffafafa:0x66141c29);
        bg.setStroke(Math.max(1,Math.round(unit)),focused?0xffffffff:0x55ffffff);
        gear.setBackground(bg);
        gear.setColorFilter(focused?0xff172234:0xffffffff);
        float scale=focused?1.16f:1;
        gear.animate().scaleX(scale).scaleY(scale).setDuration(lowResource?0:140).start();
    }

    private void layoutHome() {
        int w = aurora.getWidth(), h = aurora.getHeight();
        if(w==0 || h==0) return;
        unit = Math.min(w / 960f, h / 540f);
        float x = (w - 848 * unit) / 2;
        int size=Math.round(44*unit), inset=Math.round(9*unit);
        gear.setLayoutParams(new android.widget.FrameLayout.LayoutParams(size,size));
        gear.setPadding(inset,inset,inset,inset);
        gear.setX(w-x-size);
        gear.setY(40*unit);
        for (TextView v : new TextView[]{dateView,clockView}) {
            v.setX(x);
            v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            v.setShadowLayer(6*unit,0,2*unit,0x66000000);
        }
        clockView.setLetterSpacing(-.07f);
        dateView.setY(42*unit);
        clockView.setY(60*unit);
        clockView.setTextSize(0, (lowResource ? 48 : 72)*unit);
        dateView.setTextSize(0, (store.largeText ? 21 : 18)*unit);
        showGrid(expanded, false);
    }

    private void showGrid(boolean open, boolean animate) {
        if (animate && expanded==open) return;
        expanded=open;
        gear.setVisibility(expanded?View.INVISIBLE:View.VISIBLE);
        int duration=animate && !lowResource ? 190 : 0;
        int pad=Math.round(8*unit);
        grid.setPadding(pad,0,pad,0);
        grid.setX((aurora.getWidth()-880*unit)/2);
        android.view.ViewGroup.LayoutParams lp=grid.getLayoutParams();
        lp.width=Math.round(880*unit);
        lp.height=Math.round((expanded?492:222)*unit);
        grid.setLayoutParams(lp);
        move(grid,expanded?24*unit:aurora.getHeight()-151*unit,duration);
        clockView.setAlpha(expanded?0:1);
        dateView.setAlpha(expanded?0:1);
        aurora.setGrid(expanded);
        if (progress>0 && inputs!=null) positionPages(progress);
    }

    private void move(View v,float y,int duration) {
        v.animate().cancel();
        if (duration==0) v.setY(y);
        else v.animate().y(y).setDuration(duration).start();
    }

    private int focusedIndex() {
        View tile=grid.getFocusedChild();
        return tile==null ? -1 : grid.getChildAdapterPosition(tile);
    }

    private void enterGrid() {
        if (apps==null || apps.isEmpty()) return;
        homeColumn=Math.max(0,focusedIndex())%6;
        showGrid(true,true);
        int last=grid.getAdapter().getItemCount()-1;
        int index=last>=6?Math.min(homeColumn+6,last):homeColumn;
        View tile=columns.findViewByPosition(index);
        if (tile!=null) tile.requestFocus();
    }

    private void homeRow() {
        int index=focusedIndex();
        if (index>=0) homeColumn=index%6;
        columns.scrollToPositionWithOffset(0,0);
        showGrid(false,true);
        grid.post(()->{ if (!expanded && !showingInputs) leaveGear(); });
    }

    private android.widget.FrameLayout homePage;
    private InputsPanel inputs;
    private boolean showingInputs;
    private float progress;
    private android.animation.ValueAnimator slide;
    private View previousTile;
    private final Runnable warmInputs=()->{
        if (this.resumed && !lowResource && !isDestroyed()) prepareInputs();
    };

    private void prepareInputs() {
        if (inputs!=null) return;
        inputs=new InputsPanel(this);
        ((android.widget.FrameLayout)findViewById(R.id.pages)).addView(inputs,0,new android.widget.FrameLayout.LayoutParams(-1,-1));
    }

    private void showInputs() {
        if (showingInputs) return;
        prepareInputs();
        grid.animate().cancel();
        previousTile=getCurrentFocus();
        showingInputs=true;
        inputs.syncWallpaper(lowResource);
        inputs.setVisibility(View.VISIBLE);
        positionPages(progress);
        homePage.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        inputs.focusPort();
        slideTo(1);
    }

    void hideInputs() {
        if (!showingInputs) return;
        inputs.closePlayer();
        showingInputs=false;
        homePage.setVisibility(View.VISIBLE);
        homePage.setDescendantFocusability(android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS);
        if (previousTile==null || !previousTile.isAttachedToWindow() || !previousTile.requestFocus())
            focusLastOrFirst();
        previousTile=null;
        slideTo(0);
    }

    private void positionPages(float fraction) {
        progress=fraction;
        int height=homePage.getHeight();
        int travel=Math.round(height*InputsPanel.COVER);
        int offset=Math.round(travel*fraction);
        // Translate only the parent. All home elements retain their local positions.
        homePage.setTranslationY(offset);
    }

    private void slideTo(float target) {
        if (slide!=null) slide.cancel();
        slide=android.animation.ValueAnimator.ofFloat(progress,target);
        slide.setDuration(Math.round((lowResource?240:420)*Math.abs(target-progress)));
        slide.setInterpolator(new android.view.animation.PathInterpolator(.32f,0f,.16f,1f));
        slide.addUpdateListener(a -> positionPages((float)a.getAnimatedValue()));
        slide.addListener(new android.animation.AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(android.animation.Animator a) {

                if (progress==0 && !showingInputs) inputs.setVisibility(View.INVISIBLE);
            }
        });
        slide.start();
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if (showingInputs && !inputs.playing() && e.getY()>=homePage.getTranslationY()) {
            if (e.getActionMasked()==android.view.MotionEvent.ACTION_UP) hideInputs();
            return true;
        }
        if (showingInputs || progress>0) return super.dispatchTouchEvent(e);
        if(e.getActionMasked()==0) startY=e.getY();
        if(e.getActionMasked()==1 && ((!expanded && startY-e.getY()>32*unit)
                || (expanded && !grid.canScrollVertically(-1) && e.getY()-startY>60*unit))) {
            e.setAction(android.view.MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(e);
            if (expanded) homeRow(); else enterGrid();
            return true;
        }
        return super.dispatchTouchEvent(e);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        hideInputs();
        if (expanded) homeRow();
    }

    private boolean backHeld;
    private boolean exitShown;
    private final Runnable showExit = () -> {
        if (backHeld && hasWindowFocus()) {
            exitShown = true;
            DesktopMode.confirmExit(this);
        }
    };

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int key=e.getKeyCode();
        if (showingInputs) {
            if (key==KeyEvent.KEYCODE_DPAD_DOWN || key==KeyEvent.KEYCODE_BACK) {
                if (e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()==0) {
                    if (key==KeyEvent.KEYCODE_BACK && inputs.playing()) inputs.closePlayer();
                    else hideInputs();
                }
                return true;
            }
            if (key==KeyEvent.KEYCODE_DPAD_UP) return true;
            return super.dispatchKeyEvent(e);
        }
        if (progress>0 && key!=KeyEvent.KEYCODE_DPAD_UP) return true;
        if (e.getAction()==KeyEvent.ACTION_DOWN && resumed) {
            if (!expanded && (key==KeyEvent.KEYCODE_DPAD_UP || key==KeyEvent.KEYCODE_DPAD_DOWN)) {
                if (e.getRepeatCount()==0) {
                    if (key==KeyEvent.KEYCODE_DPAD_UP) {
                        if (gear.hasFocus()) showInputs(); else focusGear();
                    } else if (gear.hasFocus()) leaveGear();
                    else enterGrid();
                }
                return true;
            }
            if (expanded && grid.hasFocus() && key==KeyEvent.KEYCODE_DPAD_UP
                    && focusedIndex()<12) {
                homeRow();
                return true;
            }
            if (key==KeyEvent.KEYCODE_MENU) {
                if (expanded) homeRow();
                else settingsMenu();
                return true;
            }
        }
        if (e.getKeyCode() != KeyEvent.KEYCODE_BACK || !DesktopMode.enabled(this))
            return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            backHeld = true;
            exitShown = false;
            clock.removeCallbacks(showExit);
            clock.postDelayed(showExit, 3000);
        } else if (e.getAction() == KeyEvent.ACTION_UP) {
            clock.removeCallbacks(showExit);
            if (backHeld && !exitShown && !e.isCanceled()) onBackPressed();
            backHeld = false;
        }
        return true;
    }

    @Override public void onBackPressed() {
        if (showingInputs) hideInputs();
        else if (gear.hasFocus()) leaveGear();
        else if(expanded) homeRow();
        else if (!HomeBridge.active() && !DesktopMode.isHome(this)) super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        clock.postDelayed(trimVideo,4500);
        clock.postDelayed(startPlugin,900);
        LayoutStore next = LayoutStore.load(this);
        boolean reorder=store!=null && !store.recent.equals(next.recent);
        boolean changed = catalogDirty || apps==null || store == null || store.largeText != next.largeText
                || store.lowResource != next.lowResource || !store.favorites.equals(next.favorites);
        store = next;
        lowResource = store.lowResource;
        if (catalogDirty) {
            catalog=null;
            catalogDirty=false;
        }
        if (changed) {
            aurora.setPlain(lowResource);
            expanded = false;
            bindRows();
            layoutHome();
        } else if (expanded) {
            columns.scrollToPositionWithOffset(0,0);
            showGrid(false, false);
        }
        if (!changed && reorder) reorderTiles();
        clock.removeCallbacks(tick);
        if (!lowResource) {
            aurora.refreshPhoto();
            if (showingInputs) inputs.syncWallpaper(lowResource);
            if (getSharedPreferences("desktop",0).getBoolean("rotate",true))
                clock.postDelayed(rotatePhoto,300_000L);
            tick.run();
        } else {
            clockView.setText(getString(R.string.home_title));
            dateView.setText("");
        }
        grid.post(new Runnable() {
            @Override
            public void run() {
                if (showingInputs) inputs.focusPort(); else focusLastOrFirst();
            }
        });
    }

    @Override
    protected void onPause() {
        clock.removeCallbacks(tick);
        clock.removeCallbacks(rotatePhoto);
        backHeld = false;
        clock.removeCallbacks(showExit);
        resumed = false;
        clock.removeCallbacks(startPlugin);
        clock.removeCallbacks(trimVideo);
        super.onPause();
    }

    private final Runnable startPlugin=()->{ if(this.resumed) ClashPlugin.onHome(this); };
    private boolean resumed, catalogDirty;
    private List<AppEntry> catalog;
    private int generation;
    private boolean loading;
    @Override long retentionMillis() { return 120_000; }
    private final Runnable trimVideo=()->{ if(resumed && hasWindowFocus()) VideoCleanup.trim(this); };

    @Override void releaseArtwork() {
        grid.setAdapter(null);
        grid.getRecycledViewPool().clear();
        apps=null;
        aurora.setPlain(true);
    }

    @Override protected void onStop() {
        if (slide!=null && slide.isRunning()) slide.end();
        if (inputs!=null) inputs.closePlayer();
        super.onStop();
    }

    @Override protected void onDestroy() {
        homePage.removeCallbacks(warmInputs);
        if (slide!=null) slide.cancel();
        generation++;
        packages.stop(this);
        super.onDestroy();
    }

    // Keep only an invalidation flag while paused. Never scan apps in the background.
    private final PackageWatch packages = new PackageWatch(() -> {
        generation++;
        loading=false;
        catalog=null;
        if (!resumed) { catalogDirty=true; return; }
        bindRows();
    });

    private void bindRows() {
        if (catalog!=null) { applyCatalog(); return; }
        if (loading) return;
        loading=true;
        int ticket=++generation;
        android.content.Context context=getApplicationContext();
        android.os.AsyncTask.THREAD_POOL_EXECUTOR.execute(()->{
            List<AppEntry> result=AppCatalog.load(context);
            clock.post(()->{
                if (ticket!=generation || isDestroyed()) return;
                loading=false;
                catalog=result;
                if (!resumed) { apps=null; return; }
                applyCatalog();
                layoutHome();
                grid.post(()->{ if (!gear.hasFocus() && !showingInputs) focusLastOrFirst(); });
            });
        });
    }

    private List<AppEntry> orderedApps() {
        java.util.Map<String,AppEntry> byName=new java.util.LinkedHashMap<>();
        for (AppEntry entry:catalog) byName.put(entry.packageName,entry);
        java.util.Set<String> order=new java.util.LinkedHashSet<>(store.recent);
        order.addAll(store.favorites);
        order.addAll(byName.keySet());
        List<AppEntry> ordered=new ArrayList<>();
        for (String pkg:order) {
            AppEntry entry=byName.get(pkg);
            if (entry!=null && !entry.systemApp) ordered.add(entry);
        }
        return ordered;
    }

    private void reorderTiles() {
        if (catalog==null || apps==null) return;
        List<AppEntry> desired=orderedApps();
        for(int i=0;i<desired.size();i++) {
            if (apps.get(i)==desired.get(i)) continue;
            int old=apps.indexOf(desired.get(i));
            apps.add(i,apps.remove(old));
            grid.getAdapter().notifyItemMoved(old,i);
        }
        columns.scrollToPositionWithOffset(0,0);
    }

    private void applyCatalog() {
        apps=orderedApps();
        grid.setAdapter(new ShelfAdapter(apps));
        columns.scrollToPositionWithOffset(0,0);
    }

    private final class ShelfAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        final List<AppEntry> items;
        ShelfAdapter(List<AppEntry> items) { this.items=items; }
        public int getItemCount() { return items.size()+2; }
        @Override public int getItemViewType(int position) {
            return position<items.size()?0:position-items.size()+1;
        }
        public RecyclerView.ViewHolder onCreateViewHolder(android.view.ViewGroup parent,int type) {
            GlassTile tile=new GlassTile(HomeActivity.this);
            tile.setSimpleMotion(lowResource);
            tile.setEmphasized(true);
            tile.setLarge(store.largeText);
            RecyclerView.LayoutParams lp=new RecyclerView.LayoutParams(-1,-2);

            tile.setLayoutParams(lp);
            return new RecyclerView.ViewHolder(tile){};
        }
        public void onBindViewHolder(RecyclerView.ViewHolder holder,int index) {
            GlassTile tile=(GlassTile)holder.itemView;
            if (index==items.size()) {
                tile.setLabel("PDF 阅读");
                tile.setReader();
                tile.setOnClickListener(v->startActivity(new Intent(HomeActivity.this,ReaderActivity.class)));
                return;
            }
            if (index==items.size()+1) {
                tile.setLabel(getString(R.string.card_all_apps));
                tile.setTool("all");
                tile.setOnClickListener(v->startActivity(new Intent(HomeActivity.this,AppsActivity.class)));
                return;
            }
            AppEntry entry=items.get(index);
            tile.setApp(entry);
            tile.setLabel(entry.label);
            tile.setOnLongClickListener(v->{
                if (!expanded) { openManage(); return true; }
                LayoutStore latest=LayoutStore.load(HomeActivity.this);
                if (latest.pin(entry.packageName)) {
                    latest.save(HomeActivity.this);
                    Toast.makeText(HomeActivity.this,R.string.add_favorite,Toast.LENGTH_SHORT).show();
                } else openManage();
                return true;
            });
            tile.setOnClickListener(v->{
                if (!expanded && holder.getBindingAdapterPosition()>=6) { enterGrid(); return; }
                try { AppCatalog.launch(HomeActivity.this,entry); }
                catch (RuntimeException error) { Toast.makeText(HomeActivity.this,R.string.launch_failed,Toast.LENGTH_SHORT).show(); }
            });
        }
    }

    private void openManage() {
        if (store.simpleMode) {
            Toast.makeText(this, R.string.simple_locked, Toast.LENGTH_LONG).show();
            return;
        }
        startActivity(new Intent(this, ManageActivity.class));
    }

    private void focusLastOrFirst() {
        if (showingInputs) { inputs.focusPort(); return; }
        View first=columns.findViewByPosition(0);
        if (first!=null) first.requestFocus();
        else if (apps!=null && apps.isEmpty()) gear.requestFocus();
    }
}

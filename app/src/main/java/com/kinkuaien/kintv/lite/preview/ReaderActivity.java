package com.kinkuaien.kintv.lite.preview;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfRenderer;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class ReaderActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private PdfRenderer pdf;
    private PaperView image;
    private int px(int n) {
        android.util.DisplayMetrics m=getResources().getDisplayMetrics();
        return Math.round(n*Math.min(m.widthPixels/960f,m.heightPixels/540f));
    }

    private final class PaperView extends View {
        private final Paint paper=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint edge=new Paint(Paint.ANTI_ALIAS_FLAG);
        private RectF[] sheets=new RectF[0];
        PaperView() {
            super(ReaderActivity.this);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(1);
            edge.setColor(0x88ffffff);
        }
        void display(Bitmap bitmap,List<RectF> areas) {
            BitmapShader shader=new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            Matrix matrix=new Matrix();
            float dx=(getWidth()-bitmap.getWidth())/2f,dy=(getHeight()-bitmap.getHeight())/2f;
            matrix.setTranslate(dx,dy);
            shader.setLocalMatrix(matrix);
            paper.setShader(shader);
            sheets=areas.toArray(new RectF[0]);
            for(RectF r:sheets) r.offset(dx,dy);
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas) {
            float radius=px(12);
            for(RectF r:sheets) {
                canvas.drawRoundRect(r,radius,radius,paper);
                canvas.drawRoundRect(r,radius,radius,edge);
            }
        }
    }
    private TextView info;
    private File file;
    private int page,count,mode,x,y,maxX,maxY;
    private boolean busy;
    private final Runnable fade=()->info.animate().alpha(0).setDuration(220).start();

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        File dir=new File(getNoBackupFilesDir(),"books");
        dir.mkdirs();
        File[] files=dir.listFiles(f->f.isFile() && f.getName().toLowerCase(Locale.ROOT).endsWith(".pdf"));
        if(files==null || files.length==0) { fail("暂无 PDF 文件"); return; }
        if(files.length==1) { open(files[0]); return; }
        Arrays.sort(files);
        ListView list=new ListView(this);
        ArrayList<String> names=new ArrayList<>();
        for(File f:files) names.add(f.getName());
        list.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,names));
        list.setOnItemClickListener((v,w,i,id)->open(files[i]));
        setContentView(list);
    }

    private void open(File f) {
        file=f;
        FrameLayout frame=new FrameLayout(this);
        frame.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff354e67,0xff192639,0xff0c1220}));
        image=new PaperView();
        FrameLayout.LayoutParams pages=new FrameLayout.LayoutParams(-1,-1);
        pages.setMargins(px(14),px(12),px(14),px(12));
        frame.addView(image,pages);
        info=new TextView(this);
        info.setTextColor(Color.WHITE);
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xef34485e,0xf2152236});
        glass.setCornerRadius(px(25));
        glass.setStroke(Math.max(1,px(1)),0x55ffffff);
        info.setBackground(glass);
        info.setElevation(px(6));
        info.setPadding(px(20),px(9),px(20),px(9));
        info.setTextSize(0,px(15));
        info.setGravity(Gravity.CENTER);
        info.setText("正在打开…");
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin=px(21);
        frame.addView(info,lp);
        setContentView(frame);
        image.post(()->{if(!isDestroyed()) render();});
    }

    private void fail(String message) {
        Toast.makeText(this,message,Toast.LENGTH_LONG).show();
        finish();
    }

    private Paint white() { Paint p=new Paint(); p.setColor(Color.WHITE); return p; }

    private void render() {
        if(busy || isFinishing()) return;
        busy=true;
        int w=image.getWidth(),h=image.getHeight();
        worker.execute(()->{
            try {
                if(pdf==null) {
                    ParcelFileDescriptor fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
                    try { pdf=new PdfRenderer(fd); }
                    catch(Exception e) { fd.close(); throw e; }
                    count=pdf.getPageCount();
                    page=Math.max(0,Math.min(count-1,getSharedPreferences("reading",0).getInt(file.getName(),0)));
                }
                List<RectF> areas=new ArrayList<>(2);
                Bitmap result;
                if(mode==0) {
                    page-=page%2;
                    result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
                    result.eraseColor(0xff141923);
                    int gap=px(14);
                    for(int side=0;side<2 && page+side<count;side++) {
                        try(PdfRenderer.Page sheet=pdf.openPage(page+side)) {
                            float scale=Math.min((w-gap)*.5f/sheet.getWidth(),(float)h/sheet.getHeight());
                            int pw=Math.round(sheet.getWidth()*scale),ph=Math.round(sheet.getHeight()*scale);
                            int left=page+1==count?(w-pw)/2:side==0?(w-gap)/2-pw:(w+gap)/2;
                            int top=(h-ph)/2;
                            Rect bounds=new Rect(left,top,left+pw,top+ph);
                            areas.add(new RectF(bounds));
                            new Canvas(result).drawRect(bounds,white());
                            sheet.render(result,bounds,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        }
                    }
                    maxX=maxY=x=y=0;
                } else try(PdfRenderer.Page sheet=pdf.openPage(page)) {
                    float fit=Math.min((float)w/sheet.getWidth(),(float)h/sheet.getHeight());
                    float scale=mode==3?fit:mode==1?(float)w/sheet.getWidth():1.6f*w/sheet.getWidth();
                    int pw=Math.round(sheet.getWidth()*scale),ph=Math.round(sheet.getHeight()*scale);
                    maxX=Math.max(0,pw-w); maxY=Math.max(0,ph-h);
                    x=Math.min(maxX,x); y=Math.min(maxY,y);
                    Bitmap bmp=Bitmap.createBitmap(Math.min(w,pw),Math.min(h,ph),Bitmap.Config.ARGB_8888);
                    bmp.eraseColor(Color.WHITE);
                    Matrix m=new Matrix();
                    m.setScale(scale,scale);
                    m.postTranslate(-x,-y);
                    sheet.render(bmp,null,m,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    areas.add(new RectF(0,0,bmp.getWidth(),bmp.getHeight()));
                    result=bmp;
                }
                Bitmap rendered=result;
                runOnUiThread(()->{
                        if(isDestroyed() || isFinishing()) return;
                        image.display(rendered,areas);
                        getSharedPreferences("reading",0).edit().putInt(file.getName(),page).apply();
                        info.setText((page+1)+(mode==0 && page+1<count?"–"+(page+2):"")+" / "+count+"    "+new String[]{"双页","适宽","放大","整页"}[mode]+(mode==2?"    方向键平移    ·    确定切换":mode==1?"    左右翻页    ·    上下滚动    ·    确定缩放":"    左右翻页    ·    确定缩放"));
                        info.animate().cancel();
                        info.setAlpha(1f);
                        info.removeCallbacks(fade);
                        info.postDelayed(fade,3000);
                        busy=false;
                    });
            } catch(Exception e) { runOnUiThread(()->fail("无法读取该 PDF，请检查文件或密码")); }
        });
    }

    @Override public boolean onKeyDown(int key,KeyEvent e) {
        if(image==null || key==KeyEvent.KEYCODE_BACK) return super.onKeyDown(key,e);
        if(busy) return true;
        int step=image.getHeight()*2/3;
        switch(key) {
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                if(e.getRepeatCount()!=0) return true;
                mode=(mode+1)%4; x=y=0; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: y=Math.min(maxY,y+step); break;
            case KeyEvent.KEYCODE_DPAD_UP: y=Math.max(0,y-step); break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if(x<maxX) x=Math.min(maxX,x+image.getWidth()/2);
                else if(page+(mode==0?2:1)<count) { page+=mode==0?2:1; x=y=0; }
                break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if(x>0) x=Math.max(0,x-image.getWidth()/2);
                else if(page>0) { page-=mode==0?2:1; x=y=0; }
                break;
            default:return super.onKeyDown(key,e);
        }
        render();
        return true;
    }

    @Override protected void onDestroy() {
        if(info!=null) info.removeCallbacks(fade);
        worker.execute(()->{if(pdf!=null) pdf.close();});
        worker.shutdown();
        super.onDestroy();
    }
}

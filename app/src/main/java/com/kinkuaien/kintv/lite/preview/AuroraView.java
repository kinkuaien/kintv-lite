package com.kinkuaien.kintv.lite.preview;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;

// Aerial Lite HomeView plate metrics, scaled from a 960 x 540 viewport.
public class AuroraView extends View {
    private final Paint paint=new Paint(3);
    private boolean plain,grid;
    private Bitmap lake;
    private static final int[] photos={R.drawable.lake,R.drawable.mountains,R.drawable.forest};
    private int photo;
    static void advance(Context c) {
        android.content.SharedPreferences prefs=c.getSharedPreferences("desktop",0);
        prefs.edit().putInt("photo",(prefs.getInt("photo",0)+1)%photos.length).apply();
    }

    void refreshPhoto() {
        int next=getContext().getSharedPreferences("desktop",0).getInt("photo",0);
        if (photo==next) return;
        photo=next;
        lake=null;
        frost=null;
        prepare(getWidth(),getHeight());
        invalidate();
    }
    private static Bitmap frost, dimmed;
    static int[] inputColors() {
        if (frost==null) return new int[]{0xff334866,0xff172439,0xff101824};
        return new int[]{tint(24,12,0xff40577a),tint(88,32,0xff233c58),tint(54,60,0xff121c32)};
    }

    private static int tint(int x,int y,int base) {
        int sample=frost.getPixel(x,y);
        return Color.rgb((Color.red(sample)+2*Color.red(base))/3,
                (Color.green(sample)+2*Color.green(base))/3,
                (Color.blue(sample)+2*Color.blue(base))/3);
    }
    private final RectF bounds = new RectF(), dock = new RectF();
    private final Path clip = new Path();
    private LinearGradient shade;

    public AuroraView(Context c, AttributeSet attrs) { super(c,attrs); }
    public void setPlain(boolean value) {
        plain=value;
        if (plain) lake=null;
        prepare(getWidth(),getHeight());
        invalidate();
    }

    void setGrid(boolean value) {
        if (grid == value) return;
        grid=value;
        invalidate();
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
        prepare(w,h);
    }

    private void prepare(int w,int h) {
        if (w==0 || h==0) return;
        float u=Math.min(w/960f,h/540f);
        float scale=Math.max(w/1920f,h/1080f);
        bounds.set((w-1920*scale)/2,(h-1080*scale)/2,(w+1920*scale)/2,(h+1080*scale)/2);
        dock.set(w/2f-450*u,h-166*u,w/2f+450*u,h-40*u);
        clip.reset();
        clip.addRoundRect(dock,26*u,26*u,Path.Direction.CW);
        if (plain) return;
        if (getId()==R.id.aurora && lake==null) {
            BitmapFactory.Options opts=new BitmapFactory.Options();
            opts.inPreferredConfig=Bitmap.Config.RGB_565;
            // Bound wallpaper memory on 2 GiB TVs. Keep high resolution on larger devices.
            android.app.ActivityManager manager=getContext().getSystemService(android.app.ActivityManager.class);
            android.app.ActivityManager.MemoryInfo info=new android.app.ActivityManager.MemoryInfo();
            manager.getMemoryInfo(info);
            boolean limited=manager.isLowRamDevice() || info.totalMem <= (2L << 30);
            opts.inSampleSize=scale<=.5f || (limited && scale<=1f) ? 2 : 1;
            lake=BitmapFactory.decodeResource(getResources(),photos[photo],opts);
            shade=new LinearGradient(0,0,w*.57f,h*.55f,0x9907182c,0x00000000,Shader.TileMode.CLAMP);
        }
        // Only this small, immutable texture is shared between screens.
        if (frost==null) {
            BitmapFactory.Options opts=new BitmapFactory.Options();
            opts.inSampleSize=16;
            Bitmap small=lake!=null ? Bitmap.createScaledBitmap(lake,120,68,true)
                    : BitmapFactory.decodeResource(getResources(),photos[photo],opts);
            for(int width : new int[]{60,32,16,24,36,64,128})
                small=Bitmap.createScaledBitmap(small,width,width*9/16,true);
            frost=small;
            dimmed=small.copy(Bitmap.Config.ARGB_8888,true);
            new Canvas(dimmed).drawColor(0x99080812);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        int w=getWidth(), h=getHeight();
        boolean shelf=getId()==R.id.aurora && !grid;
        float u=Math.min(w/960f,h/540f);
        if (plain) canvas.drawColor(0xff111521);
        else {
            canvas.drawBitmap(shelf?lake:dimmed,null,bounds,paint);
            if(!shelf) return;
            paint.setShader(shade);
            canvas.drawRect(0,0,w,h,paint);
            paint.setShader(null);
        }
        if(!shelf) return;
        canvas.save();
        canvas.clipPath(clip);
        if(!plain) canvas.drawBitmap(frost,null,bounds,paint);
        canvas.drawColor(0x40151b2b);
        canvas.drawColor(0x38ffffff);
        canvas.restore();
        paint.setColor(0x80ffffff);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(u);
        canvas.drawPath(clip,paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
    }
}

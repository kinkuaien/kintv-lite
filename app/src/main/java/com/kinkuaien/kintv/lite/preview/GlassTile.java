package com.kinkuaien.kintv.lite.preview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Matrix;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

// Ported from Aerial Lite HomeView.kt (MIT), see assets/Aerial-LICENSE.txt.
public class GlassTile extends View {
    private static final float FOCUS_SCALE = 1.125f;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF card = new RectF();
    private final Path clip = new Path();
    private String label = "";
    private Drawable icon;
    private boolean emphasized;

    public GlassTile(Context context) {
        this(context, null);
    }

    public GlassTile(Context context, AttributeSet attrs) {
        super(context, attrs);
        setFocusable(true);
        setClickable(true);
        fill.setColor(Color.WHITE);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(dp(2));

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(sp(18));
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
        setContentDescription(this.label);
        invalidate();
    }

    private boolean banner;
    private boolean casting, drive;
    private void fitSquareLogo() {
        if (!(icon instanceof BitmapDrawable) || !(casting || drive)) return;
        Bitmap source=((BitmapDrawable)icon).getBitmap();
        if (source==null || source.isRecycled()) return;
        int w=source.getWidth(), h=source.getHeight();
        if (w<48 || Math.abs(w-h)>2) return;
        // Use the installed square icon's central artwork; extend its side colors.
        int left=Math.round(w*(casting?.12f:.14f));
        int top=Math.round(h*(casting?.065f:.04f));
        int bottom=Math.round(h*(casting?.90f:.728f));
        Bitmap logo=Bitmap.createBitmap(source,left,top,w-2*left,bottom-top);
        if (casting) {
            // Sample the clean sky on the opposite side of the diagonal TV badge.
            Bitmap clean=logo.copy(Bitmap.Config.ARGB_8888,true);
            Canvas c=new Canvas(clean);
            Path corner=new Path();
            float edge=.20f*w;
            corner.moveTo(0,0);
            corner.lineTo(edge,0);
            corner.lineTo(0,edge);
            corner.close();
            c.clipPath(corner);
            c.scale(-1,1,logo.getWidth()/2f,0);
            c.drawBitmap(logo,0,0,null);
            logo=clean;
        }
        BitmapShader shader=new BitmapShader(logo,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
        float scale=card.height()*(casting?.88f:.76f)/logo.getHeight();
        Matrix matrix=new Matrix();
        matrix.setScale(scale,scale);
        matrix.postTranslate((card.width()-logo.getWidth()*scale)/2,
                (card.height()-logo.getHeight()*scale)/2);
        shader.setLocalMatrix(matrix);
        artwork.setShader(shader);
    }
    private final Paint artwork=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    // Clip and sample the banner in one draw call, including during focus scaling.
    private void fitBanner() {
        artwork.setShader(null);
        if (icon==null || card.isEmpty()) return;
        if (!banner) { fitSquareLogo(); return; }
        Bitmap image;
        if (icon instanceof BitmapDrawable) {
            image=((BitmapDrawable)icon).getBitmap();
        } else {
            int width=Math.min(512,Math.round(card.width()*FOCUS_SCALE));
            int height=Math.round(width*9f/16);
            image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            icon.setBounds(0,0,width,height);
            icon.draw(new Canvas(image));
        }
        if (image==null || image.isRecycled()) return;
        BitmapShader shader=new BitmapShader(image,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
        float scale=Math.max(card.width()/image.getWidth(),card.height()/image.getHeight());
        Matrix m=new Matrix();
        m.setScale(scale,scale);
        m.postTranslate((card.width()-image.getWidth()*scale)/2,(card.height()-image.getHeight()*scale)/2);
        shader.setLocalMatrix(m);
        artwork.setShader(shader);
    }

    private final Paint iconPlate=new Paint(Paint.ANTI_ALIAS_FLAG);
    void setApp(AppEntry entry) {
        android.content.pm.PackageManager pm = getContext().getPackageManager();
        icon = null;
        casting="com.hpplay.happyplay.aw".equals(entry.packageName);
        drive="com.quark.yun.tv".equals(entry.packageName);
        iconPlate.setColor(0xff435574);
        banner = false;
        try {
            icon = pm.getActivityBanner(entry.component);
            if (icon == null) icon = pm.getApplicationBanner(entry.packageName);
            banner = icon != null;
            if (!banner) icon = pm.getActivityIcon(entry.component);
        } catch (android.content.pm.PackageManager.NameNotFoundException | android.content.res.Resources.NotFoundException | SecurityException ignored) {
            icon = pm.getDefaultActivityIcon();
        }
        fitBanner();
        invalidate();
    }

    public void setEmphasized(boolean emphasized) {
        this.emphasized = emphasized;
        requestLayout();
    }

    private int top=0xffffffff,bottom=0xffe4e9f2;
    private boolean large, tool, simpleMotion;
    private static final android.view.animation.DecelerateInterpolator EASE =
            new android.view.animation.DecelerateInterpolator(1.6f);
    void setSimpleMotion(boolean value) { simpleMotion=value; }
    void setLarge(boolean value) { large=value; invalidate(); }

    private android.graphics.BitmapShader toolShader;
    private int toolRow;

    private void positionTool(int width) {
        if (width<=0) return;
        android.graphics.Matrix transform=new android.graphics.Matrix();
        float scale=width/320f;
        transform.setScale(scale,scale);
        transform.postTranslate(0,-180*toolRow*scale);
        toolShader.setLocalMatrix(transform);
        fill.setShader(toolShader);
    }

    void setReader() {
        Bitmap b=Bitmap.createBitmap(320,180,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new android.graphics.LinearGradient(0,0,320,180,0xffff694f,0xffb11042,Shader.TileMode.CLAMP));
        c.drawPaint(p);
        p.setShader(null);
        p.setColor(Color.WHITE);
        p.setTextSize(64);
        p.setFakeBoldText(true);
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText("PDF",160,112,p);
        icon=new BitmapDrawable(getResources(),b);
        banner=true;
        fitBanner();
    }

    void setTool(String id) {
        if (tool) return;
        tool = true;
        banner = true;
        if (!simpleMotion && getResources().getDisplayMetrics().widthPixels>2100) {
            icon = new android.graphics.drawable.BitmapDrawable(getResources(), ToolArt.get(id,true));
        } else {
            toolRow=ToolArt.row(id);
            toolShader=ToolArt.shader(getResources());
            positionTool(getWidth());
        }
        invalidate();
    }

    @Override protected void onMeasure(int ws,int hs) {
        int width=resolveSize(dp(147),ws);
        setMeasuredDimension(width,Math.round(width*.81f));
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
        float height=w*9f/16;
        setPivotX(w/2f);
        setPivotY(height/2);
        setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline outline) {
                outline.setRoundRect(0,0,w,Math.round(height),w*.10f);
            }
        });
        card.set(0,0,w,height);
        fitBanner();
        clip.reset();
        clip.addRoundRect(card,w*.10f,w*.10f,Path.Direction.CW);
        if (toolShader!=null) positionTool(w);
        else fill.setShader(new android.graphics.LinearGradient(0,0,w*.25f,height,top,bottom,android.graphics.Shader.TileMode.CLAMP));
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        boolean hot=isFocused()||isSelected();
        float scale=isPressed()?.98f:hot?FOCUS_SCALE:1f;
        if (simpleMotion || !isLaidOut()) {
            setScaleX(scale);
            setScaleY(scale);
            invalidate();
            return;
        }
        animate().translationZ(hot ? dp(10) : 0).scaleX(scale).scaleY(scale).setDuration(160)
                .setInterpolator(EASE).start();
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth();
        boolean hot=isFocused()||isSelected();
        if (artwork.getShader()!=null) canvas.drawRoundRect(card,w*.10f,w*.10f,artwork);
        else if (toolShader!=null) canvas.drawRoundRect(card,w*.10f,w*.10f,fill);
        else if (!banner && !tool) canvas.drawPath(clip,iconPlate);
        else canvas.drawPath(clip,fill);
        if(icon!=null && artwork.getShader()==null) {
            float ratio=icon.getIntrinsicWidth()/(float)Math.max(1,icon.getIntrinsicHeight());
            ratio = ratio > 0 ? ratio : 16f/9;
            float h = banner ? Math.max(card.height(),w/ratio)
                    : Math.min(card.height()*.82f,w*.94f/ratio);
            canvas.save();
            if (banner) canvas.clipPath(clip);
            int x=Math.round((w-h*ratio)/2), y=Math.round((card.height()-h)/2);
            icon.setBounds(x,y,getWidth()-x,Math.round(card.height())-y);
            icon.draw(canvas);
            canvas.restore();
        }
        stroke.setColor(hot?Color.WHITE:0x40ffffff);
        stroke.setStrokeWidth(w*(hot?.007f:.002f));
        if (artwork.getShader()==null) canvas.drawPath(clip,stroke);
        if (hot) {
            textPaint.setTextSize(w*(large?.116f:.101f));
            textPaint.setShadowLayer(w*.025f,0,1,0xcc000000);
            canvas.drawText(fit(label,w*.98f),w/2,card.bottom+w*.155f,textPaint);
        }
    }

    private String fit(String value, float max) {
        String shown = value == null ? "" : value;
        while (shown.length() > 1 && textPaint.measureText(shown) > max) {
            shown = shown.substring(0, shown.length() - 1);
        }
        if (value != null && !shown.equals(value) && shown.length() > 1) {
            shown = shown.substring(0, shown.length() - 1) + "…";
        }
        return shown;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}

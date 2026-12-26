package com.kinkuaien.kintv.lite.preview;

import android.graphics.*;
import android.util.LruCache;

/** Original artwork in a 320 x 180 coordinate space. Rasterize once per tool. */
final class ToolArt {
    private static Bitmap strip;

    static BitmapShader shader(android.content.res.Resources res) {
        if (strip == null) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPreferredConfig = Bitmap.Config.RGB_565;
            strip = BitmapFactory.decodeResource(res, R.drawable.tool_strip, options);
            strip.prepareToDraw();
        }
        return new BitmapShader(strip,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
    }

    static int row(String id) {
        switch (id) {
            case "all": return 0;
            case "inputs": return 1;
            case "market": return 2;
            case "system": return 3;
            default: return 4;
        }
    }

    private static final LruCache<String, Bitmap> cache = new LruCache<>(5);
    static void clearCache() {
        // The render thread may still reference old frames. Never recycle them here.
        strip = null;
        cache.evictAll();
    }

    static Bitmap get(String id, boolean hd) {
        String key=hd ? id+"@2" : id;
        Bitmap bitmap = cache.get(key);
        if (bitmap == null) {
            bitmap = Bitmap.createBitmap(hd?640:320,hd?360:180,Bitmap.Config.RGB_565);
            Canvas c = new Canvas(bitmap);
            if (hd) c.scale(2,2);
            draw(c,id);
            bitmap.prepareToDraw();
            cache.put(key,bitmap);
        }
        return bitmap;
    }

    private static void draw(Canvas c,String id) {
        int top, bottom;
        switch(id) {
            case "all": top=0xff394052; bottom=0xff101521; break;
            case "inputs": top=0xff40baff; bottom=0xff1642da; break;
            case "market": top=0xff60ebff; bottom=0xff0076f7; break;
            case "system": top=0xffedf1f6; bottom=0xff929da9; break;
            default: top=0xff5c6576; bottom=0xff191f2a;
        }
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(130,0,190,180,top,bottom,Shader.TileMode.CLAMP));
        c.drawPaint(p);
        p.setShader(new RadialGradient(58,-42,220,0x55ffffff,0x00ffffff,Shader.TileMode.CLAMP));
        c.drawPaint(p);
        p.setShader(null);
        p.setColor(Color.WHITE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(9);
        p.setShadowLayer(6,0,3,0x34001649);
        c.translate(160,90);
        switch(id) {
            case "all":
                for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++)
                    c.drawRoundRect(i*34-13,j*34-13,i*34+13,j*34+13,7,7,p);
                break;
            case "inputs":
                p.setStyle(Paint.Style.STROKE);
                c.drawRoundRect(-60,-43,60,31,10,10,p);
                c.drawLine(-24,46,24,46,p);
                break;
            case "market":
                p.setStyle(Paint.Style.STROKE);
                c.drawRoundRect(-44,-29,44,49,12,12,p);
                c.drawArc(-20,-53,20,-7,180,180,false,p);
                break;
            case "system":
                gear(c,p);
                break;
            default:
                for(int i=-1;i<=1;i++) {
                    int x=i==0?22:i<0?-24:-10, y=i*36;
                    p.setStyle(Paint.Style.STROKE);
                    c.drawLine(-53,y,x-17,y,p);
                    c.drawLine(x+17,y,53,y,p);
                    c.drawCircle(x,y,11,p);
                }
        }
    }

    private static void gear(Canvas c,Paint p) {
        p.setShadowLayer(6,0,4,0x80303945);
        p.setShader(new LinearGradient(0,-65,0,65,0xff36404c,0xff111622,Shader.TileMode.CLAMP));
        c.drawCircle(0,0,65,p);
        p.clearShadowLayer();
        p.setShader(null);
        p.setColor(0xff707b88);
        for(int i=0;i<36;i++) {
            c.drawRoundRect(-2,-62,2,-54,2,2,p);
            c.rotate(10);
        }
        Path wheel=new Path();
        wheel.addCircle(0,0,43,Path.Direction.CW);
        for(int i=0;i<12;i++) {
            wheel.addRoundRect(-7,-53,7,-37,3,3,Path.Direction.CW);
            Matrix m=new Matrix();
            m.setRotate(30);
            wheel.transform(m);
        }
        wheel.addCircle(0,0,28,Path.Direction.CCW);
        p.setColor(Color.WHITE);
        p.setShader(new SweepGradient(0,0,new int[]{0xffa3adb8,0xffffffff,0xff7d8795,0xffe9eef4,0xffffffff,0xffa3adb8},null));
        c.drawPath(wheel,p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4);
        c.drawCircle(0,0,65,p);
        p.setStrokeWidth(8);
        c.drawCircle(0,0,17,p);
    }
}

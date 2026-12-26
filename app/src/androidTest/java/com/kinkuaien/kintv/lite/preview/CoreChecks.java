package com.kinkuaien.kintv.lite.preview;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import java.util.*;

public class CoreChecks extends Instrumentation {
    private int count;
    private void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        count++;
    }
    private boolean export, measure;
    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        export = args != null && "art".equals(args.getString("make"));
        measure = args != null && "grid".equals(args.getString("measure"));
        start();
    }
    @Override public void onStart() {
        Bundle result=new Bundle();
        // Never edit the target app's preferences.
        Context c=getContext();
        SharedPreferences prefs=c.getSharedPreferences("kintv_lite_layout",0);
        try {
            if (export) {
                android.graphics.Bitmap sheet = android.graphics.Bitmap.createBitmap(320,900,android.graphics.Bitmap.Config.RGB_565);
                android.graphics.Canvas canvas = new android.graphics.Canvas(sheet);
                int y=0;
                for (String id : new String[]{"all","inputs","market","system","desktop"}) {
                    canvas.drawBitmap(ToolArt.get(id,false),0,y,null);
                    y+=180;
                }
                try (java.io.FileOutputStream out=getTargetContext().openFileOutput("tool_strip.png",0)) {
                    if (!sheet.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out)) throw new java.io.IOException();
                }
                result.putString("stream","Artwork exported");
                finish(Activity.RESULT_OK,result);
                return;
            }
            if (measure) {
                result.putString("stream", GridProbe.run(this));
                finish(Activity.RESULT_OK,result);
                return;
            }
            check(!c.getPackageName().equals(getTargetContext().getPackageName()),"separate test storage");
            prefs.edit().clear().commit();
            LayoutStore s=LayoutStore.load(c);
            check(s.favorites.isEmpty(),"empty");
            check(s.pin("one") && !s.pin("one"),"duplicate");
            s.save(c);
            s.simpleMode=true;
            check(!s.pin("two"),"lock");
            s.simpleMode=false;
            for (String item : new String[]{"two","three","four","five"}) check(s.pin(item),item);
            check(!s.pin("six") && s.favorites.get(4).equals("one"),"no eviction");
            s.save(c);
            check(LayoutStore.load(c).favorites.equals(s.favorites),"order");
            for (String bad : new String[]{"bad","{\"version\":1}","{\"version\":9}"}) {
                prefs.edit().putString("layout",bad).commit();
                check(LayoutStore.load(c).favorites.equals(Collections.singletonList("one")),"backup "+bad);
            }
            prefs.edit().putInt("layout",1).commit();
            check(LayoutStore.load(c).favorites.size()==1,"wrong preference type");
            prefs.edit().putString("layout","{\"version\":1,\"favorites\":[null,1,\" \",\"a\",\"a\",\"b\",\"c\",\"d\",\"e\",\"f\"]}").commit();
            check(LayoutStore.load(c).favorites.equals(Arrays.asList("a","b","c","d","e")),"normalize");
            Context target=getTargetContext();
            Map<String,AppEntry> apps=AppCatalog.index(target);
            check(!apps.containsKey(target.getPackageName()),"self hidden");
            check(new HashSet<>(apps.keySet()).size()==AppCatalog.load(target).size(),"distinct packages");
            result.putString("stream","PASS "+count+" checks, visible packages: "+apps.size()+"\n");
            finish(Activity.RESULT_OK,result);
        } catch (Throwable t) {
            result.putString("stream","FAIL "+t);
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}

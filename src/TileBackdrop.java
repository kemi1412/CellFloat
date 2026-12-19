package cn.cellfloat.monitor;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.util.LruCache;
import android.view.View;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;

/** Private imported images only. The UI thread never decodes or blurs a bitmap. */
final class TileBackdrop {
    static String key(String name,int id){return id<0?name:name+id;}
    static int value(SharedPreferences p,String name,int id,int fallback){
        return p.getInt(key(name,id),p.getInt(name,fallback));
    }
    static boolean glass(SharedPreferences p,int id){
        return p.getBoolean(key("frosted",id),p.getBoolean("frosted",false));
    }
    static String path(SharedPreferences p,int id){
        return p.getString(key("image",id),p.getString("image",""));
    }
    static boolean enabled(SharedPreferences p,int id){
        return p.getBoolean(key("usePhoto",id),id>=0&&p.contains("image"+id)||p.getBoolean("usePhoto",true));
    }
    static int opacity(SharedPreferences p,int id){
        return Math.max(0,Math.min(100,value(p,"surfaceOpacity",id,100)));
    }
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static final Executor worker=Executors.newSingleThreadExecutor();
    private static final LruCache<String,Photo> pictures=new LruCache<>(24);
    private static final Map<String,Set<View>> waiting=new HashMap<>();
    static final class Photo {
        final Bitmap bitmap;
        final BitmapShader unit;
        Photo(Bitmap b){bitmap=b;unit=shader(100,100);}
        BitmapShader shader(int width,int height){
            if(bitmap==null)return null;
            BitmapShader image=new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            float scale=Math.max((float)width/bitmap.getWidth(),(float)height/bitmap.getHeight());
            Matrix m=new Matrix();m.setScale(scale,scale);
            m.postTranslate((width-scale*bitmap.getWidth())/2,(height-scale*bitmap.getHeight())/2);
            image.setLocalMatrix(m);return image;
        }
    }
    static BitmapShader photo(View owner,SharedPreferences p,int id,int w,int h){
        String path=path(p,id);
        if(path.isEmpty()||!enabled(p,id)||!Ink.flag(p,"fill",id)||opacity(p,id)==0)return null;
        boolean frost=glass(p,id);String key=(frost?"blur:":"raw:")+path;
        Photo found=pictures.get(key);
        if(found!=null)return w==100&&h==100?found.unit:found.shader(w,h);
        Set<View> pending=waiting.get(key);
        if(pending!=null){pending.add(owner);return null;}
        Set<View> views=Collections.newSetFromMap(new WeakHashMap<View,Boolean>());
        views.add(owner);waiting.put(key,views);
        Context app=owner.getContext().getApplicationContext();
        worker.execute(()->{
            Photo result;
            try{result=new Photo(decode(app,path,frost));}
            catch(Exception|OutOfMemoryError ex){result=new Photo(null);}
            Photo ready=result;
            ui.post(()->{
                pictures.put(key,ready);
                for(View view:waiting.remove(key)){
                    view.invalidate();
                    if(view instanceof PlacementPreview&&view.getContext() instanceof Main){
                        OverlayPreview preview=((Main)view.getContext()).overlaySample;
                        if(preview!=null)preview.invalidate();
                    }
                }
            });
        });
        return null;
    }
    static Bitmap decode(Context app,String path,boolean frost)throws Exception{
        File f=new File(path).getCanonicalFile();
        if(!new File(app.getFilesDir(),"bubbles").getCanonicalFile().equals(f.getParentFile())||
           !f.isFile()||f.length()>16L*1024*1024)return null;
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
        BitmapFactory.decodeFile(f.getPath(),o);
        if(o.outWidth<=0||o.outHeight<=0||(long)o.outWidth*o.outHeight>100000000)return null;
        o.inSampleSize=1;
        while(Math.max(o.outWidth,o.outHeight)>o.inSampleSize*(frost?128:384))o.inSampleSize*=2;
        o.inJustDecodeBounds=false;o.inPreferredConfig=Bitmap.Config.ARGB_8888;o.inMutable=frost;
        Bitmap b=BitmapFactory.decodeFile(f.getPath(),o);
        if(frost&&b!=null){
            int w=b.getWidth(),h=b.getHeight();
            int[] pixels=new int[w*h];b.getPixels(pixels,0,w,0,0,w,h);
            FrostBlur.apply(pixels,w,h);
            b.setPixels(pixels,0,w,0,0,w,h);
        }
        return b;
    }
}

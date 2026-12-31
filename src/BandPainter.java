package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import android.graphics.*;
import android.os.SystemClock;

/** Bilinear upsampling of a smooth light field keeps work independent of display DPI. */
final class BandPainter {
    final Paint pen=new Paint(Paint.FILTER_BITMAP_FLAG);
    final Rect dest=new Rect();
    LightBand band;
    RimRibbon ribbon;
    Bitmap layer;
    Bitmap bitmap;
    boolean moving;
    long previous;
    final ScenePainter art=new ScenePainter();
    final RideSequence sequence=new RideSequence();
    final CockpitLights lights=new CockpitLights(art);
    boolean demo;
    float time,pulse,drive;
    static int mode(SharedPreferences prefs){
        return prefs.getInt("rim.style",0)==0?0:prefs.getInt("rim.motion",2);
    }
    void sample(Canvas canvas,int w,int h,SharedPreferences prefs,int accent,int id){
        time=1.65f;pulse=.23f;
        paint(canvas,w,h,prefs,accent,36.8f,id,true);
    }
    void draw(Canvas canvas,int w,int h,SharedPreferences prefs,int accent,float speed){
        paint(canvas,w,h,prefs,accent,speed,mode(prefs),false);
    }
    private void paint(Canvas canvas,int w,int h,SharedPreferences prefs,int accent,float speed,int mode,boolean thumb){
        int style=prefs.getInt("rim.style",0);
        if(style==0)style=prefs.getInt("rim.palette",8);
        if(Cabin.mode(prefs)!=0&&prefs.getInt("cabin.follow",1)==1)style=12;
        int level=prefs.getInt("rim.level",LightBand.LEVEL);
        moving=false;
        if(thumb)level=100;
        if(w<1||h<1||mode==0||level<=0)return;
        int flow=prefs.getInt("rim.flow",LightBand.FLOW),beat=prefs.getInt("rim.beat",LightBand.BEAT);
        long now=SystemClock.uptimeMillis();
        float dt=thumb?0:Math.min(80,now-previous)*.001f;previous=now;
        moving=flow!=0||beat!=0;
        int range=prefs.getInt("dialRange",120),size=thumb?72:prefs.getInt("rim.width",LightBand.WIDTH);
        if(mode!=MotionArt.WASH){
            float target=Float.isFinite(speed)?Math.max(0,Math.min(1,speed/Math.max(1,mode>MotionArt.WASH?range:range*.65f))):0;
            drive+=(target-drive)*Math.min(1,dt*4);
            time+=dt*flow*.01f*(.64f+drive*1.17f);
            pulse+=dt*beat*.01f*(.3f+drive*.44f);
            art.canvas=canvas;
            if(mode>MotionArt.WASH){
                if(thumb){sequence.stage=RideSequence.RUN;drive=.72f;}
                else if(!demo)sequence.live(android.os.SystemClock.elapsedRealtime());
                float fill=drive;
                if(mode>=RimRibbon.FIRST){
                    float ratio=Math.min(1f,Math.min(256f/Math.min(w,h),576f/Math.max(w,h)));
                    int x=Math.max(1,Math.round(w*ratio)),y=Math.max(1,Math.round(h*ratio));
                    if(ribbon==null||ribbon.w!=x||ribbon.h!=y){
                        ribbon=new RimRibbon(x,y);
                        layer=Bitmap.createBitmap(x,y,Bitmap.Config.ARGB_8888);
                    }
                    ribbon.render(mode,style,accent,size,level,time,pulse,drive,sequence);
                    layer.setPixels(ribbon.pixels,0,x,0,0,x,y);
                    dest.set(0,0,w,h);canvas.drawBitmap(layer,null,dest,pen);
                }else lights.draw(mode,style,accent,size,level,time,pulse,drive,fill,w,h,sequence);
                moving|=sequence.event()||demo||Math.abs(target-drive)>.002f;
            }else art.draw(mode,style,accent,size,level,time,pulse,drive,w,h);
            art.canvas=null;
            return;
        }
        float scale=Math.min(1f,Math.min(192f/Math.min(w,h),480f/Math.max(w,h)));
        int cols=Math.max(1,Math.round(scale*w)),rows=Math.max(1,Math.round(scale*h));
        if(band==null||cols!=band.w||rows!=band.h){
            band=new LightBand(cols,rows);bitmap=Bitmap.createBitmap(cols,rows,Bitmap.Config.ARGB_8888);
        }
        band.render(style,accent,level,size,flow,beat,speed,range,dt);
        bitmap.setPixels(band.pixels,0,cols,0,0,cols,rows);
        dest.set(0,0,w,h);canvas.drawBitmap(bitmap,null,dest,pen);
        moving=flow!=0||beat!=0;
    }
}

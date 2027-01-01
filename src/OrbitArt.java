package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.View;
import android.util.LruCache;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

/** Independent of telemetry: no decorative object can become a reading or a sensor. */
final class OrbitArt {
    static final int[] hues={0xff7ff8e0,0xff84c9ff,0xffcfb3ff,0xffffb9cb,0xffffca85};
    static final int[] art={0,R.drawable.kitten,R.drawable.pal0,R.drawable.pal10,R.drawable.moon_hills,R.drawable.sakura,R.drawable.coast,0};
    static final int PHOTO=7,STAR=8;
    static final LruCache<Integer,Bitmap> cache=new LruCache<>(6);
    static int clamp(int n,int a,int b){return max(a,min(b,n));}
    static String group(SharedPreferences p){return "group."+p.getInt("activeGroup",0)+".";}
    static int option(SharedPreferences p,String key,int value,int lo,int hi){return clamp(p.getInt(group(p)+key,value),lo,hi);}
    static boolean modern(SharedPreferences p){return p.getBoolean(group(p)+"orbitGlass",true);}
    static int count(SharedPreferences p){return option(p,"orbitCount",2,0,4);}
    static int emphasis(SharedPreferences p){return option(p,"orbitLead",146,100,170);}
    static int diameter(SharedPreferences p){return option(p,"orbitSize",79,25,95);}
    static int phase(SharedPreferences p){return option(p,"orbitPhase",0,0,359);}
    static int opacity(SharedPreferences p){return option(p,"orbitAlpha",78,12,85);}
    static int kind(SharedPreferences p,int j){return option(p,"orbitArt"+j,j==0?STAR:j==2?4:0,0,STAR);}
    static int hue(SharedPreferences p,int j){return hues[option(p,"orbitHue"+j,j%5,0,4)];}
    static String[] names(){return new String[]{t("琉璃色球","Glass"),t("薄荷猫","Mint cat"),t("橘狐","Fox"),t("小企鹅","Penguin"),t("月岭","Moon"),t("樱花","Sakura"),t("海岸","Coast"),t("自选照片","Photo"),t("星遥 · Q 版骑手","Aster · Rider")};}
    private static final Path fringe=Ink.paths(new String[]{"M15 54 Q11 15 50 14 Q88 13 87 57 Q71 52 64 32 Q61 44 48 50 L50 38 Q41 53 29 53 L35 41 Q25 52 15 54 Z"})[0];
    private static void rider(Canvas c,Paint p,int hue){
        p.setColor(0xff142541);c.drawRoundRect(25,77,75,105,16,16,p);
        p.setColor(0xff223969);c.drawOval(10,12,90,92,p);
        p.setColor(0xffffe6d7);c.drawOval(18,28,82,85,p);
        p.setColor(0xff344f91);c.drawPath(fringe,p);
        p.setColor(0xffa6e8ff);c.drawOval(27,23,41,27,p);c.drawOval(44,21,50,25,p);
        for(int i=-1;i<=1;i+=2){
            float x=50+i*14;
            p.setColor(0xff142342);c.drawOval(x-5,53,x+5,67,p);
            p.setColor(0xff3f8bd1);c.drawOval(x-4,60,x+4,66,p);
            p.setColor(Color.WHITE);c.drawCircle(x-1.6f,56.5f,2.1f,p);
            p.setColor(0x99ff8b98);c.drawOval(50+i*21-5,66,50+i*21+5,70,p);
            p.setColor(hue);c.drawRoundRect(50+i*35-4,50,50+i*35+4,70,4,4,p);
        }
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(0xff8e4358);c.drawArc(45,67,55,74,20,140,false,p);
        p.setStyle(Paint.Style.FILL);p.setColor(hue);c.drawRoundRect(31,82,69,89,4,4,p);
        p.setColor(0xffffe895);c.save();c.rotate(45,74,34);c.drawRect(68,28,80,40,p);c.restore();
    }
    static void draw(View owner,Canvas c,Paint p,SharedPreferences prefs,int j,int kind,int hue){
        int layer=c.saveLayerAlpha(0,0,100,100,opacity(prefs)*255/100);
        p.reset();p.setAntiAlias(true);p.setFilterBitmap(true);
        p.setShader(new RadialGradient(30,21,80,new int[]{Color.WHITE,hue,0xff15294c},new float[]{0,.30f,1},Shader.TileMode.CLAMP));
        c.drawCircle(50,50,47,p);p.setShader(null);
        if(kind!=0){
            c.save();c.clipPath(TileShape.paths[1]);
            if(kind==STAR)rider(c,p,hue);
            else if(kind==PHOTO){
                if(prefs.contains("image"+(11+j))){
                    BitmapShader shader=TileBackdrop.photo(owner,prefs,11+j,100,100);
                    if(shader!=null){p.setShader(shader);c.drawCircle(50,50,47,p);p.setShader(null);}
                }
            }else{
                int res=art[kind];Bitmap bmp=cache.get(res);
                if(bmp==null){BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=kind<4?1:2;
                    bmp=BitmapFactory.decodeResource(owner.getResources(),res,o);if(bmp!=null)cache.put(res,bmp);}
                if(bmp!=null){
                    float scale=(kind<4?78f:100f)/min(bmp.getWidth(),bmp.getHeight());
                    float hw=bmp.getWidth()*scale/2,hh=bmp.getHeight()*scale/2;
                    c.drawBitmap(bmp,null,new RectF(50-hw,50-hh,50+hw,50+hh),p);
                }
            }
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(0x8fffffff);c.drawCircle(50,50,46,p);
        p.setColor(0xeeffffff);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(3);c.drawArc(9,9,91,91,206,40,false,p);
        c.restoreToCount(layer);p.reset();p.setAntiAlias(true);
    }
    static void metric(View owner,Canvas c,Paint p,SharedPreferences pref,int id,String value,boolean lead){
        int n=FloatSkin.theme(pref,id),shape=TileShape.get(pref,id);
        boolean night=pref.getBoolean(group(pref)+"orbitNight",true)&&!pref.contains("skin"+id);
        if(night)n=0;
        int accent=n>=4?FloatSkin.accent[n]:lead?hue(pref,0):hues[id==8||id==9||id==10?2:id==2||id==6||id==4?0:1];
        int bg=TileBackdrop.value(pref,"bg",id,0);
        boolean light=bg!=0?FloatSkin.light(bg):FloatSkin.pale(n);
        boolean fill=Ink.flag(pref,"fill",id),rim=Ink.flag(pref,"rim",id);
        int opacity=TileBackdrop.opacity(pref,id);
        if(!pref.contains("surfaceOpacity"+id)&&!pref.contains("surfaceOpacity"))opacity=lead?91:81;
        BitmapShader photo=TileBackdrop.photo(owner,pref,id,100,100);
        int ink=TileBackdrop.value(pref,"fg",id,light&&fill&&opacity>=50&&photo==null?0xff102641:0xfff5fbff);
        if(light&&fill&&photo==null&&n<4)accent=0xff075b83;
        if(pref.contains("fg")||pref.contains("fg"+id)||!fill||opacity<50||photo!=null)accent=ink;
        Path outline=TileShape.paths[shape==0?1:shape];
        p.reset();p.setAntiAlias(true);
        if(fill&&opacity>0){
            int alpha=opacity*255/100;
            if(TileBackdrop.glass(pref,id))alpha=alpha*82/100;
            int layer=c.saveLayerAlpha(0,0,100,100,alpha);
            if(bg!=0)p.setColor(bg);
            else p.setShader(new LinearGradient(15,0,80,100,n==0?(lead?0xff167280:0xff1c4266):FloatSkin.top[n],FloatSkin.bottom[n],Shader.TileMode.CLAMP));
            c.drawPath(outline,p);p.setShader(null);
            if(bg==0&&photo==null)OrbThemes.paint(c,p,n,outline);
            if(photo!=null){p.setFilterBitmap(true);p.setShader(photo);c.drawPath(outline,p);p.setShader(null);p.setColor(0xa8091626);c.drawPath(outline,p);}
            p.setColor(Color.WHITE);p.setShader(new LinearGradient(12,0,70,84,0x47ffffff,0x00ffffff,Shader.TileMode.CLAMP));c.drawPath(outline,p);p.setShader(null);
            c.restoreToCount(layer);
        }
        if(rim){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(lead?1.65f:1.15f);
            p.setShader(new LinearGradient(10,0,80,100,0xdde9fcff,FloatSkin.alpha(accent,lead?208:100),Shader.TileMode.CLAMP));c.drawPath(outline,p);p.setShader(null);
            if(lead&&shape<=1){p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(accent);c.drawArc(6,6,94,94,148,64,false,p);c.drawArc(6,6,94,94,-32,64,false,p);}
        }
        p.setTextAlign(Paint.Align.CENTER);if(!fill||opacity<68||photo!=null)p.setShadowLayer(3,0,1,0xcc091524);
        String label=Caption.name(pref,id),unit=Caption.unit(pref,id);
        if(!Lang.en&&pref.getString("alias"+id,"").isEmpty()&&pref.getString("emoji"+id,"").isEmpty()&&!label.isEmpty())label=SHORT[id];
        float font=clamp(pref.getInt("font"+id,16),10,28)/16f;
        float cy=51+(label.isEmpty()?-11:0)+(unit.isEmpty()?10:0);
        FloatSkin.type(c,p,label,50,TileShape.labelY(shape),TileShape.captionWidth(shape),15*min(1.15f,font),FloatSkin.alpha(ink,223),FloatSkin.medium);
        float valueSize=(lead?37:34)*min(1.32f,font);
        if(!label.isEmpty()||!unit.isEmpty())valueSize=min(valueSize,shape>=6?32:38);
        FloatSkin.type(c,p,value,50,cy,shape==12?71:lead?73:83,valueSize,Cluster.valid(value)?ink:FloatSkin.alpha(ink,160),FloatSkin.compact);
        FloatSkin.type(c,p,unit,50,TileShape.unitY(shape),TileShape.unitWidth(shape),15*min(1.15f,font),accent,FloatSkin.medium);
        p.clearShadowLayer();
    }
    static final String[] SHORT={"电压","电流","电量","压差","余量","功率","续航","里程效率","GPS 速度","里程","时长"};
}

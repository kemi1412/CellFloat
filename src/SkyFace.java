package cn.cellfloat.monitor;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

/** Luna · Blue Skies. Original artwork stays unmodified in drawable-nodpi. */
final class SkyFace {
    static final int WHITE=0xfff8fdff, ICE=0xffc4eeff, GOLD=0xffffd24c;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    static final int[] art={R.drawable.moon_hills,R.drawable.coast,R.drawable.aurora,R.drawable.mist,R.drawable.sakura,R.drawable.dunes,R.drawable.metro};
    static final int[] accents={GOLD,0xffffd493,0xff83ffdf,0xffaaffcf,0xffffc3df,0xffffd18f,0xff85edff};
    static final int[] shades={0xff062751,0xff492437,0xff123056,0xff123e3b,0xff532e50,0xff402343,0xff201d50};
    static String[] names(){
        return Lang.en?new String[]{"Luna · Blue Skies","Sunset Coast","Polar Lights","Jade Peaks","Cherry Lake","Starlit Dunes","Neon Rain"}:
            new String[]{"月岭 · 晴空之旅","落日海岸","极光雪峰","青山云海","樱花湖畔","星夜沙丘","雨夜都市"};
    }
    static int scene(android.content.SharedPreferences p){
        int id=p.getInt("scenery",0);
        return id>=0&&id<art.length?id:0;
    }
    static void select(android.content.SharedPreferences p,int index){
        p.edit().putInt("scenery",index).putBoolean("skyCustom",false).apply();
        Dashboard.saveTheme(p,SkyLayout.ID);
    }
    int loaded=-1;
    Bitmap image;
    Bitmap picture(Context c,int index){
        if(loaded!=index){image=null;loaded=index;}
        if(image==null){
            try{image=BitmapFactory.decodeResource(c.getResources(),art[index]);}
            catch(OutOfMemoryError ignored){}
        }
        return image;
    }
    boolean portrait;
    private void gauge(Canvas c,float x,float y,float r,int color){
        c.save();c.translate(x,y);
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(r*.14f);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawArc(-r,-r,r,r,145,250,false,p);
        c.drawLine(0,0,r*.46f,-r*.51f,p);
        p.setStyle(Paint.Style.FILL);c.drawCircle(0,0,r*.16f,p);
        p.setStrokeCap(Paint.Cap.BUTT);c.restore();
    }
    void draw(Canvas c,int rank,int id,String title,String value,String unit,float w,float h,int ink){
        float d=min(w,h),mid=w*.5f;
        p.setTextAlign(Paint.Align.CENTER);
        if(rank==0){
            if(w>h*1.76f){
                if(id==8)gauge(c,w*.21f,h*.37f,d*.119f,ink);
                FloatSkin.type(c,p,title,w*.21f,h*(id==8?.66f:.5f),w*.36f,h*.144f,ICE,FloatSkin.medium);
                FloatSkin.type(c,p,value,w*.675f,h*.445f,w*.56f,h*(portrait?.54f:.614f),WHITE,FloatSkin.compact);
                FloatSkin.type(c,p,unit,w*.675f,h*.818f,w*.42f,h*.137f,ink,FloatSkin.bold);
            }else{
                if(id==8)gauge(c,mid,h*.13f,d*.078f,ink);
                FloatSkin.type(c,p,title,mid,h*.27f,w*.84f,d*.111f,ICE,FloatSkin.medium);
                FloatSkin.type(c,p,value,mid,h*.541f,w*.89f,min(h*.51f,w*.51f),WHITE,FloatSkin.compact);
                FloatSkin.type(c,p,unit,mid,h*.844f,w*.70f,d*.124f,ink,FloatSkin.bold);
            }
        }else{
            boolean info=rank==2;
            int accent=info?ICE:ink;
            if(w>h*2.6f){
                FloatSkin.type(c,p,title,w*.247f,h*.5f,w*.415f,h*.235f,ICE,FloatSkin.medium);
                FloatSkin.type(c,p,value+(unit.isEmpty()?"":" "+unit),w*.721f,h*.5f,w*.46f,h*.41f,accent,FloatSkin.compact);
            }else{
                FloatSkin.type(c,p,title,mid,h*.245f,w*.86f,min(h*(portrait?.166f:.206f),w*.122f),ICE,FloatSkin.medium);
                float fs=min(h*(info?.328f:portrait?.352f:.435f),w*.325f),us=min(h*(portrait?.15f:.195f),w*.131f);
                p.setTypeface(FloatSkin.compact);p.setTextSize(fs);float a=p.measureText(value);
                p.setTypeface(FloatSkin.medium);p.setTextSize(us);float b=p.measureText(unit);
                float gap=b==0?0:d*.038f,f=min(1,w*.88f/max(1,a+b+gap));
                float cy=h*(title.isEmpty()?.5f:.636f);
                FloatSkin.type(c,p,value,mid-(gap+b)*f*.5f,cy,w,fs*f,info?accent:WHITE,FloatSkin.compact);
                FloatSkin.type(c,p,unit,mid+(gap+a)*f*.5f,cy+fs*f*.179f,w,us*f,accent,FloatSkin.medium);
            }
        }
        if(id==2&&Cluster.valid(value)){
            try{
                float soc=max(0,min(100,Float.parseFloat(value)));
                float left=w*.17f,right=w*.83f;
                p.setColor(0x44bbecff);c.drawRoundRect(left,h*.913f,right,h*.942f,d*.025f,d*.025f,p);
                p.setColor(ink);c.drawRoundRect(left,h*.913f,left+(right-left)*soc/100,h*.942f,d*.025f,d*.025f,p);
            }catch(NumberFormatException ignored){}
        }
    }
    static final class Banner extends View {
        final Paint brush=new Paint(3);
        final Bitmap bitmap;
        final Path clip=new Path();
        final int scene;
        final String name;
        Banner(Main a,int index){
            super(a);scene=index;name=names()[index];
            BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=4;
            bitmap=BitmapFactory.decodeResource(a.getResources(),art[index],o);
            setContentDescription(name);setFocusable(true);Motion.press(this);
        }
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),rad=h*.15f;
            c.save();clip.reset();clip.addRoundRect(1,1,w-1,h-1,rad,rad,Path.Direction.CW);c.clipPath(clip);
            c.drawColor(shades[scene]);
            brush.setStyle(Paint.Style.FILL);
            if(bitmap!=null)c.drawBitmap(bitmap,null,new RectF(0,0,w,h),brush);
            brush.setShader(new LinearGradient(0,h*.55f,0,h,0x00000000,0xea061222,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,brush);brush.setShader(null);
            brush.setTextAlign(Paint.Align.LEFT);
            FloatSkin.type(c,brush,name,w*.065f,h*.845f,w*.86f,h*.15f,WHITE,FloatSkin.bold);
            if(isSelected()){
                brush.setColor(accents[scene]);brush.setStrokeWidth(h*.046f);brush.setStyle(Paint.Style.STROKE);
                c.drawRoundRect(1,1,w-1,h-1,rad,rad,brush);brush.setStyle(Paint.Style.FILL);
                c.drawCircle(w-h*.16f,h*.16f,h*.07f,brush);
            }
            c.restore();
        }
    }
}

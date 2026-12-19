package cn.cellfloat.monitor;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

/** Dora · Blue Skies. Original artwork stays unmodified in drawable-nodpi. */
final class SkyFace {
    static final int WHITE=0xfff8fdff, ICE=0xffc4eeff, GOLD=0xffffd24c;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    Bitmap image;
    Bitmap picture(Context c){
        if(image==null){
            try{image=BitmapFactory.decodeResource(c.getResources(),R.drawable.dora_summer);}
            catch(OutOfMemoryError ignored){}
        }
        return image;
    }
    static void bell(Canvas c,Paint p,float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size/40,size/40);
        p.setStyle(Paint.Style.FILL);p.setColor(0xffff5363);c.drawRoundRect(-46,-11,46,-2,5,5,p);
        p.setColor(0xff1b3e63);c.drawCircle(0,1,20,p);
        p.setColor(GOLD);c.drawCircle(0,1,17.5f,p);
        p.setColor(0xffffef92);c.drawCircle(-6,-7,4,p);
        p.setColor(0xff704018);c.drawRoundRect(-18,-3,18,0,2,2,p);
        c.drawCircle(0,7,4,p);c.drawRect(-1.5f,7,1.5f,18,p);c.restore();
    }
    void draw(Canvas c,int rank,int id,String title,String value,String unit,float w,float h,int ink){
        float d=min(w,h),mid=w*.5f;
        p.setTextAlign(Paint.Align.CENTER);
        if(rank==0){
            if(w>h*1.76f){
                bell(c,p,w*.212f,h*.35f,d*.205f);
                FloatSkin.type(c,p,title,w*.21f,h*.64f,w*.36f,h*.145f,ICE,FloatSkin.medium);
                FloatSkin.type(c,p,value,w*.675f,h*.445f,w*.56f,h*.614f,WHITE,FloatSkin.compact);
                FloatSkin.type(c,p,unit,w*.675f,h*.818f,w*.42f,h*.137f,ink,FloatSkin.bold);
            }else{
                bell(c,p,mid,h*.121f,d*.148f);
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
                FloatSkin.type(c,p,title,mid,h*.245f,w*.86f,min(h*.206f,w*.122f),ICE,FloatSkin.medium);
                float fs=min(h*(info?.355f:.435f),w*.325f),us=min(h*.195f,w*.131f);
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
        Banner(Main a){
            super(a);BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=2;
            bitmap=BitmapFactory.decodeResource(a.getResources(),R.drawable.dora_summer,o);
            setContentDescription(Dashboard.themeNames()[SkyLayout.ID]);setFocusable(true);Motion.press(this);
        }
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),rad=h*.18f;
            c.save();clip.reset();clip.addRoundRect(1,1,w-1,h-1,rad,rad,Path.Direction.CW);c.clipPath(clip);
            c.drawColor(0xff053264);
            if(bitmap!=null){
                float f=max(w*.77f/bitmap.getWidth(),h/bitmap.getHeight()),bw=f*bitmap.getWidth(),bh=f*bitmap.getHeight();
                c.drawBitmap(bitmap,null,new RectF(w-bw,(h-bh)*.34f,w,(h-bh)*.34f+bh),brush);
            }
            brush.setShader(new LinearGradient(0,0,w*.66f,0,0xff072c53,0x0005346a,Shader.TileMode.CLAMP));
            brush.setStyle(Paint.Style.FILL);c.drawRect(0,0,w,h,brush);brush.setShader(null);
            brush.setTextAlign(Paint.Align.LEFT);bell(c,brush,w*.154f,h*.26f,h*.19f);
            FloatSkin.type(c,brush,t("哆啦","Dora"),w*.065f,h*.54f,w*.36f,h*.272f,WHITE,FloatSkin.bold);
            FloatSkin.type(c,brush,t("晴空之旅","Blue Skies"),w*.065f,h*.792f,w*.39f,h*.15f,ICE,FloatSkin.medium);
            if(isSelected()){
                brush.setColor(GOLD);brush.setStrokeWidth(h*.047f);brush.setStyle(Paint.Style.STROKE);
                c.drawRoundRect(1,1,w-1,h-1,rad,rad,brush);brush.setStyle(Paint.Style.FILL);
            }
            c.restore();
        }
    }
}

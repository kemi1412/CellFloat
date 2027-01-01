package cn.cellfloat.monitor;
import android.content.SharedPreferences;
import android.graphics.*;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

/** Shared typography for the full scale preview, separate tiles and the compact rail. */
final class FloatSkin {
    static final int[] top={0xff164552,0xfffdfdfc,0xff34282b,0xff3c386a,
        0xff204381,0xff99375a,0xfffff2f5,0xff17495d,0xff1d594c,0xff006383,0xff532879,0xff54361c,0xfff2feff,0xff60215d};
    static final int[] bottom={0xff091926,0xffd5e9ff,0xff100f15,0xff10112b,
        0xff07162e,0xff341932,0xffffc5d9,0xff111b40,0xff092727,0xff042345,0xff191545,0xff1a1617,0xffb0dafa,0xff1e1739};
    static final int[] accent={0xff70f7da,0xff0053b9,0xffffad5b,0xffc5b5ff,
        0xffa9eaff,0xffffdeac,0xff803058,0xff9bffe1,0xffc7ffbe,0xffacf8ff,0xffffcbff,0xffffd081,0xff155080,0xffffc69a};
    static final int COUNT=top.length;
    private static final String[] zh={"深海","冰瓷","赛道","月轨","月岭","霞湾","樱舞","极光","松林","潮汐","星环","黄铜","雪峰","霓城"};
    private static final String[] en={"Tide","Frost","Track","Orbit","Moonrise","Sunset","Sakura","Aurora","Pines","Waves","Saturn","Brass","Alpine","Neon"};
    static boolean pale(int n){return n==1||n==6||n==12;}
    static final Typeface bold=Typeface.create("sans-serif",Typeface.BOLD);
    static final Typeface compact=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    static final Typeface racing=Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC);
    static final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    static String name(int n){
        return t(zh[n],en[n]);
    }
    static int theme(SharedPreferences p,int id){
        return max(0,min(COUNT-1,p.getInt(id<0?"skin":"skin"+id,p.getInt("skin",0))));
    }
    static int alpha(int color,int a){return color&0xffffff|a<<24;}
    static int base(int n){return pale(n)?0xff102641:0xfff8fcff;}
    static boolean light(int bg){return Color.red(bg)*299+Color.green(bg)*587+Color.blue(bg)*114>157000;}
    static void type(Canvas c,Paint p,String text,float x,float y,float maxWidth,float font,int color,Typeface face){
        if(text==null||text.isEmpty())return;
        p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTypeface(face);p.setTextSize(font);
        float measure=p.measureText(text);
        if(measure>maxWidth)p.setTextSize(font*maxWidth/measure);
        c.drawText(text,x,y-(p.ascent()+p.descent())*.5f,p);
    }
    private static void surface(Canvas c,Paint p,RectF r,float radius,Path outline){
        if(outline==null)c.drawRoundRect(r,radius,radius,p);
        else c.drawPath(outline,p);
    }
    static void panel(Canvas c,Paint p,int n,RectF r,float radius,boolean fill,boolean rim,int color,Shader image,Path outline,int opacity,boolean glass){
        p.clearShadowLayer();p.setShader(null);p.setStyle(Paint.Style.FILL);
        if(fill&&opacity>0){
            int alpha=opacity*255/100;
            if(glass&&image==null)alpha=alpha*79/100;
            if(alpha<255)c.saveLayerAlpha(r.left-1,r.top-1,r.right+1,r.bottom+1,alpha);
            p.setColor(color!=0?color:Color.WHITE);
            if(color==0)p.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,top[n],bottom[n],Shader.TileMode.CLAMP));
            surface(c,p,r,radius,outline);p.setShader(null);
            if(outline!=null&&color==0&&image==null)OrbThemes.paint(c,p,n,outline);
            if(image!=null){
                p.setColor(Color.WHITE);p.setFilterBitmap(true);p.setShader(image);surface(c,p,r,radius,outline);p.setShader(null);
                p.setColor(0x8a071220);surface(c,p,r,radius,outline);
            }
            if(glass){
                p.setColor(Color.WHITE);
                p.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,
                    new int[]{0x6affffff,0x18e0f4ff,0x0cffffff,0x356ce9ff},new float[]{0,.34f,.6f,1},Shader.TileMode.CLAMP));
                surface(c,p,r,radius,outline);p.setShader(null);
            }
            if(alpha<255)c.restore();
        }
        if(rim){
            p.setColor(Color.WHITE);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.min(r.width(),r.height())*.014f);
            p.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,new int[]{0xafffffff,alpha(accent[n],50),alpha(accent[n],145)},null,Shader.TileMode.CLAMP));
            surface(c,p,r,radius,outline);p.setShader(null);p.setStyle(Paint.Style.FILL);
        }
    }
    // Unit drawing coordinates are 100 by 100.
    static void tile(Canvas c,Paint p,SharedPreferences prefs,int id,int metric,String value,android.view.View owner,float font,int forced){
        int n=forced<0?theme(prefs,id):forced;
        boolean fill=forced>=0||Ink.flag(prefs,"fill",id),rim=forced>=0||Ink.flag(prefs,"rim",id);
        int shape=forced<0?TileShape.get(prefs,id):1;
        int bg=forced>=0?0:TileBackdrop.value(prefs,"bg",id,0);
        BitmapShader image=forced>=0?null:TileBackdrop.photo(owner,prefs,id,100,100);
        int opacity=forced>=0?100:TileBackdrop.opacity(prefs,id);
        boolean glass=forced<0&&TileBackdrop.glass(prefs,id);
        int auto=fill&&opacity>=50&&image==null&&(bg==0?pale(n):light(bg))?base(1):base(0);
        int fg=forced>=0?auto:TileBackdrop.value(prefs,"fg",id,auto);
        int mark=accent[n];
        boolean live=Cluster.valid(value);
        float radius=n==3?48:n==2?15:26;
        RectF r=new RectF(2,2,98,98);
        panel(c,p,n,r,radius,fill,rim,bg,image,TileShape.paths[shape],opacity,glass);
        String label=forced>=0?Protocol.labels[metric]:Caption.name(prefs,metric);
        String unit=forced>=0?Protocol.units[metric]:Caption.unit(prefs,metric);
        boolean plain=!fill&&!rim;
        if(!fill||opacity<70||image!=null)p.setShadowLayer(2,0,1,0xc0000000);
        p.setTextAlign(Paint.Align.CENTER);
        int text=live?fg:alpha(fg,165);
        float y=50+(label.isEmpty()? -10:0)+(unit.isEmpty()?10:0);
        float small=min(1.25f,font),big=min(1.43f,font);
        if(shape<=1&&n==3&&rim){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.1f);p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(alpha(mark,150));c.drawArc(7,7,93,93,148,61,false,p);c.drawArc(7,7,93,93,331,61,false,p);
        }
        if(shape<=1&&!plain&&n==2){
            p.setStrokeWidth(3);p.setStrokeCap(Paint.Cap.BUTT);
            for(int k=0;k<3;k++){p.setColor(alpha(mark,240-k*54));c.drawLine(30+5*k,14,35+5*k,8,p);}
        }
        if(shape<=1&&!plain&&n==0){
            p.setColor(live?mark:0xff8599a2);c.drawCircle(50,10,2.15f,p);
        }
        boolean track=shape<=1&&n==2&&!plain;
        boolean tight=shape!=2&&shape!=5;
        float cap=TileShape.captionWidth(shape);
        type(c,p,label,50,TileShape.labelY(shape),cap,14*small,alpha(fg,225),medium);
        type(c,p,value,50,y+1,shape==12?71:tight?76:86,min(label.isEmpty()&&unit.isEmpty()?47:shape>=6?32:36,33*big),text,track?racing:compact);
        type(c,p,unit,50,TileShape.unitY(shape),TileShape.unitWidth(shape),14*small,!fill||bg!=0||image!=null||opacity<50?fg:mark,bold);
        p.clearShadowLayer();
    }
}

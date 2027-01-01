package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.View;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

/** A preview uses demonstration data exclusively here. Never copy them into live windows. */
final class OverlayPreview extends View {
    static final int TILES=0,RAIL=1,CYCLE=2;
    static int mode(SharedPreferences p,String prefix){
        if(p.getBoolean(prefix+"carousel",false))return CYCLE;
        return p.getBoolean(prefix+"merged",false)?RAIL:TILES;
    }
    static void choose(SharedPreferences p,String prefix,int mode){
        p.edit().putBoolean(prefix+"carousel",mode==CYCLE).putBoolean(prefix+"merged",mode==RAIL).apply();
    }
    static String name(int i){
        return i==TILES?t("独立卡片","Tiles"):i==RAIL?t("合并栏","One bar"):t("单项轮播","Cycle");
    }
    static void rail(View owner,Canvas c,Paint p,SharedPreferences pref,Rail layout,int[] ids,String[] fields){
        int n=FloatSkin.theme(pref,-1),ink=FloatSkin.accent[n];
        int w=layout.width,h=layout.height;
        float dy=(float)h/layout.rows;
        float radius=dy*(n==3?.48f:n==2?.18f:.32f);
        boolean fill=Ink.flag(pref,"fill",-1),rim=Ink.flag(pref,"rim",-1);
        int bg=pref.getInt("bg",0),alpha=TileBackdrop.opacity(pref,-1);
        BitmapShader photo=TileBackdrop.photo(owner,pref,-1,w,h);
        FloatSkin.panel(c,p,n,new RectF(1,1,w-1,h-1),radius,fill,rim,bg,photo,null,alpha,TileBackdrop.glass(pref,-1));
        int color=pref.getInt("fg",fill&&photo==null&&alpha>=50&&(bg==0?FloatSkin.pale(n):FloatSkin.light(bg))?FloatSkin.base(1):Color.WHITE);
        if(bg!=0||photo!=null||alpha<50)ink=color;
        if(!fill||alpha<70||photo!=null)p.setShadowLayer(3,0,1,0xff000000);
        for(int i=0;i<ids.length;i++){
            int id=ids[i],row=i/layout.cols,col=i%layout.cols;
            float dx=(float)w/layout.columns(row),x=col*dx,y=row*dy,d=min(dy,dx*.72f);
            if(rim||fill){
                p.setColor(FloatSkin.alpha(color,41));p.setStrokeWidth(max(1,d*.013f));
                if(col>0)c.drawLine(x,y+dy*.22f,x,y+dy*.78f,p);
                if(row>0&&col==0)c.drawLine(w*.06f,y,w*.94f,y,p);
            }
            int fg=pref.getInt("fg"+id,color);
            String label=Caption.name(pref,id),unit=Caption.unit(pref,id),v=DisplayPolicy.text(fields[id]);
            boolean live=Cluster.valid(v);
            float font=max(.76f,min(1.25f,pref.getInt("font"+id,16)/16f));
            p.setTextAlign(Paint.Align.CENTER);
            FloatSkin.type(c,p,label,x+dx*.5f,y+dy*.265f,dx*.84f,d*.19f*font,FloatSkin.alpha(color,204),FloatSkin.medium);
            float fs=d*.408f*font,us=d*.189f*font;
            Typeface face=n==2?FloatSkin.racing:FloatSkin.compact;
            p.setTypeface(face);p.setTextSize(fs);float number=p.measureText(v);
            p.setTypeface(FloatSkin.medium);p.setTextSize(us);float uw=p.measureText(unit);
            float gap=unit.isEmpty()?0:d*.049f,f=min(1,dx*.88f/max(1,number+gap+uw));
            float mid=x+dx*.5f,cy=y+dy*(label.isEmpty()?.5f:.626f);
            FloatSkin.type(c,p,v,mid-(gap+uw)*f/2,cy,dx,fs*f,live?fg:FloatSkin.alpha(fg,150),face);
            FloatSkin.type(c,p,unit,mid+(number+gap)*f/2,cy+fs*.19f*f,dx,us*f,fill?ink:color,FloatSkin.medium);
        }
        p.clearShadowLayer();
    }
    final Main a;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String[] demo=new String[11];
    final int[] fields={8,2,0};
    OverlayPreview(Main a){
        super(a);this.a=a;setContentDescription(t("样式示例","Sample readings"));
        Protocol.Data sample=Protocol.EXAMPLE.withRide(36.8,12.4,.64,51,1800);
        for(int i:fields)demo[i]=sample.value(i);
    }
    protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
        if(this==a.overlaySample&&a.placement!=null&&mode(a.prefs,a.groupPrefix())==TILES){
            a.placement.drawSample(c,w,h);return;
        }
        float d=getResources().getDisplayMetrics().density;
        p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,w,h,0xff245b77,0xff101b35,Shader.TileMode.CLAMP));
        c.drawRoundRect(0,0,w,h,18*d,18*d,p);p.setShader(null);
        Path clip=new Path();clip.addRoundRect(0,0,w,h,18*d,18*d,Path.Direction.CW);
        c.save();c.clipPath(clip);c.save();c.scale(w/360f,h/172f);c.translate(0,-15);
        for(int i=0;i<Ink.ridge.length;i++){p.setColor(Marks.colors[i]);c.drawPath(Ink.ridge[i],p);}
        c.restore();p.setColor(0x55041628);c.drawRect(0,0,w,h,p);
        int mode=mode(a.prefs,a.groupPrefix());
        c.saveLayerAlpha(0,0,w,h,a.prefs.getInt("opacity",88)*255/100);
        if(mode==RAIL){
            Rail r=new Rail(3,round(w*.94f),h,d,100);
            c.translate((w-r.width)/2f,(h-r.height)*.5f);
            rail(this,c,p,a.prefs,r,fields,demo);
        }else{
            int count=mode==CYCLE?1:3;
            float fraction=a.groupGap()/72f;
            float size=min(h*.77f,w*.94f/(count+(count-1)*fraction)),gap=size*fraction;
            for(int j=0;j<count;j++){
                c.save();c.translate((w-size)*.5f+(j-(count-1)*.5f)*(size+gap),(h-size)*.5f);
                c.scale(size/100,size/100);int id=fields[j];
                FloatSkin.tile(c,p,a.prefs,id,id,demo[id],this,a.prefs.getInt("font"+id,16)/16f,-1);c.restore();
            }
        }
        c.restore();c.restore();
    }
}

package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.View;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

/** Local example only. Placement uses the same ordered ids and solver as FloatBar. */
final class PlacementPreview extends View {
    static final class Mini extends View {
        final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int mode;
        Mini(Main host,int layout){super(host);mode=layout;}
        protected void onDraw(Canvas c){
            int count=mode==1||mode==2?5:mode==BubbleGrid.HALF?7:mode==3?9:11;
            int[] ids=BubbleGrid.order((1<<count)-1,""),sizes=new int[11];
            java.util.Arrays.fill(sizes,18);
            BubbleGeometry.Layout a=BubbleGrid.arrange(0,0,150,120,sizes,6,mode,ids);
            float z=Math.min(getWidth()/150f,getHeight()/120f);
            c.translate(getWidth()/2f-75*z,getHeight()/2f-60*z);c.scale(z,z);
            for(int id:ids){
                float radius=a.size[id]*.48f;
                ink.setColor(id==0?(((Main)getContext()).dark?Main.MINT:Main.TEAL):Main.INK);
                ink.setAlpha(id==0?255:185);
                c.drawCircle(a.x[id]+radius,a.y[id]+radius,radius,ink);
            }
        }
    }
    private final Main host;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String[] samples=new String[11];

    PlacementPreview(Main a){
        super(a);host=a;
        Protocol.Data sample=Protocol.EXAMPLE.withRide(36.8,12.4,.64,51,1800);
        for(int i=0;i<11;i++)samples[i]=sample.value(i);
        setContentDescription(t("独立卡片布局示例","Sample card layout"));
    }
    static int layout(SharedPreferences p,String base){
        int choice=p.getInt(base+"layout",BubbleGrid.DISC);
        return BubbleGrid.MENU[BubbleGrid.index(choice)];
    }
    static void defaults(SharedPreferences p,int count){
        if(p.getBoolean("discDefaults",false))return;
        SharedPreferences.Editor e=p.edit();
        for(int i=0;i<count;i++)for(String axis:new String[]{"","wide."}){
            String base="group."+i+"."+axis;
            boolean placed=p.contains(base+"layoutGeneration")||p.contains(base+"bubbleLayoutGeneration")||
                p.contains(base+"partial.bubbleLayoutGeneration")||p.contains(base+"x0");
            // Legacy presets wrote 1 (horizontal) at creation, never a generation.
            if(!placed&&p.getInt(base+"layout",1)==1)e.putInt(base+"layout",BubbleGrid.DISC);
            else if(!p.contains(base+"layout"))e.putInt(base+"layout",0);
        }
        e.putBoolean("discDefaults",true).apply();
    }
    @Override protected void onDraw(Canvas c){drawSample(c,getWidth(),getHeight());}
    void drawSample(Canvas c,int w,int h){
        int pad=host.dp(8);
        if(w<=2*pad||h<=2*pad)return;
        float d=getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
        paint.setShader(new LinearGradient(0,0,w,h,0xff254c68,0xff081624,Shader.TileMode.CLAMP));
        c.drawRoundRect(0,0,w,h,18*d,18*d,paint);paint.setShader(null);
        paint.setColor(0x306bc2d5);
        for(float x=pad*2;x<w-pad;x+=16*d)for(float y=pad*2;y<h-pad;y+=16*d)c.drawCircle(x,y,.65f*d,paint);
        SharedPreferences p=host.prefs;
        String prefix=host.groupPrefix();
        int[] ids=host.metricOrder();
        if(ids.length==0){
            paint.setTextAlign(Paint.Align.CENTER);
            FloatSkin.type(c,paint,t("先在「信息与文字」选择读数","Choose readings in Fields & labels"),w/2f,h/2f,w-2*pad,14*d,0xffe0f5ff,FloatSkin.medium);
            return;
        }
        int layout=layout(p,prefix+host.axis()),scale=p.getInt(prefix+"scale",100);
        // Use fixed reference units so spacing and group zoom remain comparable.
        double unit=min((w-2*pad)/410.0,(h-2*pad)/380.0);
        int[] sizes=new int[11];
        for(int id:ids)sizes[id]=max(1,(int)round(unit*max(44,min(130,p.getInt("size"+id,72)))*scale/100));
        BubbleGeometry.Layout grid=BubbleGrid.arrange(pad,pad,w-pad,h-pad,sizes,(int)round(host.groupGap()*unit),layout,ids);
        c.saveLayerAlpha(0,0,w,h,max(10,min(100,p.getInt("opacity",88)))*255/100);
        for(int id:ids){
            c.save();c.translate(grid.x[id],grid.y[id]);float z=grid.size[id]/100f;c.scale(z,z);
            FloatSkin.tile(c,paint,p,id,id,samples[id],this,p.getInt("font"+id,16)/16f,-1);c.restore();
        }
        c.restore();
    }
}

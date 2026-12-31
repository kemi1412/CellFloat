package cn.cellfloat.monitor;

import android.app.Activity;
import android.graphics.*;
import android.view.*;
import java.text.SimpleDateFormat;
import java.util.*;
import static cn.cellfloat.monitor.RideReport.*;
import static cn.cellfloat.monitor.Lang.t;

/** Same time axis for all channels. Always stroke open segments. */
class RidePlot extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path line=new Path();
    final float u;
    final SimpleDateFormat clock=new SimpleDateFormat("HH:mm:ss",Locale.US);
    TraceData data;
    int channel,accent,index=-1;
    String name,unit;
    long from,to;
    boolean live;
    interface Pick { void select(int i); }
    Pick pick;
    RidePlot(Activity a,TraceData d,int channel,String name,String unit,int accent){
        super(a);data=d;this.channel=channel;this.name=name;this.unit=unit;this.accent=accent;
        u=getResources().getDisplayMetrics().density;
        if(d.count>0){from=d.at[0];to=d.at[d.count-1];}
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    String fmt(float value){
        if(!Float.isFinite(value))return "—";
        return f(channel==3||channel==5?"%.0f":channel==2||channel==4?"%.1f":"%.3f",value);
    }
    void label(Canvas c,String s,float x,float y,float size,int color,Paint.Align align){
        p.setStyle(Paint.Style.FILL);p.setTextAlign(align);p.setColor(color);p.setTextSize(size*u);
        c.drawText(s,x,y,p);
    }
    float x(long at){
        return to==from?getWidth()*.5f:54*u+(getWidth()-60*u)*(float)(at-from)/(to-from);
    }
    String tick(long at){
        if(live)return at==to?t("现在","Now"):"−"+(to-at)/1000+"s";
        return clock.format(new Date(at));
    }
    protected void onDraw(Canvas c){
        float w=getWidth(),top=live?34*u:55*u,bottom=getHeight()-24*u,left=54*u,right=w-6*u;
        float min=Float.POSITIVE_INFINITY,max=Float.NEGATIVE_INFINITY;
        double sum=0;int valid=0;
        float[] values=data.v[channel];
        for(int i=0;i<data.count;i++)if(Float.isFinite(values[i])){
            min=Math.min(min,values[i]);max=Math.max(max,values[i]);sum+=values[i];valid++;
        }
        int selected=index<0?data.count-1:index;
        String value=selected<0||live&&to-data.at[selected]>5000?"—":fmt(values[selected]);
        label(c,name,0,19*u,14,INK,Paint.Align.LEFT);
        label(c,value+" "+unit,w,19*u,18,accent,Paint.Align.RIGHT);
        setContentDescription(name+" "+value+" "+unit);
        if(valid==0){
            label(c,live?t("等待保护板功率采样","Waiting for BMS power"):t("该时段无有效读数","No valid readings"),w/2,getHeight()*.59f,13,MUTED,Paint.Align.CENTER);
            return;
        }
        if(!live){
            String stats=t("低 ","Min ")+fmt(min)+t("     均 ","   Avg ")+fmt((float)(sum/valid))+t("     高 ","   Max ")+fmt(max);
            if(index>=0)stats=time(data.at[index])+t("   ·   轻点恢复统计","   ·   Tap for stats");
            p.setTextSize(12*u);
            label(c,stats,0,39*u,12*Math.min(1,w/p.measureText(stats)),MUTED,Paint.Align.LEFT);
        }
        float low=min,high=max;
        if(live){high=Math.max(100,Math.max(Math.abs(min),Math.abs(max)));low=-high;}
        if(high==low){high+=1;low-=1;}
        for(int i=0;i<=2;i++){
            float y=top+(bottom-top)*i/2;
            p.setColor(0xff263c51);p.setStrokeWidth(u*.7f);
            c.drawLine(left,y,right,y,p);
            label(c,fmt(high-(high-low)*i/2),left-7*u,y+3*u,10,MUTED,Paint.Align.RIGHT);
        }
        if(low<0&&high>0){
            float zero=top+(bottom-top)*high/(high-low);
            p.setColor(0x7778a1bf);c.drawLine(left,zero,right,zero,p);
        }
        line.reset();p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f*u);p.setColor(accent);
        float markerX=0,markerY=0;
        for(int i=0;i<data.count;i++){
            if(!Float.isFinite(values[i]))continue;
            float xx=x(data.at[i]),yy=top+(bottom-top)*(high-values[i])/(high-low);
            if(data.join(i,live?5000:12000)&&Float.isFinite(values[i-1]))line.lineTo(xx,yy);
            else{line.moveTo(xx,yy);c.drawPoint(xx,yy,p);}
            if(i==selected){markerX=xx;markerY=yy;}
        }
        if(live){
            float zero=(top+bottom)/2;
            c.save();c.clipRect(0,0,w,zero);p.setColor(AMBER);c.drawPath(line,p);c.restore();
            c.save();c.clipRect(0,zero,w,getHeight());p.setColor(MINT);c.drawPath(line,p);c.restore();
        }else c.drawPath(line,p);
        if(index>=0){
            float xx=x(data.at[index]);p.setStrokeWidth(u);p.setColor(0x99d4edff);
            c.drawLine(xx,top-4*u,xx,bottom+3*u,p);
        }
        if(markerX>0){
            p.setStyle(Paint.Style.FILL);p.setColor(accent&0xffffff|0x44000000);c.drawCircle(markerX,markerY,6*u,p);
            p.setColor(accent);c.drawCircle(markerX,markerY,3*u,p);
        }
        float base=getHeight()-4*u;
        if(from==to)label(c,tick(to),w/2,base,11,MUTED,Paint.Align.CENTER);
        else{
            label(c,tick(from),left,base,10,MUTED,Paint.Align.LEFT);
            if(w>245*u)label(c,tick(from+(to-from)/2),(left+right)/2,base,10,MUTED,Paint.Align.CENTER);
            label(c,tick(to),right,base,10,MUTED,Paint.Align.RIGHT);
        }
    }
    float downX,downY;
    public boolean onTouchEvent(MotionEvent e){
        if(pick==null||data.count==0)return false;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_CANCEL)return true;
        if(action==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();return true;}
        if(Math.abs(e.getY()-downY)>Math.abs(e.getX()-downX)&&action==MotionEvent.ACTION_MOVE)return true;
        if(action==MotionEvent.ACTION_UP&&index>=0&&Math.abs(e.getX()-downX)<4*u&&Math.abs(e.getY()-downY)<4*u){
            pick.select(-1);return true;
        }
        if(action==MotionEvent.ACTION_MOVE)getParent().requestDisallowInterceptTouchEvent(true);
        float part=Math.min(1,Math.max(0,(e.getX()-54*u)/Math.max(1,getWidth()-60*u)));
        pick.select(data.nearest(from+(long)((to-from)*part)));
        return true;
    }
}

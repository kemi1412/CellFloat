package cn.cellfloat.monitor;

import android.graphics.*;
import android.view.View;
import static cn.cellfloat.monitor.Lang.t;

/** Live values, laid out side by side in wide sheets and stacked in narrow ones. */
final class GlanceView extends View {
    final Dashboard host;
    final RidePanels panel;
    final boolean ride;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String[] labels,units,values=new String[5];
    final int[] fields;
    final float u;
    float fraction;
    GlanceView(Dashboard a,RidePanels owner,boolean speed){
        super(a);host=a;panel=owner;ride=speed;u=getResources().getDisplayMetrics().density;
        fields=ride?new int[]{8,9,10,6,-1}:new int[]{2,0,1,5,3};
        labels=ride?new String[]{t("GPS 速度","GPS"),t("里程","Distance"),t("时间","Time"),t("续航","Range"),t("均速","Average")}:
            new String[]{t("剩余电量","Charge"),t("电压","Voltage"),t("电流","Current"),t("功率","Power"),t("压差","Spread")};
        units=ride?new String[]{"km/h","km","min","km","km/h"}:new String[]{"%","V","A","W","mV"};
        update();
    }
    void update(){
        String[] readings=host.gps.fields(Monitor.active==null?null:Monitor.active.current());
        RideBook b=RideBook.get(host);b.expire();
        for(int i=0;i<5;i++)values[i]=fields[i]<0?b.ride.ms>0?RideReport.f("%.1f",b.ride.avg()):"—":DisplayPolicy.text(readings[fields[i]]);
        if(ride&&b.ride.manual){
            values[1]=RideReport.f("%.2f",b.ride.km);values[2]=RideReport.duration(b.ride.ms);
            units[2]="";labels[1]=t("本段里程","Segment");
        }else if(ride){units[2]="min";labels[1]=t("里程","Distance");}
        fraction=0;
        try{fraction=DisplayPolicy.clamp(Float.parseFloat(values[0])/(ride?Math.max(1,host.p.getInt("dialRange",120)):100),0,1);}
        catch(NumberFormatException missing){}
        StringBuilder desc=new StringBuilder();
        for(int i=0;i<5;i++)desc.append(labels[i]).append(' ').append(values[i]).append(units[i]).append("  ");
        setContentDescription(desc);invalidate();
    }
    void write(Canvas c,String text,float x,float y,float width,float size,int color,boolean strong){
        pen.setColor(color);pen.setStyle(Paint.Style.FILL);pen.setTextAlign(Paint.Align.CENTER);
        pen.setTypeface(strong?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        pen.setTextSize(size);float length=pen.measureText(text);
        if(length>width)pen.setTextSize(size*width/length);
        c.drawText(text,x,y-(pen.ascent()+pen.descent())/2,pen);
    }
    protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight()-5*u;
        if(w<=0||h<=0)return;
        boolean stack=w<h*1.22f;
        float left=stack?0:w*.37f,top=stack?h*.45f:0;
        float cx=stack?w/2:left/2,cy=(stack?top:h)*.5f;
        float r=Math.min(cx,cy)*.87f;
        int mute=RidePanels.alpha(panel.ink,177);
        pen.setStrokeCap(Paint.Cap.ROUND);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(r*.086f);
        pen.setColor(RidePanels.alpha(panel.accent,42));
        c.drawArc(cx-r,cy-r,cx+r,cy+r,135,270,false,pen);
        pen.setColor(panel.accent);
        if(fraction>0)c.drawArc(cx-r,cy-r,cx+r,cy+r,135,270*fraction,false,pen);
        write(c,labels[0],cx,cy-r*.48f,r*1.2f,Math.min(13*u,.23f*r),mute,false);
        write(c,values[0],cx,cy,r*1.68f,Math.min(42*u,.68f*r),panel.ink,true);
        write(c,units[0],cx,cy+r*.59f,r,Math.min(15*u,r*.28f),panel.accent,true);
        float dx=(w-left)/2,dy=(h-top)/2,gap=3*u;
        for(int i=1;i<=4;i++){
            float x=left+((i-1)%2)*dx,y=top+((i-1)/2)*dy;
            pen.setColor(RidePanels.alpha(panel.accent,18));
            c.drawRoundRect(x+gap,y+gap,x+dx-gap,y+dy-gap,12*u,12*u,pen);
            float tx=x+dx/2;
            write(c,labels[i],tx,y+dy*.30f,dx-4*gap,Math.min(13*u,dy*.2f),mute,false);
            String unit=values[i].equals("—")?"":units[i];
            float fs=Math.min(21*u,dy*.33f);
            pen.setTypeface(Typeface.DEFAULT_BOLD);pen.setTextSize(fs);
            float a=pen.measureText(values[i]);pen.setTextSize(fs*.58f);
            float b=unit.isEmpty()?0:pen.measureText(unit)+3*u;
            float scale=Math.min(1,(dx-5*gap)/(a+b));
            write(c,values[i],tx-b*scale/2,y+dy*.65f,dx-4*gap,fs*scale,panel.ink,true);
            if(b>0)write(c,unit,tx+(a+3*u)*scale/2,y+dy*.69f,b*scale,fs*.58f*scale,panel.accent,false);
        }
    }
}

package cn.cellfloat.monitor;

import android.content.*;
import android.graphics.*;
import android.os.BatteryManager;
import android.view.View;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;
import static cn.cellfloat.monitor.RideReport.f;

/** Small live instruments. Only visible panels ask for a refresh. */
final class PanelWidget extends View {
    final RidePanels panel;
    final Dashboard host;
    final int type;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Calendar now=Calendar.getInstance();
    final RideBook book;
    final int accent,ink,quiet;
    String label="",value="",detail="",cacheKey;
    float level;
    boolean valid;
    PanelWidget(Dashboard a,RidePanels panels,int kind){
        super(a);host=a;panel=panels;type=kind;book=RideBook.get(a);
        accent=panel.accent;ink=panel.ink;quiet=RidePanels.alpha(ink,168);
        pen.setTextAlign(Paint.Align.CENTER);pen.setStrokeCap(Paint.Cap.ROUND);
        update();
    }
    void update(){
        now.setTimeInMillis(System.currentTimeMillis());
        book.expire();RideMeter trip=book.ride;int sign=book.sign();
        valid=false;value="—";detail="";
        switch(type){
        case 12:
            value=android.text.format.DateFormat.format("HH:mm:ss",now).toString();
            detail=android.text.format.DateFormat.format("yyyy / MM / dd    EEEE",now).toString();break;
        case 16:case 17:
            label=android.text.format.DateFormat.format(type==16?"HH:mm:ss":"yyyy / MM",now).toString();
            break;
        case 18:
            label=t("手机电量","Phone battery");
            Intent state=host.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(state!=null){
                int n=state.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=state.getIntExtra(BatteryManager.EXTRA_SCALE,0);
                if(n>=0&&scale>0){level=n/(float)scale;valid=true;value=Math.round(level*100)+"%";}
                detail=state.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0?t("已接电源","Plugged in"):t("使用电池","On battery");
                if(state.hasExtra(BatteryManager.EXTRA_TEMPERATURE))detail+=f("   ·   %.1f °C",state.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10.);
            }break;
        case 19:
            label=t("本段净能耗","Ride efficiency");
            if(Double.isFinite(trip.rate(sign)))value=f("%.1f Wh/km",trip.rate(sign));
            detail=trip.covered==0?t("等待同步电池数据","Waiting for BMS"):sign==0?t("请在骑行与能耗中确认放电方向","Set discharge polarity"):
                !Double.isFinite(trip.rate(sign))?t("配对里程或覆盖率不足","Insufficient coverage"):
                f("%.1f Wh  ·  %.2f km",trip.rate(sign)*trip.matchedKm,trip.matchedKm);
            break;
        case 20:
            label=t("电池探头均温","Battery probe mean");
            Protocol.Data d=Monitor.active==null?null:Monitor.active.current();
            if(d!=null&&Double.isFinite(d.mean))value=f("%.1f °C",d.mean);
            detail=Double.isFinite(trip.hot)?t("本段峰值 ","Peak ")+f("%.1f °C",trip.hot)+(trip.probe>0?"   #"+trip.probe:""):
                d!=null&&Double.isFinite(d.temperature)?t("当前最高 ","Max ")+f("%.1f °C",d.temperature):t("暂无探头数据","No probe data");
            break;
        case 21:
            label=t("今日已归档","Completed today");
            Calendar midnight=(Calendar)now.clone();midnight.set(Calendar.HOUR_OF_DAY,0);midnight.set(Calendar.MINUTE,0);
            midnight.set(Calendar.SECOND,0);midnight.set(Calendar.MILLISECOND,0);
            String key=book.id+"."+midnight.getTimeInMillis()+"."+book.prefs.getLong("count."+book.id,0);
            if(!key.equals(cacheKey)){
                cacheKey=key;total=0;elapsed=0;count=0;
                for(RideMeter r:TraceData.trips(book.prefs.getString("trips."+book.id,""),midnight.getTimeInMillis(),0)){
                    total+=r.km;elapsed+=r.ms;count++;
                }
            }
            value=f("%.2f km",total);detail=book.name(book.id)+"   ·   "+count+t(" 次   "," rides   ")+RideReport.duration(elapsed);break;
        case 22:
            label=t("GPS 速度","GPS speed");
            String speed=host.gps.fields(Monitor.active==null?null:Monitor.active.current())[8];
            if(Cluster.valid(speed))try{
                level=Float.parseFloat(speed)/Math.max(1,host.p.getInt("dialRange",120));value=speed;valid=true;
            }catch(NumberFormatException ignored){}
            detail=trip.maxSpeed>0?t("本段最高 ","Max ")+f("%.1f km/h",trip.maxSpeed):"km/h";break;
        }
        setContentDescription(label+" "+value+" "+detail);invalidate();
    }
    double total;long elapsed;int count;
    void text(Canvas c,String s,float x,float y,float size,float max,int color,boolean bold){
        pen.setColor(color);pen.setStyle(Paint.Style.FILL);pen.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        pen.setTextSize(size);float width=pen.measureText(s);if(width>max)pen.setTextSize(size*max/width);
        c.drawText(s,x,y-(pen.ascent()+pen.descent())/2,pen);
    }
    protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),u=Math.min(w,h);
        if(u<=0)return;
        float x=w/2,y=h/2;
        if(type==12){
            text(c,value,x,h*.44f,u*.34f,w*.85f,ink,true);
            text(c,detail,x,h*.72f,u*.108f,w*.76f,accent,false);return;
        }
        if(type==16){
            float r=u*.424f;c.save();c.translate(x,y);
            for(int i=0;i<60;i++){
                pen.setColor(i%5==0?accent:quiet);pen.setStrokeWidth(r*(i%5==0?.032f:.012f));
                c.drawLine(0,-r,0,-r*(i%5==0?.88f:.956f),pen);c.rotate(6);
            }
            text(c,label,0,.48f*r,.19f*r,r*1.14f,quiet,true);
            hand(c,now.get(Calendar.HOUR)*30+now.get(Calendar.MINUTE)*.5f,r*.5f,r*.061f,ink);
            hand(c,now.get(Calendar.MINUTE)*6,r*.78f,r*.039f,ink);
            hand(c,now.get(Calendar.SECOND)*6,r*.84f,r*.017f,accent);
            c.drawCircle(0,0,r*.06f,pen);c.restore();return;
        }
        if(type==17){
            Calendar first=(Calendar)now.clone();first.set(Calendar.DAY_OF_MONTH,1);
            int start=(first.get(Calendar.DAY_OF_WEEK)+5)%7,days=first.getActualMaximum(Calendar.DAY_OF_MONTH);
            float dx=w*.91f/7,dy=h*.72f/((days+start+6)/7+1),font=Math.min(dx,dy)*.58f;
            text(c,label,x,.13f*h,u*.096f,w*.58f,accent,true);
            String week=Lang.en?"MTWTFSS":"一二三四五六日";
            for(int i=0;i<7;i++)text(c,week.substring(i,i+1),x+(i-3)*dx,h*.21f+dy/2,font,dx,quiet,false);
            for(int i=0;i<days;i++){
                int k=i+start;float cx=x+(k%7-3)*dx,cy=h*.21f+(1.5f+k/7)*dy;
                boolean today=i+1==now.get(Calendar.DAY_OF_MONTH);
                if(today){pen.setColor(accent);c.drawCircle(cx,cy,.48f*Math.min(dx,dy),pen);}
                text(c,""+(i+1),cx,cy,font,dx,today?(FloatSkin.light(accent)?0xff071522:Color.WHITE):ink,today);
            }return;
        }
        text(c,label,x,h*.23f,u*.104f,w*.62f,quiet,false);
        text(c,value,x,h*.49f,u*.27f,w*.87f,ink,true);
        pen.setStrokeWidth(u*.035f);pen.setColor(RidePanels.alpha(accent,45));c.drawLine(w*.20f,h*.71f,w*.8f,h*.71f,pen);
        pen.setColor(accent);
        if(valid)c.drawLine(w*.2f,h*.71f,w*(.2f+.6f*Math.min(1,Math.max(0,level))),h*.71f,pen);
        else if(type!=18&&type!=22)c.drawLine(w*.44f,h*.71f,w*.56f,h*.71f,pen);
        text(c,detail,x,h*.84f,u*.09f,w*.76f,accent,false);
    }
    void hand(Canvas c,float degrees,float len,float stroke,int color){
        c.save();c.rotate(degrees);pen.setColor(color);pen.setStrokeWidth(stroke);c.drawLine(0,len*.12f,0,-len,pen);c.restore();
    }
}

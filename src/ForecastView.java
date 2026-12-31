package cn.cellfloat.monitor;

import android.graphics.*;
import android.view.View;
import java.util.*;
import org.json.*;
import static cn.cellfloat.monitor.Lang.t;

/** Draw in logical pixels so the same weather scene fits any drawer. */
final class ForecastView extends View {
    final Dashboard host;
    final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    final ArrayList<ForecastHour> hours=new ArrayList<>();
    final WeatherCanvas art=new WeatherCanvas();
    final ArrayList<Boolean> daylight=new ArrayList<>();
    long stamp=-1,slot=-1;
    boolean ready,day;
    int code;
    String place,reading;
    ForecastView(Dashboard a){super(a);host=a;update();}
    void update(){
        long now=System.currentTimeMillis(),at=host.p.getLong("at",0);
        boolean valid=Weather.ready(host.p);
        if(stamp==at&&slot==now/3600000&&valid==ready)return;
        slot=now/3600000;stamp=at;ready=valid;
        hours.clear();daylight.clear();code=valid?host.p.getInt("code",-1):-1;
        day=host.p.getInt("daylight",1)==1;
        place=host.p.getString("place","");
        if(place.isEmpty()||place.equals("附近")||place.equals("Nearby"))place=t("本地天气","Local weather");
        if(code>=0)place+=" · "+Weather.sky(code);
        reading=DisplayPolicy.text(Weather.value(host.p,13))+"°C   "+t("湿度 ","RH ")+DisplayPolicy.text(Weather.value(host.p,14))+"%";
        StringBuilder description=new StringBuilder(valid?place+" "+reading:t("天气暂不可用","Weather unavailable"));
        if(valid)try{
            JSONObject data=new JSONObject(host.p.getString("hours",""));
            JSONArray times=data.getJSONArray("time"),temps=data.getJSONArray("temperature_2m"),
                codes=data.getJSONArray("weather_code"),rain=data.optJSONArray("precipitation_probability"),sun=data.optJSONArray("is_day");
            for(int i=0;i<times.length();i++){
                ForecastHour item=new ForecastHour(times.optString(i),temps.opt(i),codes.opt(i),rain==null?null:rain.opt(i));
                if(item.upcoming(now)){
                    hours.add(item);daylight.add(sun==null?day:sun.optInt(i,day?1:0)==1);
                    description.append("  ").append(clock(item)).append(" ").append(Weather.sky(item.code)).append(" ").append(Math.round(item.temp)).append("°");
                }
            }
        }catch(JSONException missing){/* Current readings remain useful on their own. */}
        setContentDescription(description);invalidate();
    }
    String clock(ForecastHour item){return android.text.format.DateFormat.format("HH:mm",item.time).toString();}
    void label(Canvas c,String s,float x,float y,float size,float width,int color,boolean bold){
        brush.setColor(color);brush.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        brush.setTextAlign(Paint.Align.CENTER);brush.setTextSize(size);
        if(brush.measureText(s)>width)brush.setTextSize(size*width/brush.measureText(s));
        c.drawText(s,x,y,brush);
    }
    void landscape(Canvas c,float w,float h){
        c.drawColor(0xff12223a);
        art.c=c;
        art.scene(w,h,code,day);
        art.symbol(w*.90f,30,Math.min(w*.17f,48),code,day);
        art.c=null;
    }
    protected void onDraw(Canvas c){
        float u=Math.min(getResources().getDisplayMetrics().density,getHeight()/150f);
        if(u<=0)return;
        c.save();c.scale(u,u);float w=getWidth()/u,h=getHeight()/u;
        Path clip=new Path();clip.addRoundRect(new RectF(0,0,w,h),14,14,Path.Direction.CW);c.clipPath(clip);
        landscape(c,w,h);
        brush.setShadowLayer(3,0,1,0x9905172a);
        label(c,ready?place:t("天气暂不可用","Weather unavailable"),w/2,25,14,w*.61f,0xffd9f4ff,false);
        label(c,ready?reading:t("请检查仪表天气城市","Check weather location"),w/2,53,20,w*.75f,Color.WHITE,true);
        brush.clearShadowLayer();
        int n=Math.min(hours.size(),Math.max(2,Math.min(6,(int)(w/51))));
        if(n==0){
            label(c,ready?t("暂无逐小时预报","Hourly forecast unavailable"):"Open-Meteo",w/2,h*.72f,13,w-12,0xffbddfea,false);
        }else{
            float step=w/n;

            for(int i=0;i<n;i++){
                ForecastHour f=hours.get(i);float x=(i+.5f)*step;
                brush.setColor(i==0?0x48248ea1:0x480a2137);
                c.drawRoundRect(step*i+2,65,step*(i+1)-2,h-2,10,10,brush);
                label(c,clock(f),x,80,11,step-4,0xffcee5fb,false);
                art.c=c;
                art.symbol(x,80+(h-85)*.26f,Math.min(step*.66f,Math.min(38,(h-85)*.38f)),f.code,daylight.get(i));
                art.c=null;
                label(c,Math.round(f.temp)+"°",x,80+(h-85)*.61f,16,step-4,Color.WHITE,true);
                label(c,f.rain<0?"—":t("降水","Rain ")+f.rain+"%",x,h-11,10,step-5,0xff94ddff,false);
            }
        }
        c.restore();
    }
}

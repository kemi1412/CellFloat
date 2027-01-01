package cn.cellfloat.monitor;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;
import static cn.cellfloat.monitor.Lang.t;

/** Optional weather. A location choice stores one coarse point and no track. */
final class Weather {
    static final int REQUEST=743;
    private static final String POINT="@local";
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static volatile int serial;
    private static String pending="";
    private static long retry;
    private static LocationListener listener;
    private static Runnable timeout;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("dashboard",0);}
    static boolean ready(SharedPreferences p){
        return DisplayPolicy.weather(!p.getString("city","").isEmpty(),p.getLong("at",0),System.currentTimeMillis());
    }
    static String sky(int n){
        if(!WeatherReading.known(n))return null;
        if(n==0)return t("晴","Clear");
        if(n==3)return t("阴","Overcast");
        if(n<=2)return t("多云","Cloudy");
        if(n<=48)return t("雾","Fog");
        if(n>=95)return t("雷雨","Storm");
        if(n>=71&&n<=77||n==85||n==86)return t("雪","Snow");
        return t("雨","Rain");
    }
    static String value(SharedPreferences p,int metric){
        if(!ready(p))return null;
        if(metric==12)return sky(p.getInt("code",-1));
        if(metric==13){float temp=p.getFloat("temp",Float.NaN);if(temp>=-100&&temp<=70)return String.format(Locale.US,"%.1f",temp);}
        if(metric==14){int h=p.getInt("humid",-1);if(h>=0&&h<=100)return Integer.toString(h);}
        return null;
    }
    static String label(Context c){
        SharedPreferences p=prefs(c);
        String temp=value(p,13),sky=value(p,12);
        if(temp!=null||sky!=null)return ((sky==null?"":sky+"  ")+(temp==null?"":temp+"°")).trim();
        String humidity=value(p,14);
        return humidity==null?t("天气","Weather"):humidity+"%";
    }
    static void show(Activity a){
        SharedPreferences p=prefs(a);String old=p.getString("city","");
        EditText field=new EditText(a);field.setHint(t("输入城市名","City name"));field.setSingleLine();
        if(!POINT.equals(old))field.setText(old);
        field.setSelectAllOnFocus(true);
        LinearLayout box=new LinearLayout(a);box.setOrientation(1);
        int pad=(int)(22*a.getResources().getDisplayMetrics().density);box.setPadding(pad,0,pad,0);
        TextView text=new TextView(a);
        String place=POINT.equals(old)?t("上次选定的位置","Last selected location"):p.getString("place",old);
        text.setText((place.isEmpty()?"":place+"   "+label(a)+"\n\n")+
            t("选城市或只定位一次。Open-Meteo 接收城市名或取整到 0.1° 的坐标。关闭后不再查询。","Use a city or locate once. Open-Meteo gets the city or coordinates rounded to 0.1°. Turn off to stop requests."));
        box.addView(text);box.addView(field);
        Button locate=new Button(a);locate.setAllCaps(false);locate.setText(t("使用当前位置","Use current location"));box.addView(locate);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(t("仪表天气","Dashboard weather")).setView(box)
            .setNegativeButton(android.R.string.cancel,null).setNeutralButton(t("关闭天气","Off"),(d,i)->choose(a,"",0,0))
            .setPositiveButton(t("使用城市","Use city"),null).create();
        locate.setOnClickListener(v->{
            dialog.dismiss();
            if(!granted(a))a.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},REQUEST);
            else locate(a);
        });
        dialog.show();
        if(a instanceof Main)((Main)a).bringForward(dialog);
        dialog.getButton(-1).setOnClickListener(v->{
            String city=field.getText().toString().trim();
            if(city.isEmpty()||city.equals(POINT)){field.setError(t("请输入城市名","Enter a city"));return;}
            dialog.dismiss();choose(a,city,0,0);
        });
    }
    static boolean granted(Context a){return a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    static void permission(Activity a){
        if(granted(a))locate(a);else tip(a,t("可直接填写城市名","Use a city name instead"));
    }
    private static void tip(Context a,String s){Toast.makeText(a.getApplicationContext(),s,Toast.LENGTH_SHORT).show();}
    private static void cancel(Context c){
        if(timeout!=null)main.removeCallbacks(timeout);
        if(listener!=null)try{c.getSystemService(LocationManager.class).removeUpdates(listener);}catch(RuntimeException ignored){}
        timeout=null;listener=null;
    }
    private static void locate(Activity a){
        cancel(a);LocationManager mgr=a.getSystemService(LocationManager.class);
        try{
            String provider=mgr.isProviderEnabled("network")?"network":mgr.isProviderEnabled("gps")?"gps":null;
            if(provider==null)throw new IllegalStateException();
            Location loc=mgr.getLastKnownLocation(provider);
            long age=loc==null?-1:SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos();
            if(age>=0&&age<300000000000L){
                selectPoint(a,loc);return;
            }
            listener=new LocationListener(){
                public void onLocationChanged(Location loc){
                    if(this!=listener)return;
                    cancel(a);if(!a.isDestroyed()&&!a.isFinishing())selectPoint(a,loc);
                }
                public void onStatusChanged(String p,int s,Bundle b){}
                public void onProviderEnabled(String p){}
                public void onProviderDisabled(String p){}
            };
            timeout=()->{cancel(a);tip(a,t("定位未成功，请填写城市","No fix. Enter a city."));};
            main.postDelayed(timeout,12000);
            mgr.requestSingleUpdate(provider,listener,Looper.getMainLooper());
            tip(a,t("正在获取天气位置","Finding location"));
        }catch(RuntimeException e){cancel(a);tip(a,t("请打开系统定位或直接填写城市","Enable location or enter a city"));}
    }
    private static void selectPoint(Activity a,Location l){
        if(!WeatherReading.coordinates(l.getLatitude(),l.getLongitude())){
            tip(a,t("位置无效，请填写城市","Invalid fix. Choose a city."));return;
        }
        choose(a,POINT,Math.round(l.getLatitude()*10),Math.round(l.getLongitude()*10));
    }
    private static void choose(Activity a,String name,long lat,long lon){
        cancel(a);serial++;pending="";retry=0;
        SharedPreferences p=prefs(a);
        boolean same=!name.isEmpty()&&name.equals(p.getString("city",""))&&(!POINT.equals(name)||
            lat==p.getInt("lat10",Integer.MIN_VALUE)&&lon==p.getInt("lon10",Integer.MIN_VALUE));
        SharedPreferences.Editor e=p.edit().remove("lat10").remove("lon10").putString("city",name);
        if(!same)e.remove("at").remove("temp").remove("humid").remove("code").remove("place").remove("hours").remove("daylight");
        if(POINT.equals(name))e.putInt("lat10",(int)lat).putInt("lon10",(int)lon);
        if(!name.isEmpty()){
            for(String dir:new String[]{"wide.","tall."}){
                int style=DashFields.style(p,dir.startsWith("wide"));
                for(int i=12;i<=14;i++)e.putBoolean(dir+style+"."+i+".on",true);
            }
        }
        e.apply();
        if(!name.isEmpty()){tip(a,t("正在查询天气","Checking weather"));fetch(a,true);}
    }
    static JSONObject get(String url)throws Exception{
        URLConnection c=new URL(url).openConnection();c.setConnectTimeout(6500);c.setReadTimeout(6500);
        try(Scanner s=new Scanner(c.getInputStream(),"UTF-8")){return new JSONObject(s.useDelimiter("\\A").next());}
    }
    static WeatherReading parse(JSONObject weather,long now)throws Exception{
        JSONObject data=weather.getJSONObject("current");
        WeatherReading result=new WeatherReading(data.opt("weather_code"),data.opt("relative_humidity_2m"),
            data.opt("temperature_2m"),data.optString("time",""),now);
        if(!result.usable(now))throw new IOException("No recent weather measurements");
        return result;
    }
    static void store(SharedPreferences p,WeatherReading r,String place,JSONObject response){
        SharedPreferences.Editor e=p.edit().remove("code").remove("humid").remove("temp")
            .putString("hours",response.optString("hourly","")).putInt("daylight",response.optJSONObject("current").optInt("is_day",1)).putLong("at",r.observation).putString("place",place);
        if(r.code>=0)e.putInt("code",r.code);
        if(r.humidity>=0)e.putInt("humid",r.humidity);
        if(Float.isFinite(r.temperature))e.putFloat("temp",r.temperature);
        e.apply();
    }
    static void fetch(Context c,boolean explicit){
        Context app=c.getApplicationContext();SharedPreferences p=prefs(app);
        String name=p.getString("city","");long now=System.currentTimeMillis(),age=now-p.getLong("at",0);
        if(name.isEmpty()||pending.equals(name)||!explicit&&(SystemClock.elapsedRealtime()<retry||age>=0&&age<1800000&&p.contains("hours")))return;
        retry=SystemClock.elapsedRealtime()+300000;pending=name;int ticket=++serial;
        int lat=p.getInt("lat10",0),lon=p.getInt("lon10",0);
        new Thread(()->{
            try{
                double x=lat/10.,y=lon/10.;
                String place=t("附近","Nearby");
                if(!POINT.equals(name)){
                    JSONObject loc=get("https://geocoding-api.open-meteo.com/v1/search?count=1&language="+(Lang.en?"en":"zh")+"&name="+URLEncoder.encode(name,"UTF-8")).getJSONArray("results").getJSONObject(0);
                    x=loc.getDouble("latitude");y=loc.getDouble("longitude");place=loc.getString("name")+" "+loc.optString("country_code","");
                }
                if(ticket!=serial)return;
                if(!WeatherReading.coordinates(x,y))throw new IOException("Invalid place");
                JSONObject weather=get("https://api.open-meteo.com/v1/forecast?latitude="+x+"&longitude="+y+"&current=temperature_2m,relative_humidity_2m,weather_code,is_day&hourly=temperature_2m,weather_code,precipitation_probability,is_day&forecast_hours=9");
                WeatherReading reading=parse(weather,System.currentTimeMillis());
                String result=place;
                main.post(()->{
                    if(ticket!=serial)return;
                    pending="";
                    store(p,reading,result,weather);
                    if(explicit)tip(app,result+"  "+label(app));
                });
            }catch(Exception e){main.post(()->{
                if(ticket!=serial)return;
                pending="";
                if(ready(p)){
                    if(explicit)tip(app,t("刷新失败，暂用上次有效天气","Refresh failed. Showing last valid weather."));
                    return;
                }
                p.edit().remove("at").remove("code").remove("temp").remove("humid").remove("hours").remove("daylight").apply();
                if(explicit)tip(app,t("暂时无法获取天气，请检查城市或网络","Weather unavailable. Check city or network."));
            });}
        },"dashboard-weather").start();
    }
}

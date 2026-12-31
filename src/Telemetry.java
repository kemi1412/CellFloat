package cn.cellfloat.monitor;

import android.content.*;
import android.speech.tts.TextToSpeech;
import java.util.*;

final class Telemetry {
    final SharedPreferences p;
    final Context context;
    String deviceKey,key,warning="";
    long recorded,spoken;
    TextToSpeech voice;
    boolean ready;
    Telemetry(Context c,SharedPreferences prefs){context=c;p=prefs;}
    void select(String device){deviceKey=device+".";key="samples."+device;warning="";recorded=spoken=0;}
    void record(Protocol.Data d,long now,double speed){
        if(recorded==0||now-recorded>=5000){
            recorded=now;
            String rows=p.getString(key,"")+System.currentTimeMillis()+","+d.mv+","+d.ma+","+d.temperature+","+speed+","+d.delta+","+d.mean+","+d.hottest+";";
            int cut=rows.indexOf(';');
            if(rows.split(";").length>360)rows=rows.substring(cut+1);
            p.edit().putString(key,rows).apply();
        }
        String next="";
        if(d.soc<=p.getInt(deviceKey+"low",p.getInt("low",20)))next+=Lang.t("电量低","Low battery")+" ";
        if(d.delta>=p.getInt(deviceKey+"spread",p.getInt("spread",100)))next+=Lang.t("压差过大","High cell spread")+" ";
        if(d.temperature>=p.getInt(deviceKey+"hot",p.getInt("hot",55)))next+=Lang.t("温度高","High temperature");
        if(!next.equals(warning))spoken=0;
        warning=next;
        if(!p.getBoolean("voice",false)||next.isEmpty())return;
        if(voice==null){
            try{voice=new TextToSpeech(context,status->new android.os.Handler(context.getMainLooper()).post(()->ready=status==0));}catch(RuntimeException ignored){}
        }else if(ready&&(spoken==0||now-spoken>=90000)){
            voice.setLanguage(Lang.en?Locale.US:Locale.CHINA);
            voice.speak(next,TextToSpeech.QUEUE_FLUSH,null,"bms");
            spoken=now;
        }
    }
    void close(){if(voice!=null)voice.shutdown();}
}

package cn.cellfloat.monitor;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.content.Intent;
import android.location.LocationManager;
import android.provider.Settings;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Opened on demand. A GPS-only group never prompts the rider to pair a BMS. */
final class ReadingHelp {
    private final Main host;
    private final LinearLayout content;
    private final Dialog dialog;

    static int selected(Main host){
        return host.prefs.getInt(host.groupPrefix()+"mask",host.prefs.getInt("mask",ReadingGuide.ALL))&ReadingGuide.ALL;
    }
    static String overview(Main host,boolean on){
        if(!on)return t("可独立使用，无需连接保护板","Works without a BMS");
        int selected=selected(host),total=Integer.bitCount(selected);
        if(total==0)return t("还没选择读数  ·  去选择  ›","Choose fields  ›");
        Overlay overlay=Overlay.active;
        if(overlay==null)return t("正在启动浮窗","Starting overlay");
        int visible=Integer.bitCount(DisplayPolicy.available(overlay.bar.readings)&selected);
        if(visible<total&&host.prefs.getBoolean(DisplayPolicy.KEEP,false))
            return t("已获取 "+visible+"/"+total+" 项  ·  查看原因  ›",visible+"/"+total+" live  ·  See why  ›");
        if(visible==total)return t("已显示 "+total+" 项  ·  调整  ›",total+" active  ·  Edit  ›");
        if(visible==0)return t("等待读数  ·  查看原因  ›","Waiting  ·  See why  ›");
        return t("已显示 "+visible+"/"+total+" 项  ·  查看  ›",visible+"/"+total+" active  ·  Details  ›");
    }
    static void show(Main host){
        Overlay o=Overlay.active;
        int selected=selected(host);
        if(!Modes.allowed(host)||selected==0){host.showTab(2);return;}
        if(o==null){host.say(t("正在启动浮窗，请稍候","The overlay is starting."));return;}
        Monitor monitor=Monitor.active;
        Protocol.Data board=monitor==null?null:monitor.current();
        boolean system=TripSource.availableProvider(o.gps.lm,false)!=null;
        ReadingGuide g=new ReadingGuide(selected,DisplayPolicy.available(o.bar.readings),
                host.hasLocationPermission(),host.prefs.getBoolean("gpsEnabled",true),system,
                o.gpsReady&&o.gps.provider!=null,monitor!=null,board!=null,
                board!=null&&Double.isFinite(board.remainingAh));
        if(g.missing()==0){host.showTab(2);return;}
        new ReadingHelp(host,g);
    }
    private ReadingHelp(Main activity,ReadingGuide guide){
        host=activity;
        int pad=host.dp(21);
        dialog=new Dialog(host);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(.62f);
        content=host.box(false);
        content.setPadding(pad,pad,pad,pad);
        ScrollView scroll=new ScrollView(host);
        scroll.setBackground(host.glass(host.dark?0xff1a3147:0xffffffff,host.dark?0xff0c1829:0xffecf5fc,26));
        scroll.setClipToOutline(true);scroll.setVerticalScrollBarEnabled(false);scroll.addView(content);
        dialog.setContentView(scroll);
        int count=Integer.bitCount(selected(host)),live=count-Integer.bitCount(guide.missing());
        String progress=live+" / "+count;
        host.add(content,host.txt(t("悬浮窗   ·   已显示 "+progress,"OVERLAY   ·   "+progress+" active"),13,host.dark?Main.MINT:Main.TEAL,true),0);
        host.add(content,host.txt(t("等待读数","Waiting for data"),22,Main.INK,true),5);
        boolean first=true;
        for(ReadingGuide.Cause cause:ReadingGuide.Cause.values()){
            int mask=guide.fields(cause);
            if(mask==0)continue;
            if(!first){
                View line=new View(host);line.setMinimumHeight(host.dp(1));
                line.setBackgroundColor(host.dark?0x24ffffff:0x18102943);host.add(content,line,16);
            }
            first=false;
            StringBuilder list=new StringBuilder();
            for(int i=0;i<11;i++)if((mask&(1<<i))!=0){
                if(list.length()>0)list.append(t("、",", "));
                list.append(Protocol.labels[i]);
            }
            host.add(content,host.txt(list.toString(),15,host.dark?Main.MINT:Main.TEAL,true),14);
            explain(cause);
        }
        LinearLayout actions=host.box(true);
        host.split(actions,host.btn(t("关闭","Close"),false,v->dialog.dismiss()),0);
        host.split(actions,host.btn(t("选择信息","Edit fields"),true,v->{dialog.dismiss();host.showTab(2);}),10);
        host.add(content,actions,20);
        dialog.show();
        int width=host.getWindow().getDecorView().getWidth();
        if(width>0)window.setLayout(Math.min(host.dp(420),Math.round(width*.90f)),WindowManager.LayoutParams.WRAP_CONTENT);
        host.bringForward(dialog);
    }
    private void note(String zh,String en){host.add(content,host.txt(t(zh,en),14,Main.MUTED,false),6);}
    private void action(String zh,String en,Runnable work){
        host.add(content,host.btn(t(zh,en),false,v->{dialog.dismiss();work.run();}),9);
    }
    private void explain(ReadingGuide.Cause cause){
        switch(cause){
            case PERMISSION:
                note("骑行读数需要精准位置。只开大致位置可以查天气。","Ride readings require precise location. Approximate location works for weather.");
                action("允许精准定位","Allow precise location",()->host.setGps(true));break;
            case DISABLED:
                note("应用里的骑行定位已关闭。","Ride GPS is switched off in this app.");
                action("开启骑行定位","Turn on ride GPS",()->host.setGps(true));break;
            case SYSTEM:
                note("手机目前无法提供 GPS 定位。请检查系统定位开关。","GPS is unavailable. Check the phone’s location switch.");
                action("打开定位设置","Location settings",()->{if(!host.open(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))host.permissions();});break;
            case SUBSCRIPTION:
                note("应用还没开始接收定位。请保持此页面打开后重试。","The app has not started receiving locations. Retry with this page open.");
                action("重新接收定位","Retry GPS",()->host.setGps(true));break;
            case FIX:
                note("还没有足够准确的新定位。到开阔处等候，信号恢复后会自动显示。","Waiting for a recent, accurate fix. Readings return automatically when reception improves.");break;
            case SPEED:
                note("这次定位没提供有效速度。其他行程信息可以继续显示。","This fix has no usable speed. Other trip data can still appear.");break;
            case CONNECT:
                note("需要保护板提供数据。只看速度和行程可以不连接。","These fields need a BMS. Speed and trip readings work independently.");
                action("连接保护板","Connect a BMS",()->host.showTab(1));break;
            case MONITOR:
                note("正在等待保护板返回有效数据。可以在设备页查看连接状态。","Waiting for usable BMS data. Check the connection on Devices.");
                action("查看连接状态","View connection",()->host.showTab(1));break;
            case PARTIAL:
                note("保护板尚未返回所需的单体或容量数据。收到后会自动补齐。","Cell or capacity data is missing. These fields appear when the board reports it.");break;
            case CONSUMPTION:
                note("还没有可用的能耗估算。需要有效的骑行和电池数据。","An estimate needs usable ride and battery consumption data.");break;
        }
    }
}

package cn.cellfloat.monitor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

final class NavLaunch {
    static final String PKG="com.autonavi.minimap";
    static String[] args(String name,int display,int user,boolean fullscreen){
        if(display<=0||user<0||name==null||name.isEmpty()||name.contains("/")||name.indexOf(0)>=0)
            throw new IllegalArgumentException("无效高德入口或副屏");
        ArrayList<String> out=new ArrayList<>(Arrays.asList("/system/bin/am","start","--user",
            Integer.toString(user),"--display",Integer.toString(display)));
        if(fullscreen){out.add("--windowingMode");out.add("1");}
        out.addAll(Arrays.asList("-f","0x10000000","-a","android.intent.action.MAIN","-n",PKG+"/"+name));
        return out.toArray(new String[0]);
    }
    static boolean missing(String message){
        String s=message.toLowerCase(Locale.ROOT);
        return s.contains("unable to resolve")||s.contains("does not exist")||s.contains("error type 3");
    }
    static boolean failed(int exit,String message){
        String s=message.toLowerCase(Locale.ROOT);
        return exit!=0||s.contains("error:")||s.contains("exception")||s.contains("permission denial")||missing(message);
    }
}

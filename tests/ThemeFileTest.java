package cn.cellfloat.monitor;
import java.io.*;
import java.util.*;
public class ThemeFileTest {
    static Map<String,Object> read(byte[] data)throws Exception{return ThemeFile.decode(new ByteArrayInputStream(data));}
    static void reject(String value)throws Exception{
        try{read(value.getBytes("UTF-8"));throw new AssertionError(value.substring(0,10));}
        catch(IOException valid){}
    }
    public static void main(String[] args)throws Exception{
        Map<String,Object> m=new HashMap<>();
        m.put("shared.theme",8);m.put("land",4);m.put("portrait",1);
        m.put("fx.mode",4);m.put("fx.speed",84);m.put("fx.alpha",31);m.put("fx.count",54);m.put("fx.clear",true);
        m.put("cockpit",3);m.put("cabinDial.3",16);m.put("cabin.follow",1);m.put("wide.4.8.flow.11.width.x",.44f);m.put("tall.1.2.v6.10.300.x",.1f);
        m.put("priority.15",5);m.put("tall.1.8.flow.8.width.x",.72f);m.put("tall.1.8.flow.8.height.y",.41f);
        for(String bad:new String[]{"rim.width=9","rim.width=101","rim.flow=201","rim.beat=-1","rim.level=101","rim.style=13","rim.motion=37","rim.motion=0"})reject(new String(ThemeFile.encode(m),"UTF-8")+bad);
        for(int i=1;i<=MotionArt.LAST;i++){m.put("rim.motion",i);if(!m.equals(read(ThemeFile.encode(m))))throw new AssertionError();}
        m.put("rim.beat",0);m.put("rim.flow",200);m.put("rim.width",72);m.put("rim.style",8);m.put("rim.level",92);
        for(int id=0;id<=165;id++){
            m.put("pet",id);
            if(!Integer.valueOf(id==4?0:id).equals(read(ThemeFile.encode(m)).get("pet")))throw new AssertionError("pet "+id);
        }
        m.remove("pet");
        reject(new String(ThemeFile.encode(m),"UTF-8")+"speedDial="+(SpeedDial.LAST+1));
        for(int i=0;i<=SpeedDial.LAST;i++){
            m.put("speedDial",i);
            if(!m.equals(read(ThemeFile.encode(m))))throw new AssertionError("dial "+i);
        }
        m.put("wide.4.8.v6.8.322.x",0.31f);m.put("tall.1.3.on",true);
        m.put("card.14.line",-1);m.put("cards.gradient",42);
        for(int i=0;i<ThemeFile.tuning.length;i++)m.put("cards."+ThemeFile.tuning[i],ThemeFile.max[i]);
        byte[] data=ThemeFile.encode(m);
        if(!m.equals(read(data)))throw new AssertionError("round trip");
        for(String k:new String[]{"city","keyguard","lat10","lastMap","wide.1.8.on","uri0"})m.put(k,true);
        if(!Arrays.equals(data,ThemeFile.encode(m)))throw new AssertionError("private data");
        String file=new String(data,"UTF-8");
        for(String k:new String[]{"fx.mode=16","fx.clear=1","fx.count=161","cockpit=4","cabinDial.4=1","tall.1.8.flow.12.x=0.3","priority.16=3","priority.1=6","tall.1.8.flow.8.x=1.5","cards.angle=361","city=0","wide.4.7.v6.3.22.x=NaN","land=2","tall.1.1.on=1","wide.0.8.size=100","cards.blur=11","card.15.color=4","pet=4","pet=166"})reject(file+k);
        reject(file.replace("/1","/2"));reject(file+new String(new char[ThemeFile.MAX]));
        for(String sample:new String[]{"Jade","Sunset","Neon","Pulse"}){
            Map<String,Object> example=read(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("themes/"+sample+".cftheme")));
            if(!example.equals(read(ThemeFile.encode(example))))throw new AssertionError(file);
        }
        System.out.println("Theme round trip, scope, private fields, validation and size limit passed");
    }
}

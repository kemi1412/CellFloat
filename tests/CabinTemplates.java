package cn.cellfloat.monitor;
import java.util.*;
import java.io.*;
import java.util.zip.*;
public class CabinTemplates {
    public static void main(String[] args)throws Exception{
        String[] names={"","樱落暮光","霓虹竞速","极光双翼"};
        try(ZipOutputStream z=new ZipOutputStream(new FileOutputStream(args[0]))){
            for(int mode=1;mode<=3;mode++){
                Map<String,Object> map=new HashMap<>();
                map.put("shared.theme",8);map.put("scenery",CabinArt.scenes[mode]);map.put("cockpit",mode);
                map.put("portrait",4);map.put("land",4);map.put("dialRange",120);
                map.put("pet",mode==1?39:mode==2?44:40);
                map.put("fx.mode",mode==1?4:mode==2?1:14);
                map.put("fx.clear",false);map.put("fx.count",42);map.put("fx.speed",70);map.put("fx.alpha",33);
                map.put("cabin.follow",1);map.put("rim.style",12);map.put("rim.level",46);
                map.put("rim.width",44);map.put("rim.motion",mode==1?33:mode==2?29:28);
                for(String side:new String[]{"wide.4.","tall.4."}){
                    for(int i=0;i<15;i++)map.put(side+i+".on",true);
                    map.put(side+"15.enabled6",true);
                }
                byte[] data=ThemeFile.encode(map);
                if(!map.equals(ThemeFile.decode(new ByteArrayInputStream(data))))throw new AssertionError();
                z.putNextEntry(new ZipEntry(names[mode]+".cftheme"));z.write(data);z.closeEntry();
            }
        }
    }
}

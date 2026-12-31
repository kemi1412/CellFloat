package cn.cellfloat.monitor;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/** Portable appearance only. No paths, strings, identifiers, commands or app permissions. */
final class ThemeFile {
    static final String HEADER="CellFloat.Theme/1";
    static final int MAX=524288;
    static final String[] tuning={"radius","border","borderAlpha","highlight","angle","gradient","content","offsetX","offsetY","tilt","title","unit"};
    static final int[] min={0,0,0,0,0,0,60,-15,-15,-15,0,0};
    static final int[] max={250,500,100,250,360,100,110,15,15,15,1,1};
    static final int[] defaults={100,100,100,100,45,100,100,0,0,0,1,1};
    static final Pattern CARD=Pattern.compile("(?:cards|card\\.(?:[0-9]|1[0-4]))\\.([a-zA-Z]+)");
    static final Pattern FIELD=Pattern.compile("(?:wide|tall)\\.[0-5]\\.(?:[0-9]|1[0-5])\\.(on|enabled6|ink|alpha|size|v6\\.(?:[0-9]|1[01])\\.(?:[0-9]{1,5}\\.)?(?:x|y|size))");
    static int[] range(String k){
        if(k.matches("priority\\.(?:[0-9]|1[0-5])"))return new int[]{1,5};
        if(k.matches("(?:wide|tall)\\.[0-5]\\.8\\.flow\\.(?:[0-9]|1[01])\\.(?:x|y|width\\.x|height\\.y)"))return new int[]{0,1};
        switch(k){
            case "fx.mode":return new int[]{0,15};
            case "fx.count":return new int[]{25,160};
            case "fx.speed":return new int[]{30,180};
            case "fx.alpha":return new int[]{15,100};
            case "fx.clear":return new int[]{0,1};
            case "cabin.follow":return new int[]{0,1};
            case "cockpit":return new int[]{0,3};
            case "cabinDial.1":case "cabinDial.2":case "cabinDial.3":return new int[]{0,SpeedDial.LAST};
            case "shared.theme":return new int[]{0,8};
            case "scenery":return new int[]{0,6};
            case "land":case "portrait":return new int[]{0,5};
            case "pet":return new int[]{0,165};
            case "speedDial":return new int[]{0,SpeedDial.LAST};
            case "rim.motion":return new int[]{1,MotionArt.LAST};
            case "rim.style":return new int[]{0,12};
            case "rim.width":return new int[]{10,100};
            case "rim.flow":case "rim.beat":return new int[]{0,200};
            case "rim.level":return new int[]{0,100};
            case "light.mode":return new int[]{0,2};
            case "light.level":return new int[]{0,100};
            case "light.watts":return new int[]{1,300};
            case "light.low":return new int[]{0,50};
            case "light.fast":return new int[]{0,120};
            case "dialRange":return new int[]{60,180};
            case "opacity":case "skyOpacity":return new int[]{0,100};
            case "diy.margin":case "diy.gap":return new int[]{0,200};
        }
        Matcher m=CARD.matcher(k);
        if(m.matches()){
            String f=m.group(1);
            for(int i=0;i<tuning.length;i++)if(f.equals(tuning[i]))return new int[]{min[i],max[i]};
            switch(f){
                case "color":case "end":case "line":return new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE};
                case "blur":return new int[]{0,10};
                case "opacity":return new int[]{0,100};
                case "glass":return new int[]{0,1};
            }
        }
        m=FIELD.matcher(k);
        if(m.matches()){
            String f=m.group(1);
            if(f.endsWith("size"))return new int[]{40,220};
            if(f.equals("alpha"))return new int[]{5,100};
            if(f.equals("ink"))return new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE};
            return new int[]{0,1};
        }
        return null;
    }
    static boolean scoped(String key,Map<String,?> map){
        for(String axis:new String[]{"wide","tall"})if(key.startsWith(axis+"."))
            return key.startsWith(axis+"."+map.get(axis.equals("wide")?"land":"portrait")+".");
        return true;
    }
    static Object value(String k,String raw)throws IOException{
        int[] bounds=range(k);
        if(bounds==null)throw new IOException();
        if(k.equals("fx.clear")||k.endsWith(".on")||k.endsWith(".enabled6")){
            if(!raw.equals("true")&&!raw.equals("false"))throw new IOException();
            return Boolean.valueOf(raw);
        }
        if(k.endsWith(".x")||k.endsWith(".y")){
            float f=Float.parseFloat(raw);
            if(!(f>=0&&f<=1))throw new IOException();
            return f;
        }
        int n=Integer.parseInt(raw);
        if(k.equals("pet")&&n==4)throw new IOException();
        if(n<bounds[0]||n>bounds[1]||k.equals("dialRange")&&n%60!=0)throw new IOException();
        return n;
    }
    static byte[] encode(Map<String,?> map)throws IOException{
        StringBuilder text=new StringBuilder(HEADER).append('\n');
        for(String k:new TreeSet<>(map.keySet())){
            if(range(k)==null||!scoped(k,map))continue;
            Object v=map.get(k);
            if(k.equals("pet")&&Integer.valueOf(4).equals(v))v=0;
            text.append(k).append('=').append(value(k,String.valueOf(v))).append('\n');
        }
        byte[] bytes=text.toString().getBytes(StandardCharsets.UTF_8);
        decode(new ByteArrayInputStream(bytes));
        return bytes;
    }
    static Map<String,Object> decode(InputStream in)throws IOException{
        ByteArrayOutputStream raw=new ByteArrayOutputStream();
        byte[] buffer=new byte[4096];
        for(int n;(n=in.read(buffer))!=-1;){
            if(raw.size()+n>MAX)throw new IOException();
            raw.write(buffer,0,n);
        }
        BufferedReader reader=new BufferedReader(new StringReader(raw.toString("UTF-8")));
        if(!HEADER.equals(reader.readLine()))throw new IOException();
        Map<String,Object> map=new HashMap<>();
        try{
            for(String line;(line=reader.readLine())!=null;){
                int i=line.indexOf('=');
                if(i<1||line.length()>96||map.size()>=12000)throw new IOException();
                String k=line.substring(0,i);
                if(map.put(k,value(k,line.substring(i+1)))!=null)throw new IOException();
            }
        }catch(NumberFormatException invalid){throw new IOException(invalid);}
        if(!map.containsKey("shared.theme")||!map.containsKey("portrait")||!map.containsKey("land"))throw new IOException();
        for(String k:map.keySet())if(!scoped(k,map))throw new IOException();
        return map;
    }
}

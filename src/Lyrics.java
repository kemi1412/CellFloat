package cn.cellfloat.monitor;
import java.util.*;
import java.util.regex.*;

final class Lyrics {
    private final TreeMap<Integer,String> lines=new TreeMap<>();
    private static final Pattern TIME=Pattern.compile("\\[(\\d{1,3}):([0-5]\\d)(?:[.:](\\d{1,3}))?\\]");
    private static final Pattern OFFSET=Pattern.compile("(?i)\\[offset:([+-]?\\d{1,7})\\]");
    Lyrics(String raw){
        Matcher offset=OFFSET.matcher(raw);
        int shift=offset.find()?Integer.parseInt(offset.group(1)):0;
        for(String line:raw.split("\\r?\\n")){
            Matcher m=TIME.matcher(line);
            int end=line.lastIndexOf(']')+1;
            while(m.find()&&lines.size()<8000){
                int ms=Integer.parseInt(((m.group(3)==null?"":m.group(3))+"000").substring(0,3));
                int time=(Integer.parseInt(m.group(1))*60+Integer.parseInt(m.group(2)))*1000+ms-shift;
                lines.put(time,line.substring(end).trim());
            }
        }
    }
    Integer key(int position){return lines.floorKey(position);}
    // A drag is relative to the playing line, even when it starts above or below it.
    int seekLine(int origin,int delta,int duration){
        if(delta==0||lines.isEmpty())return origin;
        Integer at=key(origin);
        if(at==null&&delta<0)return 0;
        while(delta!=0){
            Integer next=at==null?lines.firstKey():delta>0?lines.higherKey(at):lines.lowerKey(at);
            if(next==null)return delta<0?0:Math.min(duration-1,Math.max(0,at));
            at=next;
            delta+=delta>0?-1:1;
        }
        return Math.max(0,Math.min(duration-1,at));
    }
    void window(Integer key,String[] out){
        Arrays.fill(out,"");
        int mid=out.length/2;
        Integer prev=key,next=key;
        if(key!=null)out[mid]=lines.get(key);
        for(int i=1;i<=mid;i++){
            if(prev!=null)prev=lines.lowerKey(prev);
            if(prev!=null)out[mid-i]=lines.get(prev);
            if(next!=null)next=lines.higherKey(next);
            else if(i==1&&!lines.isEmpty())next=lines.firstKey();
            if(next!=null)out[mid+i]=lines.get(next);
        }
    }
    boolean empty(){return lines.isEmpty();}
    String at(int position){
        Map.Entry<Integer,String> line=lines.floorEntry(position);
        return line==null?"":line.getValue();
    }
}

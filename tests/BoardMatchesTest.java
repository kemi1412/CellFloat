package cn.cellfloat.monitor;
import java.util.*;
import static cn.cellfloat.monitor.BoardMatches.*;

public final class BoardMatchesTest {
    static int n;
    static void check(boolean b){if(!b)throw new AssertionError("scan "+n);n++;}
    public static void main(String[] args){
        final String a="10:00:00:00:00:0A",b="10:00:00:00:00:0B",c="10:00:00:00:00:0C",d="10:00:00:00:00:0D";
        BoardMatches list=new BoardMatches();
        list.remember(c,"蓝车",Protocol.JK);list.remember(c,"旧备注",Protocol.OLD);
        check(list.size()==0&&list.visible("",false,0).isEmpty());
        list.observe(a,null,0,-30);
        check(list.visible("",true,0).isEmpty());
        list.observe(b,"JBD-SP04S034",FF00,-72);
        list.observe(c,"Rider",0,-79);list.observe(d,"Headphones",0,-11);
        check(list.size()==4);
        check(list.visible("",false,3).get(0).address.equals(c));
        check(list.visible("蓝车",true,2).get(0).saved==Protocol.JK);
        check(list.visible("旧备注",false,2).isEmpty());
        check(list.visible("00:0b",true,1).get(0).name.equals("JBD-SP04S034"));
        check(list.visible("00-0b",true,1).get(0).address.equals(b));
        check(list.visible("jbd sp04",true,1).get(0).address.equals(b));
        check(list.visible("HEAD",false,1).size()==1&&list.visible("HEAD",true,1).size()==0);
        Entry item=list.visible("00:0a",false,3).get(0);
        list.observe(a.toLowerCase(Locale.ROOT),"JK-B2A24S",FFE0,-80);
        list.observe(a,"",0,-60);
        check(item.name.equals("JK-B2A24S")&&item.rssi==-60&&item.services==FFE0);
        check(list.visible("000a",true,0).get(0)==item&&list.size()==4);
        check(list.visible("",true,0).size()==3);
        check(list.visible("",true,3).get(1).address.equals(b));
        check(list.visible("",true,0).get(1).address.equals(a));
        check(fromName("ANT-BMS")==6&&fromName("ANT BLE")==6&&fromName("ANTENNA")==0);
        check(fromName("JK_PB2A")==1&&fromName("嘉佰达")==FF00&&fromName("Xiaoxiang BMS")==FF00);
        check(fromName("DALY-BMS")==FFF0&&fromName("达锂")==FFF0&&fromName("极空")==1);
        check(fromName("蚂蚁")==6&&fromName("小象BMS")==FF00);
        check(clean(null).isEmpty()&&clean(" X\u202e\nY ").equals("XY"));
        list.observe(d,"Other",FFE0,-89);
        check(list.visible("000D",true,4).get(0).candidates()==FFE0);
        list.observe(d,"JBD",0,-90);
        check(list.visible("000D",true,4).get(0).candidates()==(FFE0|FF00));
        StringBuilder longName=new StringBuilder();for(int i=0;i<50;i++)longName.append("🔋");
        String clipped=clean(longName.toString());
        check(clipped.codePointCount(0,clipped.length())==44&&clipped.length()==88);
        check(list.visible("nothing",false,0).size()==0);
        System.out.println(n+" device selection and discovery checks passed");
    }
}

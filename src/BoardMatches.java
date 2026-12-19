package cn.cellfloat.monitor;

import java.util.*;

/** Service IDs suggest a protocol family only. Never start a connection based on a name or UUID. */
final class BoardMatches {
    static final int FFE0=7, FF00=1<<Protocol.JBD, FFF0=1<<Protocol.DALY;
    static String clean(String name){
        if(name==null)return "";
        String s=name.replaceAll("[\\p{Cntrl}\\p{Cf}]","").trim();
        if(s.codePointCount(0,s.length())>44)s=s.substring(0,s.offsetByCodePoints(0,44));
        return s;
    }
    static String fold(String text){
        return text.toUpperCase(Locale.ROOT).replaceAll("[:.\\s_-]","");
    }
    static int fromName(String raw){
        String s=fold(raw);
        if(s.startsWith("JBD")||s.startsWith("XIAOXIANG")||s.contains("嘉佰达")||s.contains("嘉百达")||s.contains("小象BMS"))return FF00;
        if(s.startsWith("DALY")||s.contains("达锂"))return FFF0;
        if(s.startsWith("JKB")||s.startsWith("JKPB")||s.contains("极空"))return 1<<Protocol.JK;
        if(s.startsWith("ANTBMS")||s.startsWith("ANTBLE")||s.contains("蚂蚁"))return (1<<Protocol.ANT)|(1<<Protocol.OLD);
        return 0;
    }
    static final class Entry {
        final String address;
        final long id;
        String name="",note="";
        int services,rssi,saved=-1;
        Entry(String address,long id){this.address=address;this.id=id;}
        int candidates(){
            int byName=fromName(name);
            if(services==0)return byName;
            if(byName==0)return services;
            int shared=services&byName;
            return shared==0?services|byName:shared;
        }
        boolean likely(){return saved>=0||candidates()!=0||fold(name).contains("BMS");}
        int priority(int mode){
            if(saved>=0)return 0;
            if((candidates()&(1<<mode))!=0)return 1;
            return likely()?2:3;
        }
        boolean matches(String key){
            return key.isEmpty()||fold(name).contains(key)||fold(note).contains(key)||fold(address).contains(key);
        }
    }
    private final Map<String,Entry> known=new LinkedHashMap<>();
    private final Set<String> seen=new HashSet<>();
    private Entry entry(String mac){
        String key=mac.toUpperCase(Locale.ROOT);
        Entry found=known.get(key);
        if(found==null){found=new Entry(key,known.size());known.put(key,found);}
        return found;
    }
    void remember(String mac,String title,int mode){
        Entry e=entry(mac);
        if(e.saved<0){e.saved=mode;e.note=clean(title);}
    }
    void observe(String mac,String name,int services,int rssi){
        Entry e=entry(mac);seen.add(e.address);
        String n=clean(name);if(!n.isEmpty())e.name=n;
        e.services|=services;e.rssi=rssi;
    }
    int size(){return seen.size();}
    List<Entry> visible(String query,boolean candidatesOnly,int mode){
        String key=fold(query);
        List<Entry> found=new ArrayList<>();
        for(Entry e:known.values())if(seen.contains(e.address)&&(!candidatesOnly||e.likely())&&e.matches(key))found.add(e);
        // Keep equal-priority rows stable when the signal varies.
        found.sort(Comparator.comparingInt(e->e.priority(mode)));
        return found;
    }
}

package cn.cellfloat.monitor;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/** Successful connections, not connection attempts, advance the recent device. */
public final class DeviceStore {
    private static final Object LOCK=new Object();
    private static final String HISTORY="deviceHistory",MIGRATED="deviceHistoryMigrated",LAST="deviceLast";
    private final SharedPreferences prefs;

    public static final class Device {
        public final String mac,name,note;
        public final int mode;
        /** Wall-clock milliseconds; zero means a migrated, unverified record. */
        public final long lastConnected;
        private Device(int mode,String mac,String name,String note,long lastConnected){
            this.mode=mode;this.mac=mac;this.name=clean(name,60);this.note=clean(note,80);
            this.lastConnected=Math.max(0,lastConnected);
        }
        public String title(){return !note.isEmpty()?note:!name.isEmpty()?name:mac;}
        public String key(){return mode+":"+mac;}
    }

    public DeviceStore(Context context){
        prefs=context.getApplicationContext().getSharedPreferences("ui",Context.MODE_PRIVATE);
        synchronized(LOCK){migrate();}
    }

    /** Returns detached snapshots, most recently validated first. */
    public List<Device> all(){synchronized(LOCK){return read();}}

    /** Returns null when no device has yet supplied a valid state frame. */
    public Device last(){
        synchronized(LOCK){
            for(Device d:read())if(d.lastConnected>0)return d;
            return null;
        }
    }

    public Device find(int mode,String mac){
        String address=address(mac);if(address==null)return null;
        synchronized(LOCK){for(Device d:read())if(d.mode==mode&&d.mac.equals(address))return d;return null;}
    }

    /** Call only after the protocol decoder accepts an actual state frame. */
    public void connected(int mode,String mac,String name){
        String address=address(mac);if(mode<0||mode>2||address==null)return;
        synchronized(LOCK){
            List<Device> list=read();Device old=null;
            for(Device d:list)if(d.mode==mode&&d.mac.equals(address)){old=d;break;}
            if(old!=null)list.remove(old);
            String label=clean(name,60);if(label.isEmpty()&&old!=null)label=old.name;
            long time=Math.max(1,System.currentTimeMillis());
            // Keep newest-first ordering even if the phone clock moved backwards.
            for(Device d:list)if(d.lastConnected>=time&&d.lastConnected<Long.MAX_VALUE)time=d.lastConnected+1;
            list.add(new Device(mode,address,label,old==null?"":old.note,time));
            write(list,prefs.edit());
        }
    }

    public void markConnected(int mode,String mac,String name){connected(mode,mac,name);}

    /** Editing a note never creates a device or changes successful-connect time. */
    public void note(Device device,String value){
        if(device==null)return;
        synchronized(LOCK){
            List<Device> list=read();
            for(int i=0;i<list.size();i++){
                Device d=list.get(i);if(d.key().equals(device.key())){
                    list.set(i,new Device(d.mode,d.mac,d.name,value,d.lastConnected));
                    write(list,prefs.edit());return;
                }
            }
        }
    }

    public void remove(Device device){
        if(device==null)return;
        synchronized(LOCK){
            List<Device> list=read();
            for(int i=list.size()-1;i>=0;i--)if(list.get(i).key().equals(device.key()))list.remove(i);
            write(list,prefs.edit());
        }
    }

    private void migrate(){
        boolean done=false;try{done=prefs.getBoolean(MIGRATED,false);}catch(ClassCastException ignored){}
        if(done)return;
        List<Device> list=read();
        for(int mode=0;mode<3;mode++){
            String mac=address(string("mac"+mode,""));if(mac==null)continue;
            boolean exists=false;for(Device d:list)if(d.mode==mode&&d.mac.equals(mac)){exists=true;break;}
            // The old app saved on selection, so these records have no success proof.
            if(!exists)list.add(new Device(mode,mac,string("name"+mode,""),"",0));
        }
        SharedPreferences.Editor edit=prefs.edit().putBoolean(MIGRATED,true);
        for(int mode=0;mode<3;mode++)edit.remove("mac"+mode).remove("name"+mode);
        write(list,edit);
    }

    private List<Device> read(){
        LinkedHashMap<String,Device> unique=new LinkedHashMap<>();
        String raw=string(HISTORY,"[]");
        try{
            if(raw.length()>1024*1024)throw new JSONException("history too large");
            JSONArray array=new JSONArray(raw);
            for(int i=0;i<array.length();i++){
                JSONObject o=array.optJSONObject(i);if(o==null)continue;
                int mode=o.optInt("mode",-1);String mac=address(o.optString("mac",""));
                if(mode<0||mode>2||mac==null)continue;
                Device d=new Device(mode,mac,o.optString("name",""),o.optString("note",""),o.optLong("lastConnected",0));
                Device old=unique.get(d.key());
                if(old==null)unique.put(d.key(),d);
                else{
                    Device newer=d.lastConnected>old.lastConnected?d:old,other=newer==d?old:d;
                    unique.put(d.key(),new Device(mode,mac,newer.name.isEmpty()?other.name:newer.name,
                        newer.note.isEmpty()?other.note:newer.note,newer.lastConnected));
                }
            }
        }catch(Exception ignored){
            // Leave the damaged source in prefs until an explicit mutation; write() backs it up.
        }
        List<Device> list=new ArrayList<>(unique.values());sort(list);return list;
    }

    private void write(List<Device> list,SharedPreferences.Editor edit){
        sort(list);JSONArray array=new JSONArray();Device recent=null;
        for(Device d:list){
            try{
                JSONObject o=new JSONObject();o.put("mac",d.mac);o.put("name",d.name);o.put("note",d.note);
                o.put("mode",d.mode);o.put("lastConnected",d.lastConnected);array.put(o);
                if(recent==null&&d.lastConnected>0)recent=d;
            }catch(JSONException ignored){}
        }
        String old=string(HISTORY,"[]");
        try{new JSONArray(old);}catch(Exception ex){
            if(!prefs.contains("deviceHistoryCorrupt")&&old.length()<=1024*1024)edit.putString("deviceHistoryCorrupt",old);
        }
        edit.putString(HISTORY,array.toString());
        if(recent==null)edit.remove(LAST);else edit.putString(LAST,recent.key());
        if(list.isEmpty())edit.putBoolean("autoConnect",false);
        edit.apply();
    }

    private String string(String key,String fallback){try{return prefs.getString(key,fallback);}catch(ClassCastException ex){return fallback;}}
    private static String address(String mac){
        if(mac==null)return null;String result=mac.trim().toUpperCase(Locale.ROOT);
        return result.matches("[0-9A-F]{2}(:[0-9A-F]{2}){5}")?result:null;
    }
    private static String clean(String value,int limit){
        if(value==null)return "";
        String s=value.replaceAll("[\\p{Cntrl}\\p{Cf}]","").trim();
        int count=s.codePointCount(0,s.length());return count>limit?s.substring(0,s.offsetByCodePoints(0,limit)):s;
    }
    private static void sort(List<Device> list){
        Collections.sort(list,new Comparator<Device>(){
            public int compare(Device a,Device b){int time=Long.compare(b.lastConnected,a.lastConnected);return time!=0?time:a.key().compareTo(b.key());}
        });
    }
}

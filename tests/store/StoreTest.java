package cn.cellfloat.monitor;
import android.content.*;import java.util.*;
public final class StoreTest{
 static int n;static void ok(boolean b){if(!b)throw new AssertionError("store check "+n);n++;}
 static final class Memory extends Context implements SharedPreferences {
  final Map<String,Object> map=new HashMap<>();public SharedPreferences getSharedPreferences(String n,int m){return this;}
  public String getString(String k,String f){return map.containsKey(k)?(String)map.get(k):f;}
  public boolean getBoolean(String k,boolean f){return map.containsKey(k)?(Boolean)map.get(k):f;}
  public boolean contains(String k){return map.containsKey(k);}
  public Editor edit(){return new Editor(){Map<String,Object> changed=new HashMap<>();Set<String> removed=new HashSet<>();
   public Editor putString(String k,String v){changed.put(k,v);return this;}public Editor putBoolean(String k,boolean v){changed.put(k,v);return this;}
   public Editor remove(String k){removed.add(k);return this;}public void apply(){for(String k:removed)map.remove(k);map.putAll(changed);}};}
 }
 public static void main(String[] args){
  Memory m=new Memory();m.map.put("mac0","aa:bb:cc:dd:ee:01");m.map.put("name0","Old JK");
  DeviceStore a=new DeviceStore(m);ok(a.all().size()==1);ok(a.last()==null);ok(!m.contains("mac0"));
  a.connected(0,"aa:bb:cc:dd:ee:01","JK");ok(a.last()!=null);ok(a.last().mac.equals("AA:BB:CC:DD:EE:01"));
  DeviceStore b=new DeviceStore(m);b.note(b.last(),"Commuter");ok(a.last().title().equals("Commuter"));
  a.connected(1,"aa:bb:cc:dd:ee:02","ANT");ok(b.last().mode==1);ok(a.all().size()==2);
  a.connected(1,"aa:bb:cc:dd:ee:02","ANT renamed");ok(a.all().size()==2);ok(b.last().name.equals("ANT renamed"));
  b.remove(b.last());ok(a.last().mode==0);ok(a.last().title().equals("Commuter"));
  m.map.put("autoConnect",true);b.remove(a.last());ok(a.all().isEmpty());ok(!m.getBoolean("autoConnect",true));
  m.map.put("deviceHistory","malformed");ok(a.all().isEmpty());a.connected(2,"aa:bb:cc:dd:ee:03","Legacy");ok(a.last().mode==2);ok(m.getString("deviceHistoryCorrupt","").equals("malformed"));
  a.connected(-1,"aa:bb:cc:dd:ee:04","Bad");a.connected(0,"invalid","Bad");ok(a.all().size()==1);
  for(int i=0;i<150;i++)a.connected(i%3,String.format("00:11:22:33:44:%02X",i),"BMS"+i);
  ok(a.all().size()==151);ok(a.last().name.equals("BMS149"));
  System.out.println(n+" device-store checks passed");
 }
}

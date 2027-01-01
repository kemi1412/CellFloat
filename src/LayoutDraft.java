package cn.cellfloat.monitor;

import java.util.*;

/** Editor-only overrides. Null means use automatic placement even if a saved key exists. */
final class LayoutDraft {
    interface Sink { void write(String key,Number value); }
    private final Map<String,Number> pending=new HashMap<>();
    boolean dirty(){return !pending.isEmpty();}
    Runnable checkpoint(){
        Map<String,Number> before=new HashMap<>(pending);
        return ()->{pending.clear();pending.putAll(before);};
    }
    void move(String prefix,float x,float y){
        pending.put(prefix+"x",x);pending.put(prefix+"y",y);
    }
    void resize(String key,int size){pending.put(key,size);}
    float coordinate(String key,float saved,float automatic){
        Number n=pending.get(key);
        return n!=null?n.floatValue():pending.containsKey(key)?automatic:saved;
    }
    int size(String key,int saved){
        Number n=pending.get(key);
        return n!=null?n.intValue():pending.containsKey(key)?100:saved;
    }
    void pendingDial(String key,Float value){pending.put(key,value);}
    void resetField(String position,String size){
        pending.put(position+"x",null);pending.put(position+"y",null);pending.put(size,null);
    }
    void reset(String base,int theme,Set<String> saved){
        Set<String> keys=new HashSet<>(saved);
        keys.addAll(pending.keySet());
        for(String k:keys){
            if(!k.startsWith(base))continue;
            int end=k.indexOf('.',base.length());
            if(end<0)continue;
            String field=k.substring(end+1);
            if(field.startsWith("flow."+theme+".")||theme<=8&&field.equals("size")||field.startsWith("v6."+theme+".")&&
                (field.endsWith(".x")||field.endsWith(".y")||field.endsWith(".size")))pending.put(k,null);
        }
    }
    void discardSet(String base){pending.keySet().removeIf(k->k.startsWith(base));}
    void apply(Sink sink){
        for(Map.Entry<String,Number> entry:pending.entrySet())sink.write(entry.getKey(),entry.getValue());
        pending.clear();
    }
}

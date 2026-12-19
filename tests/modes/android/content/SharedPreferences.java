package android.content;
import java.util.*;
public class SharedPreferences {
    private final Map<String,Object> values=new HashMap<>();
    public long getLong(String name,long fallback){return (Long)values.getOrDefault(name,fallback);}
    public boolean getBoolean(String name,boolean fallback){return (Boolean)values.getOrDefault(name,fallback);}
    public SharedPreferences edit(){return this;}
    public SharedPreferences remove(String name){values.remove(name);return this;}
    public SharedPreferences putBoolean(String name,boolean v){values.put(name,v);return this;}
    public SharedPreferences putLong(String name,long v){values.put(name,v);return this;}
    public void apply(){}
}

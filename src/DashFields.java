package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import java.util.Map;
import static cn.cellfloat.monitor.DashLayout.*;

/** The display page and the editor share the same per-orientation selection. */
final class DashFields {
    static String base(boolean wide,int style){return (wide?"wide.":"tall.")+style+".";}
    static int style(SharedPreferences p,boolean wide){
        String key=wide?"land":"portrait";
        if(p.contains(key))return safePreset(p.getInt(key,DEFAULT_SET));
        // Older versions never wrote the implicit Daily preset. Carry its manual
        // overrides forward without changing Daily or replacing an existing All edit.
        String from=base(wide,0),to=base(wide,DEFAULT_SET);
        SharedPreferences.Editor edit=p.edit().putInt(key,DEFAULT_SET);
        for(Map.Entry<String,?> item:p.getAll().entrySet()){
            if(!item.getKey().startsWith(from))continue;
            String dest=to+item.getKey().substring(from.length());
            if(p.contains(dest))continue;
            Object v=item.getValue();
            if(v instanceof Boolean)edit.putBoolean(dest,(Boolean)v);
            else if(v instanceof Integer)edit.putInt(dest,(Integer)v);
            else if(v instanceof Float)edit.putFloat(dest,(Float)v);
        }
        edit.apply();
        return DEFAULT_SET;
    }
    static boolean shown(SharedPreferences p,String base,int style,int id){
        return p.getBoolean(base+id+(id==PET?".enabled6":".on"),id!=PET&&slot(style,id)>=0);
    }
    static int count(SharedPreferences p,boolean wide){
        int style=style(p,wide),n=0;
        String prefix=base(wide,style);
        for(int id=0;id<DATE;id++)if(shown(p,prefix,style,id))n++;
        return n;
    }
    static void selectAll(SharedPreferences p,String base){
        SharedPreferences.Editor edit=p.edit();
        for(int id=0;id<DATE;id++)edit.putBoolean(base+id+".on",true);
        edit.apply();
    }
}

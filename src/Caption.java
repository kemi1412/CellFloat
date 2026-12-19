package cn.cellfloat.monitor;
import android.content.SharedPreferences;
final class Caption {
    static String name(SharedPreferences p,int i){
        String label=p.getString("alias"+i,"");
        return p.getString("emoji"+i,"")+(p.getBoolean("hideLabel"+i,false)?"":label.isEmpty()?Protocol.labels[i]:label);
    }
    static String unit(SharedPreferences p,int i){
        String u=p.getString("unit"+i,"");
        return p.getBoolean("hideUnit"+i,false)?"":u.isEmpty()?Protocol.units[i]:u;
    }
}

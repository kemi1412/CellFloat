package cn.cellfloat.monitor;
import android.content.SharedPreferences;
import java.util.Locale;
final class Lang {
    static boolean en;
    static String t(String zh,String english){return en?english:zh;}
    static final String[] original=Protocol.labels.clone();
    static final String[] english={"Voltage","Current","Charge","Cell spread","Capacity left","Power","Estimated battery range","Distance per Ah","GPS speed","Trip distance","Moving time"};
    static void init(SharedPreferences p){
        int n=p.getInt("language",0);
        en=n==2||n==0&&!Locale.getDefault().getLanguage().equals("zh");
        System.arraycopy(en?english:original,0,Protocol.labels,0,11);
        Protocol.brands[0]=t("极空 JK","JK");Protocol.brands[1]=t("蚂蚁 ANT","ANT");Protocol.brands[2]=t("蚂蚁旧版","ANT Classic");Protocol.brands[3]=t("嘉佰达 JBD","JBD");
    }
}

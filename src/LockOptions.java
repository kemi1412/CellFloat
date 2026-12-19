package cn.cellfloat.monitor;
import java.util.Locale;

/** Safe fields for the existing overlay service notification. No names or private units. */
final class LockOptions {
    enum Family { XIAOMI, HUAWEI, SAMSUNG, OTHER }
    static Family family(String make,String brand){
        String value=(make+" "+brand).toLowerCase(Locale.ROOT);
        if(value.contains("xiaomi")||value.contains("redmi")||value.contains("poco"))return Family.XIAOMI;
        if(value.contains("huawei")||value.contains("honor"))return Family.HUAWEI;
        if(value.contains("samsung"))return Family.SAMSUNG;
        return Family.OTHER;
    }
    static String summary(boolean consent,int selected,String[] fields){
        if(!consent||fields==null||fields.length!=11)return "";
        StringBuilder out=new StringBuilder();
        append(out,fields,selected,8," km/h");
        append(out,fields,selected,2,"%");
        append(out,fields,selected,0," V");
        return out.toString();
    }
    private static void append(StringBuilder out,String[] fields,int selected,int i,String unit){
        if((selected&(1<<i))==0||!Cluster.valid(fields[i]))return;
        if(out.length()>0)out.append("   ·   ");
        out.append(fields[i]).append(unit);
    }
}

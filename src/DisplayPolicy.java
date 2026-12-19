package cn.cellfloat.monitor;
final class DisplayPolicy {
    static int mask(int selected,int available){return selected&available&2047;}
    static final String KEEP="keepEmptyFields";
    static int visible(int selected,int available,boolean keep,boolean locked){
        return mask(selected,keep&&!locked?2047:available);
    }
    static String text(String raw){return Cluster.valid(raw)?raw:"—";}
    static int available(String[] v){int m=0;for(int i=0;i<11;i++)if(Cluster.valid(v[i]))m|=1<<i;return m;}
    static String[] readings(Protocol.Data d,String[] trip,boolean fresh){
        String[] a=new String[11];
        if(d!=null)for(int i=0;i<(fresh?8:6);i++){String v=d.value(i);if(Cluster.valid(v))a[i]=v;}
        if(fresh&&trip!=null)for(int i=0;i<3;i++)if(Cluster.valid(trip[i]))a[8+i]=trip[i];
        return a;
    }
    static String summary(String[] fields,int mask,String separator){
        StringBuilder s=new StringBuilder();
        for(int i=0;i<fields.length;i++)if((mask&1<<i)!=0&&Cluster.valid(fields[i])){
            if(s.length()>0)s.append(separator);
            if(i==3)s.append("Δ");
            s.append(fields[i]).append(Protocol.units[i]);
        }
        return s.toString();
    }
    // Keep the original public battery readings. The only additions are speed and clock.
    static boolean lockField(int id){
        switch(id){
            case 0:case 1:case 2:case 3:case 6:case 8:case DashLayout.DATE:return true;
            default:return false;
        }
    }
    static boolean canFloat(boolean on,boolean granted,int panels){return on&&granted&&panels==0;}
    static boolean showLock(long end,long now){return end>=0&&end<=now;}
    static boolean weather(boolean set,long at,long now){return set&&at>0&&now>=at&&now-at<5400000L;}
    static float clamp(float value,float lo,float hi){return Math.max(lo,Math.min(hi,value));}
    static boolean fresh(long now,long fix){return fix>0&&now>=fix&&now-fix<8000;}
}

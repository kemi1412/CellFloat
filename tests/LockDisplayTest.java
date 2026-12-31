package cn.cellfloat.monitor;

/** Legacy public-field restrictions remain separate from the consented dashboard mirror. */
public final class LockDisplayTest {
    static final int clock=1<<11, speed=1<<8, battery=79;
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError("public panel "+checks);checks++;}
    static int visible(int available){
        int mask=0;
        for(int id=0;id<16;id++)if(DisplayPolicy.lockField(id)&&((available|clock)&(1<<id))!=0)mask|=1<<id;
        return mask;
    }
    public static void main(String[] args){
        String[] live=new String[11];live[8]="0.0";live[9]="4.2";
        for(int selected=0;selected<32768;selected++){
            for(boolean keep:new boolean[]{false,true}){
                int mask=DashLayout.visible(selected,live,0x7800,DashLayout.keepSlots(false,0,false,keep),false,true);
                check(mask==(selected & (keep?0x7fff:0x7b00)));
            }
        }
        check(visible(0)==clock);
        check(visible(0xffff)==(battery|speed|clock));
        check(visible((1<<9)|(1<<10)|(15<<12))==clock);
        check(!DisplayPolicy.lockField(-1)&&!DisplayPolicy.lockField(32));
        String[] ride={"0.0","2.10","12"};
        check(visible(DisplayPolicy.available(DisplayPolicy.readings(null,ride,true)))==(speed|clock));
        check(visible(DisplayPolicy.available(DisplayPolicy.readings(null,ride,false)))==clock);
        for(int combination=0;combination<64;combination++){
            int available=(combination&15)|((combination&16)<<2)|((combination&32)<<3);
            int mask=visible(available|0xfe00);
            check(mask==(available|clock));
            for(int theme=0;theme<8;theme++)for(boolean wide:new boolean[]{false,true}){
                int result=0;
                for(Cluster.Cell cell:Cluster.arrange(theme,wide,mask)){
                    if((result&(1<<cell.id))!=0||cell.w<=0||cell.h<=0)throw new AssertionError("invalid panel");
                    result|=1<<cell.id;
                }
                check(result==mask);
            }
        }
        String[] fields={"52.4","-8","80","4","10","400","30","1.5","0.0","120","45"};
        for(int mask=0;mask<2048;mask++){
            check(LockOptions.summary(false,mask,fields).isEmpty());
            java.util.List<String> values=new java.util.ArrayList<>();
            if((mask&256)!=0)values.add("0.0 km/h");
            if((mask&4)!=0)values.add("80%");
            if((mask&1)!=0)values.add("52.4 V");
            check(LockOptions.summary(true,mask,fields).equals(String.join("   ·   ",values)));
        }
        fields[0]=null;fields[2]="—";fields[8]="NaN";
        check(LockOptions.summary(true,2047,fields).isEmpty());
        check(LockOptions.family("Xiaomi","Redmi")==LockOptions.Family.XIAOMI);
        check(LockOptions.family("","POCO")==LockOptions.Family.XIAOMI);
        check(LockOptions.family("HONOR","")==LockOptions.Family.HUAWEI);
        check(LockOptions.family("HUAWEI","")==LockOptions.Family.HUAWEI);
        check(LockOptions.family("samsung","")==LockOptions.Family.SAMSUNG);
        check(LockOptions.family("Google","pixel")==LockOptions.Family.OTHER);
        System.out.println(checks+" public lock display checks passed");
    }
}

package cn.cellfloat.monitor;
public class NavGrantTest {
    public static void main(String[] args){
        for(int mask=0;mask<32;mask++){
            NavGrant state=NavGrant.resolve(29+(mask&1),(mask&2)!=0,(mask&4)==0?12:13,(mask&8)!=0,(mask&16)!=0);
            NavGrant want=(mask&1)==0?NavGrant.UNSUPPORTED:(mask&2)==0?NavGrant.OFFLINE:
                (mask&4)==0?NavGrant.OLD:(mask&8)!=0?NavGrant.READY:(mask&16)!=0?NavGrant.MANUAL:NavGrant.ASK;
            if(state!=want)throw new AssertionError(mask);
        }
        System.out.println("32 Shizuku permission states passed");
    }
}

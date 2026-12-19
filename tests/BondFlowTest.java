package cn.cellfloat.monitor;
import static cn.cellfloat.monitor.BondFlow.Status.*;
import static cn.cellfloat.monitor.BondFlow.Result.*;
public final class BondFlowTest {
    static final String A="AA:11:22:33:44:55",B="00:11:22:33:44:55";
    static int count;
    static void check(boolean b){ if(!b)throw new AssertionError("pair "+count);count++; }
    static BondFlow create(){return new BondFlow(A,"Own BMS",3,100);}
    public static void main(String[] args){
        BondFlow f=create();
        check(f.poll(110,A,NONE,true,true)==WAIT);
        check(f.poll(120,A,BONDING,true,true)==WAIT);
        check(f.poll(130,B,BONDED,true,true)==WAIT);
        check(f.poll(140,A,BONDED,false,true)==WAIT);
        check(f.poll(150,A.toLowerCase(java.util.Locale.US),BONDED,true,true)==CONNECT);
        check(f.poll(160,A,BONDED,true,true)==STOP);
        f=create();check(f.poll(101,A,BONDED,true,true)==CONNECT);
        f=create();check(f.poll(101,A,BONDING,true,true)==WAIT);
        check(f.poll(102,A,NONE,true,true)==CANCELLED);
        check(f.poll(103,A,BONDED,true,true)==STOP);
        f=create();f.cancel();check(f.poll(105,A,BONDED,true,true)==STOP);
        f=create();check(f.poll(101,A,BONDED,true,false)==STOP);
        f=create();check(f.poll(100+BondFlow.LIMIT,A,BONDED,true,true)==TIMED_OUT);
        f=create();check(f.poll(100+BondFlow.GRACE,A,NONE,true,true)==CANCELLED);
        f=create();check(f.poll(90,A,BONDED,true,true)==TIMED_OUT);
        f=create();f.seenBonding=true;check(f.poll(140,A,NONE,true,true)==CANCELLED);
        System.out.println(count+" Android pairing transition checks passed");
    }
}

package cn.cellfloat.monitor;
import java.util.*;
public class LayoutDraftTest {
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        String base="tall.4.",field=base+"8.",pos=field+"v6.8.777.",size=field+"size";
        String pet=base+"15.v6.8.",other="wide.4.8.v6.8.777.x";
        Map<String,Number> saved=new HashMap<>();
        saved.put(pos+"x",.2f);saved.put(size,120);saved.put(other,.1f);
        saved.put(field+"ink",35);saved.put(field+"v6.3.777.x",.6f);
        LayoutDraft d=new LayoutDraft();
        d.move(pos,.45f,.23f);d.resize(size,80);
        check(d.dirty()&&saved.get(size).equals(120)&&saved.get(pos+"x").equals(.2f));
        check(d.coordinate(pos+"x",.2f,.5f)==.45f&&d.size(size,120)==80);
        d=new LayoutDraft();
        check(!d.dirty()&&d.coordinate(pos+"x",.2f,.5f)==.2f);
        d.move(pet,.4f,.5f);d.resize(size,70);d.apply(saved::put);
        check(!d.dirty()&&saved.get(pet+"x").equals(.4f)&&saved.get(size).equals(70));
        d.reset(base,8,saved.keySet());
        check(d.size(size,70)==100&&d.coordinate(pos+"x",.2f,.5f)==.5f&&saved.get(size).equals(70));
        d.move(pos,.7f,.1f);
        d.apply((k,v)->{if(v==null)saved.remove(k);else saved.put(k,v);});
        check(!saved.containsKey(size)&&!saved.containsKey(pet+"x")&&saved.get(pos+"x").equals(.7f));
        check(saved.get(other).equals(.1f)&&saved.get(field+"ink").equals(35)&&saved.containsKey(field+"v6.3.777.x"));
        d.resetField(pos,size);d.discardSet(base);check(!d.dirty());
        d.resize(size,83);d.pendingDial(other,null);
        Runnable restore=d.checkpoint();d.reset(base,8,saved.keySet());restore.run();
        check(d.size(size,100)==83&&d.coordinate(other,.1f,.8f)==.8f);
        System.out.println("Editor draft, discard, apply, scoped reset and re-edit passed");
    }
}

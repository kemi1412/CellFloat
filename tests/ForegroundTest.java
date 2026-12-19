package cn.cellfloat.monitor;
import java.util.ArrayList;
import java.util.Arrays;

public final class ForegroundTest {
    static int n;
    static void check(boolean b){if(!b)throw new AssertionError("foreground "+n);n++;}
    public static void main(String[] args){
        final int location=8;
        for(int base:new int[]{0,16,1<<30}){
            ArrayList<Integer> calls=new ArrayList<>();
            check(!ForegroundMode.start(base,location,false,calls::add));
            check(calls.equals(Arrays.asList(base)));
            calls.clear();
            check(ForegroundMode.start(base,location,true,calls::add));
            check(calls.equals(Arrays.asList(base|location)));
            calls.clear();
            check(!ForegroundMode.start(base,location,true,types->{
                calls.add(types);
                if((types&location)!=0)throw new SecurityException("location unavailable");
            }));
            check(calls.equals(Arrays.asList(base|location,base)));
            calls.clear();
            check(ForegroundMode.start(base,location,true,calls::add));
            check(calls.equals(Arrays.asList(base|location)));
            for(boolean wants:new boolean[]{true,false}){
                calls.clear();
                try{
                    ForegroundMode.start(base,location,wants,types->{calls.add(types);throw new SecurityException("denied");});
                    throw new AssertionError("ignored core permission failure");
                }catch(SecurityException expected){
                    check(calls.size()==(wants?2:1));
                    check(calls.get(calls.size()-1)==base);
                }
            }
            calls.clear();
            try{
                ForegroundMode.start(base,location,true,types->{calls.add(types);throw new IllegalStateException();});
                throw new AssertionError("ignored service error");
            }catch(IllegalStateException expected){check(calls.size()==1);}
        }
        ForegroundMode.Source source=new ForegroundMode.Source();
        check(!source.matches(null));
        check(!source.changed(null));
        check(source.changed("gps")&&source.matches("gps"));
        // A denied optional upgrade must not trigger a new request on every UI tick.
        for(int i=0;i<60;i++)check(!source.changed("gps"));
        check(source.changed(null)&&!source.matches("gps"));
        check(!source.changed(null));
        check(source.changed("gps")&&source.matches("gps"));
        check(source.changed("network")&&!source.matches("gps")&&source.matches("network"));
        check(!source.changed("network"));
        check(source.changed(null)&&!source.matches("network"));
        check(source.changed("gps"));
        System.out.println(n+" optional location foreground service checks passed");
    }
}

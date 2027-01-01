package cn.cellfloat.monitor;
import java.util.Arrays;
public class NavLaunchTest {
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] v){
        for(boolean full:new boolean[]{true,false}){
            String s=String.join(" ",NavLaunch.args("lite.EntryAlias",9,10,full));
            check(s.contains("--user 10 --display 9 "));
            check(s.endsWith("-n com.autonavi.minimap/lite.EntryAlias"));
            check(s.contains("--windowingMode 1")==full);
            check(!s.contains(" -p "));
        }
        for(int id:new int[]{-1,0})try{NavLaunch.args("Entry",id,0,true);throw new AssertionError();}
            catch(IllegalArgumentException expected){}
        check(NavLaunch.failed(0,"Error: Activity not started, unable to resolve Intent"));
        check(NavLaunch.missing("Error type 3"));
        check(!NavLaunch.missing("SecurityException: Permission Denial"));
        check(NavLaunch.failed(1,""));
        check(!NavLaunch.failed(0,"Warning: Activity not started, intent has been delivered to currently running top-most instance."));
        System.out.println("Navigation launch policy passed");
    }
}

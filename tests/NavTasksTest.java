package cn.cellfloat.monitor;
import java.util.*;
public class NavTasksTest {
    public static class Current {
        public List<Integer> getTasks(int limit,boolean visible,boolean extras,int display){
            if(visible||display!=-1)throw new AssertionError();
            return Arrays.asList(17);
        }
    }
    public static class Old {public List<Integer> getTasks(int limit){return Arrays.asList(8);}}
    public static void main(String[] args)throws Exception{
        if(!NavTasks.read(new Current(),Current.class).contains(17)||!NavTasks.read(new Old(),Old.class).contains(8))throw new AssertionError();
        String a=NavLaunch.PKG;
        for(int mask=0;mask<128;mask++){
            boolean ok=NavTasks.match(mask&1,0,mask&2,0,(mask&4)==0?7:-1,(mask&8)==0?7:6,
                (mask&16)==0?a:"other",(mask&32)==0?a:"other",(mask&64)==0?2:0);
            if(ok!=(mask==0))throw new AssertionError(mask);
        }
        if(!NavTasks.match(10,10,0,0,8,-1,a,a,1)||!NavTasks.match(10,10,13,13,8,8,a,a,1))throw new AssertionError();
        System.out.println("Navigation task selection and query tests passed");
    }
}

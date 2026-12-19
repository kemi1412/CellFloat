package cn.cellfloat.monitor;

import static cn.cellfloat.monitor.PermissionFlow.*;
public final class PermissionTest {
    static int checks;
    static void eq(Object got,Object expected){
        checks++;
        if(got!=expected)throw new AssertionError(got+" expected "+expected);
    }
    public static void main(String[] args){
        for(int id:new int[]{SCAN,RIDE,GPS,NEARBY,AUDIO,VIDEO,NOTICE}){
            eq(state(id,true,false),State.FULL);
            eq(state(id,true,true),State.FULL);
            eq(state(id,false,false),State.OFF);
            eq(result(state(id,true,false),true,false),Result.READY);
            eq(result(state(id,false,false),true,true),Result.RETRY);
            eq(result(state(id,false,false),true,false),Result.SETTINGS);
            eq(result(state(id,false,false),false,false),Result.CANCELLED);
            eq(result(state(id,true,false),false,false),Result.CANCELLED);
        }
        eq(state(GPS,false,true),State.APPROXIMATE);
        eq(state(RIDE,false,true),State.APPROXIMATE);
        eq(state(NEARBY,false,true),State.OFF);
        eq(state(SCAN,false,true),State.OFF);
        eq(state(VIDEO,false,true),State.LIMITED);
        eq(result(State.APPROXIMATE,true,false),Result.SETTINGS);
        eq(result(State.APPROXIMATE,true,true),Result.RETRY);
        eq(result(State.LIMITED,true,false),Result.SELECTED_MEDIA);
        eq(result(State.LIMITED,true,true),Result.SELECTED_MEDIA);
        System.out.println(checks+" permission state and recovery checks passed");
    }
}

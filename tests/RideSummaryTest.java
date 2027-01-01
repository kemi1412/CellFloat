package cn.cellfloat.monitor;
import java.util.*;
public class RideSummaryTest {
 public static void main(String[] args){
    RideMeter a=new RideMeter(),b=new RideMeter();
    a.ms=3600000;a.covered=a.ms;a.km=12;a.manual=true;b.ms=7200000;b.km=48;
    RideSummary t=new RideSummary(Arrays.asList(a,b));
    if(t.speed!=20||t.km!=60||t.longest!=48||t.manual!=1||Math.abs(t.coverage-100./3)>1e-7)throw new AssertionError();
    if(!Double.isNaN(new RideSummary(Collections.emptyList()).coverage))throw new AssertionError();
    b.covered=Long.MAX_VALUE;
    if(new RideSummary(Arrays.asList(a,b)).coverage!=100)throw new AssertionError();
    System.out.println("Ride summary weighting, missing and overlong samples passed");
 }
}

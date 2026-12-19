package cn.cellfloat.monitor;
import java.time.Instant;
public final class WeatherReadingTest{
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError("weather "+checks);checks++;}
    static final String t="2026-12-18T07:45";
    static final long at=Instant.parse(t+":00Z").toEpochMilli();
    public static void main(String[] args){
        WeatherReading live=new WeatherReading(3,86,4.5,t,at+600000);
        check(live.code==3&&live.humidity==86&&live.temperature==4.5f);
        check(live.usable(at));check(live.usable(at+5399999));check(!live.usable(at+5400000));
        for(Object bad:new Object[]{null,"3",true,Double.NaN,Double.POSITIVE_INFINITY,-101,101}){
            check(!new WeatherReading(bad,bad,bad,t,at).usable(at));
        }
        check(new WeatherReading(0,0,0,t,at).usable(at));
        for(int i=-5;i<=105;i++){
            WeatherReading partial=new WeatherReading(3.5,i,null,t,at);
            check(partial.code==-1&&Float.isNaN(partial.temperature));
            check(partial.usable(at)==(i>=0&&i<=100));
        }
        for(String date:new String[]{null,"","bad","2026-12-18T07:51","2026-12-18T06:15"})
            check(!new WeatherReading(3,65,22.5,date,at).usable(at));
        check(!WeatherReading.coordinates(Double.NaN,0));
        check(!WeatherReading.coordinates(45,Double.POSITIVE_INFINITY));
        check(!WeatherReading.coordinates(92,0));check(!WeatherReading.coordinates(37,201));
        check(WeatherReading.coordinates(0,0));check(WeatherReading.coordinates(-90,180));
        System.out.println(checks+" weather parsing and expiry checks passed");
    }
}

package cn.cellfloat.monitor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

final class ForecastHour {
    final long time;
    final int code,rain;
    final double temp;

    ForecastHour(String utc,Object degrees,Object condition,Object chance){
        long stamp;
        try{stamp=LocalDateTime.parse(utc).toInstant(ZoneOffset.UTC).toEpochMilli();}
        catch(RuntimeException bad){stamp=0;}
        time=stamp;
        temp=degrees instanceof Number?((Number)degrees).doubleValue():Double.NaN;
        code=integer(condition);
        int n=integer(chance);
        rain=n>=0&&n<=100?n:-1;
    }
    private static int integer(Object value){
        if(!(value instanceof Number))return -1;
        double n=((Number)value).doubleValue();
        return n==(int)n?(int)n:-1;
    }
    boolean upcoming(long now){
        return time>now&&time-now<=6*3600000L&&temp>=-100&&temp<=70&&WeatherReading.known(code);
    }
}

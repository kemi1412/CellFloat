package cn.cellfloat.monitor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Only JSON numbers are measurements. The query uses Open-Meteo's default UTC timestamps. */
final class WeatherReading {
    final int code,humidity;
    final float temperature;
    final long observation;
    WeatherReading(Object rawCode,Object rawHum,Object rawTemp,String utc,long now){
        int c=whole(rawCode),h=whole(rawHum);
        code=known(c)?c:-1;
        humidity=h>=0&&h<=100?h:-1;
        double d=rawTemp instanceof Number?((Number)rawTemp).doubleValue():Double.NaN;
        temperature=d>=-100&&d<=70?(float)d:Float.NaN;
        long at=0;
        try{at=LocalDateTime.parse(utc).toInstant(ZoneOffset.UTC).toEpochMilli();}
        catch(RuntimeException invalid){at=0;}
        observation=at>0&&at<=now+300000?Math.min(now,at):0;
    }
    boolean usable(long now){
        return DisplayPolicy.weather(code>=0||humidity>=0||Float.isFinite(temperature),observation,now);
    }
    private static int whole(Object v){
        if(!(v instanceof Number))return -1;
        double d=((Number)v).doubleValue();
        return d>=0&&d<=100&&d==(int)d?(int)d:-1;
    }
    static boolean coordinates(double lat,double lon){
        return Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180;
    }
    static boolean known(int code){
        switch(code){
            case 0:case 1:case 2:case 3:case 45:case 48:case 51:case 53:case 55:case 56:case 57:
            case 61:case 63:case 65:case 66:case 67:case 71:case 73:case 75:case 77:case 80:case 81:
            case 82:case 85:case 86:case 95:case 96:case 99:return true;
            default:return false;
        }
    }
}

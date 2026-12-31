package cn.cellfloat.monitor;
final class ForecastTest {
    public static void main(String[] args){
        long now=java.time.Instant.parse("2026-12-31T23:00:00Z").toEpochMilli();
        ForecastHour f=new ForecastHour("2027-01-01T00:00",0,61,0);
        if(!f.upcoming(now)||f.upcoming(f.time)||f.rain!=0||f.upcoming(now-6*3600000L))throw new AssertionError();
        if(new ForecastHour("bad",4,0,4).upcoming(now)||new ForecastHour("2027-01-01T01:00",null,3,12).upcoming(now)
            ||new ForecastHour("2027-01-01T01:00",2,94,12).upcoming(now)
            ||new ForecastHour("2027-01-01T01:00",2,61,120).rain!=-1)throw new AssertionError();
        System.out.println("Forecast UTC rollover, stale and malformed data passed");
    }
}

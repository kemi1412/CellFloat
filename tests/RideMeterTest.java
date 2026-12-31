package cn.cellfloat.monitor;
public class RideMeterTest {
    static void check(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        RideMeter r=new RideMeter();
        for(int i=1;i<=60;i++)r.segment(i*1000,i*1000,1000,.01,36,i*1000,i<=50?-720:360,90);
        check(Math.abs(r.avg()-36)<.001&&Math.abs(r.rate(-1)-15)<.001);
        check(Math.abs(r.negativeWh-10)<.001&&r.positivePeak==360&&r.negativePeak==720);
        check(!r.expired(179999)&&r.expired(180000)&&Double.isNaN(r.rate(0)));
        check(RideMeter.parse(r.encode()).encode().equals(r.encode()));
        r.segment(61000,61000,1000,.01,36,1,9000,0);
        check(r.covered==60000&&r.last==90&&r.positivePeak==360);
        for(int i=62;i<90;i++)r.segment(i*1000,i*1000,1000,.01,36,0,1000,0);
        check(Double.isNaN(r.rate(1)));
        long saved=r.ms;r.segment(90000,90000,1000,1,3600,90000,1,88);check(saved==r.ms);
        System.out.println("Ride summary, polarity, stale samples, energy coverage and expiry passed");
    }
}

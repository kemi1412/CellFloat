package cn.cellfloat.monitor;

public class TraceTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        String log="7000,80200,-2000,NaN;bad;2000,80000,0,11;23000,81100,200,9;";
        TraceData d=TraceData.read(log,0,30000);
        check(d.count==3&&d.at[0]==2000&&d.join(1,12000)&&!d.join(2,12000));
        check(Float.isNaN(d.v[2][1])&&d.v[3][1]==-160.4f);
        check(d.nearest(7300)==1&&d.nearest(30000)==2);
        java.util.Random random=new java.util.Random(150);
        TraceData series=new TraceData(500,1);
        for(int i=0;i<500;i++)series.at[i]=(i==0?1:series.at[i-1])+random.nextInt(4)*2;
        for(int n=1;n<=500;n+=5){
            series.count=n;
            for(int k=0;k<200;k++){
                long instant=random.nextInt(1700)-50;int closest=0;
                for(int j=1;j<n;j++)if(Math.abs(series.at[j]-instant)<Math.abs(series.at[closest]-instant))closest=j;
                check(series.nearest(instant)==closest);
            }
        }
        check(TraceData.read(log,7000,7000).count==1&&TraceData.read("",0,2).nearest(1)==-1);
        RideMeter r=new RideMeter();r.ms=60000;r.km=1;r.start=1;
        String raw=r.encode()+";bad;";r.start=2;r.ms=180000;r.km=2;raw+=r.encode();
        check(TraceData.trips(raw,2,0).size()==1&&TraceData.trips(raw,0,1).get(0).km==2&&TraceData.trips(raw,0,2).get(0).km==1);
        TraceData next=TraceData.read("100,50000,1000,44,25.7,55,30.5,2;"+log,0,30000);
        check(next.v[4][0]==25.7f&&next.v[5][0]==55&&next.v[2][0]==30.5f&&!d.available(2));
        r.manual=true;r.thermal(32,3);r.thermal(35,1);r.thermal(30,2);
        RideMeter saved=RideMeter.parse(r.encode());
        check(saved.hot==35&&saved.probe==1&&saved.manual);
        check(!RideMeter.parse("1,2,3,4,5,6,7,8,9,10,11,12,13").manual);
        System.out.println("Trace gaps, time cursor, power, trip ranges and sorting passed");
    }
}

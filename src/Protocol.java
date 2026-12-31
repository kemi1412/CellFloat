package cn.cellfloat.monitor;

import java.util.Locale;
import java.util.function.LongSupplier;

/** BLE stream decoder. Only status queries, no configuration commands. */
final class Protocol {
    static final int JK=0, ANT=1, OLD=2,JBD=3,DALY=4;
    static final String[] brands={"极空 JK", "蚂蚁 ANT", "蚂蚁旧版","嘉佰达 JBD","DALY A5"};
    static final String[] labels={"总电压", "运行电流", "剩余电量", "最大压差", "剩余容量", "运行功率", "预计剩余续航里程", "每安时里程", "GPS速度", "已骑行里程", "已骑行时间"};
    static final String[] units={"V", "A", "%", "mV", "Ah", "W", "km", "km/Ah", "km/h", "km", "min"};
    private static final int[][] HEAD={{85,170,235,144,2},{126,161,17},{170,85,170,255},{221},{165,1}};
    static final class Data {
        final int mv,ma,soc,delta,count;
        double temperature=Double.NaN;
        double mean=Double.NaN;
        int hottest;
        Data probes(double... temperatures){
            double sum=0;int n=0;
            temperature=Double.NaN;hottest=0;
            for(int i=0;i<temperatures.length;i++){
                double v=temperatures[i];
                if(!(v>=-50&&v<=150))continue;
                if(n==0||v>temperature){temperature=v;hottest=i+1;}
                n++;sum+=v;
            }
            mean=n==0?Double.NaN:sum/n;
            return this;
        }
        Data copyTemp(Data other){
            temperature=other.temperature;mean=other.mean;hottest=other.hottest;return this;
        }
        Data temp(double t){temperature=t>=-50&&t<=150?t:Double.NaN;return this;}
        final double remainingAh;
        final String layout;
        final double speedKmh,tripKm,tripAhPerKm,rangeKm;
        final long tripSeconds;
        Data(int mv,int ma,int soc,int delta,int count,String layout,double remainingAh){
            this(mv,ma,soc,delta,count,layout,remainingAh,Double.NaN,0,Double.NaN,Double.NaN,0);
        }
        private Data(int mv,int ma,int soc,int delta,int count,String layout,double remainingAh,
                     double speedKmh,double tripKm,double tripAhPerKm,double rangeKm,long tripSeconds){
            this.mv=mv;this.ma=ma;this.soc=soc;this.delta=delta;this.count=count;this.layout=layout;
            this.remainingAh=remainingAh>=0&&remainingAh<=100000?remainingAh:Double.NaN;
            this.speedKmh=speedKmh;this.tripKm=tripKm;this.tripAhPerKm=tripAhPerKm;this.rangeKm=Double.isFinite(this.remainingAh)?rangeKm:Double.NaN;this.tripSeconds=Math.max(0,tripSeconds);
        }
        String value(int i){
            if(i==0) return String.format(Locale.US,"%.2f",mv/1000.0);
            if(i==1) return String.format(Locale.US,"%.2f",ma/1000.0);
            if(i==2)return Integer.toString(soc);
            if(i==3&&delta<0)return "—";
            if(i==3)return Integer.toString(delta);
            if(i==4)return Double.isNaN(remainingAh)?"—":String.format(Locale.US,"%.2f",remainingAh);
            if(i==5)return String.format(Locale.US,"%.1f",powerWatts());
            if(i==6)return Double.isFinite(rangeKm)?String.format(Locale.US,"%.1f",rangeKm):"—";
            if(i==7)return Double.isFinite(tripAhPerKm)&&tripAhPerKm>0?String.format(Locale.US,"%.2f",1.0/tripAhPerKm):"—";
            if(i==8)return Double.isFinite(speedKmh)?String.format(Locale.US,"%.1f",speedKmh):"—";
            if(i==9)return String.format(Locale.US,"%.2f",tripKm);
            if(i==10)return String.format(Locale.US,"%.0f",tripSeconds/60.0);
            throw new IllegalArgumentException("Unknown metric");
        }
        double powerWatts(){return (double)mv*ma/1000000.0;}
        Data withRide(double speed,double distance,double ahPerKm,double range,long seconds){
            return new Data(mv,ma,soc,delta,count,layout,remainingAh,speed,distance,ahPerKm,range,seconds).copyTemp(this);
        }
        String line(int mask,boolean vertical){
            StringBuilder s=new StringBuilder();
            for(int i=0;i<labels.length;i++) if((mask&(1<<i))!=0){
                if(s.length()>0) s.append(vertical?"\n":"   ");
                if(i==3) s.append("Δ");
                s.append(value(i)).append(units[i]);
            }
            return s.toString();
        }
    }
    static final Data EXAMPLE=new Data(52760,-8630,79,12,16,"示例",31.60);
    static byte[] request(int type,boolean first){
        if(type==ANT) return new byte[]{126,(byte)161,1,0,0,(byte)190,24,85,(byte)170,85};
        if(type==OLD) return new byte[]{(byte)219,(byte)219,0,0,0,0};
        if(type!=JK) throw new IllegalArgumentException();
        byte[] b=new byte[20];
        b[0]=(byte)170;b[1]=85;b[2]=(byte)144;b[3]=(byte)235;b[4]=(byte)(first?151:150);
        for(int i=0;i<19;i++) b[19]+=b[i];
        return b;
    }
    private Data pack;
    private int step;
    private final LongSupplier clock;
    private long packTime;
    private boolean recent(){
        long elapsed=clock.getAsLong()-packTime;
        return pack!=null&&elapsed>=0&&elapsed<4000;
    }
    // At the next base request, keep a validated partial cycle instead of dropping it.
    // A normal cycle is emitted by feed() exactly once and never reaches this path.
    Data endCycle(){
        if(!((type==JBD&&step%2==0)||(type==DALY&&step%5==0))||pack==null)return null;
        Data result=recent()?pack:null;
        pack=null;
        if(result!=null&&type==DALY)result.temp(Double.NaN); // sensor count was not received
        return result;
    }
    // A snapshot of only the checked base packet. Do not consume the multipart
    // cycle or expose a temperature before the DALY sensor count is confirmed.
    Data baseReading(){
        if((type!=JBD&&type!=DALY)||!recent())return null;
        return new Data(pack.mv,pack.ma,pack.soc,-1,pack.count,pack.layout,
            type==JBD?pack.remainingAh:Double.NaN).temp(type==JBD?pack.temperature:Double.NaN);
    }
    long measuredAt(){return packTime;}
    byte[] next(boolean first){
        if(type==JBD){
            int r=3+(step++%2);
            if(r==3)pack=null;
            return new byte[]{(byte)221,(byte)165,(byte)r,0,-1,(byte)-r,119};
        }
        if(type==DALY){
            int r=0x90+(step++%5);
            if(r==0x90)pack=null;
            byte[] q={(byte)165,(byte)128,(byte)r,8,0,0,0,0,0,0,0,0,0};
            for(int i=0;i<12;i++)q[12]+=q[i];
            return q;
        }
        return request(type,first);
    }
    private boolean partial;
    private Data extra(int n){
        int sum=0;
        if(type==JBD){
            for(int i=2;i<n-3;i++)sum+=u(i);
            if(u(n-1)!=119||((-sum)&65535)!=be(n-3))return null;
            if(u(2)!=0){accessDenied=true;return null;}
            if(u(1)==3&&u(3)>=23&&u(3)>=23+2*u(26)&&u(23)<=100&&u(25)>=2&&u(25)<=32){
                // Cells can be absent. Validate the base voltage independently before publishing.
                int mv=be(4)*10;
                if(mv<1000||mv>200000||mv<300*u(25)||mv>6000*u(25)){pack=null;return null;}
                double[] probes=new double[u(26)];
                for(int i=0;i<u(26);i++)probes[i]=(be(27+i*2)-2731)/10.;
                pack=new Data(mv,(short)be(6)*10,u(23),-1,u(25),"JBD",be(8)==65535?Double.NaN:be(8)/100.).probes(probes);
                packTime=clock.getAsLong();partial=true;
            }else if(u(1)==4&&recent()&&u(3)==2*pack.count){
                Data d=cells(4,pack.count,pack.mv,pack.ma,pack.soc,"JBD",pack.remainingAh);
                if(d!=null){d.copyTemp(pack);pack=null;return d;}
            }
            return null;
        }
        for(int i=0;i<12;i++)sum+=u(i);
        if((sum&255)!=u(12)||u(3)!=8)return null;
        if(u(2)==144&&be(4)>0&&be(4)<=2000&&be(10)<=1000){
            pack=new Data(be(4)*100,(30000-be(8))*100,Math.round(be(10)/10f),-1,0,"DALY",Double.NaN);
            packTime=clock.getAsLong();partial=true;return null;
        }
        if(!recent())return null;
        if(u(2)==145&&be(4)>=be(7)&&be(4)<=6000&&be(7)>=300)
            pack=new Data(pack.mv,pack.ma,pack.soc,be(4)-be(7),0,"DALY",pack.remainingAh).copyTemp(pack);
        else if(u(2)==146){pack.temp(u(4)-40);pack.hottest=u(5);}
        else if(u(2)==147)pack=new Data(pack.mv,pack.ma,pack.soc,pack.delta,0,"DALY",(((long)be(8)<<16)|be(10))/1000.).copyTemp(pack);
        else if(u(2)==148&&u(4)>=2&&u(4)<=48){
            Data d=new Data(pack.mv,pack.ma,pack.soc,pack.delta,u(4),"DALY",pack.remainingAh).temp(u(5)>0?pack.temperature:Double.NaN);
            if(u(5)>0&&Double.isFinite(d.temperature)){
                if(pack.hottest<=u(5))d.hottest=pack.hottest;
                if(u(5)==1){d.mean=d.temperature;d.hottest=1;}
            }
            pack=null;return d;
        }else return null;
        partial=true;return null;
    }
    private final int type;
    private final int[] header;
    private final byte[] b=new byte[300];
    private int size;
    int rejected;
    boolean accessDenied;
    Protocol(int type){this(type,()->System.nanoTime()/1000000L);}
    Protocol(int type,LongSupplier clock){this.type=type;header=HEAD[type];this.clock=clock;}
    private int u(int i){return b[i]&255;}
    private int le(int i){return u(i)|(u(i+1)<<8);}
    private int integer(int i){return le(i)|(le(i+2)<<16);}
    private int be(int i){return (u(i)<<8)|u(i+1);}
    private void drop(int n){size-=n;System.arraycopy(b,n,b,0,size);}
    private boolean prefix(){
        for(int i=0;i<Math.min(size,header.length);i++) if(u(i)!=header[i])return false;
        return true;
    }
    Data feed(byte[] chunk){
        accessDenied=false;
        Data newest=null;
        for(byte v:chunk){
            b[size++]=v;
            while(size>0){
                if(!prefix()){drop(1);continue;}
                if(size<6) break;
                int n=type==JBD?u(3)+7:type==DALY?13:type==JK?300:type==OLD?140:u(5)+10;
                if(size<n)break;
                partial=false;Data d=type>=JBD?extra(n):decode(n);
                if(partial){drop(n);continue;}
                if(d==null){rejected++;drop(1);}
                else {newest=d;drop(n);}
            }
        }
        return newest;
    }
    private Data decode(int n){
        int sum=0;
        if(type==JK){
            for(int i=0;i<299;i++)sum+=u(i);
            if((sum&255)!=u(299))return null;
            Data a=jk(24),c=jk(32);
            return a!=null&&c!=null?null:a!=null?a:c;
        }
        if(type==OLD){
            for(int i=4;i<138;i++)sum+=u(i);
            if(sum!=be(138))return null;
            long ma=-100L*((be(70)<<16)|be(72));
            if(Math.abs(ma)>5000000)return null;
            long capacity=((long)u(79)<<24)|((long)u(80)<<16)|((long)u(81)<<8)|u(82);
            return cells(6,u(123),be(4)*100,(int)ma,u(74),"ANT 旧版",capacity/1000000.0);
        }
        if(n<112||u(n-2)!=170||u(n-1)!=85)return null;
        int crc=65535;
        for(int i=1;i<n-4;i++){
            crc^=u(i);
            for(int k=0;k<8;k++)crc=(crc>>>1)^((crc&1)==1?0xa001:0);
        }
        int offset=2*(u(8)+u(9));
        if(crc!=le(n-4)||u(8)>4||n<112+offset)return null;
        return cells(34,u(9),le(38+offset)*10,(short)le(40+offset)*100,le(42+offset),"ANT",
                (integer(54+offset)&0xffffffffL)/1000000.0);
    }
    private Data jk(int slots){
        int offset=slots==24?0:32;
        Data result=cells(6,slots,integer(118+offset),integer(126+offset),u(141+offset),"JK02 / "+slots+"S",
                (integer(142+offset)&0xffffffffL)/1000.0);
        return result==null?null:result.probes((short)le(130+offset)/10.,(short)le(132+offset)/10.);
    }
    private Data cells(int pos,int slots,int mv,int ma,int soc,String layout,double ah){
        if(slots<2||slots>32||mv<1000||mv>200000||Math.abs((long)ma)>5000000||soc>100)return null;
        int min=65535,max=0,total=0,count=0;
        int enabled=type==JK?integer(pos+2*slots):0;
        for(int i=0;i<slots;i++){
            int value=type==OLD||type==JBD?be(pos+2*i):le(pos+2*i);
            if(type==JK && (enabled!=0?(enabled&(1<<i))==0:value==0))continue;
            if(value<300||value>6000)return null;
            min=Math.min(min,value);max=Math.max(max,value);total+=value;count++;
        }
        if(count<2||Math.abs(total-mv)>Math.max(500,mv/25))return null;
        return new Data(mv,ma,soc,max-min,count,layout,ah);
    }
}

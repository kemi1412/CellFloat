package cn.cellfloat.monitor;

import java.util.Locale;

/** BLE stream decoder. Only status queries, no configuration commands. */
final class Protocol {
    static final int JK=0, ANT=1, OLD=2;
    static final String[] brands={"极空 JK", "蚂蚁 ANT", "蚂蚁旧版"};
    static final String[] labels={"总电压", "运行电流", "剩余电量", "最大压差", "剩余容量", "运行功率", "预估剩余里程", "每安时里程", "GPS速度", "已骑行里程", "已骑行时间"};
    static final String[] units={"V", "A", "%", "mV", "Ah", "W", "km", "km/Ah", "km/h", "km", "min"};
    private static final int[][] HEAD={{85,170,235,144,2},{126,161,17},{170,85,170,255}};
    static final class Data {
        final int mv,ma,soc,delta,count;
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
            this.speedKmh=speedKmh;this.tripKm=tripKm;this.tripAhPerKm=tripAhPerKm;this.rangeKm=rangeKm;this.tripSeconds=Math.max(0,tripSeconds);
        }
        String value(int i){
            if(i==0) return String.format(Locale.US,"%.2f",mv/1000.0);
            if(i==1) return String.format(Locale.US,"%.2f",ma/1000.0);
            if(i==2)return Integer.toString(soc);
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
            return new Data(mv,ma,soc,delta,count,layout,remainingAh,speed,distance,ahPerKm,range,seconds);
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
    private final int type;
    private final int[] header;
    private final byte[] b=new byte[300];
    private int size;
    int rejected;
    Protocol(int type){ this.type=type;header=HEAD[type]; }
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
        Data newest=null;
        for(byte v:chunk){
            b[size++]=v;
            while(size>0){
                if(!prefix()){drop(1);continue;}
                if(size<6) break;
                int n=type==JK?300:type==OLD?140:u(5)+10;
                if(size<n)break;
                Data d=decode(n);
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
        return cells(6,slots,integer(118+offset),integer(126+offset),u(141+offset),"JK02 / "+slots+"S",
                (integer(142+offset)&0xffffffffL)/1000.0);
    }
    private Data cells(int pos,int slots,int mv,int ma,int soc,String layout,double ah){
        if(slots<2||slots>32||mv<1000||mv>200000||Math.abs((long)ma)>5000000||soc>100)return null;
        int min=65535,max=0,total=0,count=0;
        int enabled=type==JK?integer(pos+2*slots):0;
        for(int i=0;i<slots;i++){
            int value=type==OLD?be(pos+2*i):le(pos+2*i);
            if(type==JK && (enabled!=0?(enabled&(1<<i))==0:value==0))continue;
            if(value<300||value>6000)return null;
            min=Math.min(min,value);max=Math.max(max,value);total+=value;count++;
        }
        if(count<2||Math.abs(total-mv)>Math.max(500,mv/25))return null;
        return new Data(mv,ma,soc,max-min,count,layout,ah);
    }
}

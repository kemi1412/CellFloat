package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** Closed, clockwise perimeter coordinate and inward distance. Reuse all storage across frames. */
final class RimRibbon {
    static final int FIRST=27;
    private static final int N=768;
    final int w,h;
    final int[] pixels;
    private final short[] along,depth;
    private final int[] main=new int[N],second=new int[N],base=new int[N],glint=new int[N];
    private final float[] center=new float[N],radius=new float[N],echo=new float[N],thin=new float[N];
    private final int[] opacity=new int[257],shine=new int[257];
    RimRibbon(int width,int height){
        w=width;h=height;
        pixels=new int[w*h];along=new short[w*h];depth=new short[w*h];
        double d=min(w,h),r=d*.136,half=w+h;
        for(int y=0,i=0;y<h;y++)for(int x=0;x<w;x++,i++){
            double u=x+.5-w*.5,v=y+.5-h*.5;
            double dx=w*.5-abs(u),dy=h*.5-abs(v);
            double z=max(0,1-abs(dx-dy)/r);
            double inside=min(dx,dy)-r*.25*z*z;
            depth[i]=(short)round(1024*inside/d);
            // Project rays onto the border so opposite sides have equal travel speeds.
            double k=max(1e-6,max(abs(u)*2/w,abs(v)*2/h));
            double a=u/k+w*.5,b=v/k+h*.5;
            double pos=abs(u)*h>=abs(v)*w?(u>0?w+b:2*half-b):(v<0?a:half+w-a);
            along[i]=(short)(round(pos*N/(2*half))%N);
        }
        for(int i=0;i<=256;i++){
            double a=i/256.;
            opacity[i]=(int)round(255*(1-RideSequence.ease((float)((a-.64)/.36)))*(.87+.13*cos(a*PI)));
            shine[i]=(int)round(158*exp(-a*a*33)+54*exp(-pow((a-.63)*17,2)));
        }
    }
    private static double wave(double u){return .5+.5*cos(2*PI*u);}
    private static double tri(double u){return abs(u-floor(u)-.5)*2;}
    private static double crest(double u){double f=wave(u);return f*f*f*f;}
    void render(int id,int palette,int accent,int size,int level,double time,double beat,float drive,RideSequence seq){
        double t=time*.17,scale=(.36+size*.0106)*(1+.13*drive);
        double breath=wave(beat),gain=level*.01*(.89+.11*breath);
        double event=seq.event()?sin(PI*seq.progress):0;
        // Unequal intervals with smooth shoulders, continuous even when speed changes.
        double surge=crest(time*.204+.14*sin(time*.73)+id*.17);
        // Sweep from the top in both directions, reverse to the same idle brightness.
        double standby=.69+.31*RideSequence.ease(drive*8);
        double sweep=seq.stage==RideSequence.START?seq.progress:seq.stage==RideSequence.END?1-seq.progress:
            seq.stage==RideSequence.PARKED?0:1;
        for(int j=0;j<N;j++){
            double u=j/(double)N,p=u-t,v=u+t*.68,head=crest(2*p);
            double mid=50,thick=42,offset=0,other=0,f=.28,phase=p,extra=0;
            switch(id){
                case 27: // comet and two tapered tails
                    head=pow(wave(2*p+.13*wave(2*p)),5);
                    mid=35+head*44;thick=27+head*48;
                    other=mid+thick+12+19*wave(2*p-.2);f=.15+.17*head;break;
                case 28: // counter-rotating braid
                    mid=61+37*cos(6*PI*p);other=61-37*cos(6*PI*p);
                    thick=25;f=.89;phase=2*v;head=crest(3*p+.25);break;
                case 29: // origami
                    head=tri(10*p);mid=28+64*head;thick=24+11*head;
                    other=mid+49;f=.38;phase=2*p;break;
                case 30: // paired fronts from top centre
                    double top=w/(4.*(w+h)),pair=tri(u-top);
                    head=crest(pair+t*2);phase=pair+t*2;
                    mid=42+16*head;thick=38+16*head;other=mid+thick+63*head;f=.19+.26*head;break;
                case 31: // scalloped fins
                    head=wave(14*v);thick=22+38*head*head;
                    mid=thick+9;other=mid+thick+10;f=.16;phase=u+t;break;
                case 32: // parallel express lanes
                    head=crest(3*p);mid=22;thick=17+9*head;
                    other=73+21*crest(4*v);f=1.12;phase=2*p;break;
                case 33: // silk folds
                    head=wave(4*p+.25*wave(3*v));
                    mid=58+27*cos(4*PI*v)+20*head;thick=20+23*head;
                    other=47+36*wave(5*p);f=.57;phase=v;break;
                case 34: // pulse trace
                    double peak=crest(4*p);
                    head=peak*peak*peak;mid=44+84*head-24*crest(4*p-.15);
                    thick=31-10*head;other=mid+46;f=.29;phase=p;break;
                case 35: // four petal gates
                    head=crest(4*v);mid=35+head*71;thick=29+13*head;
                    other=39+12*wave(8*v);f=.56;phase=v;break;
                case 36: // curled breaking waves
                    head=wave(7*p+.15*wave(7*p));mid=33+head*39;thick=23+head*25;
                    other=mid+thick+12+34*wave(7*p-.15);f=.18+.34*head;phase=2*p;break;
                default:throw new IllegalArgumentException();
            }
            extra=surge*(.17+.83*crest((2+id%4)*p+id*.19))+event*crest(2*u-seq.progress);
            offset=scale*min(120,extra*(64+id%5*14));
            center[j]=(float)(mid*scale+.64*offset);
            radius[j]=(float)(256/(scale*thick+offset*.19));
            echo[j]=(float)(other*scale+offset);
            thin[j]=(float)(256/(thick*f*scale+offset*.1));
            int c=LightBand.color(palette,phase,accent);
            int b=LightBand.color(palette,(id==32?2*v:phase)+.42,accent);
            double distance=1-tri(u-w/(4.*(w+h)));
            double lit=RideSequence.ease((float)(sweep*5-distance*4));
            double bright=gain*(.75+.23*head)*(standby+(1-standby)*lit);
            main[j]=c;second[j]=b;base[j]=(int)(bright*241);glint[j]=(int)(gain*(75+70*head));
        }
        for(int i=0;i<pixels.length;i++){
            int d=depth[i];
            if(d>400)continue;
            int j=along[i],a=(int)(abs(d-center[j])*radius[j]),b=(int)(abs(d-echo[j])*thin[j]);
            int under=d<27?glint[j]*max(0,27-max(0,d))/27:0;
            int alpha=a<256?opacity[a]*base[j]>>8:0;
            int beta=b<256?opacity[b]*base[j]>>8:0;
            int rgb=main[j];
            if(beta>alpha){rgb=second[j];alpha=beta;a=b;}
            if(alpha>0)rgb=LightBand.mix(rgb,0xffffff,shine[a]);
            int value=max(under,alpha);
            if(d>360)value=value*(400-d)/40;
            pixels[i]=value<<24|rgb;
        }
    }
}

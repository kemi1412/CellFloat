package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** One continuous RGB wash. Only the colour and pulse tables change each frame. */
final class LightBand {
    static final int WIDTH=72,LEVEL=92,FLOW=100,BEAT=100;
    static final String[] ZH={"关闭","极光水幕","落日火羽","蓝紫双星","彩虹流光","薄荷呼吸","琥珀脉冲","冰川逆流","霓虹舞池","桃花星河","赤焰冲刺","潮汐对流","主题柔光"};
    static final String[] EN={"Off","Aurora","Sunset","Binary","Rainbow","Mint","Amber","Glacier","Neon","Blossom","Flame","Tide","Theme"};
    static final int[][] colors={
        {0,0},{0x00ffd0,0x046bff,0x6f16ff,0x00dfff},
        {0xff1a46,0xff9500,0xff3052,0xa600ff},
        {0x0b49ff,0x975aff,0x4c00ff,0x00cfff},
        {0xff003d,0xff8200,0xffed12,0x0aff87,0x00deff,0x264aff,0x9200ff,0xff00ad},
        {0x00ef96,0x42ffde,0x00b488,0x00ffe9},
        {0xff6000,0xffcf33,0xff4d00,0xffaf03},
        {0x00cfff,0x1253ff,0x75ffff,0x0077ff},
        {0xff0084,0x8100ff,0x003cff,0x00efff,0x4200ff,0xff00cf},
        {0xff3180,0xff85b9,0xcc18ff,0xff3766},
        {0xff0924,0xff4300,0xffb100,0xff1700},
        {0x082bff,0x00ffe6,0x008aff,0x00ff87},
        {0xffffff,0xffffff}};
    private static final int N=512;
    private static final double TAU=2*PI;
    final int w,h;
    final int[] pixels;
    private final short[] angle,distance;
    private final int[] rgb=new int[N],core=new int[N],opacity=new int[N],stretch=new int[N];
    private final int[] fade=new int[1025],white=new int[1025];
    private double phase,breath;
    private float drive;
    LightBand(int width,int height){
        w=width;h=height;
        pixels=new int[w*h];angle=new short[w*h];distance=new short[w*h];
        for(int y=0,i=0;y<h;y++)for(int x=0;x<w;x++,i++){
            double u=(x+.5)/w-.5,v=(y+.5)/h-.5;
            angle[i]=(short)((int)round((atan2(v,u)/TAU+1)*N)%N);
            double dx=min(x,w-1-x),dy=min(y,h-1-y),d=min(dx,dy);
            // Blend the two walls at each corner without a diagonal seam.
            double r=min(w,h)*.11,join=max(0,1-abs(dx-dy)/r);
            d-=min(d*.45,r*.23)*join*join;
            distance[i]=(short)round(d*1024/min(w,h));
        }
        for(int j=0;j<=1024;j++){
            double x=j/1024.;
            fade[j]=(int)round(255*(.40*exp(-x*x*18)+.60*pow(1-x,1.60)));
            white[j]=(int)round(256*.52*exp(-x*x*315));
        }
    }
    static int mix(int a,int b,int amount){
        int back=256-amount;
        return (((a&0xff00ff)*back+(b&0xff00ff)*amount)>>>8&0xff00ff)
            |(((a&0xff00)*back+(b&0xff00)*amount)>>>8&0xff00);
    }
    static int color(int style,double t,int accent){
        if(style==12)return mix(accent,0xffffff,(int)(46+43*cos(TAU*t)));
        int[] palette=colors[style];
        double f=(t-floor(t))*palette.length;
        int a=(int)f%palette.length;
        f-=floor(f);
        return mix(palette[a],palette[(a+1)%palette.length],(int)(256*f*f*(3-2*f)));
    }
    void render(int style,int accent,int level,int width,int flow,int beat,float speed,int range,float dt){
        if(style<1||style>=colors.length||level<=0){java.util.Arrays.fill(pixels,0);return;}
        float target=Float.isFinite(speed)?max(0,min(1,speed/max(1,range*.65f))):0;
        drive+=(target-drive)*min(1,dt*4);
        phase=(phase+dt*flow*.01*(.068+.195*drive))%1;
        breath=(breath+dt*beat*.01*(.29+.46*drive))%1;
        double pulse=beat==0?.7:.5-.5*cos(TAU*breath);
        double power=min(1,level*.01)*(.89+.11*drive);
        double depth=(.055+.0052*width)*(.89+.12*pulse+.075*drive);
        for(int i=0;i<N;i++){
            double t=i/(double)N,f=t-phase;
            double v=f,lobe=.5+.5*cos(TAU*2*f);
            switch(style){
                case 1:v=f+.075*sin(TAU*2*f);break;
                case 2:lobe=.5+.5*cos(TAU*3*f);v=f*2;break;
                case 3:lobe=lobe*lobe;v=f*2;break;
                case 4:lobe=.86;break;
                case 5:v=t+.1*sin(TAU*phase);lobe=pulse;break;
                case 6:lobe=.5+.5*cos(TAU*(4*t-2*phase));break;
                case 7:v=t+phase;lobe=.5+.5*cos(TAU*3*v);break;
                case 8:v=f+.055*sin(TAU*(t*3+phase));lobe=.5+.5*cos(TAU*(3*t-2*phase));break;
                case 9:v=f+.09*cos(TAU*2*t);lobe=.5+.5*cos(TAU*(5*t-phase));break;
                case 10:v=2*f;lobe=pow(.5+.5*cos(TAU*4*f),3);break;
                case 11:v=.5*cos(TAU*t)-phase;lobe=.5+.5*cos(TAU*2*v);break;
                case 12:lobe=.5+.5*cos(TAU*f);break;
            }
            rgb[i]=color(style,v,accent);
            core[i]=mix(rgb[i],0xffffff,224);
            opacity[i]=(int)(256*min(1,power*(.90+.25*pulse)*(.89+.35*lobe)));
            stretch[i]=(int)(1024/(depth*(.8+.32*lobe)));
        }
        for(int i=0;i<pixels.length;i++){
            int k=angle[i],x=distance[i]*stretch[k]>>10;
            pixels[i]=x>=1024?0:((fade[x]*opacity[k]>>8)<<24)|
                (white[x]==0?rgb[k]:mix(rgb[k],core[k],white[x]));
        }
    }
}

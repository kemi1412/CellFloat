package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** Deterministic vector choreography shared by Android, thumbnails and the desktop sheet.
 * Geometry is in viewport pixels. The scene lives behind the glass and all data labels. */
abstract class MotionArt {
    static final int WASH=16,LAST=36;
    static final String[] zh={"关闭","英文穿屏","日落公路","雷达扫掠","弦波起伏","星际跃迁","蜂巢点亮","方格旗浪","舞台激光","律动音柱","星座连线","夜城穿行","旋转隧道","数字瀑布","纸飞机群","加速箭阵","四周柔光","弧形扫表","双向换挡灯","赛道折线","猎鹰翼灯","环舱迎宾","侧翼鳍片","双环透镜","电驱回路","点阵状态牌","立体尾灯","彗尾巡游","双绞流光","折纸棱线","对开潮汐","扇贝光鳍","逆行双轨","绸缎翻转","脉冲折返","四瓣开合","海浪卷边"};
    static final String[] en={"Off","Kinetic type","Sunset road","Radar","Strings","Warp","Honeycomb","Race flag","Laser show","Equalizer","Constellation","Night drive","Tunnel","Code rain","Paper planes","Boost","Edge wash","Tach sweep","Shift lights","Track bar","Falcon wings","Welcome","Side fins","Twin halos","Power bus","Pit board","Tail blades","Comet","Braid","Origami","Twin tide","Scallops","Express","Silk","Pulse","Petals","Breakers"};
    static final String[] words={"RIDE","ON THE MOVE","GO","FREE","KEEP ROLLING","FLOW"};
    static final String[] glyphs="0 1 7 X A 3 8 2 5 R 4 Z".split(" ");
    abstract void line(float x,float y,float a,float b,float width,int color);
    abstract void circle(float x,float y,float r,float width,int color);
    abstract void path(float[] xy,int n,boolean closed,float width,int color);
    abstract void text(String label,float x,float y,float size,float angle,float outline,int color);
    private final float[] xy=new float[196],px=new float[36],py=new float[36];
    private float w,h,d,t,size,pulse,light;
    private int palette,tint;
    static float wave(float cycles){return (float)sin(cycles*2*PI);}
    static float cosw(float cycles){return (float)cos(cycles*2*PI);}
    static float frac(float x){return x-(float)floor(x);}
    static float rand(int i){
        int n=i*0x45d9f3b+0x60e1;n=(n^(n>>>16))*0x45d9f3b;
        return ((n^(n>>>16))&65535)/65536f;
    }
    int col(float k,int alpha){
        int rgb=LightBand.color(palette,k+t*.045,tint);
        // A small white component preserves thin shapes under dark frosted cards.
        return (min(212,round(light*alpha*1.20f))<<24)|LightBand.mix(rgb,0xffffff,36);
    }
    void pt(int i,float x,float y){xy[2*i]=x;xy[2*i+1]=y;}
    void quad(float x,float y,float x1,float y1,float x2,float y2,float x3,float y3,int color){
        pt(0,x,y);pt(1,x1,y1);pt(2,x2,y2);pt(3,x3,y3);path(xy,4,true,0,color);
    }
    void draw(int mode,int palette,int accent,int width,int level,float time,float beat,float drive,int ww,int hh){
        if(ww<=0||hh<=0||level<=0)return;
        this.palette=palette;tint=accent;
        w=ww;h=hh;d=min(w,h);t=time;
        pulse=.5f+.5f*wave(beat);
        light=level*.01f*(.78f+.17f*pulse+.16f*drive);
        size=(.48f+.008f*width)*(.94f+.12f*pulse);
        switch(mode){
            case 1:type();break;
            case 2:road();break;
            case 3:radar();break;
            case 4:strings();break;
            case 5:warp();break;
            case 6:honey();break;
            case 7:flag();break;
            case 8:lasers();break;
            case 9:bars();break;
            case 10:stars();break;
            case 11:city();break;
            case 12:tunnel();break;
            case 13:rain();break;
            case 14:planes();break;
            case 15:arrows();break;
        }
    }
    void type(){
        // Alternate filled and outlined strips, travelling in opposite directions.
        float pitch=d*.285f*size;
        int rows=(int)ceil(h/pitch)+2;
        for(int j=0;j<rows;j++){
            float y=(j-1+frac(t*.14f))*pitch;
            int n=Math.floorMod(j+6000-(int)floor(t*.14f),6);
            String word=words[n];float font=pitch*(word.length()>6?.48f:.83f);
            float span=max(w*.74f,font*word.length()*.72f)+d*.12f;
            float shift=frac(t*(n%2==0?.32f:-.23f)+rand(n))*span;
            for(float x=shift-span;x<w+span;x+=span){
                float yy=y-.115f*(x-w*.5f);
                text(word,x,yy,font,-6.5f,n%2==0?0:d*.004f,col(n*.17f,n%2==0?132:190));
                line(x-span*.44f,yy+pitch*.42f+span*.05f,x+span*.4f,yy+pitch*.42f-span*.046f,d*.004f,col(n*.15f,126));
            }
        }
    }
    void road(){
        float vx=w*(.5f+.095f*wave(t*.086f)),vy=h*(.42f+.035f*wave(t*.14f)),r=d*.185f*size;
        for(int i=0;i<20;i++){
            float a=(i-9.5f)/10,x=r*(float)sqrt(1-a*a);
            line(vx-x,vy-r*(1.12f-a),vx+x,vy-r*(1.12f-a),r*(.10f-.003f*i),col(i*.022f,183));
        }
        for(int i=-10;i<=10;i++){
            float x=vx+i*w*.18f;
            line(vx+i*w*.013f,vy,x,h,d*(abs(i)==2?.011f:.0028f)*size,col(.45f+i*.014f,abs(i)==2?220:119));
        }
        for(int i=0;i<14;i++){
            float f=frac(i/14f+t*.29f),y=vy+f*f*(h-vy);
            line(0,y,w,y,d*(.002f+.006f*f)*size,col(f*.5f,148));
        }
        for(int j=0;j<2;j++){
            for(int i=0;i<=60;i++){
                float k=i/60f,z=k+t*(.023f+.02f*j);
                pt(i,k*w,vy-d*(.12f+.12f*j+.065f*wave(z*4)+.045f*wave(z*12))*abs(k-.5f)*2);
            }
            path(xy,61,false,d*.005f,col(.15f+j*.5f,186));
        }
    }
    void radar(){
        float cx=w*(.5f+.14f*wave(t*.081f)),cy=h*(.5f+.2f*cosw(t*.09f)),r=d*.46f*size;
        for(int j=1;j<=4;j++)circle(cx,cy,r*j/4,d*.0045f,col(.16f*j,122));
        for(int j=0;j<48;j++){
            float a=j/48f,dx=cosw(a)*r,dy=wave(a)*r;
            line(cx+dx,cy+dy,cx+1.045f*dx,cy+1.045f*dy,d*.004f,col(a,158));
        }
        for(int j=0;j<24;j++){
            float a=t*.22f-j*.009f;pt(0,cx,cy);pt(1,cx+r*cosw(a),cy+r*wave(a));pt(2,cx+r*cosw(a-.0095f),cy+r*wave(a-.0095f));
            path(xy,3,true,0,col(.07f,132-j*5));
        }
        line(cx,cy,cx+r*cosw(t*.22f),cy+r*wave(t*.22f),d*.008f,col(.12f,218));
        for(int j=0;j<7;j++)circle(cx+r*.83f*wave(j*.34f),cy+r*.39f*cosw(j*.41f+t*.07f),d*.011f,0,col(.6f,210));
    }
    void strings(){
        for(int j=0;j<15;j++){
            for(int i=0;i<=72;i++){
                float x=i/72f;
                float a=.5f+.15f*wave(x*.64f-t*.18f)+.14f*wave(x*1.6f+t*.2f+j*.028f);
                pt(i,x*w,h*(a+.024f*(j-7)*size+.072f*wave(x*2.4f-t*.35f+j*.023f)));
            }
            path(xy,73,false,d*(j%5==0?.008f:.003f)*size,col(j*.048f,173));
        }
    }
    void warp(){
        float x=w*(.5f+.12f*wave(.1f*t)),y=h*(.48f+.16f*wave(.08f*t));
        for(int i=0;i<154;i++){
            float a=rand(i),q=frac(rand(i+241)+t*(.26f+.15f*rand(i+117)));
            float u=cosw(a)*w,v=wave(a)*h,k=.018f+.8f*q*q*q,b=k*(1-.32f*size*q);
            line(x+u*b,y+v*b,x+u*k,y+v*k,d*(.002f+.012f*q*q)*size,col(a,round(236*q)));
        }
    }
    void honey(){
        float r=d*.081f*size;
        int cols=(int)ceil(w/(r*1.73f))+2,rows=(int)ceil(h/(1.5f*r))+2;
        for(int j=0;j<rows;j++)for(int i=-1;i<cols;i++){
            float x=(i+(j%2)*.5f)*1.732f*r,y=j*1.5f*r;
            float q=.5f+.5f*wave(x/w*.9f+y/h*.8f-t*.28f);
            if(q<.44f)continue;
            for(int k=0;k<6;k++)pt(k,x+wave(k/6f)*r*.91f,y+cosw(k/6f)*r*.91f);
            path(xy,6,true,q>.94f?0:d*.004f,col(q*.7f,round(132*q)));
        }
    }
    void flag(){
        float pitch=d*.104f*size;
        for(int i=-2;i*pitch<w;i++){
            float x=(i+frac(t*.75f)*2)*pitch,b=h*(.48f+.23f*wave(x/w*.79f+t*.21f)),z=h*(.48f+.23f*wave((x+pitch)/w*.79f+t*.21f));
            for(int j=-2;j<2;j++){
                if((j+i)%2!=0)continue;
                quad(x,b+j*pitch,x+pitch,z+j*pitch,x+pitch,z+(j+1)*pitch,x,b+(j+1)*pitch,col(x/w*.5f,172));
            }
            for(int j=-1;j<=1;j+=2)line(x,b+j*2.22f*pitch,x+pitch,z+j*2.22f*pitch,d*.009f,col(.5f,184));
        }
    }
    void lasers(){
        for(int j=0;j<3;j++){
            float x=w*(j==0?.04f:j==1?.96f:.5f),y=j==2?-.025f*h:1.025f*h;
            for(int i=0;i<8;i++){
                float u=w*(.5f+.55f*wave(.15f*t+j*.35f)+(i-3.5f)*.13f*size),v=h-y;
                pt(0,x,y);pt(1,u-w*.045f,v);pt(2,u+w*.045f,v);
                path(xy,3,true,0,col(j*.32f+i*.023f,53));
                line(x,y,u,v,d*.0035f*size,col(j*.32f+i*.023f,158));
            }
        }
    }
    void bars(){
        float step=w/31;
        for(int j=0;j<31;j++){
            float x=(j+.5f)*step,k=j/31f;
            for(int side=0;side<2;side++){
                float value=.46f+.27f*wave(2*k+t*.35f+side*.26f)+.16f*wave(6*k-t*.54f)+.11f*wave(j*.41f+t*.7f);
                float y=side*h,tip=y+(1-side*2)*value*h*.46f*size;
                line(x,y,x,tip,step*.69f,col(k+side*.25f,148));
                line(x,tip,x,tip+(1-side*2)*d*.008f,step*.74f,col(k+.1f,230));
            }
        }
    }
    void stars(){
        for(int i=0;i<32;i++){
            float x=px[i]=w*(rand(i)+.125f*cosw(t*.065f+i*.13f));
            float y=py[i]=h*(rand(i+36)+.155f*wave(t*.047f+i*.19f));
            for(int j=0;j<i;j++){
                float dx=x-px[j],dy=y-py[j],q=(dx*dx+dy*dy)/(d*d*.105f*size);
                if(q<1)line(x,y,px[j],py[j],d*.006f,col(i*.08f,(int)(195*(1-q))));
            }
            circle(x,y,d*.012f*size,0,col(i*.07f,228));
            if(i%5==0)circle(x,y,d*.024f*size,d*.003f,col(i*.07f,187));
        }
    }
    void city(){
        for(int j=0;j<2;j++){
            float step=d*(.115f+.081f*j),off=t*(.38f+.5f*j);
            for(int i=-1;i*step<w+step;i++){
                int id=i+(int)floor(off)+j*100;
                float x=(i-frac(off))*step,y=h*(.92f-(.22f+.45f*rand(id))*(1-.4f*j));
                quad(x,y,x+step*.94f,y,x+step*.94f,h,x,h,col(id*.09f,60+j*26));
                line(x,y,x+step*.94f,y,d*.006f*size,col(id*.09f,211));
                for(int k=0;k<10;k++){
                    float yy=y+d*(.04f+.062f*k);
                    if(yy>h)break;
                    float xx=x+step*(.14f+.33f*(k%2));
                    line(xx,yy,xx+step*.25f,yy,d*.008f*size,col(rand(id+k),182));
                }
            }
        }
    }
    void tunnel(){
        for(int j=0;j<11;j++){
            float q=frac(t*.225f+j/11f),r=q*q*.95f+.025f;
            for(int k=0;k<6;k++){
                float a=t*.045f+k/6f+.125f*q;
                pt(k,w*(.5f+cosw(a)*r),h*(.5f+wave(a)*r));
            }
            path(xy,6,true,d*(.002f+.018f*q*q)*size,col(q*.7f,round(218*q)));
        }
    }
    void rain(){
        float step=d*.053f*size;
        for(int i=0;i*step<w;i++){
            float y=frac(rand(i)+t*(.13f+.22f*rand(i+38)))*(h+step*11);
            for(int j=0;j<11;j++){
                float yy=y-step*j;if(yy<0||yy>h)continue;
                text(glyphs[(i*7+j*3+(int)(t*3))%glyphs.length],(i+.5f)*step,yy,step*.8f,0,0,col(i*.06f,215-j*18));
            }
        }
    }
    void planes(){
        for(int i=0;i<8;i++){
            float u=frac(t*(.09f+.07f*rand(i))+i*.143f),x=(u*1.6f-.27f)*w;
            float y=h*(.09f+frac(rand(i+4)+i*.27f)+.25f-.47f*u);
            float r=d*(.04f+.07f*rand(i+13))*size;
            pt(0,x+r,y-r*.68f);pt(1,x-r,y);pt(2,x-r*.22f,y+r*.21f);
            path(xy,3,true,0,col(i*.19f,220));
            pt(1,x-r*.18f,y+r*.26f);pt(2,x+r*.51f,y+r*.67f);
            path(xy,3,true,0,col(i*.19f+.2f,176));
            for(int k=1;k<7;k++)line(x-r*k,y+r*k*.45f,x-r*(k+.58f),y+r*(k+.58f)*.45f,d*.004f,col(i*.19f,160-20*k));
        }
    }
    void arrows(){
        float pitch=d*.25f*size;
        for(int j=0;j<3;j++)for(int i=-2;i*pitch<h+pitch;i++){
            float x=(j+.5f)*w/3,y=(i-frac(t*.72f+j*.29f)*2)*pitch;
            float r=w*.133f;
            pt(0,x-r,y);pt(1,x,y-pitch*.62f);pt(2,x+r,y);
            path(xy,3,false,d*(i%2==0?.036f:.009f)*size,col(.32f*j+.15f*y/h,170));
        }
    }
}

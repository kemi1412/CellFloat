package cn.cellfloat.monitor;

import static java.lang.Math.*;
import static cn.cellfloat.monitor.MotionArt.*;

/** Original instrument light signatures. No simulated numbers, shift advice or warning icons. */
final class CockpitLights {
    private final MotionArt a;
    private float w,h,d,unit,q,t,gain,head;
    private int palette,accent;
    private final float[] points=new float[162];
    private final int[] colors=new int[81];
    CockpitLights(MotionArt target){a=target;}
    private int color(float x,int alpha){
        return (min(224,round(alpha*gain))<<24)|colors[round(80*max(0,min(1,x)))];
    }
    private int soft(int c,int factor){return (c&0xffffff)|(((c>>>24)*factor/256)<<24);}
    private int hot(int c){return (c&0xff000000)|LightBand.mix(c,0xffffff,147);}
    private void beam(float x,float y,float u,float v,float width,int c){
        a.line(x,y,u,v,width*3.4f,soft(c,26));
        a.line(x,y,u,v,width*1.85f,soft(c,60));
        a.line(x,y,u,v,width,c);
        a.line(x,y,u,v,width*.28f,hot(c));
    }
    private void strip(int n,float width,int c){
        a.path(points,n,false,width*3,soft(c,30));a.path(points,n,false,width*1.7f,soft(c,56));
        a.path(points,n,false,width,c);a.path(points,n,false,width*.26f,hot(c));
    }
    private void point(int j,float x,float y){points[2*j]=x;points[2*j+1]=y;}
    private float lit(float f){return RideSequence.ease((q-f)*23+.55f);}
    private int lamp(float f){
        float delta=abs(head-f);
        return color(f,round(33+lit(f)*151+55*max(0,1-delta*9)));
    }
    private void arc(float x,float y,float rx,float ry,float start,float sweep,float width,int color){
        for(int i=0;i<=48;i++){
            float k=start+sweep*i/48;
            point(i,x+rx*cosw(k),y+ry*wave(k));
        }
        strip(49,width,color);
    }
    void draw(int mode,int palette,int accent,int size,int level,float time,float breath,float drive,
              float speed,int width,int height,RideSequence sequence){
        if(width<=0||height<=0||level<=0)return;
        w=width;h=height;d=min(w,h);t=time;
        unit=d*(.0055f+.000125f*size);
        q=sequence.fill(speed);
        head=sequence.event()?q:frac(time*.37f)*q;
        gain=level*.01f*(sequence.stage==RideSequence.PARKED?(.28f+.72f*RideSequence.ease(speed*12)):sequence.intensity())*(sequence.event()?1.12f:.93f+.08f*wave(breath)+.14f*drive);
        if(this.palette!=palette||this.accent!=accent){
            this.palette=palette;this.accent=accent;
            for(int k=0;k<=80;k++)colors[k]=LightBand.mix(LightBand.color(palette,.53-k*.0058,accent),0xffffff,26);
        }
        switch(mode){
            case 17:tach();break;
            case 18:shift();break;
            case 19:track();break;
            case 20:wings();break;
            case 21:panorama();break;
            case 22:blades();break;
            case 23:projectors();break;
            case 24:power();break;
            case 25:matrix(sequence);break;
            case 26:tails();break;
        }
    }
    private void tach(){
        float x=w*.5f,y=h*.53f,r=d*.455f;
        arc(x,y,r,r,.385f,.73f,unit*.45f,color(.24f,96));
        arc(x,y,r,r,.385f,.73f*q,unit*.96f,color(q,200));
        for(int i=0;i<=48;i++){
            float f=i/48f,k=.385f+.73f*f,dx=cosw(k),dy=wave(k),inner=i%4==0?.72f:.83f;
            a.line(x+dx*r*.94f,y+dy*r*.94f,x+dx*r*inner,y+dy*r*inner,unit*(i%4==0?1.04f:.66f),lamp(f));
        }
        float k=.385f+.73f*q;
        beam(x+r*.6f*cosw(k),y+r*.6f*wave(k),x+r*1.055f*cosw(k),y+r*1.055f*wave(k),unit*.8f,color(q,228));
        for(int side=-1;side<=1;side+=2)beam(x+side*.06f*d,y+.235f*d,x+side*.24f*d,y+.235f*d,unit*.44f,color(q,165));
    }
    private void shift(){
        for(int s=-1;s<=1;s+=2){
            float x=w*.5f;
            for(int i=0;i<5;i++){
                float u=x+s*w*(.44f-i*.09f),y=h*.125f+d*.10f*(1-i*.25f);
                int c=lamp((i+.5f)/5);
                beam(u,y,u-s*w*.071f,y-.014f*d,unit*3.35f,c);
                a.line(u,y+unit*2.5f,u-s*w*.071f,y+unit*2.5f-.014f*d,unit*.32f,hot(c));
            }
            for(int i=0;i<8;i++){
                float y=h*(.86f-i*.066f);
                a.line(x+s*.466f*w,y,x+s*.466f*w,y-.05f*h,unit*1.1f,lamp(i/8f));
            }
            beam(x+s*.46f*w,h*.928f,x+s*(.46f-.44f*q)*w,h*.928f,unit,color(.67f,186));
        }
    }
    private void track(){
        for(int i=0;i<36;i++){
            float f=i/35f,x=w*(.05f+f*.9f),y=h*(.60f-.43f*min(1,f*2.4f));
            float dy=d*(.035f+.055f*f);
            beam(x-d*.013f,y+dy,x+d*.013f,y,unit*1.02f,lamp(f));
            if(i%3==0)a.line(x,y-d*.025f,x+d*.006f,y-d*.046f,unit*.44f,color(f,145));
        }
        point(0,.043f*w,.553f*h);point(1,.411f*w,.106f*h);point(2,.96f*w,.106f*h);
        strip(3,unit*.55f,color(.48f,164));
        for(int j=0;j<3;j++){
            float x=w*(.11f+.07f*j),y=h*(.88f+j*.027f);
            beam(x,y,x+w*(.2f+q*.42f),y,unit*(1-j*.21f),color(.35f+j*.22f,186));
        }
    }
    private void wings(){
        for(int s=-1;s<=1;s+=2)for(int i=0;i<5;i++){
            float k=i*.073f;
            point(0,w*(.5f+s*(.095f+k*.22f)),h*(.64f+k));
            point(1,w*(.5f+s*(.28f+k*.19f)),h*(.57f+k));
            point(2,w*(.5f+s*.47f),h*(.085f+k*1.54f));
            strip(3,unit*(1.65f-i*.19f),lamp(1-(i+.55f)/5));
        }
    }
    private void panorama(){
        for(int i=0;i<2;i++){
            for(int j=0;j<=64;j++){
                float k=j/64f,u=2*k-1;
                point(j,k*w,h*(i==0?.24f-.14f*u*u:.8f+.12f*u*u));
            }
            strip(65,unit*.52f,color(.41f,86));
            for(int s=-1;s<=1;s+=2){
                for(int j=0;j<=40;j++){
                    float u=q*j/40;
                    point(j,(.5f+s*.5f*u)*w,h*(i==0?.24f-.14f*u*u:.8f+.12f*u*u));
                }
                strip(41,unit*(i==0?1.52f:.76f),color(i==0?q:1-q,207));
                for(int j=0;j<=12;j++){
                    float u=max(0,head-.14f+j*.012f);
                    point(j,(.5f+s*.5f*u)*w,h*(i==0?.24f-.14f*u*u:.8f+.12f*u*u));
                }
                strip(13,unit*.8f,hot(color(q,214)));
                if(i==0)beam((.5f+.47f*s)*w,h*.14f,(.5f+.47f*s)*w,h*(.14f+.53f*q),unit*.52f,color(q,155));
            }
        }
    }
    private void blades(){
        for(int s=-1;s<=1;s+=2)for(int i=0;i<13;i++){
            float f=i/12f,y=h*(.89f-f*.74f),x=w*(.5f+.458f*s);
            float len=d*(.075f+.18f*abs(cosw(f*.5f)));
            int c=lamp(f);
            a.quad(x,y,x-s*len,y-.045f*h,x-s*len,y-.057f*h,x,y-.041f*h,c);
            beam(x,y-.04f*h,x-s*len,y-.057f*h,unit*.5f,hot(c));
        }
    }
    private void projectors(){
        boolean portrait=h>w*1.23f;
        for(int s=-1;s<=1;s+=2){
            float r=min(portrait?h*.21f:w*.215f,d*.37f);
            float x=w*(.5f+(portrait?0:s*.249f)),y=h*(.5f+(portrait?s*.245f:0));
            float angle=.25f+s*.075f;
            arc(x,y,r,r,angle,s*.85f,unit*.65f,color(.16f,114));
            arc(x,y,r,r,angle,s*.85f*q,unit*1.54f,color(q,219));
            for(int i=0;i<12;i++){
                float k=s*(i/12f+.024f*t);
                a.line(x+r*.52f*cosw(k),y+r*.52f*wave(k),x+r*.79f*cosw(k+.043f),y+r*.79f*wave(k+.043f),unit*.67f,lamp(i/12f));
            }
            arc(x,y,r*.37f,r*.37f,.5f,1,unit*.42f,color(.18f,192));
        }
    }
    private void power(){
        for(int s=-1;s<=1;s+=2)for(int i=0;i<4;i++){
            float x=w*(.5f+s*(.043f+.049f*i)),k=.15f+i*.043f,z=.85f-i*.043f;
            float u=w*(.5f+s*(.24f+.06f*i));
            point(0,x,.055f*h);point(1,x,h*k);point(2,u,h*(k+.16f));point(3,u,h*(z-.13f));point(4,x,h*z);point(5,x,.945f*h);
            strip(6,unit*.47f,color(.16f*i,87));
            for(int j=0;j<5;j++){
                float v=max(0,min(1,q*5-j));
                float xx=points[j*2],yy=points[j*2+1],dx=points[j*2+2]-xx,dy=points[j*2+3]-yy;
                beam(xx,yy,xx+v*dx,yy+v*dy,unit*.83f,color(j*.2f,198));
                if(head*5>=j&&head*5<j+1)a.circle(xx+(head*5-j)*dx,yy+(head*5-j)*dy,unit*1.24f,0,hot(color(q,215)));
            }
        }
    }
    // Five-row dot matrix. Letters are short status captions, never fake speed data.
    private static final int[][] GO={{7,4,5,5,7},{7,5,5,5,7}};
    private static final int[][] END={{7,4,6,4,7},{9,13,11,9,9},{6,5,5,5,6}};
    private static final int[][] RIDE={{6,5,6,5,5},{7,2,2,2,7},{6,5,5,5,6},{7,4,6,4,7}};
    private static final int[][] IDLE={{7,2,2,2,7},{6,5,5,5,6},{4,4,4,4,7},{7,4,6,4,7}};
    private void matrix(RideSequence seq){
        int[][] letters=seq.stage==RideSequence.START?GO:seq.stage==RideSequence.END?END:seq.stage==RideSequence.RUN?RIDE:IDLE;
        float cell=min(w*.047f,h*.07f),cx=w*.5f;
        int total=letters.length*4-1+(letters==END?1:0);
        float base=h*(.47f+.09f*wave(t*.15f));
        for(int i=0,k=0;i<letters.length;i++){
            int cols=letters==END&&i==1?4:3;
            for(int col=0;col<cols;col++,k++)for(int row=0;row<5;row++){
                float x=cx+(k-(total-1)*.5f)*cell,y=base+(row-2)*cell;
                if((letters[i][row]&(1<<(cols-col-1)))==0)continue;
                float r=cell*(.25f+.11f*lit(k/(float)total));
                int c=color(k/(float)total,130+round(80*lit(k/(float)total)));
                a.quad(x-r,y-r,x+r,y-r,x+r,y+r,x-r,y+r,c);
            }
            k++;
        }
        for(int i=0;i<24;i++){
            float x=w*(.052f+.039f*i);
            for(int j=0;j<2;j++){
                float y=h*(j==0?.14f:.87f),len=.048f*h;
                beam(x,y,x,y+(j==0?len:-len),unit*1.12f,lamp(i/24f));
            }
        }
    }
    private void tails(){
        for(int s=-1;s<=1;s+=2){
            float x=.5f*w;
            for(int j=0;j<3;j++){
                float y=(.24f+j*.154f)*h;
                for(int i=0;i<8;i++){
                    float k=i/8f,l=x+s*w*(.046f+k*.40f);
                    float u=y-.098f*k*k*h;
                    int c=lamp(.025f+k);
                    a.quad(l,u,l+s*.042f*w,u-.013f*h,l+s*.03f*w,u+.074f*h,l-s*.012f*w,u+.088f*h,soft(c,175));
                    beam(l,u,l+s*.042f*w,u-.013f*h,unit*.96f,c);
                    a.line(l,u,l-s*.012f*w,u+.088f*h,unit*.5f,hot(c));
                }
            }
            point(0,x,h*.771f);point(1,x+s*w*.32f,h*.771f);
            point(2,x+s*w*.466f,h*.615f);point(3,x+s*w*.466f,h*.145f);
            strip(4,unit*.73f,color(q,184));
            beam(x,h*.83f,x+s*w*.39f*q,h*.83f,unit*.65f,color(q,177));
        }
    }
}

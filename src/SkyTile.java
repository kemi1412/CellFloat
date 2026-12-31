package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** Shared weather artwork. All dimensions relative to the card, no downloaded assets. */
abstract class SkyTile {
    abstract void moon(float x,float y,float r);
    abstract void oval(float x,float y,float rx,float ry,int color);
    abstract void line(float x,float y,float x2,float y2,float width,int color);
    abstract void label(String text,float x,float y,float size,float limit,int color,boolean bold);
    abstract void gradient(float w,float h,int top,int bottom);
    static final int ICE=0xffc7ecff,WHITE=0xfff7fcff,SUN=0xffffcc50;
    void disc(float x,float y,float r,int color){oval(x,y,r,r,color);}
    static int kind(int code){
        if(code<0)return -1;
        if(code<=2)return code;
        if(code==3)return 3;
        if(code<=48)return 4;
        if(code>=95)return 7;
        if(code>=71&&code<=77||code==85||code==86)return 6;
        return 5;
    }
    void scene(float w,float h,int code,boolean day){
        int k=kind(code);
        if(k<0)return;
        int bg=!day?0xde222451:k==7?0xdc594474:k==6?0xc36898bd:k==4?0xca687d90:k>2?0xc1436487:0xce208bc7;
        gradient(w,h,bg,day?0x94364d74:0xb7111538);
        if(!day)for(int i=0;i<13;i++)
            disc(w*((13+37*i)%100)*.01f,h*((7+17*i)%78)*.01f,min(w,h)*.008f,0x99fff1c1);
        if(k>=5)for(int i=0;i<18;i++){
            float x=w*((7+41*i)%100)*.01f,y=h*((5+19*i)%98)*.01f;
            if(k==6)disc(x,y,h*.014f,0x70ffffff);
            else line(x,y,x-h*.035f,y+h*.084f,h*.009f,0x55c6eaff);
        }
        if(k==4)for(int i=0;i<4;i++)line(0,h*(.35f+i*.13f),w,h*(.35f+i*.13f),h*.045f,0x23ffffff);
        oval(w*.88f,h*1.29f,w*.76f,h*.54f,0x544a84a2);
        oval(w*.06f,h*1.18f,w*.62f,h*.41f,0x655292b4);
        oval(w*.68f,h*1.24f,w*.84f,h*.36f,0x85213458);
    }
    void symbol(float x,float y,float d,int code,boolean day){
        int k=kind(code);
        if(k<0)return;
        float u=d*.01f;
        if(k<=2){
            float cx=k==0?x:x+15*u,cy=k==0?y:y-14*u,r=(k==0?28:21)*u;
            if(day){
                for(int j=0;j<8;j++){
                    float a=(float)cos(PI*j/4),b=(float)sin(PI*j/4);
                    line(cx+a*r*1.27f,cy+b*r*1.27f,cx+a*r*1.51f,cy+b*r*1.51f,5*u,SUN);
                }
                disc(cx,cy,r,0xffffae3d);disc(cx,cy-r*.1f,r*.91f,0xffffdd64);
            }else{
                moon(cx,cy,r);
                line(cx+r*.53f,cy-r*.62f,cx+r*.53f,cy-r*.1f,4*u,WHITE);
                line(cx+r*.29f,cy-r*.36f,cx+r*.77f,cy-r*.36f,4*u,WHITE);
            }
            if(k==0)return;
        }
        float yy=y+(k<=2?14:k==3?4:-9)*u;
        if(k==3)oval(x+14*u,yy-11*u,30*u,22*u,0x95a6c4ef);
        for(int i=0;i<2;i++){
            int col=i==0?0xff92bce5:WHITE;
            float cy=yy+(i==0?5:0)*u;
            line(x-24*u,cy,x+24*u,cy,34*u,col);
            disc(x-5*u,cy-10*u,23*u,col);disc(x+16*u,cy-4*u,17*u,col);
        }
        for(int j=-1;j<=1;j++){
            float xx=x+23*j*u;
            if(k==4)line(x-34*u,y+(28+10*j)*u,x+30*u,y+(28+10*j)*u,5*u,ICE);
            if(k==5)line(xx+3*u,y+21*u,xx-4*u,y+37*u,7*u,0xff69dcff);
            if(k==6){
                line(xx,y+21*u,xx,y+37*u,4*u,WHITE);
                for(int i=-1;i<=1;i+=2)line(xx-7*u,y+(29-4*i)*u,xx+7*u,y+(29+4*i)*u,4*u,WHITE);
            }
        }
        if(k==7){
            line(x+6*u,y+9*u,x-8*u,y+26*u,9*u,SUN);
            line(x-8*u,y+26*u,x+7*u,y+26*u,9*u,SUN);
            line(x+7*u,y+26*u,x-5*u,y+43*u,9*u,SUN);
        }
    }
    void content(float w,float h,int id,String title,String value,String unit,int code,boolean day,int ink){
        float d=min(w,h),y=title.isEmpty()?h*.5f:h*.625f;
        if(!title.isEmpty())label(title,w*.5f,h*.225f,min(h*.232f,w*.132f),w*.88f,0xffe3f3ff,false);
        if(id==12){
            if(w<.94f*h){
                symbol(w*.5f,h*.46f,min(w*.56f,h*.39f),code,day);
                label(value,w*.5f,h*.80f,h*.24f,w*.91f,ink,true);
            }else{
                float size=min(w*.39f,h*.56f);
                symbol(w*.247f,y,size,code,day);
                label(value,w*.69f,y,h*.345f,w*.50f,ink,true);
            }
            return;
        }
        float u=d*.01f,x=w*.18f;
        if(id==13){
            line(x,y-17*u,x,y+9*u,15*u,WHITE);disc(x,y+12*u,11*u,WHITE);
            line(x,y-8*u,x,y+10*u,6*u,0xffff925b);disc(x,y+12*u,7*u,0xffff925b);
            for(int i=0;i<3;i++)line(x+12*u,y-(16-i*7)*u,x+16*u,y-(16-i*7)*u,2*u,ICE);
        }else{
            for(int j=0;j<16;j++){
                float a=j*u*.91f;
                line(x-a,y+(j*1.55f-21)*u,x+a,y+(j*1.55f-21)*u,3*u,0xff63d9ff);
            }
            disc(x,y+5*u,15*u,0xff63d9ff);
            line(x-8*u,y+6*u,x-5*u,y+11*u,3*u,WHITE);
        }
        float cx=unit.isEmpty()?.63f:.54f;
        float run=min(w*.47f,h*.40f*(value.length()*.58f-(value.contains(".")?.29f:0)));
        label(value,w*cx,y,h*.40f,w*(unit.isEmpty()?.64f:.47f),ink,true);
        if(!unit.isEmpty())label(unit,min(w*.875f,w*cx+run*.5f+w*.094f),y+h*.046f,h*.22f,w*.19f,0xffd2e7fb,false);
    }
    /** Classic cards already have a glass panel. Draw only the caption and reading. */
    static void classic(Cluster.Face f,float w,float h,int id,String title,String value,String unit,
                        int code,boolean day,int ink,int caption){
        boolean wide=w>2.65f*h&&!title.isEmpty();
        if(!title.isEmpty()){
            float cap=wide?w*.43f:w*.88f;
            float size=min(h*(wide?.208f:.178f),w*.128f);
            float total=f.length(title,size,0)+1.55f*size;
            float scale=min(1,cap/max(1,total));
            float mid=w*(wide?.257f:.5f),cy=h*(wide?.5f:.25f);
            float em=size*scale;
            outline(f,id,code,day,mid-total*scale*.5f+.6f*em,cy,em*1.18f,f.tint(caption,211));
            f.type(title,mid+.775f*em,cy,em,cap-1.55f*em,caption,0);
        }
        float size=min(h*(wide?.37f:.32f),w*.28f),us=size*.52f;
        float a=f.length(value,size,1),b=f.length(unit,us,0),gap=b>0?size*.10f:0;
        float scale=min(1,w*(wide?.44f:.87f)/max(1,a+b+gap));
        float x=w*(wide?.73f:.5f),y=h*(wide||title.isEmpty()?.5f:.64f);
        f.type(value,x-(b+gap)*scale*.5f,y,size*scale,a*scale,ink,1);
        if(b>0)f.type(unit,x+(a+gap)*scale*.5f,y+size*scale*.12f,us*scale,b*scale,caption,0);
    }
    static void outline(Cluster.Face f,int id,int code,boolean day,float x,float y,float size,int col){
        float u=size/20,s=max(.8f,1.55f*u);
        if(id==13){
            f.arc(x-u,y+5*u,4*u,-60,300,s,col);
            f.stroke(x-3*u,y+1.55f*u,x-3*u,y-7*u,s,col);
            f.stroke(x+u,y+1.55f*u,x+u,y-7*u,s,col);
            f.arc(x-u,y-7*u,2*u,180,180,s,col);
            f.stroke(x-u,y+5*u,x-u,y-u,s,col);
            for(int i=-6;i<=0;i+=3)f.stroke(x+4*u,y+i*u,x+6*u,y+i*u,s,col);
            return;
        }
        if(id==14){
            f.arc(x,y+2*u,6.5f*u,-30,240,s,col);
            for(int i=-1;i<=1;i+=2)f.stroke(x,y-9*u,x+i*5.63f*u,y-1.25f*u,s,col);
            f.arc(x,y+2*u,3.2f*u,110,60,s,col);return;
        }
        int k=kind(code);
        if(k<0)return;
        if(k==0){
            if(day){
                f.arc(x,y,4.6f*u,0,360,s,col);
                for(int i=0;i<8;i++){
                    float a=u*(float)cos(i*PI/4),b=u*(float)sin(i*PI/4);
                    f.stroke(x+7*a,y+7*b,x+9*a,y+9*b,s,col);
                }
            }else{
                f.arc(x,y,8*u,0,270,s,col);
                f.arc(x+6*u,y-6*u,6.325f*u,71.565f,126.87f,s,col);
                f.stroke(x+6*u,y-9*u,x+6*u,y-5*u,s,col);
                f.stroke(x+4*u,y-7*u,x+8*u,y-7*u,s,col);
            }
            return;
        }
        float cy=y+(k>=4?-u:2*u);
        if(k<=2)f.arc(x+5*u,cy-6*u,4*u,225,158,s,col);
        f.arc(x-5*u,cy,4*u,90,180,s,col);
        f.arc(x,cy-2*u,5.4f*u,202,136,s,col);
        f.arc(x+5*u,cy,4*u,-90,180,s,col);
        f.stroke(x-5*u,cy+4*u,x+5*u,cy+4*u,s,col);
        if(k==4)f.stroke(x-7*u,y+7*u,x+7*u,y+7*u,s,col);
        if(k==5||k==6)for(int i=-1;i<=1;i++){
            float xx=x+5*i*u;
            f.stroke(xx,y+6*u,xx-(k==5?1.5f:0)*u,y+9*u,s,col);
            if(k==6)f.stroke(xx-1.5f*u,y+7.5f*u,xx+1.5f*u,y+7.5f*u,s,col);
        }
        if(k==7){
            f.stroke(x+u,y+2*u,x-2*u,y+6*u,s,col);
            f.stroke(x-2*u,y+6*u,x+2*u,y+6*u,s,col);
            f.stroke(x+2*u,y+6*u,x-u,y+10*u,s,col);
        }
    }
}

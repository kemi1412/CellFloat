package cn.cellfloat.monitor;
import static java.lang.Math.*;

/** The numerical readout always shows the latest sample. Only its light trace interpolates. */
final class CabinArt {
    static final int[] tones={0,0xffff95b9,0xffff8456,0xff72f2df};
    static final int[] dark={0,0xff21142c,0xff140f21,0xff041e2c};
    static final int[] scenes={0,4,6,2};
    static final int WHITE=0xfffafaff;
    static int mix(int a,int b,float k){
        return 0xff000000|LightBand.mix(a,b,(int)(256*min(1,max(0,k))));
    }
    static float ratio(String value,int scale){
        if(!Cluster.valid(value))return -1;
        try{float f=Float.parseFloat(value);return Float.isFinite(f)?min(1,max(0,f/scale)):-1;}
        catch(NumberFormatException e){return -1;}
    }
    static void reading(Cluster.Face f,String value,String unit,float x,float y,float size,float limit,int ink,int soft){
        float number=f.length(value,size,1),suffix=f.length(unit,size*.55f,0);
        float space=unit.isEmpty()?0:size*.083f;
        float scale=min(1,limit/max(.01f,number+suffix+space));
        f.type(value,x-(suffix+space)*scale*.5f,y,size*scale,number*scale,ink,1);
        if(!unit.isEmpty())f.type(unit,x+(number+space)*scale*.5f,y+size*scale*.097f,size*scale*.55f,suffix*scale,soft,0);
    }
    static void field(Cluster.Face f,SkyTile weather,int mode,int id,String title,String value,String unit,
                      float w,float h,int accent,int ink,int code,boolean day,int range,float progress){
        float d=min(w,h),x=w*.5f,y=h*.5f;
        int soft=mix(accent,WHITE,.71f);
        if(id==8){
            dial(f,mode,title,value,unit,w,h,accent,ink,range,progress);return;
        }
        if(id==12){
            weather.symbol(x,title.isEmpty()?h*.34f:h*.39f,min(w*.62f,h*.54f),code,day);
            f.type(value,x,h*.765f,h*.25f,w*.94f,ink,1);
            if(!title.isEmpty())f.type(title,x,h*.091f,h*.135f,w*.95f,soft,0);
            return;
        }
        if(id==11){
            f.type(value,x,title.isEmpty()?y:h*.43f,h*.48f,w*.95f,ink,1);
            f.type(title,x,h*.795f,h*.18f,w*.94f,soft,0);return;
        }
        if(id==13||id==14){
            weather.content(w,h,id,title,value,unit,code,day,ink);return;
        }
        if(id==2||id==6){
            float u=min(d*.0105f,w*.0059f),cx=w*.122f,cy=h*.46f;
            float q=ratio(value,100);
            if(id==2){
                f.block(cx-11*u,cy-17*u,22*u,34*u,4*u,soft);
                f.block(cx-8.5f*u,cy-14.5f*u,17*u,29*u,2*u,0xff211e38);
                f.block(cx-4*u,cy-21*u,8*u,3*u,1*u,soft);
                if(q>0)f.block(cx-7*u,cy+(13-26*q)*u,14*u,26*u*q,u,accent);
            }else{
                f.arc(cx+5*u,cy-10*u,7*u,0,360,4*u,accent);
                f.stroke(cx+5*u,cy-2*u,cx-7*u,cy+9*u,2*u,soft);
                f.arc(cx-8*u,cy+13*u,4*u,0,360,3*u,accent);
            }
            f.type(title,w*.595f,h*.22f,h*.183f,w*.73f,soft,0);
            reading(f,value,unit,w*.60f,title.isEmpty()?h*.45f:h*.585f,h*.43f,w*.72f,ink,soft);
            if(id==2){
                f.block(w*.07f,h*.89f,w*.86f,h*.047f,h*.02f,0x35ffffff);
                if(q>0)for(int i=0;i<24;i++)
                    f.block(w*(.07f+.86f*q*i/24),h*.89f,w*.86f*q/24+.3f,h*.047f,0,
                        mix(accent,mode==1?0xffffd27e:mode==2?0xffff4e38:0xff72bdff,i/24f));
            }else f.stroke(.08f*w,h*.918f,.92f*w,h*.918f,h*.01f,f.tint(accent,84));
            return;
        }
        float size=min(h*.45f,w*.30f);
        reading(f,value,unit,x,title.isEmpty()?y:h*.377f,size,w*.90f,Cluster.valid(value)?ink:f.tint(soft,157),soft);
        f.type(title,x,h*.783f,h*.215f,w*.93f,soft,0);
    }
    static void dial(Cluster.Face f,int mode,String title,String value,String unit,float w,float h,int color,int ink,int range,float progress){
        float x=w/2,y=h/2,d=min(w,h),q=max(0,progress);
        int second=mode==1?0xffffcd76:mode==2?0xffff3858:0xff4c9dff;
        if(mode==1){
            float r=min(w*.465f,h*.54f);y=h*.55f;
            f.arc(x,y,r,140,260,r*.018f,0x67ffffff);
            if(q>0){
                f.arc(x,y,r,140,260*q,r*.125f,f.tint(color,38));
                for(int i=0;i<32*q;i++)
                    f.arc(x,y,r,140+i*260f/32,min(260*q-i*260f/32,8.125f),r*.048f,mix(color,second,i/32f));
            }
            for(int i=0;i<=60;i++){
                double a=toRadians(140+i*260f/60);
                float u=(float)cos(a),v=(float)sin(a),k=i%10==0?.876f:.937f;
                f.stroke(x+r*k*u,y+r*k*v,x+r*.977f*u,y+r*.977f*v,r*(i%10==0?.016f:.006f),i>49?second:0xaffffaff);
                if(i%10==0)f.type(Integer.toString(i*range/60),x+r*.788f*u,y+r*.788f*v,r*.106f,r*.27f,0xffefebff,1);
            }
            if(progress>=0){
                double a=toRadians(140+260*q);float u=(float)cos(a),v=(float)sin(a);
                f.stroke(x+r*.88f*u,y+r*.88f*v,x+r*1.035f*u,y+r*1.035f*v,.027f*r,WHITE);
            }
            d=r*1.94f;
        }else if(mode==2){
            for(int i=0;i<36;i++){
                float t=i/35f,a=w*(.04f+t*.89f),b=h*(.35f-.22f*min(1,t*2.75f));
                f.stroke(a,b,a+w*.025f,b-h*.10f,w*.014f,t<q?mix(color,second,t):0x43ffffff);
            }
            f.stroke(w*.07f,h*.94f,w*.93f,h*.94f,h*.009f,0x45ffffff);
            if(q>0)f.stroke(w*.07f,h*.94f,w*(.07f+.86f*q),h*.94f,h*.012f,color);
            y=h*.575f;
        }else{
            for(int side=-1;side<=1;side+=2)for(int i=0;i<18;i++){
                float t=i/17f,yy=h*(.85f-t*.70f),a=x+side*w*(.38f+.065f*(float)sin(PI*t));
                f.stroke(a,yy,a-side*w*.066f,yy-h*.044f,d*.021f,t<q?mix(color,second,t):0x45d7f7ff);
            }
            f.arc(x,y,d*.43f,228,84,d*.008f,color);
            f.arc(x,y,d*.43f,48,84,d*.008f,second);
        }
        f.type(title,x,y-d*.215f,d*.071f,min(w*.54f,d*.71f),mix(color,WHITE,.72f),0);
        f.type(value,x,y,min(h*.365f,w*.34f),mode==1?d*.59f:w*(mode==3?.59f:.64f),ink,mode==3?1:2);
        f.type(unit,x,y+d*.224f,d*.088f,w*.45f,color,1);
    }
}

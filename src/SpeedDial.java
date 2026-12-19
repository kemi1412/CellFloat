package cn.cellfloat.monitor;
import static java.lang.Math.*;

/** Foreground only. The caller owns the complete card surface and clipping. */
final class SpeedDial {
    static float fraction(String value,int range){
        if(value==null||range<=0)return -1;
        try{
            float v=Float.parseFloat(value);
            return Float.isFinite(v)&&v>=0?min(1,v/range):-1;
        }catch(NumberFormatException ignored){return -1;}
    }
    static void draw(Cluster.Face f,int mode,int range,String title,String reading,String unit,
                     float w,float h,int ink,int text){
        float v=fraction(reading,range);
        int sub=f.tint(text,196),quiet=f.tint(text,65);
        float d=min(w,h),cx=w*.5f;
        if(mode==3){
            float x0=.10f*w,len=.80f*w,y=.69f*h;
            f.type(title,cx,.133f*h,d*.10f,w*.8f,sub,0);
            f.type(reading,cx,.365f*h,d*.33f,w*.80f,text,1);
            f.type(unit,cx,.562f*h,d*.091f,w*.66f,ink,1);
            f.stroke(x0,y,x0+len,y,d*.018f,quiet);
            if(v>=0)f.stroke(x0,y,x0+len*v,y,d*.018f,ink);
            for(int j=0;j<=24;j++){
                float x=x0+len*j/24;boolean major=j%6==0;
                f.stroke(x,y+.03f*h,x,y+(major?.09f:.052f)*h,d*.009f,major?text:quiet);
                if(major)f.type(Integer.toString(range*j/24),x,.865f*h,.078f*d,w*.15f,sub,1);
            }
            if(v>=0){
                float x=x0+len*v;
                f.stroke(x-d*.027f,y-d*.056f,x,y,d*.02f,ink);
                f.stroke(x+d*.027f,y-d*.056f,x,y,d*.02f,ink);
            }
            return;
        }
        boolean split=w>h*1.78f,seg=mode==2;
        float x=split?w*.26f:cx,y=split?h*.68f:h*.51f;
        float r=min(w*(split?.214f:.435f),h*(split?.564f:.415f));
        float start=seg?166:180,sweep=seg?208:180;
        if(!seg){
            f.arc(x,y,r,start,sweep,r*.045f,quiet);
            if(v>0)f.arc(x,y,r,start,sweep*v,r*.045f,ink);
        }
        for(int i=0;i<=36;i++){
            float k=i/36f;
            double angle=toRadians(start+sweep*k);
            float dx=(float)cos(angle)*r,dy=(float)sin(angle)*r;
            boolean major=i%6==0;
            float inner=major?.82f:seg?.882f:.915f;
            float outer=seg?1:.965f;
            f.stroke(x+inner*dx,y+inner*dy,x+outer*dx,y+outer*dy,
                    r*(seg?.042f:major?.023f:.012f),v>=k?ink:major?text:quiet);
            if(major)f.type(Integer.toString(range*i/36),x+.665f*dx,y+.665f*dy,r*.115f,r*.25f,sub,1);
        }
        if(v>=0){
            double theta=toRadians(start+sweep*v);
            float dx=(float)cos(theta)*r,dy=(float)sin(theta)*r;
            f.stroke(x-.105f*dx,y-.105f*dy,x+.53f*dx,y+.53f*dy,.042f*r,ink);
            f.stroke(x+.79f*dx,y+.79f*dy,x+.96f*dx,y+.96f*dy,.016f*r,ink);
            f.block(x-.066f*r,y-.066f*r,r*.132f,r*.132f,r*.066f,ink);
            f.block(x-.025f*r,y-.025f*r,r*.05f,r*.05f,r*.025f,text);
        }
        if(split){
            f.type(title,w*.735f,h*.22f,h*.132f,w*.4f,sub,0);
            f.type(reading,w*.735f,h*.51f,h*.39f,w*.4f,text,seg?2:1);
            f.type(unit,w*.735f,h*.797f,h*.126f,w*.4f,ink,1);
        }else{
            f.type(title,cx,h*.62f,d*.088f,w*.5f,sub,0);
            f.type(reading,cx,h*.774f,d*.245f,w*.79f,text,seg?2:1);
            f.type(unit,cx,h*.928f,d*.082f,w*.64f,ink,1);
        }
    }
}

package cn.cellfloat.monitor;
import java.util.*;
import static cn.cellfloat.monitor.Cluster.*;
import static java.lang.Math.*;

/** The open portion of the sky layout is reserved for the supplied illustration. */
final class SkyLayout {
    static final int ID=8;
    static List<Cell> arrange(boolean wide,int mask){
        return arrange(wide?2f:.5f,mask);
    }
    static List<Cell> arrange(float aspect,int mask){
        List<Cell> out=new ArrayList<>();
        List<Integer> ride=new ArrayList<>(),info=new ArrayList<>();
        for(int id:order)if((mask&(1<<id))!=0)(id<11?ride:info).add(id);
        if(aspect>=1){
            // Keep the faces in the middle visible. All allocated strips, including
            // a partial last row, stretch to their neighbours without reserved slots.
            int count=ride.size();
            int side=count<=5?0:count<=7?2:count<=9?3:4;
            float sideW=side==0?0:limit((side==4?.312f:.238f)+.05f*(2-aspect),.206f,.344f);
            float head=info.isEmpty()?0:.137f;
            if(!info.isEmpty()){
                float wi=max(sideW,new float[]{0,.228f,.317f,.422f,.504f}[info.size()]);
                grid(out,info,1-wi,0,wi,head,info.size(),2);
            }
            if(count==0)return out;
            float bottom=limit(.286f-.0049f*count+.018f*(aspect-2),.222f,.28f);
            int hero=ride.remove(0);
            if(count<=4){
                // A single, continuous strip for one reading or a GPS-only trip.
                float width=count==1?1:count==2?.587f:count==3?.435f:.356f;
                out.add(new Cell(hero,0,0,1-bottom,width,bottom));
                if(!ride.isEmpty())grid(out,ride,width,1-bottom,1-width,bottom,ride.size(),1);
            }else{
                out.add(new Cell(hero,0,0,0,.282f,.412f));
                if(side>0)grid(out,ride.subList(0,side),1-sideW,head,sideW,1-head-bottom,side==4?2:1,1);
                grid(out,ride.subList(side,ride.size()),0,1-bottom,1,bottom,ride.size()-side,1);
            }
        }else{
            // Keep the illustration above the readings. Share all remaining height
            // between the main value and the live rows, even with just one value.
            float infoH=info.isEmpty()?0:.084f;
            float start=ride.isEmpty()?1-infoH:.323f;
            if(!info.isEmpty())grid(out,info,0,start,1,infoH,info.size(),2);
            if(ride.isEmpty())return out;
            int hero=ride.remove(0),n=ride.size(),cols=n>6?3:2;
            float y=start+infoH;
            float fraction=n==0?1:limit(.584f-.026f*n+.13f*(aspect-.5f),.316f,.6f);
            float heroH=(1-y)*fraction;
            out.add(new Cell(hero,0,0,y,1,heroH));
            if(n>0)grid(out,ride,0,y+heroH,1,1-y-heroH,cols,1);
        }
        return out;
    }
}

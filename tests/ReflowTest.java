package cn.cellfloat.monitor;

import java.util.*;
import static cn.cellfloat.monitor.DashLayout.*;

/** Check real partitions over rounded phone, tablet and square viewports. */
final class ReflowTest {
    static int layouts;
    static void require(boolean ok,int mask,String label){
        if(!ok)throw new AssertionError(label+" profile="+mask);
    }
    static void close(float a,float b,int mask,String label){
        require(Math.abs(a-b)<.00005f,mask,label);
    }
    static void frame(int theme,int w,int h,int mask){
        List<Cluster.Cell> cells=Cluster.arrange(theme,w,h,mask);
        int live=0;
        float sum=0,lower=0,right=0,infoBottom=0,bottomY=1;
        for(Cluster.Cell a:cells){
            require((live&(1<<a.id))==0&&a.w>0&&a.h>0&&a.x>=0&&a.y>=0&&a.x+a.w<=1.00001&&a.y+a.h<=1.00001,mask,"bounds");
            for(Cluster.Cell b:cells)if(a!=b)
                require(a.x+a.w<=b.x+.00001f||b.x+b.w<=a.x+.00001f||a.y+a.h<=b.y+.00001f||b.y+b.h<=a.y+.00001f,mask,"overlap");
            sum+=a.w*a.h;live|=1<<a.id;
            if(a.rank==2)infoBottom=Math.max(infoBottom,a.y+a.h);
            if(a.y+a.h>.99999f){
                lower+=a.w;bottomY=a.y;
            }else if(a.x+a.w>.99999f&&a.rank==1)right+=a.h;
        }
        require(live==mask,mask,"field lost");
        if(live==0)return;
        if(theme!=SkyLayout.ID)close(sum,1,mask,"unfilled screen");
        else if(w<h)close(sum,(mask&DATA_FIELDS)==0?.084f:.677f,mask,"portrait strip");
        else if((mask&DATA_FIELDS)!=0){
            close(lower,1,mask,"landscape strip");
            if(Integer.bitCount(mask&DATA_FIELDS)>=6)close(right+infoBottom,bottomY,mask,"sidebar");
        }
        layouts++;
    }
    public static void main(String[] args){
        int[][] sizes={{1520,720},{720,1520},{2560,1080},{1080,2560},{1024,768},{768,1024},{1000,1000}};
        for(int[] size:sizes)for(int theme=0;theme<9;theme++)for(int mask=0;mask<=DATA_FIELDS;mask++){
            int info=(mask%16)<<DATE;
            frame(theme,size[0],size[1],mask|info);
            frame(theme,size[0],size[1],mask|(1<<DATE));
        }
        int complete=DATA_FIELDS|1<<DATE,partial=1792|1<<DATE;
        String key="wide.4.8.";
        String full=sizeKey(key,8,0,complete,complete),gps=sizeKey(key,8,0,partial,complete);
        require(!full.equals(gps)&&full.equals(key+"size"),complete,"complete scale");
        require(!gps.equals(sizeKey(key,8,1,partial,complete)),partial,"theme scale");
        require(full.equals(sizeKey(key,8,0,complete,complete)),complete,"restoration");
        for(int theme=0;theme<9;theme++)for(boolean wide:new boolean[]{true,false}){
            float[] area=new float[2];int i=0;
            for(int mask:new int[]{complete,partial}){
                for(Cluster.Cell c:Cluster.arrange(theme,wide,mask))if(c.id==8)area[i]=c.w*c.h;
                i++;
            }
            require(area[1]>area[0],partial,"speed should expand "+theme+" "+wide);
        }
        System.out.println(layouts+" phone and tablet reflow layouts passed");
    }
}

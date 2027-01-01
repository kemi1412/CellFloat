package cn.cellfloat.monitor;

import java.util.*;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Cluster.Cell;

/** Controls float above the full safe content area. */
final class CabinGrid {
    final ArrayList<Cell> cells=new ArrayList<>(15);
    Cell song,panel;
    final boolean wide;
    final float width,height;
    static final int[] metrics={9,10,5,0,1,4,3,7};
    static final int[] header={11,12,13,14};
    static final int[] energy={2,6};
    private static boolean has(int m,int i){return (m&(1<<i))!=0;}
    static float share(int i,int[] weights){
        float k=i==11?1.31f:i==12?1.12f:1;
        return weights==null?k:k*(1+(weights[i]-AdaptiveGrid.defaults[i])*.055f);
    }
    void row(int mask,int[] ids,float x,float y,float w,float h,int[] weights){
        float sum=0;
        for(int i:ids)if(has(mask,i))sum+=share(i,weights);
        for(int i:ids)if(has(mask,i)){
            float a=w*(share(i,weights))/sum;
            cells.add(new Cell(i,0,x,y,a,h));x+=a;
        }
    }
    void group(int mask,int[] weight,float x,float y,float w,float h,int mode){
        int[] a=new int[8];int n=0;
        for(int id:metrics)if(has(mask,id)){
            int j=n++;
            while(j>0&&weight[a[j-1]]<weight[id]){a[j]=a[j-1];j--;}
            a[j]=id;
        }
        if(n==0)return;
        panel=new Cell(-2,0,x,y,w,h);
        int cols=mode==3&&wide&&n>=7?4:3;
        int rows=(n+cols-1)/cols;
        for(int r=0,i=0;r<rows;r++){
            int count=(n-i+rows-r-1)/(rows-r);
            float total=0;
            for(int j=0;j<count;j++)total+=9+weight[a[i+j]];
            float left=x;
            for(int j=0;j<count;j++){
                int id=a[i++];float cw=w*(9+weight[id])/total;
                cells.add(new Cell(id,1,left,y+r*h/rows,cw,h/rows));left+=cw;
            }
        }
    }
    CabinGrid(int mode,float aspect,int mask,boolean music,int[] weight,float[] manual){
        this(mode,aspect,mask,music?1f:0f,weight,manual);
    }
    CabinGrid(int mode,float aspect,int mask,float mix,int[] weight,float[] manual){
        boolean music=mix>0;
        wide=aspect>=1;
        width=height=1;
        boolean dial=has(mask,8),power=has(mask,2)||has(mask,6),info=(mask&0x7800)!=0;
        int n=Integer.bitCount(mask&0x6bb);
        if(manual!=null&&dial){
            float[] m={manual[0]/width,manual[1]/height,manual[2]/width,manual[3]/height};
            AdaptiveGrid grid=new AdaptiveGrid(aspect*width/height,mask,music,true,weight,m,.22f);
            cells.addAll(grid.cells);song=grid.music;
            for(Cell f:cells)scale(f);
            if(song!=null)scale(song);
            return;
        }
        float top=!info?0:wide?.195f:.169f-.057f*mix;
        if(!wide&&has(mask,13)&&has(mask,14)){
            float cut=has(mask,11)&&has(mask,12)?.665f:has(mask,11)||has(mask,12)?.53f:0;
            row(mask&0x1800,header,0,0,cut,top,weight);
            cells.add(new Cell(13,0,cut,0,1-cut,top/2));
            cells.add(new Cell(14,0,cut,top/2,1-cut,top/2));
        }else if(info)row(mask,header,0,0,width,top,weight);
        float x=0,y=top,w=width,h=height-top;
        if(music){
            if(wide){
                float mw=mix*w*(.226f+weight[15]*.022f);
                song=new Cell(-1,0,w-mw,y,mw,h);w-=mw;
            }else{
                float mh=mix*height*(.17f+.019f*weight[15]);
                song=new Cell(-1,0,0,y,1,mh);y+=mh;h-=mh;
            }
        }
        if(wide&&dial&&(power||n>0)){
            float dw=w*(mode==2?.49f:mode==3?.40f:.45f)+w*(weight[8]-3)*.022f;
            boolean right=mode==3;
            cells.add(new Cell(8,0,right?w-dw:0,y,dw,h));
            if(!right)x+=dw;
            w-=dw;dial=false;
        }
        float sp=dial?(mode==2?.34f:mode==3?.43f:.49f)+.025f*(weight[8]-3):0;
        float ep=power?.21f+.007f*(weight[2]+weight[6]-10):0,rest=n==0?0:(n<=3?.18f:n<=6?.30f:.405f);
        float total=sp+ep+rest;
        if(total==0){reserveSky(mix);return;}
        float sh=h*sp/total,eh=h*ep/total;
        if(mode==2&&!wide&&power){row(mask,energy,x,y,w,eh,weight);y+=eh;}
        if(dial){cells.add(new Cell(8,0,x,y,w,sh));y+=sh;}
        boolean bottom=mode==3;
        if(power&&!(mode==2&&!wide)){
            row(mask,energy,x,bottom?height-eh:y,w,eh,weight);
            if(!bottom)y+=eh;
        }
        if(n>0)group(mask,weight,x,y,w,h*rest/total,mode);
        reserveSky(mix);
    }
    private void reserveSky(float mix){
        float fraction=(wide?.14f:.24f)*(1-mix);
        if(fraction<=0)return;
        for(Cell f:cells)lower(f,fraction);
        if(panel!=null)lower(panel,fraction);
        if(song!=null)lower(song,fraction);
    }
    private void lower(Cell f,float fraction){
        f.y=height*fraction+f.y*(1-fraction);f.h*=1-fraction;
    }
    private void scale(Cell f){f.x*=width;f.w*=width;f.y*=height;f.h*=height;}
}

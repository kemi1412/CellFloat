package cn.cellfloat.monitor;

import java.util.*;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Cluster.Cell;

/** All rectangles use fractions of the usable area, before card gutters. */
final class AdaptiveGrid {
    static final int[] defaults={3,2,5,2,3,3,5,1,5,4,3,3,2,1,1,5};
    static float clamp(float v,float lo,float hi){return min(hi,max(lo,v));}
    static final class Zone {
        float x,y,w,h;
        int count;
        Zone(float x,float y,float w,float h){this.x=x;this.y=y;this.w=w;this.h=h;}
        float score(float aspect){
            float d=min(w*aspect,h);
            return w*h*min(1,d/(min(1,aspect)*.21f))/(count+1);
        }
    }
    final List<Cell> cells=new ArrayList<>();
    Cell music,dial;
    static float band(int lyric,float minHeight){return min(.41f,max(minHeight,.183f+.029f*lyric));}
    AdaptiveGrid(float aspect,int mask,boolean playing,boolean scene,int[] weights,float[] box,float minHeight){
        boolean tall=aspect<1;
        int n=Integer.bitCount(mask&32767)-1;
        float top=playing&&tall?band(weights[15],minHeight):0;
        if(top>0)music=new Cell(-1,0,0,0,1,top);
        float priority=(weights[8]-3)*.035f;
        float w=tall?1:.36f+priority,h=tall?(.292f+priority)*(1-top):.56f+priority;
        if(scene&&!playing)top=tall?.24f:.14f;
        float x=0,y=top;
        if(n<5)h+=.08f;
        if(box!=null){x=box[0];y=box[1];w=box[2];h=box[3];}
        // Preserve the parked layout preference while leaving a readable minimum for other rows.
        if(playing&&tall&&n>6)h=min(h,(1-top)*(.49f-.014f*weights[15]));
        w=clamp(w,tall?.35f:.22f,tall?1:playing?.47f:n>6?.62f:.86f);
        h=clamp(h,tall?.145f:.26f,(1-top)*(tall?(n>6?.49f:.75f):.92f));
        x=clamp(x,0,1-w);y=clamp(y,top,1-h);
        dial=new Cell(8,0,x,y,w,h);cells.add(dial);
        if(n<=0&&!playing)return;
        // Split the free space into disjoint bands. Never pack into a thin sliver.
        Zone[] z=tall?new Zone[]{new Zone(0,top,1,y-top),new Zone(0,y+h,1,1-y-h),
            new Zone(0,y,x,h),new Zone(x+w,y,1-x-w,h)}:
            new Zone[]{new Zone(0,top,x,1-top),new Zone(x+w,top,1-x-w,1-top),
                new Zone(x,top,w,y-top),new Zone(x,y+h,w,1-y-h)};
        if(scene&&!playing&&!tall&&box==null){
            // Keep a window onto the artwork between the dial and right-hand column.
            float open=min(.25f,z[1].w*.44f);
            z[1].x+=open;z[1].w-=open;
            z=Arrays.copyOf(z,5);
            z[4]=new Zone(x+w,y+h,open,1-y-h);
        }
        if(playing&&!tall){
            Zone side=z[x>=1-x-w?0:1];
            float mw=min(side.w,.245f+.032f*weights[15]);
            if(side.w-mw<.105f)mw=side.w;
            float mh=max(minHeight,.475f+.045f*weights[15]);
            mh=min(.82f,mh);
            float mx=side==z[0]?side.w-mw:side.x;
            music=new Cell(-1,0,mx,0,mw,mh);
            if(side==z[1])side.x+=mw;
            side.w-=mw;
            z=Arrays.copyOf(z,5);z[4]=new Zone(mx,mh,mw,1-mh);
        }
        if(n<=0)return;
        List<Integer> ids=new ArrayList<>();
        for(int id:Cluster.order)if(id!=8&&(mask&(1<<id))!=0)ids.add(id);
        // Even manual placement must keep the skyline clear.
        if(tall&&box==null&&scene&&!playing)z[0].h=0;
        float unit=min(1,aspect);
        for(int i=0;i<n;i++){
            Zone best=null;
            for(Zone q:z){
                if(q.w*aspect<unit*.19f||q.h<unit*.115f)continue;
                if(best==null||q.score(aspect)>best.score(aspect))best=q;
            }
            if(best==null)best=Collections.max(Arrays.asList(z),Comparator.comparingDouble(q->q.score(aspect)));
            best.count++;
        }
        Arrays.sort(z,(a,b)->Float.compare(b.w*b.h,a.w*a.h));
        int index=0;
        for(Zone q:z){
            if(q.count==0)continue;
            int rows=max(1,min(q.count,round((float)sqrt(q.count*1.55f*q.h/(aspect*q.w)))));
            // In portrait, keep the clock and weather together on a single line.
            int info=Integer.bitCount(mask&0x7800);
            boolean strip=tall&&q.count==n&&q.w>.95f&&info>=2&&n-info>=3;
            int rideRows=strip?min(n-info,max((n-info+3)/4,rows-1)):0;
            if(strip)rows=rideRows+1;
            int end=index+q.count;
            float yy=q.y,remaining=q.h;
            while(rows>0){
                int cols=(end-index+rows-1)/rows;
                if(strip){
                    if(rows==1)cols=info;
                    else{
                        int left=end-index-info;
                        cols=rows==2?left:max(1,round(left/(float)(rows-1)));
                    }
                }
                float total=0,sum=0;
                for(int j=index;j<end;j++){
                    float weight=5+weights[ids.get(j)];
                    total+=weight;if(j<index+cols)sum+=weight;
                }
                float rh=remaining*(.25f/rows+.75f*sum/total);
                float xx=q.x;
                for(int j=0;j<cols;j++){
                    int id=ids.get(index++);
                    float cw=q.w*(5+weights[id])/sum;
                    cells.add(new Cell(id,id>=11?2:1,xx,yy,cw,rh));
                    xx+=cw;
                }
                yy+=rh;remaining-=rh;rows--;
            }
        }
    }
}

package cn.cellfloat.monitor;
import static java.lang.Math.*;

/** A single, bounded window. The final line shares the full width, including odd counts. */
final class Rail {
    final int count,cols,rows,width,height;
    Rail(int count,int w,int h,float density,int scale){
        this.count=max(1,min(11,count));
        float base=density*max(50,min(160,scale))/100f;
        int cap=w>h?6:3;
        int maxCols=max(1,min(cap,round(w/(96*base))));
        int lines=(this.count+maxCols-1)/maxCols;
        cols=(this.count+lines-1)/lines;
        rows=(this.count+cols-1)/cols;
        float cw=(cols==1?123:99)*base,ch=62*base;
        float fit=min(1,min(w/(cols*cw),h/(rows*ch)));
        width=max(1,min(w,round(cols*cw*fit)));height=max(1,min(h,round(rows*ch*fit)));
    }
    int columns(int row){return min(cols,count-row*cols);}
    int at(float x,float y){
        int row=max(0,min(rows-1,(int)(y*rows)));
        int n=columns(row);
        return row*cols+max(0,min(n-1,(int)(x*n)));
    }
    static int anchor(int span,int saved){return round(max(0,span)*max(0,min(1000,saved))/1000f);}
    static int encode(int span,int offset,int previous){return span<=0?previous:max(0,min(1000,round(offset*1000f/span)));}
}

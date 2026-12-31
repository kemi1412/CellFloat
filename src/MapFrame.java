package cn.cellfloat.monitor;

/** Landscape aspect and persisted screen-relative geometry, independent of Android windows. */
final class MapFrame {
    static final float ASPECT=2.08f;
    final int width,height,max,min;
    final boolean wide;
    int x,y,w,h;
    MapFrame(int width,int height,boolean wide,float density,int size,int left,int top){
        this.width=width;this.height=height;this.wide=wide;
        max=Math.max(1,Math.min(width,(int)(height*ASPECT)));
        min=Math.min(max,Math.round(185*density));
        int initial=wide?Math.min(Math.round(width*.48f),Math.round(height*.34f*ASPECT)):Math.round(width*.96f);
        resize(size<0?initial:decode(size,max));
        move(left<0?(wide?0:(width-w)/2):decode(left,width-w),
             top<0?Math.round(height*(wide?.34f:.235f)):decode(top,height-h));
    }
    private int decode(int pos,int span){return Math.round(pos*.0001f*span);}
    private int encode(int v,int span){return Math.round(10000f*v/Math.max(1,span));}
    int size(){return encode(w,max);}
    int left(){return encode(x,width-w);}
    int top(){return encode(y,height-h);}
    void move(int tx,int ty){
        x=Math.max(0,Math.min(width-w,tx));
        y=Math.max(0,Math.min(height-h,ty));
    }
    void resize(int desired){
        w=Math.max(min,Math.min(max,desired));h=Math.max(1,Math.round(w/ASPECT));
        move(x,y);
    }
    int displayed(float fold,int percent,float density){
        int small=Math.min(w,Math.max(Math.round(76*density),Math.round(w*Math.max(20,Math.min(90,percent))*.01f)));
        return Math.round(w+(small-w)*Math.max(0,Math.min(1,fold)));
    }
    int draggedWidth(int original,float dx,float dy){
        return original+Math.round((dx+dy/ASPECT)/(1+1/(ASPECT*ASPECT)));
    }
}

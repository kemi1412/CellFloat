package cn.cellfloat.monitor;

/** Positions are relative to the usable map viewport, excluding the side tab. */
final class MapLayout {
    static final int HIDE=0,FADE=1,DOT=2,FIXED=3,TAB=4;
    final int width,height,top,columns,rows;
    MapLayout(int w,int h,boolean wide,int count,float density){
        columns=Math.max(1,Math.min(count,wide?5:3));
        rows=Math.max(1,(count+columns-1)/columns);
        top=Math.round(h*(wide?.34f:.235f));
        width=Math.max(1,Math.min(Math.round(w*(wide?.54f:.97f)),Math.round(columns*126*density)));
        height=Math.max(1,Math.min(Math.round(h*(wide?.34f:.27f)),Math.round(rows*54*density)));
    }
    static float opacity(int percent,float systemLimit){
        return Math.max(0,Math.min(Math.min(.78f,systemLimit-.02f),percent/100f));
    }
    static float touched(int mode){
        return mode==HIDE?0:mode==FADE?.13f:1;
    }
}

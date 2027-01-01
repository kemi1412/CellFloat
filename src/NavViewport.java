package cn.cellfloat.monitor;

/** Texture coordinates are local to the viewer. No system input is injected. */
final class NavViewport {
    float scale=1,x,y;
    void reset(){scale=1;x=y=0;}
    void move(float dx,float dy,float w,float h){
        x=Math.max(w*(1-scale),Math.min(0,x+dx));
        y=Math.max(h*(1-scale),Math.min(0,y+dy));
    }
    void zoom(float factor,float focusX,float focusY,float w,float h){
        if(!Float.isFinite(factor)||factor<=0)return;
        float next=Math.max(1,Math.min(3,scale*factor));
        x=focusX-(focusX-x)*next/scale;
        y=focusY-(focusY-y)*next/scale;
        scale=next;
        move(0,0,w,h);
    }
    static boolean mayLaunch(int sdk,boolean secondary,boolean allowed){
        return sdk>=29&&secondary&&allowed;
    }
}

package cn.cellfloat.monitor;
public class MapGestureTest {
    public static void main(String[] args){
        MapGesture g=new MapGesture();
        if(g.accept(true,false,false)||g.accept(false,false,true)||g.accept(false,true,true))throw new AssertionError("orphan event");
        if(!g.accept(true,false,true)||!g.accept(false,false,true)||!g.getActive())throw new AssertionError("pinch interrupted");
        if(!g.accept(false,true,true)||g.getActive())throw new AssertionError("end not released");
        if(!g.accept(true,false,true)||g.accept(false,false,false)||g.getActive())throw new AssertionError("unavailable");
        g.accept(true,false,true);g.reset();g.reset();
        if(g.getActive()||g.accept(false,true,true)||!g.accept(true,false,true))throw new AssertionError("detach/reattach");
        System.out.println("Map gesture lifecycle passed");
    }
}

package cn.cellfloat.monitor;
public class NavSurfaceTest {
    public static void main(String[] args){
        int checks=0;
        for(int dpi=160;dpi<=320;dpi++){
            int density=NavSurface.mapDensity(dpi);
            int dw=NavSurface.width(dpi)*160/density,dh=NavSurface.height(dpi)*160/density;
            if(dw<848||dw>858||dh<475||dh>484)throw new AssertionError(dw+" x "+dh);
            for(int w=260;w<=2160;w+=29){
                int h=w*9/16;
                float sx=NavSurface.scale(NavSurface.width(dpi),w);
                float sy=NavSurface.scale(NavSurface.height(dpi),h);
                if(Math.abs(sx*w/2-2*dpi)>.001||Math.abs(sy*h-(dpi*9/4))>.001)throw new AssertionError();
                checks++;
            }
        }
        try{NavSurface.scale(1,0);throw new AssertionError();}catch(IllegalArgumentException expected){}
        System.out.println(checks+" navigation transform checks passed");
    }
}

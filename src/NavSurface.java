package cn.cellfloat.monitor;

/** Pixel contract shared by TextureView, the display factory and the input transform. */
final class NavSurface {
    // Keep the pixel budget and touch transform; give the map ~853 x 480 dp.
    static int mapDensity(int dpi){return (dpi*3+2)/4;}
    static int width(int dpi){return 4*dpi;}
    static int height(int dpi){return width(dpi)*9/16;}
    static float scale(int pixels,int view){
        if(view<=0||pixels<=0)throw new IllegalArgumentException();
        return pixels/(float)view;
    }
}

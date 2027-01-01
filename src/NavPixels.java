package cn.cellfloat.monitor;

final class NavPixels {
    // Reject blank buffers, not a classifier for Amap or route state.
    static boolean visible(int[] pixels){
        int lo=255,hi=0,lit=0;
        for(int p:pixels){
            if((p>>>24)<128)continue;
            int v=Math.max(p&255,Math.max((p>>>8)&255,(p>>>16)&255));
            lo=Math.min(lo,v);hi=Math.max(hi,v);
            if(v>16)lit++;
        }
        return lit>=4&&hi-lo>=6;
    }
}

package cn.cellfloat.monitor;

/** Time based positions keep the same speed across display refresh rates. */
final class EffectMotion {
    static final int[] counts={0,92,42,16,30,18,16,7,24,7,26,9,10,9,32,12};
    static float wrap(float v){return v-(float)Math.floor(v);}
    static float bounce(float v){return 1-Math.abs(2*wrap(v*.5f)-1);}
    static float launch(int n){return .10f+(n%7)*(.80f/6);}
    static int count(int mode,int density){
        return mode==0?0:mode==9?7:Math.min(160,Math.max(1,Math.round(counts[mode]*density*.01f)));
    }
}

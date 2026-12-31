package cn.cellfloat.monitor;

/** Indicator state only. Never change a reading or the underlying speed. */
final class RideLight {
    static final int LOW=0xffff785e,FAST=0xffffbf5b,IN=0xff49dfbf,OUT=0xffffa567;
    float level;
    int color;
    boolean low,fast;
    static float number(String s){
        if(s==null||s.isEmpty()||s.equals("—"))return Float.NaN;
        try{float n=Float.parseFloat(s);return Float.isFinite(n)?n:Float.NaN;}
        catch(NumberFormatException invalid){return Float.NaN;}
    }
    void update(int mode,int maxSpeed,int maxPower,int warnBattery,int warnSpeed,int sign,int accent,String[] fields){
        float speed=number(fields[8]),soc=number(fields[2]),power=number(fields[5]);
        low=warnBattery>0&&soc>=0&&soc<=warnBattery;
        fast=warnSpeed>0&&speed>=warnSpeed;
        float fraction=mode==1?speed/maxSpeed:mode==2?Math.abs(power)/maxPower:0;
        level=Float.isFinite(fraction)?Math.max(0,Math.min(1,fraction)):0;
        color=mode==2&&sign!=0&&Float.isFinite(power)?(sign*power<0?IN:OUT):accent;
        if(fast)color=FAST;
        if(low)color=LOW;
        if((fast||low)&&mode!=0)level=Math.max(.33f,level);
    }
}

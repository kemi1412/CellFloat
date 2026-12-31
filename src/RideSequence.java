package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** A recording boundary triggers one ceremony. A new view observes the current trip silently. */
final class RideSequence {
    static final int PARKED=0,START=1,RUN=2,END=3;
    static final int OPEN_MS=2150,CLOSE_MS=1850;
    static final int LOOP=9600;
    private boolean known,active;
    private long changed=-10000;
    private Object trip;
    int stage;
    float progress;
    void observe(Object current,boolean riding,long now){
        if(known&&(active!=riding||riding&&current!=trip))changed=now;
        known=true;trip=current;active=riding;
    }
    void live(long now){
        long age=max(0,now-changed);
        int duration=active?OPEN_MS:CLOSE_MS;
        progress=min(1,age/(float)duration);
        stage=active?(age<duration?START:RUN):(age<duration?END:PARKED);
    }
    float demo(long clock){
        int ms=(int)(clock%LOOP);
        if(ms<OPEN_MS){stage=START;progress=ms/(float)OPEN_MS;return 0;}
        if(ms<7200){
            stage=RUN;progress=1;
            return 76*(float)sin(PI*(ms-OPEN_MS)/(7200-OPEN_MS));
        }
        if(ms<7200+CLOSE_MS){stage=END;progress=(ms-7200)/(float)CLOSE_MS;return 0;}
        stage=PARKED;progress=1;return 0;
    }
    boolean event(){return stage==START||stage==END;}
    static float ease(float x){x=min(1,max(0,x));return x*x*(3-2*x);}
    float fill(float speed){
        float live=.12f+.88f*min(1,max(0,speed));
        if(stage==START)return progress<.48f?ease(progress/.48f):1-(1-live)*ease((progress-.48f)/.52f);
        if(stage==END)return progress<.24f?live+(1-live)*ease(progress/.24f):1-ease((progress-.24f)/.76f);
        return live;
    }
    float intensity(){
        if(stage==START)return .44f+.56f*ease(progress*4);
        if(stage==END)return 1-.72f*ease((progress-.55f)/.45f);
        return 1;
    }
}

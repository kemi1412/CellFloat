package cn.cellfloat.monitor;

/** Temporary offsets only. Never write animation frames into layout coordinates. */
final class PalMotion {
    float x,y,vx,vy;
    long last,rest;
    void reset(long now){
        x=y=vx=vy=0;
        last=rest=now;
    }
    void toss(long now,float horizontal,float vertical,float size){
        reset(now);
        double speed=Math.hypot(horizontal,vertical);
        if(speed<3*size)return;
        float factor=(float)Math.min(1,14*size/speed);
        vx=horizontal*factor;
        vy=vertical*factor;
    }
    boolean step(long now,float left,float top,float right,float bottom,float size,boolean roam){
        if(now-last>500||now<last)reset(now);
        float dt=(now-last)*.001f;
        last=now;
        float target=0;
        if(roam&&now-rest>3000){
            double phase=(now-rest-3000)%10000*Math.PI/5000;
            float range=Math.min(size*1.25f,Math.max(right,-left));
            target=(float)(range*(right>=-left?1:-1)*.5*(1-Math.cos(phase)));
        }
        while(dt>0){
            float t=Math.min(dt,.01f);
            dt-=t;
            vx+=((target-x)*42-8*vx)*t;
            vy+=(-42*y-8*vy)*t;
            x+=vx*t;y+=vy*t;
            if(x<left||x>right){x=Math.max(left,Math.min(right,x));vx*=-.55f;}
            if(y<top||y>bottom){y=Math.max(top,Math.min(bottom,y));vy*=-.55f;}
        }
        if(!roam&&Math.abs(x)+Math.abs(y)+Math.abs(vx)+Math.abs(vy)<.3f){
            x=y=vx=vy=0;return false;
        }
        return true;
    }
}

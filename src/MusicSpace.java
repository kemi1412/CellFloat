package cn.cellfloat.monitor;

/** Find an unobstructed rectangle near the dashboard center, in pixels. */
final class MusicSpace {
    final float[] obstacles=new float[64];
    int count;
    float x,y,width,height;
    void add(float l,float t,float r,float b){
        obstacles[count++]=l;obstacles[count++]=t;obstacles[count++]=r;obstacles[count++]=b;
    }
    // Keep the title separate from the current line and its two neighbors.
    static float portraitHeader(float height,float unit){
        return Math.min(32*unit,height*.16f);
    }
    static float portraitWave(float height,float unit){
        float free=height-portraitHeader(height,unit)-46*unit;
        return Math.max(0,Math.min(54*unit,Math.min(free*.27f,free-102*unit)));
    }
    static float portraitGap(float free,float unit){
        return Math.min(24*unit,Math.max(0,free-72*unit)*.57f);
    }
    static float portraitLyrics(float free,float unit){
        return Math.min(96*unit,free-portraitGap(free,unit));
    }
    boolean find(float w,float h,float unit){
        float best=-Float.MAX_VALUE;
        width=0;
        boolean portrait=h>w;
        // Portrait dashboards often have a single open band above the first card.
        // Allow its center above the old quarter-screen limit, below the edge grip.
        for(float hh=(portrait?436:308)*unit;hh>=115.9f*unit;hh-=8*unit){
            for(float top=portrait?14*unit:Math.max(6*unit,h*.25f-hh/2);top+hh<=Math.min(h-6*unit,h*.75f+hh/2);top+=4*unit){
                float l=6*unit,r=w-l;
                for(int i=0;i<count;i+=4){
                    if(obstacles[i+3]+4*unit<=top||obstacles[i+1]-4*unit>=top+hh)continue;
                    if(obstacles[i+2]<=w/2)l=Math.max(l,obstacles[i+2]+4*unit);
                    else r=Math.min(r,obstacles[i]-4*unit);
                }
                float ww=Math.min(r-l,396*unit);
                if(ww<132*unit||l>w/2||r<w/2)continue;
                float cx=Math.max(l+ww/2,Math.min(r-ww/2,w/2)),cy=top+hh/2;
                float score=ww*.72f+hh*1.35f-Math.abs(cy-h/2)*.85f-Math.abs(cx-w/2);
                if(score>best){best=score;width=ww;height=hh;x=cx;y=cy;}
            }
        }
        return width>0;
    }
}

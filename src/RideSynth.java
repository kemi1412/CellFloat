package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** Procedural motor / airflow effects. No samples or microphone. */
final class RideSynth {
    static final int RATE=24000;
    static final String[] zh={"关闭","低沉单缸","复古双缸","街车四缸","高转六缸","巡航 V8","越野脉冲",
        "直驱电机","磁悬浮","涡轮增压","齿轮啸音","高速电驱","双转子",
        "飞船推进","离子喷射","跃迁引擎","反重力","光速穿梭","等离子流",
        "山谷风","林间疾风","海岸气流","雨路轮胎","砂石滚动","隧道回声"};
    static final String[] en={"Off","Single","Twin","Inline four","Six","V8","Trail","Direct drive","Maglev","Turbo","Gear whine",
        "Electric","Rotary","Thruster","Ion jet","Warp","Levitation","Hyperspace","Plasma","Valley","Forest","Coast","Wet road","Gravel","Tunnel"};
    static final int[] base={34,44,62,83,38,51,81,105,69,127,142,95,47,75,57,91,115,68,21,31,26,45,54,36};
    private double phase,sub,slow,low,air,speed,gain,thrust,brake;
    private int seed=371;
    static double clip(double v){return min(1,max(0,v));}
    void render(short[] pcm,int mode,float kmh,float accel,int volume){
        int i=mode-1;
        boolean valid=i>=0&&i<base.length&&Float.isFinite(kmh)&&kmh>1.5f&&Float.isFinite(accel);
        if(i<0||i>=base.length)i=0;
        double target=valid?clip(kmh/90):0;
        double opening=valid?clip(accel/8):0,closing=valid?clip(-accel/9):0;
        double level=valid?clip(volume/100.)*clip((kmh-1.5)/6):0;
        int kind=i%6;
        for(int j=0;j<pcm.length;j++){
            speed+=(target-speed)*.00055;
            gain+=(level-gain)*.0015;
            thrust+=(opening-thrust)*.0008;brake+=(closing-brake)*.00065;
            double hz=base[i]*(1+speed*(2.3+kind*.34)+thrust*.47-brake*.12);
            double step=2*PI/RATE;
            phase=(phase+step*hz)%(2*PI);
            sub=(sub+step*hz*(.493+kind*.012))%(2*PI);
            slow=(slow+step*(1.4+kind*.64+speed*5))%(2*PI);
            seed=seed*1664525+1013904223;
            double noise=seed/2147483648.;
            low+=(noise-low)*(.016+.007*kind+speed*.062);
            air+=(noise-air)*(.18+speed*.14);
            double v;
            if(i<6){
                double fire=sin(phase+(kind==1?.78:.2)*sin(sub));
                v=fire*.55+.24*sin(phase*(2+kind%3))+.25*sin(sub)
                    +low*(.5+thrust)*(1+fire)+.12*sin(phase*4)*sin(slow);
            }else if(i<12){
                v=.49*sin(phase+.14*sin(slow))+.24*sin(phase*(2+kind%2)+sin(sub))
                    +.17*sin(sub)+(.08+.24*thrust)*sin(phase*(3+kind%4))+air*(kind==2?.42:.09);
            }else if(i<18){
                v=.43*sin(phase+(.7+kind*.25+thrust)*sin(sub*2))
                    +.32*sin(sub+sin(slow))+.21*sin(phase*3+cos(slow)*2)+air*.16;
            }else{
                v=low*(1.8+.4*sin(slow))+air*(kind==3?.62:.18)
                    +(kind==4&&noise>.92?.45:0)+(kind==5?.35:.09)*sin(phase+low);
            }
            v=v*(.46+speed*.36+thrust*.3-brake*.21)+brake*(.26*air+.13*sin(phase*3));
            pcm[j]=(short)(15500*gain*v/(1+abs(v)));
        }
    }
}

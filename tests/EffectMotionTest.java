package cn.cellfloat.monitor;
public class EffectMotionTest {
    public static void main(String[] args){
        for(int i=-10000;i<=10000;i++){
            float x=EffectMotion.bounce(i*.031f);
            if(x<0||x>1||Math.abs(x-EffectMotion.bounce(i*.031f+2))>.001)throw new AssertionError();
        }
        for(int i=1;i<7;i++)if(EffectMotion.launch(i)<=EffectMotion.launch(i-1))throw new AssertionError();
        for(int m=1;m<=15;m++)for(int d=25;d<=160;d++)
            if(EffectMotion.count(m,d)<1||EffectMotion.count(m,d)>160)throw new AssertionError();
        System.out.println("Reflection bounds, launch sequence and 15 effect budgets passed");
    }
}

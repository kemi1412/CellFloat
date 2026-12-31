package cn.cellfloat.monitor;
public class PalMotionTest {
    public static void main(String[] args){
        for(int interval:new int[]{16,33,66,100}){
            PalMotion m=new PalMotion();
            m.toss(0,1800,-600,80);
            m.step(interval,-300,-200,4,10,80,false);
            if(m.vx>=0)throw new AssertionError("no rebound");
            for(int t=interval*2;t<5000;t+=interval){
                m.step(t,-300,-200,4,10,80,false);
                if(m.x>4||m.x< -300||m.y>10||m.y< -200)throw new AssertionError("escaped");
            }
            if(m.x!=0||m.y!=0)throw new AssertionError("not settled");
            for(int t=5000;t<8200;t+=interval)m.step(t,-300,-200,4,10,80,true);
            if(m.x>=-95||m.x< -105)throw new AssertionError("roam");
            m.step(20000,-300,-200,4,10,80,true);
            if(m.x!=0)throw new AssertionError("resume");
        }
        System.out.println("PalMotion OK");
    }
}

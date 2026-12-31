package cn.cellfloat.monitor;
import java.util.*;
final class CabinTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        Random random=new Random(113);int runs=0;
        for(int mode=1;mode<=3;mode++)for(float aspect:new float[]{.41f,.56f,1f,1.67f,2.3f}){
            for(int i=0;i<5000;i++){
                int mask=i<8?32767:random.nextInt(32768);
                int[] weights=new int[16];for(int j=0;j<16;j++)weights[j]=1+random.nextInt(5);
                boolean music=(i&1)==0;
                float[] manual=i%5==1?new float[]{.31f,.08f,.62f,.35f}:null;
                CabinGrid g=new CabinGrid(mode,aspect,mask,music?(i%4==0?1f:(i%99+1)*.01f):0f,weights,manual);
                check(music==(g.song!=null));
                if(music)g.cells.add(g.song);
                int found=0;
                for(Cluster.Cell r:g.cells){
                    check(r.x>=-.0001&&r.y>=-.0001&&r.w>0&&r.h>0&&r.x+r.w<=g.width+.0001&&r.y+r.h<=g.height+.0001);
                    if(r.id>=0){check((found&(1<<r.id))==0);found|=1<<r.id;}
                    for(Cluster.Cell b:g.cells)if(r!=b)check(r.x+r.w<=b.x+.0001||b.x+b.w<=r.x+.0001||r.y+r.h<=b.y+.0001||b.y+b.h<=r.y+.0001);
                }
                check(found==mask);runs++;
            }
        }
        check(CabinArt.ratio("—",120)<0&&CabinArt.ratio("130",120)==1);
        System.out.println(runs+" cockpit geometry checks passed");
    }
}

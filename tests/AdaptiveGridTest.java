package cn.cellfloat.monitor;

import java.util.*;
import static cn.cellfloat.monitor.Cluster.Cell;

final class AdaptiveGridTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void verify(AdaptiveGrid grid,int mask,boolean music){
        check((grid.music!=null)==music);
        int seen=0;
        List<Cell> all=new ArrayList<>(grid.cells);
        if(music)all.add(grid.music);
        for(Cell a:all){
            if(a.id>=0){
                check((seen&(1<<a.id))==0);
                seen|=1<<a.id;
            }
            check(a.w>0&&a.h>0&&a.x>=-.00001f&&a.y>=-.00001f&&a.x+a.w<1.00001f&&a.y+a.h<1.00001f);
            for(Cell b:all)if(a!=b)check(a.x+a.w<=b.x+.00001f||b.x+b.w<=a.x+.00001f||
                a.y+a.h<=b.y+.00001f||b.y+b.h<=a.y+.00001f);
        }
        check(seen==mask);
    }
    static float area(AdaptiveGrid g,int id){
        for(Cell c:g.cells)if(c.id==id)return c.w*c.h;
        throw new AssertionError();
    }
    public static void main(String[] args){
        Random r=new Random(103);
        int count=0;
        for(float aspect:new float[]{.42f,.49f,.75f,.99f,1,1.35f,1.9f,2.4f}){
            for(int i=0;i<4000;i++){
                int mask=(i%4==0?32767:r.nextInt(32768))|256;
                float[] box=i%5==0?null:new float[]{r.nextFloat(),r.nextFloat(),r.nextFloat(),r.nextFloat()};
                int[] weights=new int[16];
                for(int j=0;j<16;j++)weights[j]=1+r.nextInt(5);
                boolean play=r.nextBoolean();
                verify(new AdaptiveGrid(aspect,mask,play,r.nextBoolean(),weights,box,.19f),mask,play);
                count++;
            }
        }
        int[] w=AdaptiveGrid.defaults.clone();
        AdaptiveGrid a=new AdaptiveGrid(.49f,32767,false,true,w,null,.18f);
        AdaptiveGrid b=new AdaptiveGrid(.49f,32767,true,true,w,null,.18f);
        check(a.dial.h>.32f&&b.dial.h>.21f&&a.dial.h>b.dial.h&&b.music.h>.31f);
        w[2]=1;w[15]=1;
        AdaptiveGrid c=new AdaptiveGrid(.49f,32767,false,true,w,null,.18f);
        check(area(c,2)<area(a,2));
        check(new AdaptiveGrid(.49f,32767,true,true,w,null,.18f).music.h<b.music.h);
        System.out.println(count+" adaptive layouts, priority, bounds and collision checks passed");
    }
}

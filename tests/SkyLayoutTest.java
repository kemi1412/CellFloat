package cn.cellfloat.monitor;
import java.util.*;
public final class SkyLayoutTest {
    public static void main(String[] args){
        for(boolean wide:new boolean[]{true,false})for(int mask=0;mask<32768;mask++){
            List<Cluster.Cell> layout=SkyLayout.arrange(wide,mask);
            int seen=0,hero=0;
            for(Cluster.Cell a:layout){
                if(a.w<=0||a.h<=0||a.x<0||a.y<0||a.x+a.w>1.00001||a.y+a.h>1.00001||(seen&(1<<a.id))!=0)
                    throw new AssertionError("bounds "+mask);
                if(wide&&a.x<.55&&a.x+a.w>.29&&a.y<.72&&a.y+a.h>.15||!wide&&a.y<.32)
                    throw new AssertionError("portrait area "+mask);
                if(a.rank==0){hero++;if((mask&256)!=0&&a.id!=8)throw new AssertionError("speed");}
                for(Cluster.Cell b:layout)if(a!=b&&a.x+1e-5<b.x+b.w&&b.x+1e-5<a.x+a.w&&a.y+1e-5<b.y+b.h&&b.y+1e-5<a.y+a.h)
                    throw new AssertionError("overlap "+mask);
                seen|=1<<a.id;
            }
            if(mask!=seen||hero!=((mask&2047)==0?0:1))throw new AssertionError("fields");
        }
        System.out.println("65536 Dora scene layouts passed");
    }
}

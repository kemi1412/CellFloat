package cn.cellfloat.monitor;
import java.util.*;
final class ClusterTest {
    public static void main(String[] args){
        int n=0;
        for(boolean wide:new boolean[]{true,false})for(int t=0;t<8;t++)for(int m=0;m<32768;m++){
            List<Cluster.Cell> a=Cluster.arrange(t,wide,m);
            float area=0;int seen=0,large=0;
            for(Cluster.Cell c:a){
                if(c.x<0||c.y<0||c.w<=0||c.h<=0||c.x+c.w>1.00001||c.y+c.h>1.00001||(seen&1<<c.id)!=0)throw new AssertionError("bounds");
                seen|=1<<c.id;area+=c.w*c.h;
                if(c.rank==0){large++;if(c.id>=11||(m&256)!=0&&c.id!=8)throw new AssertionError("priority");}
                for(Cluster.Cell b:a)if(c!=b&&c.x+1e-5<b.x+b.w&&b.x+1e-5<c.x+c.w&&c.y+1e-5<b.y+b.h&&b.y+1e-5<c.y+c.h)throw new AssertionError("overlap");
            }
            if(large!=((m&2047)==0?0:1)||seen!=m||Math.abs(area-(m==0?0:1))>.00001)throw new AssertionError("missing");
            n++;
        }
        if(Cluster.valid("—")||Cluster.valid(null)||Cluster.valid("NaN")||!Cluster.valid("0"))throw new AssertionError();
        System.out.println(n+" adaptive layouts passed");
    }
}

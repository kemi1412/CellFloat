package cn.cellfloat.monitor;
import java.util.*;
public class OrbitTest {
    public static void main(String[] args){
        Random rng=new Random(166);int total=0,balls=0;
        for(int mask=1;mask<2048;mask++)for(int mode:BubbleGrid.MENU)for(int a=0;a<2;a++){
            int right=a==1?312:765,bottom=a==1?760:296;
            int[] ids=BubbleGrid.ordered(mode,mask,""),sizes=new int[11];
            for(int i:ids)sizes[i]=22+rng.nextInt(187);
            BubbleGeometry.Layout g=OrbitLayout.plan(4,20,right,bottom,sizes,rng.nextInt(33),mode,ids,100+rng.nextInt(71));
            for(int i:ids){
                int x=g.x[i],y=g.y[i],s=g.size[i];
                if(s<1||x<4||y<20||x+s>right||y+s>bottom)throw new AssertionError("bounds "+mask+"/"+mode);
                for(int j:ids)if(i!=j&&OrbitLayout.near(x,y,s,g.x[j],g.y[j],g.size[j],0))throw new AssertionError("overlap "+mask+"/"+mode);
            }
            if(mask%7==0||mask==2047){
                int[] dots=OrbitLayout.accents(4,20,right,bottom,g.x,g.y,g.size,ids,4,25+rng.nextInt(71),rng.nextInt(360),mode==0);
                for(int j=0;j<12;j+=3){int x=dots[j],y=dots[j+1],s=dots[j+2];if(s==0)continue;
                    if(x<4||y<20||x+s>right||y+s>bottom)throw new AssertionError("decor bounds");
                    for(int i:ids)if(OrbitLayout.near(x,y,s,g.x[i],g.y[i],g.size[i],0))throw new AssertionError("decor overlap");
                    for(int i=0;i<j;i+=3)if(dots[i+2]>0&&OrbitLayout.near(x,y,s,dots[i],dots[i+1],dots[i+2],0))throw new AssertionError("decor pair");
                    balls++;
                }
            }
            total++;
        }
        if(balls<1000)throw new AssertionError();
        System.out.println(total+" orbit layouts and "+balls+" accents passed");
    }
}

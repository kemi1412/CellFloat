package cn.cellfloat.monitor;

public class DisplayTest {
    static int n;
    static void check(boolean b){n++;if(!b)throw new AssertionError("display "+n);}
    public static void main(String[] args){
        for(int m=0;m<2048;m++){
            check(DisplayPolicy.visible(m,0,true,false)==m);
            check(DisplayPolicy.visible(m,0,true,true)==0);
            check(DisplayPolicy.visible(m,1792,false,false)==(m&1792));
            check(DisplayPolicy.visible(m,1792,true,true)==(m&1792));
            int effective=DisplayPolicy.mask(m,1792);
            check((effective&255)==0);
            check(effective==(m&1792));
            check(DisplayPolicy.mask(m,2047)==m);
        }
        check("0".equals(DisplayPolicy.text("0"))&&"—".equals(DisplayPolicy.text(null)));
        check(!Cluster.valid(DisplayPolicy.text("NaN")));
        check(!DisplayPolicy.fresh(8001,1));check(DisplayPolicy.fresh(8000,1));
        check(!DisplayPolicy.fresh(1,0));check(!DisplayPolicy.fresh(1,2));
        for(boolean wide:new boolean[]{false,true})for(int s=0;s<6;s++){
            int seen=0;
            for(int i:DashLayout.presets[s]){
                check(i<15&&(seen&(1<<i))==0);seen|=1<<i;
                float[] a=DashLayout.box(s,i,wide);
                check(a[0]>=a[2]/2&&a[1]>=a[3]/2&&a[0]+a[2]/2<=1&&a[1]+a[3]/2<=1);
                for(int j:DashLayout.presets[s])if(j!=i){
                    float[] b=DashLayout.box(s,j,wide);
                    check(Math.abs(a[0]-b[0])>=(a[2]+b[2])/2||Math.abs(a[1]-b[1])>=(a[3]+b[3])/2);
                }
            }
        }
        System.out.println(n+" overlay and dashboard checks passed");
    }
}

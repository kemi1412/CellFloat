package cn.cellfloat.monitor;
public class NavPixelsTest {
    public static void main(String[] args){
        int[] a=new int[144];
        for(int c:new int[]{0,0xff000000,0xffeeeeee,0xff111622}){
            java.util.Arrays.fill(a,c);
            if(NavPixels.visible(a))throw new AssertionError();
            for(int i=0;i<10;i++)a[i]=(i%2==0?0xff435178:0xffcccccc);
            if(!NavPixels.visible(a))throw new AssertionError();
        }
        System.out.println("Blank and contrasting frame tests passed");
    }
}

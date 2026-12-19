package cn.cellfloat.monitor;
import java.util.Arrays;
final class FrostBlurTest {
    public static void main(String[] args){
        for(int w:new int[]{1,7,81,128})for(int h:new int[]{1,9,75,128}){
            int[] src=new int[w*h];
            Arrays.fill(src,0x9281c0fe);
            int[] original=src.clone();FrostBlur.apply(src,w,h);
            if(!Arrays.equals(src,original))throw new AssertionError("flat colors changed");
            if(w<7||h<7)continue;
            int center=(h/2)*w+w/2;
            Arrays.fill(src,0xff000000);src[center]=0xffffffff;
            FrostBlur.apply(src,w,h);
            int value=src[center]&255;
            if(value==255||value==0||(src[center+1]&255)==0||src[center-1]!=src[center+1]||src[center-w]!=src[center+w])
                throw new AssertionError("bad spread");
            for(int color:src)if((color>>>24)!=255)throw new AssertionError("opacity");
        }
        System.out.println("16 frost texture sizes passed");
    }
}

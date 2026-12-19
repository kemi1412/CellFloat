package cn.cellfloat.monitor;

/** Separable box passes on a small local texture. Round only at final output. */
final class FrostBlur {
    static void apply(int[] pixels,int w,int h){
        float[] channel=new float[pixels.length],tmp=new float[pixels.length];
        int r=Math.max(1,Math.min(w,h)/24);
        for(int shift=0;shift<32;shift+=8){
            for(int j=0;j<pixels.length;j++)channel[j]=(pixels[j]>>>shift)&255;
            for(int pass=0;pass<3;pass++){
                sweep(channel,tmp,w,h,r);
                sweep(tmp,channel,h,w,r);
            }
            for(int j=0;j<pixels.length;j++)
                pixels[j]=(pixels[j]&~(255<<shift))|(Math.round(channel[j])<<shift);
        }
    }
    private static void sweep(float[] src,float[] dest,int width,int height,int r){
        for(int y=0;y<height;y++){
            int start=y*width;
            float sum=0;
            for(int k=-r;k<=r;k++)sum+=src[start+Math.max(0,Math.min(width-1,k))];
            for(int x=0;x<width;x++){
                dest[x*height+y]=sum/(r*2+1);
                sum+=src[start+Math.min(width-1,x+r+1)]-src[start+Math.max(0,x-r)];
            }
        }
    }
}

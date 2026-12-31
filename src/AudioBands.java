package cn.cellfloat.monitor;

import java.util.Arrays;

/** Hann window and logarithmic frequency bands, from decoded music only. */
final class AudioBands {
    static final int N=1024, BANDS=24;
    final float[] real=new float[N],imag=new float[N],window=new float[N];
    final float[] cos=new float[N/2],sin=new float[N/2];
    final int[] group=new int[N/2];
    AudioBands(int rate){
        for(int i=0;i<N;i++){
            window[i]=(float)(.5-.5*Math.cos(2*Math.PI*i/(N-1)));
            if(i<N/2){
                cos[i]=(float)Math.cos(-2*Math.PI*i/N);
                sin[i]=(float)Math.sin(-2*Math.PI*i/N);
                double hz=i*(double)rate/N;
                group[i]=Math.min(BANDS-1,(int)(Math.log1p(hz/180)*BANDS/Math.log1p(16000./180)));
            }
        }
    }
    void analyze(float[] samples,float[] bands){
        for(int i=0;i<N;i++)real[Integer.reverse(i)>>>22]=samples[i]*window[i];
        Arrays.fill(imag,0);
        for(int size=2;size<=N;size*=2){
            int half=size/2;
            for(int start=0;start<N;start+=size)for(int j=0;j<half;j++){
                int a=start+j,b=a+half,k=j*N/size;
                float r=real[b]*cos[k]-imag[b]*sin[k],s=real[b]*sin[k]+imag[b]*cos[k];
                real[b]=real[a]-r;imag[b]=imag[a]-s;
                real[a]+=r;imag[a]+=s;
            }
        }
        Arrays.fill(bands,0);
        for(int i=1;i<N/2;i++)bands[group[i]]+=real[i]*real[i]+imag[i]*imag[i];
        for(int i=0;i<BANDS;i++){
            double amplitude=Math.sqrt(bands[i])*4/N;
            bands[i]=(float)Math.min(1,Math.log1p(70*amplitude)/Math.log(71));
        }
    }
}

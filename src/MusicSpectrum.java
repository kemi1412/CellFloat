package cn.cellfloat.monitor;

import android.content.Context;
import android.media.*;
import android.net.Uri;
import java.nio.*;
import java.util.Arrays;

/** A short look-ahead buffer indexed by presentation time. No recording or audio output. */
final class MusicSpectrum implements Runnable {
    private static final int STEP=40,CAP=80;
    private final float[][] levels=new float[CAP][AudioBands.BANDS];
    private final int[] stamps=new int[CAP];
    private final Context context;
    final Uri uri;
    private volatile int target;
    private volatile boolean stopped;
    volatile boolean unavailable;
    private final Thread worker;
    private AudioBands fft;
    private int rate,channels,encoding,used;
    private final float[] samples=new float[AudioBands.N];
    private long begin;
    MusicSpectrum(Context c,Uri song,int ms){
        context=c.getApplicationContext();uri=song;target=ms;
        Arrays.fill(stamps,-1);
        worker=new Thread(this,"music-bands");
        worker.start();
    }
    void close(){stopped=true;worker.interrupt();}
    synchronized boolean read(int ms,float[] out){
        target=ms;
        int slot=ms/STEP;
        for(int i=slot;i>=0&&i>=slot-2;i--){
            if(stamps[i%CAP]!=i)continue;
            System.arraycopy(levels[i%CAP],0,out,0,out.length);
            return true;
        }
        return false;
    }
    private synchronized void publish(){
        int slot=(int)Math.max(0,begin/1000/STEP);
        fft.analyze(samples,levels[slot%CAP]);
        stamps[slot%CAP]=slot;
    }
    private void format(MediaFormat f){
        rate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);
        channels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
        encoding=f.containsKey(MediaFormat.KEY_PCM_ENCODING)?f.getInteger(MediaFormat.KEY_PCM_ENCODING):AudioFormat.ENCODING_PCM_16BIT;
        if(rate<8000||channels<1||channels>32)throw new IllegalArgumentException();
        fft=new AudioBands(rate);used=0;
    }
    private void pcm(ByteBuffer buf,long us){
        buf.order(ByteOrder.nativeOrder());
        int bytes;
        switch(encoding){
            case AudioFormat.ENCODING_PCM_8BIT:bytes=1;break;
            case AudioFormat.ENCODING_PCM_16BIT:bytes=2;break;
            case AudioFormat.ENCODING_PCM_FLOAT:case AudioFormat.ENCODING_PCM_32BIT:bytes=4;break;
            case AudioFormat.ENCODING_PCM_24BIT_PACKED:bytes=3;break;
            default:throw new IllegalArgumentException();
        }
        int frame=0;
        while(buf.remaining()>=bytes*channels){
            if(used==0)begin=us+frame*1000000L/rate;
            float mono=0;
            for(int ch=0;ch<channels;ch++){
                if(bytes==2)mono+=buf.getShort()/32768f;
                else if(bytes==1)mono+=((buf.get()&255)-128)/128f;
                else if(bytes==3){buf.get();mono+=buf.getShort()/32768f;}
                else if(encoding==AudioFormat.ENCODING_PCM_FLOAT)mono+=buf.getFloat();
                else mono+=buf.getInt()/2147483648f;
            }
            samples[used++]=mono/channels;
            frame++;
            if(used==samples.length){publish();used=0;}
        }
    }
    public void run(){
        MediaExtractor extractor=null;
        MediaCodec decoder=null;
        try{
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            extractor=new MediaExtractor();
            extractor.setDataSource(context,uri,null);
            MediaFormat input=null;
            for(int i=0;i<extractor.getTrackCount();i++){
                MediaFormat f=extractor.getTrackFormat(i);
                if(f.getString(MediaFormat.KEY_MIME).startsWith("audio/")){
                    input=f;extractor.selectTrack(i);break;
                }
            }
            if(input==null||stopped)return;
            String mime=input.getString(MediaFormat.KEY_MIME);
            format(input);
            ByteBuffer raw=null;
            if("audio/raw".equals(mime))raw=ByteBuffer.allocateDirect(1024*1024);
            else{
                decoder=MediaCodec.createDecoderByType(mime);
                decoder.configure(input,null,null,0);decoder.start();
            }
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            int last=-1,prior=-1;
            boolean sent=false,done=false;
            while(!stopped){
                int now=target;
                if(prior<0||now<prior-100||now>prior+600){
                    if(prior>=0&&decoder!=null)decoder.flush();
                    extractor.seekTo(Math.max(0,now-100)*1000L,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
                    last=-1;used=0;sent=done=false;
                }
                prior=now;
                if(done||last>now+1000){Thread.sleep(60);continue;}
                if(raw!=null){
                    raw.clear();
                    int size=extractor.readSampleData(raw,0);
                    if(size<0){done=true;continue;}
                    long ts=extractor.getSampleTime();
                    raw.position(0);raw.limit(size);pcm(raw,ts);
                    last=(int)(ts/1000);extractor.advance();continue;
                }
                int in=sent?-1:decoder.dequeueInputBuffer(3000);
                if(in>=0){
                    ByteBuffer b=decoder.getInputBuffer(in);
                    int size=extractor.readSampleData(b,0);
                    sent=size<0;
                    decoder.queueInputBuffer(in,0,Math.max(0,size),sent?0:extractor.getSampleTime(),
                        sent?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
                    if(!sent)extractor.advance();
                }
                int out=decoder.dequeueOutputBuffer(info,3000);
                if(out==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED)format(decoder.getOutputFormat());
                if(out>=0){
                    if(info.size>0){
                        ByteBuffer b=decoder.getOutputBuffer(out);
                        b.position(info.offset);b.limit(info.offset+info.size);
                        pcm(b,info.presentationTimeUs);last=(int)(info.presentationTimeUs/1000);
                    }
                    done=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
                    decoder.releaseOutputBuffer(out,false);
                }
            }
        }catch(Exception ignored){
            // Unsupported tracks stay playable through the independent player.
        }finally{
            if(decoder!=null)try{decoder.release();}catch(RuntimeException ignored){}
            if(extractor!=null)extractor.release();
            unavailable=true;
        }
    }
}

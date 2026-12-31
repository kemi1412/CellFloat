package cn.cellfloat.monitor;
import android.media.*;
import android.os.SystemClock;

/** One short-buffer writer for live riding or a bounded settings audition. */
final class RideAudio {
    private volatile float speed,acceleration;
    private volatile int mode,volume;
    private volatile long updated,change;
    private volatile boolean running;
    private Thread writer;
    private final boolean preview;
    RideAudio(boolean preview){this.preview=preview;}
    synchronized void update(int style,int level,float v){
        long now=SystemClock.elapsedRealtime();
        if(style<=0||level<=0||!Float.isFinite(v)||v<=1.5f){stop();return;}
        if(!running||now-updated>3000){change=now;acceleration=0;}
        else if(v!=speed&&now-change>=120){
            acceleration=(v-speed)*1000/Math.max(350,now-change);change=now;
        }
        speed=v;mode=style;volume=level;updated=now;
        running=true;
        if(writer==null){writer=new Thread(this::loop,"ride-engine");writer.start();}
    }
    synchronized void stop(){running=false;}
    private void loop(){
        AudioTrack track=null;
        try{
            int rate=RideSynth.RATE;
            int bytes=Math.max(3840,AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT));
            track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()).setBufferSizeInBytes(bytes).build();
            track.play();
            RideSynth engine=new RideSynth();short[] buf=new short[480];
            int quiet=0;
            while(quiet<5){
                long now=SystemClock.elapsedRealtime(),age=now-updated;
                boolean on=running&&age<(preview?2200:3000);
                float k=preview?(age<1350?9+age*.035f:56-(age-1350)*.054f):speed;
                float acc=preview?(age<1350?7:-7):acceleration*Math.max(0f,1-(now-change)/1200f);
                engine.render(buf,mode,on?k:0,acc,volume);
                quiet=on?0:quiet+1;
                if(track.write(buf,0,buf.length)<0)break;
            }
        }catch(RuntimeException e){android.util.Log.w("RideAudio","Output unavailable",e);}
        finally{
            if(track!=null)track.release();
            synchronized(this){writer=null;running=false;}
        }
    }
}

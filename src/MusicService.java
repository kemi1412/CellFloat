package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.widget.Toast;
import static cn.cellfloat.monitor.Lang.t;

/** Dashboard playlist is independent from the metric sound slots. */
public final class MusicService extends Service {
    static MusicService current;
    static final String PLAY="play",STOP="stop",TOGGLE="toggle",NEXT="next",PREV="prev";
    MediaPlayer player;
    AudioManager audio;
    AudioFocusRequest focus;
    boolean ready,playing,resumeAfterFocus,startedTrack;
    int duration,index,direction=1;
    String title="",artist="";
    Bitmap cover;
    SharedPreferences prefs;
    final Handler main=new Handler(Looper.getMainLooper());
    final BroadcastReceiver unplug=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){pause(false);}
    };
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();current=this;prefs=getSharedPreferences("music",0);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("player","CellFloat Music",NotificationManager.IMPORTANCE_LOW));
        audio=getSystemService(AudioManager.class);
        focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes()).setOnAudioFocusChangeListener(change->{
                if(change==AudioManager.AUDIOFOCUS_GAIN&&resumeAfterFocus)play();
                else if(change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)pause(true);
                else if(change==AudioManager.AUDIOFOCUS_LOSS)pause(false);
            },main).build();
        IntentFilter filter=new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(unplug,filter,RECEIVER_NOT_EXPORTED);else registerReceiver(unplug,filter);
    }
    AudioAttributes attributes(){return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();}
    PendingIntent command(String action){
        return PendingIntent.getService(this,0,new Intent(this,MusicService.class).setAction(action),PendingIntent.FLAG_IMMUTABLE);
    }
    void refreshDashboard(){
        Dashboard dash=Dashboard.foreground;
        if(dash!=null&&dash.panels!=null){dash.stage.invalidate();dash.panels.nowPlaying.layoutMusic();}
    }
    void notifyState(){
        refreshDashboard();
        Notification n=new Notification.Builder(this,"player").setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title.isEmpty()?t("准备播放","Loading"):title).setContentText(artist)
            .setLargeIcon(cover).setOnlyAlertOnce(true).setOngoing(playing)
            .addAction(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,
                playing?t("暂停","Pause"):t("播放","Play"),command(TOGGLE))
            .addAction(android.R.drawable.ic_media_next,t("下一首","Next"),command(NEXT))
            .addAction(android.R.drawable.ic_delete,t("停止","Stop"),command(STOP)).build();
        startForeground(7312,n);
    }
    public int onStartCommand(Intent intent,int f,int id){
        String action=intent==null?STOP:intent.getAction();
        if(STOP.equals(action)){stopSelf();return START_NOT_STICKY;}
        int count=prefs.getInt("count",0);
        if(count<1){stopSelf();return START_NOT_STICKY;}
        if(TOGGLE.equals(action)&&player!=null){
            if(playing)pause(false);else if(ready)play();
        }else{
            int n=prefs.getInt("index",0);
            if(NEXT.equals(action))n++;if(PREV.equals(action))n--;
            direction=PREV.equals(action)?-1:1;
            open(n);
        }
        return START_NOT_STICKY;
    }
    void open(int start){
        int count=prefs.getInt("count",0);
        int n=MusicCatalog.next(start,direction,count,i->MusicLibrary.state(prefs,i)==0);
        if(n<0){
            release();refreshDashboard();
            Toast.makeText(this,t("歌单没有可播放的曲目，请重新导入","No playable tracks. Please reimport."),0).show();
            stopSelf();return;
        }
        release();index=n;title=prefs.getString("name"+n,"");artist="";cover=null;
        prefs.edit().putInt("index",n).apply();notifyState();
        Uri uri=Uri.parse(prefs.getString("uri"+n,""));
        MediaPlayer mp=player=new MediaPlayer();
        try{
            mp.setAudioAttributes(attributes());
            mp.setOnPreparedListener(p->{if(p==player){ready=true;duration=p.getDuration();play();}});
            mp.setOnCompletionListener(p->{if(p==player){direction=1;open(index+1);}});
            mp.setOnDrmInfoListener((p,info)->{if(p==player&&info!=null)skip(1);});
            mp.setOnErrorListener((p,w,e)->{if(p==player)failed();return true;});
            mp.setDataSource(this,uri);mp.prepareAsync();
            new Thread(()->metadata(uri,mp),"cover").start();
        }catch(Exception ex){failed();}
    }
    void metadata(Uri uri,MediaPlayer owner){
        MediaMetadataRetriever meta=new MediaMetadataRetriever();
        try{
            meta.setDataSource(this,uri);
            String song=meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            String singer=meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            byte[] bytes=meta.getEmbeddedPicture();
            Bitmap image=null;
            if(bytes!=null){
                BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);o.inSampleSize=1;
                while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>384)o.inSampleSize*=2;
                o.inJustDecodeBounds=false;image=BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
            }
            Bitmap art=image;
            main.post(()->{
                if(player!=owner)return;
                if(song!=null&&!song.trim().isEmpty())title=song;
                artist=singer==null?"":singer;cover=art;notifyState();scheduleLyrics();
            });
        }catch(Exception|OutOfMemoryError ignored){}finally{try{meta.release();}catch(Exception ignored){}}
    }
    void failed(){skip(2);}
    void skip(int state){
        if(player==null)return;
        int next=index+direction;
        prefs.edit().putInt("state"+index,state).putInt("revision",prefs.getInt("revision",0)+1).apply();
        release();refreshDashboard();
        // Post failures rather than recursing through an unreadable folder.
        retry=()->{retry=null;if(current==this)open(next);};
        main.post(retry);
    }
    private Runnable retry;
    void play(){
        if(!ready)return;
        resumeAfterFocus=false;
        if(audio.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){
            Toast.makeText(this,t("暂时无法获取音频焦点","Audio focus unavailable"),0).show();return;
        }
        try{player.start();playing=startedTrack=true;notifyState();scheduleLyrics();}catch(RuntimeException e){failed();}
    }
    void pause(boolean temporary){
        resumeAfterFocus=temporary&&playing;
        if(ready&&playing){player.pause();playing=false;notifyState();}
        if(!temporary)audio.abandonAudioFocusRequest(focus);
    }
    int position(){return ready?player.getCurrentPosition():0;}
    void seek(int ms){if(ready)player.seekTo(ms,MediaPlayer.SEEK_CLOSEST);}
    private static final java.util.concurrent.ExecutorService lyricsWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
    private java.util.concurrent.Future<?> request;
    private final Runnable fetchLyrics=this::fetchLyrics;
    void scheduleLyrics(){
        main.removeCallbacks(fetchLyrics);
        if(playing&&request==null)main.postDelayed(fetchLyrics,1300);
    }
    void fetchLyrics(){
        MediaPlayer owner=player;
        String uri=prefs.getString("uri"+index,""),key="lyric:"+uri;
        if(!playing||duration<=0||prefs.contains(key))return;
        String source=title.matches("[0-9]{7,}")?prefs.getString("name"+index,""):title;
        String[] q=TrackQuery.suggest(source,artist);
        boolean safe=!source.contains("/")&&!source.contains("\\")&&!artist.contains("://")&&!q[0].isEmpty()
            &&!q[0].matches("[0-9]{7,}")&&q[0].length()+q[1].length()<=256;
        int ms=duration;
        request=lyricsWorker.submit(()->{
            String local=null;
            String path=prefs.getString("sidecar:"+uri,"");
            if(!path.isEmpty())try(java.io.InputStream in=getContentResolver().openInputStream(Uri.parse(path))){
                local=LyricFiles.read(in);
            }catch(Exception missing){/* Revoked folder access does not prevent network matching. */}
            final boolean offline=local!=null;
            String text=offline?local:safe&&prefs.getBoolean("autoLyrics",true)&&!prefs.contains(key)
                ?LyricSearch.automatic(q,ms,prefs):null;
            main.post(()->{
                if(current!=this||player!=owner)return;
                request=null;
                if(text!=null&&!prefs.contains(key)&&(offline||prefs.getBoolean("autoLyrics",true))){
                    prefs.edit().putString(key,text).apply();refreshDashboard();
                }
            });
        });
    }
    void release(){
        main.removeCallbacks(fetchLyrics);
        if(request!=null){request.cancel(true);request=null;}
        if(retry!=null){main.removeCallbacks(retry);retry=null;}
        ready=playing=resumeAfterFocus=startedTrack=false;duration=0;
        if(player!=null){player.release();player=null;}
    }
    public void onDestroy(){
        current=null;release();refreshDashboard();audio.abandonAudioFocusRequest(focus);unregisterReceiver(unplug);
        stopForeground(true);super.onDestroy();
    }
}

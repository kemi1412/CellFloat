package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.net.Uri;
import android.os.*;
import java.util.*;

/** User-selected local audio playback; requested routes are remembered per install. */
public final class AudioDeck extends Service {
    static final int METRICS=11, LOOP=0, SHUFFLE=1, SEQUENCE=2;
    static final int PICK_BASE=8100;
    private static final String PREF="audio_deck",PLAY="play",TOGGLE="toggle",STOP="stop",NEXT="next";
    private final Handler h=new Handler(Looper.getMainLooper());
    private final ArrayList<MediaPlayer> players=new ArrayList<>();
    private AudioManager am;private AudioFocusRequest focus;private int metric=-1;private boolean started;
    private SharedPreferences p(){return getSharedPreferences(PREF,MODE_PRIVATE);}
    static void choose(Activity a,int i){if(i<0||i>=METRICS)return;Intent in=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);a.startActivityForResult(in,PICK_BASE+i);}
    static boolean accept(Context c,int code,int result,Intent data){int i=code-PICK_BASE;if(i<0||i>=METRICS)return false;if(result==Activity.RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();try{c.getContentResolver().takePersistableUriPermission(u,data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(RuntimeException ignored){}c.getSharedPreferences(PREF,0).edit().putString("track"+i,u.toString()).apply();}return true;}
    static void clear(Context c,int i){c.getSharedPreferences(PREF,0).edit().remove("track"+i).apply();}
    static boolean has(Context c,int i){return c.getSharedPreferences(PREF,0).contains("track"+i);}
    static void toggle(Context c,int i){send(c,TOGGLE,i);}static void play(Context c,int i){send(c,PLAY,i);}static void skip(Context c){send(c,NEXT,-1);}static void stop(Context c){send(c,STOP,-1);}
    static void setMode(Context c,int m){c.getSharedPreferences(PREF,0).edit().putInt("mode",Math.max(0,Math.min(2,m))).apply();}static int getMode(Context c){return c.getSharedPreferences(PREF,0).getInt("mode",0);}
    static void setOutput(Context c,String ids){c.getSharedPreferences(PREF,0).edit().putString("outputIds",ids==null?"":ids).apply();}
    static void setMultiOutput(Context c,boolean enabled){c.getSharedPreferences(PREF,0).edit().putBoolean("multiOutput",enabled).apply();}
    static boolean multiOutput(Context c){return c.getSharedPreferences(PREF,0).getBoolean("multiOutput",false);}
    static String outputSelection(Context c){return c.getSharedPreferences(PREF,0).getString("outputIds","");}
    static AudioDeviceInfo[] outputs(Context c){AudioManager a=(AudioManager)c.getSystemService(AUDIO_SERVICE);return a.getDevices(AudioManager.GET_DEVICES_OUTPUTS);}
    private static void send(Context c,String action,int m){Intent i=new Intent(c,AudioDeck.class).setAction(action);if(m>=0)i.putExtra("metric",m);if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);}
    @Override public void onCreate(){super.onCreate();am=(AudioManager)getSystemService(AUDIO_SERVICE);if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("audio",Lang.t("音频播放","Audio"),NotificationManager.IMPORTANCE_LOW);getSystemService(NotificationManager.class).createNotificationChannel(c);}}
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int f,int startId){String a=i==null?STOP:i.getAction();if(STOP.equals(a)){release();stopForeground(true);stopSelf();return START_NOT_STICKY;}if(NEXT.equals(a)){if(metric>=0)startMetric(next(metric,false));else stopSelf();return START_NOT_STICKY;}int m=i==null?-1:i.getIntExtra("metric",-1);if(m<0||m>=METRICS){stopSelf();return START_NOT_STICKY;}if(TOGGLE.equals(a)&&metric==m&&!players.isEmpty()){release();stopForeground(true);stopSelf();return START_NOT_STICKY;}startMetric(m);return START_NOT_STICKY;}
    private Notification note(String text){Intent open=new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);return new Notification.Builder(this,"audio").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(Lang.t("电池浮窗音频","BMS Float audio")).setContentText(text).setContentIntent(pi).setOngoing(true).build();}
    private void startFG(){if(started)return;started=true;if(Build.VERSION.SDK_INT>=29)startForeground(7311,note(Lang.t("准备播放","Preparing")),ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(7311,note(Lang.t("准备播放","Preparing")));}
    private void startMetric(int m){release();metric=m;String raw=p().getString("track"+m,null);if(raw==null){stopForeground(true);stopSelf();return;}startFG();if(Build.VERSION.SDK_INT>=26){AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(aa).setOnAudioFocusChangeListener(c->{if(c==AudioManager.AUDIOFOCUS_LOSS)stop(this);else if(c==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT||c==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)pauseAll();},h).build();if(am.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){stopSelf();return;}}
        Uri uri=Uri.parse(raw);List<AudioDeviceInfo> chosen=chosenDevices();if(chosen.isEmpty())chosen.add(null);int count=chosen.size();for(AudioDeviceInfo d:chosen){try{MediaPlayer mp=new MediaPlayer();players.add(mp);mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());if(d!=null)mp.setPreferredDevice(d);mp.setDataSource(this,uri);mp.setOnPreparedListener(x->{if(!players.contains(x))return;x.start();getSystemService(NotificationManager.class).notify(7311,note(Lang.t("播放：","Playing: ")+Protocol.labels[metric]));});mp.setOnCompletionListener(x->{if(players.contains(x)&&players.stream().noneMatch(MediaPlayer::isPlaying))startMetric(next(metric,true));});mp.setOnErrorListener((x,w,e)->{players.remove(x);x.release();if(players.isEmpty())startMetric(next(metric,true));return true;});mp.prepareAsync();}catch(Exception ex){}}
        if(players.isEmpty()){stopForeground(true);stopSelf();}}
    private List<AudioDeviceInfo> chosenDevices(){List<AudioDeviceInfo> out=new ArrayList<>();AudioDeviceInfo[] devices=outputs(this);String saved=outputSelection(this);if(saved.isEmpty()){for(AudioDeviceInfo d:devices)if(d.isSink()&&d.getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER){out.add(d);break;}return out;}Set<Integer> ids=new LinkedHashSet<>();for(String s:saved.split(","))try{ids.add(Integer.parseInt(s));}catch(Exception ignored){}for(AudioDeviceInfo d:devices)if(d.isSink()&&ids.contains(d.getId())){out.add(d);if(!p().getBoolean("multiOutput",false))break;}if(out.isEmpty())for(AudioDeviceInfo d:devices)if(d.isSink()&&d.getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER){out.add(d);break;}return out;}
    private int next(int from,boolean ended){int mode=getMode(this);if(ended&&mode==LOOP&&has(this,from))return from;List<Integer> a=new ArrayList<>();int group=getSharedPreferences("ui",0).getInt("activeGroup",0);String order=getSharedPreferences("ui",0).getString("group."+group+".order","");if(!order.isEmpty())for(String s:order.split(","))try{int x=Integer.parseInt(s);if(x>=0&&x<METRICS&&has(this,x)&&!a.contains(x))a.add(x);}catch(Exception ignored){}for(int x=0;x<METRICS;x++)if(has(this,x)&&!a.contains(x))a.add(x);if(a.isEmpty())return from;if(ended&&mode==SHUFFLE&&a.size()>1){int n;do{n=a.get(new Random().nextInt(a.size()));}while(n==from);return n;}int at=a.indexOf(from);return a.get((at+1+a.size())%a.size());}
    private void pauseAll(){for(MediaPlayer p:players)try{if(p.isPlaying())p.pause();}catch(RuntimeException ignored){}}
    private void release(){for(MediaPlayer p:new ArrayList<>(players)){try{p.setOnCompletionListener(null);p.setOnPreparedListener(null);p.stop();}catch(RuntimeException ignored){}try{p.release();}catch(RuntimeException ignored){}}players.clear();metric=-1;started=false;if(Build.VERSION.SDK_INT>=26&&focus!=null){am.abandonAudioFocusRequest(focus);focus=null;}}
    @Override public void onDestroy(){release();super.onDestroy();}
}

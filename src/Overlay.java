package cn.cellfloat.monitor;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.provider.Settings;
import static cn.cellfloat.monitor.Lang.t;

public final class Overlay extends Service {
    static Overlay active;
    SharedPreferences prefs;
    FloatBar bar;
    TripSource gps;
    boolean gpsReady;
    private final ForegroundMode.Source gpsSource=new ForegroundMode.Source();
    private Notification ongoing;
    private String lastSummary="";
    private int baseType(){return Build.VERSION.SDK_INT>=34?ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE:0;}
    final Handler h=new Handler(Looper.getMainLooper());
    public IBinder onBind(Intent intent){return null;}
    public void onCreate(){
        super.onCreate();prefs=getSharedPreferences("ui",0);Lang.init(prefs);
        gps=new TripSource(this);bar=new FloatBar(this);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("overlay","BMS Float",NotificationManager.IMPORTANCE_LOW));
    }
    void dismiss(){h.removeCallbacks(tick);gps.stop();bar.hide();}
    void abort(){
        dismiss();
        prefs.edit().putBoolean("float",false).apply();
        stopSelf();
    }
    private Notification notice(String line){
        int f=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        return new Notification.Builder(this,"overlay").setSmallIcon(R.drawable.notif)
            .setContentTitle("BMS Float").setContentText(line.isEmpty()?t("悬浮窗正在运行","Overlay active"):line).setOngoing(true)
            .setOnlyAlertOnce(true).setShowWhen(false).setVisibility(line.isEmpty()?Notification.VISIBILITY_PRIVATE:Notification.VISIBILITY_PUBLIC)
            .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),f))
            .addAction(R.drawable.notif,bar.returnToDash?
                (bar.mapHidden?t("恢复读数","Show readings"):t("隐藏读数","Hide readings")):
                (bar.folded?t("展开","Expand"):t("收起","Collapse")),
                PendingIntent.getService(this,2,new Intent(this,Overlay.class).setAction("toggle"),f))
            .addAction(R.drawable.notif,t("仪表","Dashboard"),PendingIntent.getActivity(this,3,
                new Intent(this,bar.returnToDash?SlideDashboard.class:Dashboard.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),f))
            .addAction(R.drawable.notif,t("关闭悬浮窗","Stop overlay"),PendingIntent.getService(this,0,new Intent(this,Overlay.class).setAction("close"),f)).build();
    }
    void refreshNotice(){
        lastSummary=null;
        if(active==this)updateNotice(bar.readings);
    }
    private void updateNotice(String[] readings){
        int mask=prefs.getInt("group."+prefs.getInt("activeGroup",0)+".mask",prefs.getInt("mask",2047));
        String line=LockOptions.summary(prefs.getBoolean("keyguard",false),mask,readings);
        if(line.equals(lastSummary))return;
        Notification next=notice(line);
        try{
            getSystemService(NotificationManager.class).notify(52,next);
            ongoing=next;lastSummary=line;
        }catch(RuntimeException denied){
            // Dropping a public value must also clear the content reused on the next promotion.
            ongoing=notice("");
        }
    }
    static final String FROM_PANEL="cn.cellfloat.monitor.FROM_PANEL";
    long waitingUntil;
    public int onStartCommand(Intent i,int flags,int id){
        boolean handoff=i!=null&&FROM_PANEL.equals(i.getAction());
        Dashboard owner=Dashboard.foreground;
        boolean permitted=handoff?owner!=null&&owner.visible&&owner.startingMode>=0&&!owner.isFinishing()
            &&Settings.canDrawOverlays(this):Modes.allowed(this);
        if(i==null||"close".equals(i.getAction())||!permitted){
            if(handoff&&owner!=null)owner.startingMode=-1;
            abort();return START_NOT_STICKY;
        }
        if("toggle".equals(i.getAction())&&active==this){if(bar.returnToDash)bar.toggleMap();else bar.toggle();return START_NOT_STICKY;}
        lastSummary="";ongoing=notice("");
        try{
            String target=gps.target();gpsSource.changed(target);
            if(Build.VERSION.SDK_INT>=29){
                gpsReady=ForegroundMode.start(baseType(),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
                    target!=null,types->startForeground(52,ongoing,types));
            }else{
                startForeground(52,ongoing);gpsReady=true;
            }
            if(!gpsReady)gps.pauseSource();
        }catch(RuntimeException ex){
            if(handoff)owner.startingMode=-1;
            android.widget.Toast.makeText(this,t("无法启动浮窗，请检查系统权限","Cannot start overlay. Check permissions."),1).show();
            abort();return START_NOT_STICKY;
        }
        active=this;h.removeCallbacks(tick);
        if(handoff){
            waitingUntil=SystemClock.elapsedRealtime()+8000;
            owner.overlayReady();
            if(bar.returnToDash)refreshNotice();
        }
        tick.run();return START_NOT_STICKY;
    }
    final Runnable tick=new Runnable(){public void run(){
        if(waitingUntil!=0&&Modes.panels>0&&SystemClock.elapsedRealtime()<waitingUntil
                &&prefs.getBoolean("float",false)&&Settings.canDrawOverlays(Overlay.this)){
            h.postDelayed(this,60);return;
        }
        waitingUntil=0;
        if(!Modes.allowed(Overlay.this)){abort();return;}
        String provider=gps.target();
        if(gpsSource.changed(provider)&&provider!=null&&!gpsReady&&Build.VERSION.SDK_INT>=29){
            try{
                startForeground(52,ongoing,baseType()|ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
                gpsReady=true;
            }catch(RuntimeException denied){
                // Keep the existing non-location foreground service and its lock usable.
                // A user return to the foreground will refresh the service normally.
                gpsReady=false;gps.pauseSource();
            }
        }
        if(gpsReady)gps.sync(provider);
        draw(false);
        if(bar.failed){
            android.widget.Toast.makeText(Overlay.this,t("悬浮窗显示失败，请检查系统权限","Overlay failed. Check permissions"),1).show();
            abort();return;
        }
        h.postDelayed(this,750);
    }};
    void draw(boolean restyle){
        Protocol.Data data=Monitor.active==null?null:Monitor.active.current();
        if(!Modes.allowed(this)){bar.hide();return;}
        String[] fields=gps.fields(data);
        updateNotice(fields);
        bar.render(fields,restyle);
    }
    void reset(){boolean folded=bar.folded,returning=bar.returnToDash,hidden=bar.mapHidden;bar.hide();bar=new FloatBar(this);bar.folded=folded;bar.returnToDash=returning;bar.mapHidden=hidden;draw(true);}
    public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);reset();}
    public void onDestroy(){
        if(active==this)active=null;
        h.removeCallbacksAndMessages(null);gps.stop();bar.hide();stopForeground(true);super.onDestroy();
    }
}

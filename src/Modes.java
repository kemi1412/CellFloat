package cn.cellfloat.monitor;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
public final class Modes extends Application implements Application.ActivityLifecycleCallbacks{
    static int panels;
    static Main home;
    static boolean requestFloat,requestLock;
    int started;boolean rotating;
    public void onCreate(){super.onCreate();registerActivityLifecycleCallbacks(this);}
    static boolean allowed(Context c){return DisplayPolicy.canFloat(c.getSharedPreferences("ui",0).getBoolean("float",false),Settings.canDrawOverlays(c),panels);}
    static void stopFloat(Context c){
        c.getSharedPreferences("ui",0).edit().putBoolean("float",false).apply();
        if(Overlay.active!=null)Overlay.active.dismiss();
        c.stopService(new Intent(c,Overlay.class));
    }
    static void enter(Activity a,Class<? extends Activity> screen){
        requestFloat=false;stopFloat(a);a.startActivity(new Intent(a,screen));
    }
    static void back(Activity a,boolean floating){
        requestFloat=floating;
        a.startActivity(new Intent(a,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
        a.finish();
    }
    static void resumeSwitch(){
        if(requestFloat&&panels==0&&home!=null&&home.resumed){requestFloat=false;home.enableOverlay(true);}
    }
    boolean panel(Activity a){return a instanceof Dashboard||a instanceof LockDisplay;}
    public void onActivityStarted(Activity a){
        if(started++==0&&!rotating){
            SharedPreferences p=getSharedPreferences("ui",0);
            if(p.getLong("lockUntil",0)==-1)p.edit().remove("lockUntil").apply();
        }
        rotating=false;
        if(panel(a)){panels++;stopFloat(a);}
    }
    public void onActivityStopped(Activity a){
        started=Math.max(0,started-1);rotating=a.isChangingConfigurations();
        if(panel(a)){panels=Math.max(0,panels-1);resumeSwitch();}
    }
    public void onActivityDestroyed(Activity a){if(home==a)home=null;}
    public void onActivityCreated(Activity a,Bundle b){}
    public void onActivityResumed(Activity a){}
    public void onActivityPaused(Activity a){}
    public void onActivitySaveInstanceState(Activity a,Bundle b){}
}

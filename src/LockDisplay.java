package cn.cellfloat.monitor;
import android.os.*;
import android.view.WindowManager;

/** Read-only live dashboard, explicitly authorized for the lock screen. */
public final class LockDisplay extends Dashboard {
    @Override boolean permitted(){
        android.content.SharedPreferences ui=getSharedPreferences("ui",0);
        return ui.getBoolean("keyguard",false)&&ui.getBoolean("mirrorLock89",false);
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        syncPublicWindow();
    }
    @Override protected void onResume(){
        super.onResume();
        if(!isFinishing())syncPublicWindow();
    }
    private void syncPublicWindow(){
        boolean allow=permitted();
        if(Build.VERSION.SDK_INT>=27)setShowWhenLocked(allow);
        else if(allow)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        if(!allow)finish();
    }
}

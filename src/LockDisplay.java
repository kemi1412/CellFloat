package cn.cellfloat.monitor;
import android.os.*;
import android.view.WindowManager;

/** Explicitly opened public panel. No private artwork, custom labels or weather location. */
public final class LockDisplay extends Dashboard {
    @Override boolean permitted(){return getSharedPreferences("ui",0).getBoolean("keyguard",false);}
    @Override boolean shown(int id){return DisplayPolicy.lockField(id);}
    @Override String key(int id){return "public."+id+".";}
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

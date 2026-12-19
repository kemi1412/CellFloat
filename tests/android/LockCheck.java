package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.Button;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/** Disposable emulator only. The host must sleep and wake the display, never unlock it. */
public final class LockCheck extends Instrumentation {
    private int checks;
    private LockDisplay panel;
    @Override public void callActivityOnResume(Activity a){
        super.callActivityOnResume(a);
        if(a instanceof LockDisplay)panel=(LockDisplay)a;
    }
    private void verify(boolean ok,String what){
        if(!ok)throw new AssertionError(what);
        checks++;
    }
    private void main(Runnable action){
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw new AssertionError(error.get());
    }
    private void await(String what,BooleanSupplier ready){
        long until=SystemClock.elapsedRealtime()+60000;
        boolean[] result={false};
        do{
            main(()->result[0]=ready.getAsBoolean());
            if(result[0])break;
            SystemClock.sleep(200);
        }while(SystemClock.elapsedRealtime()<until);
        verify(result[0],what);
    }
    private Button allow(){
        for(View root:WindowInspector.getGlobalWindowViews()){
            View found=root.findViewById(android.R.id.button1);
            if(found instanceof Button&&found.isShown()&&((Button)found).getText().toString().equals("允许并打开"))return (Button)found;
        }
        return null;
    }
    private void step(String label){
        Bundle b=new Bundle();b.putString("stream","\n"+label+"\n");sendStatus(0,b);
    }
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle result=new Bundle();int code=Activity.RESULT_CANCELED;
        Context c=getTargetContext();
        SharedPreferences p=c.getSharedPreferences("ui",0);
        KeyguardManager guard=c.getSystemService(KeyguardManager.class);
        PowerManager power=c.getSystemService(PowerManager.class);
        boolean temporary=false;
        try{
            verify(Build.VERSION.SDK_INT>=29&&"cn.cellfloat.monitor.preview2".equals(c.getPackageName()),"Android 10+ preview2 only");
            verify(Build.HARDWARE.startsWith("ranchu")||Build.HARDWARE.startsWith("goldfish"),"emulator only");
            verify(!guard.isKeyguardLocked()&&!guard.isDeviceSecure()&&power.isInteractive(),"start unlocked with swipe lock and no credentials");
            verify("[]".equals(p.getString("deviceHistory","[]"))&&!p.contains("language")&&!p.contains("notice4")
                &&!p.contains("keyguard")&&!p.getBoolean("float",false),"use a fresh test install");
            temporary=true;p.edit().putInt("language",1).putBoolean("notice4",true).commit();
            Main a=(Main)startActivitySync(new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            await("home active",()->a.resumed&&a.hasWindowFocus());
            main(()->{verify(!a.publicReadings.isChecked(),"public display off by default");a.lockDisplay();});
            await("first consent",()->allow()!=null);
            sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            await("cancel",()->a.resumed&&a.hasWindowFocus()&&allow()==null);
            main(()->{
                verify(!p.getBoolean("keyguard",false)&&panel==null,"cancel leaves display off");
                a.lockDisplay();
            });
            await("second consent",()->allow()!=null);
            main(()->allow().performClick());
            await("lock display visible",()->panel!=null&&panel.visible&&panel.hasWindowFocus()&&panel.stage.w>0);
            main(()->{
                verify(p.getBoolean("keyguard",false)&&panel.lockPanel&&panel.permitted(),"consent required");
                verify((panel.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)==0,"does not keep screen on");
                verify(panel.stage.activeMask==(1<<DashLayout.DATE),"only time while offline");
            });
            step("SLEEP_NOW");
            await("display asleep",()->!power.isInteractive());
            step("WAKE_NOW");
            await("wake",power::isInteractive);
            await("lock remains engaged",guard::isKeyguardLocked);
            await("public panel in front",()->panel.visible&&panel.hasWindowFocus()&&panel.stage.isShown()&&panel.stage.w>0);
            main(()->{
                verify(guard.isKeyguardLocked()&&panel.stage.hasWindowFocus(),"keyguard behind public panel");
                verify(panel.stage.activeMask==(1<<DashLayout.DATE),"no simulated ride");
                verify(!panel.editor&&panel.stage.bg==null&&panel.stage.avatar==null,"no private background or avatar");
                verify(!panel.shown(DashLayout.PET)&&!panel.shown(DashLayout.WEATHER)&&!panel.shown(DashLayout.HUM)&&!panel.shown(DashLayout.TEMP),"no private fields");
                verify(Overlay.active==null&&Modes.panels==1&&Monitor.active==null,"public display only");
            });
            step("LOCK_VISIBLE");
            SystemClock.sleep(4000);
            main(()->verify(panel.stage.performClick(),"tap handled"));
            await("panel exited",()->panel.isFinishing()&&!panel.visible);
            verify(guard.isKeyguardLocked(),"still locked after exit");
            result.putString("stream","\n"+checks+" Android lock display checks passed\n");code=Activity.RESULT_OK;
        }catch(Throwable t){result.putString("stream",android.util.Log.getStackTraceString(t));}
        finally{
            if(temporary)p.edit().remove("notice4").remove("language").remove("keyguard").commit();
            finish(code,result);
        }
    }
}

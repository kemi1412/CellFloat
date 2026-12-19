package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.*;


import java.util.concurrent.atomic.AtomicReference;

/** Runs only inside an isolated test installation. No actual device is paired. */
public final class PreviewCheck extends Instrumentation {
    private int checks;
    private volatile Activity current;
    @Override public void callActivityOnResume(Activity activity){
        super.callActivityOnResume(activity);
        current=activity;
    }
    private void await(Class<?> expected){
        long deadline=SystemClock.elapsedRealtime()+45000;
        while((current==null||current.getClass()!=expected)&&SystemClock.elapsedRealtime()<deadline)
            SystemClock.sleep(200);
        waitForIdleSync();
        verify(current!=null&&current.getClass()==expected,"expected "+expected.getSimpleName());
    }
    // The next screen may resume before the previous Activity completes onStop.
    private void awaitHome(){
        await(Main.class);
        long end=SystemClock.elapsedRealtime()+30000;
        boolean[] settled={false};
        do{
            main(()->settled[0]=Modes.home==current && Modes.home!=null && Modes.home.resumed && Modes.panels==0);
            if(settled[0])return;
            SystemClock.sleep(200);
        }while(SystemClock.elapsedRealtime()<end);
        throw new AssertionError("Main was not ready after the panel closed");
    }
    private void awaitDrawing(){
        long end=SystemClock.elapsedRealtime()+30000;
        boolean[] drawn={false};
        do{
            main(()->drawn[0]=current instanceof Dashboard && ((Dashboard)current).stage.w>0
                && ((Dashboard)current).stage.h>0 && current.hasWindowFocus());
            if(drawn[0])return;
            SystemClock.sleep(200);
        }while(SystemClock.elapsedRealtime()<end);
        throw new AssertionError("Dashboard did not draw or was obscured");
    }
    private void verify(boolean ok,String description){
        if(!ok)throw new AssertionError(description);
        checks++;
    }
    private void main(Runnable action){
        AtomicReference<Throwable> problem=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable t){problem.set(t);}});
        if(problem.get()!=null)throw new AssertionError(problem.get());
    }
    private void stage(String label){
        Bundle b=new Bundle();b.putString("stream","\n"+label+"\n");sendStatus(0,b);
    }
    private boolean testOverlay;
    private int hold;
    private View visible(View root,Class<?> type,String prefix){
        if(!root.isShown())return null;
        if(type.isInstance(root)&&(prefix==null||root instanceof TextView&&((TextView)root).getText().toString().startsWith(prefix)))return root;
        if(root instanceof ViewGroup){
            ViewGroup group=(ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++){
                View match=visible(group.getChildAt(i),type,prefix);
                if(match!=null)return match;
            }
        }
        return null;
    }
    private View inDialog(Class<?> type,String text){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(root==current.getWindow().getDecorView())continue;
            View found=visible(root,type,text);
            if(found!=null)return found;
        }
        return null;
    }
    private void protocolOptions(){
        if(Build.VERSION.SDK_INT<29)return;
        final String level="蚂蚁一级只读验证",jk="极空 JK02";
        main(()->{
            Spinner selector=(Spinner)inDialog(Spinner.class,null);
            verify(selector!=null&&selector.getSelectedItemPosition()==Protocol.JBD,"JBD protocol");
            verify(inDialog(Switch.class,level)==null&&inDialog(TextView.class,jk)==null,"no unrelated password option");
            selector.setSelection(Protocol.ANT);
        });
        checkpoint("ant");
        main(()->{
            Switch check=(Switch)inDialog(Switch.class,level);
            verify(check!=null&&!check.isChecked(),"ANT opt-in is visible and off by default");
            check.performClick();verify(check.isChecked(),"ANT opt-in can be enabled");
            verify(inDialog(EditText.class,null)==null,"no credential field before connection");
            ((Spinner)inDialog(Spinner.class,null)).setSelection(Protocol.JK);
        });
        checkpoint("jk");
        main(()->{
            verify(inDialog(Switch.class,level)==null,"ANT control hidden under JK");
            verify(inDialog(TextView.class,jk)!=null,"JK pairing guidance visible");
            verify(inDialog(EditText.class,null)==null&&Monitor.active==null,"no unrelated password request");
        });
    }
    private void awaitOverlay(boolean on){
        long end=SystemClock.elapsedRealtime()+30000;
        boolean[] ready={false};
        do{
            main(()->{
                Overlay active=Overlay.active;
                ready[0]=on?active!=null&&active.bar.lock!=null&&active.bar.lock.isAttachedToWindow()
                    &&active.bar.lock.isShown()&&active.bar.lock.getWidth()>0:active==null;
            });
            if(ready[0])return;
            SystemClock.sleep(200);
        }while(SystemClock.elapsedRealtime()<end);
        throw new AssertionError("Timed out waiting for overlay state "+on);
    }
    private void checkOverlay(SharedPreferences prefs){
        main(()->{
            Main app=Modes.home;app.showTab(0);
            verify(!app.homeSwitch.isChecked()&&Monitor.active==null,"offline, switch off");
            app.homeSwitch.performClick();
        });
        awaitOverlay(true);
        checkpoint("overlay");
        main(()->{
            FloatBar bar=Overlay.active.bar;
            verify(Modes.home.homeSwitch.isChecked()&&Modes.allowed(Modes.home),"overlay permitted");
            verify(Monitor.active==null&&bar.effectiveMask==0&&!bar.failed,"no fake readings");
            verify(bar.lockWindow.type==WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,"Android application overlay");
            boolean before=prefs.getBoolean("locked",false);
            bar.lock.performClick();verify(prefs.getBoolean("locked",false)!=before,"lock toggled");
            bar.lock.performClick();verify(prefs.getBoolean("locked",false)==before,"lock restored");
            Modes.home.dashboard();
        });
    }
    private void checkpoint(String file){
        waitForIdleSync();
        SystemClock.sleep(800);
        stage("SCREEN_"+file);
        if(hold>0)SystemClock.sleep(hold);
    }
    public void onCreate(Bundle args){
        super.onCreate(args);
        testOverlay=args!=null&&"yes".equals(args.getString("overlay"));
        hold=args!=null&&"yes".equals(args.getString("hold"))?14000:0;
        start();
    }
    public void onStart(){
        Bundle result=new Bundle();int code=Activity.RESULT_CANCELED;
        SharedPreferences prefs=getTargetContext().getSharedPreferences("ui",0);
        boolean temporary=false;
        try{
            verify(getTargetContext().getPackageName().equals("cn.cellfloat.monitor.preview2"),"test package only");
            verify(Build.FINGERPRINT.contains("generic")||Build.HARDWARE.startsWith("ranchu")||Build.HARDWARE.startsWith("goldfish"),"emulator only");
            verify("[]".equals(prefs.getString("deviceHistory","[]"))&&!prefs.contains("notice4")&&!prefs.getBoolean("float",false),"use a fresh AVD");
            if(testOverlay)verify(android.provider.Settings.canDrawOverlays(getTargetContext()),"allow overlays on the disposable emulator first");
            // Suppress the first-start dialog in this disposable installation. Restore afterwards.
            int locale=prefs.getInt("language",-1);verify(locale==-1,"use an unconfigured test install");
            temporary=true;prefs.edit().putInt("language",1).putBoolean("notice4",true).commit();
            Intent i=new Intent(getTargetContext(),Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Main app=(Main)startActivitySync(i);waitForIdleSync();
            main(()->{
                verify(app.resumed&&app.currentPage==0,"Home active");
                verify(app.homeSwitch.isShown()&&!app.homeSwitch.isChecked(),"Home switch visible");
                verify(!Lang.en&&Monitor.active==null&&Overlay.active==null,"Chinese, offline");
                app.showTab(1);
            });
            checkpoint("devices");
            main(()->{
                verify(app.scan.isShown()&&app.stop.getVisibility()==View.GONE,"scan available");
                verify(app.pairAgain.getVisibility()==View.GONE,"no stale authentication prompt");
                app.confirmDevice("02:00:00:00:00:18","测试设备 · 仅界面验证",Protocol.JBD,"可能是 嘉佰达 JBD");
            });
            checkpoint("confirm");
            main(()->verify(!app.hasWindowFocus(),"confirmation shown"));
            protocolOptions();
            sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);SystemClock.sleep(1300);waitForIdleSync();
            main(()->{
                verify(app.resumed&&app.hasWindowFocus()&&Monitor.active==null,"back leaves monitoring off");
                verify(app.history.last()==null,"no fake saved device");
                verify(!prefs.contains(AntLogin.key("02:00:00:00:00:18")),"no login option saved on cancel");
                app.showTab(3);verify(app.currentPage==3,"dashboard settings");
                app.editor();
            });
            await(PanelEditor.class);awaitDrawing();
            main(()->{
                Dashboard page=(Dashboard)current;
                verify(page.editor&&page.previewMode==DashLayout.FULL,"editor sample mode");
            });
            checkpoint("editor");
            sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);awaitHome();
            main(()->{
                verify(Modes.home!=null&&Modes.home.resumed&&Modes.panels==0,"return from editor");
            });
            if(testOverlay)checkOverlay(prefs);
            else main(()->Modes.home.dashboard());
            await(Dashboard.class);awaitDrawing();
            awaitOverlay(false);
            checkpoint("dashboard");
            main(()->{
                Dashboard page=(Dashboard)current;
                verify(!page.editor&&page.previewMode==DashLayout.LIVE,"no examples in full screen");
                verify(page.stage.activeMask==(1<<DashLayout.DATE),"offline clock, no invented readings, mask="+page.stage.activeMask);
            });
            main(()->verify(Modes.panels==1&&Overlay.active==null&&Monitor.active==null,"dashboard exclusivity"));
            if(testOverlay){
                main(()->Modes.back(current,true));awaitHome();awaitOverlay(true);
                main(()->{
                    verify(Modes.panels==0&&Modes.home.homeSwitch.isChecked(),"overlay restored after return");
                    verify(Monitor.active==null&&Overlay.active.bar.effectiveMask==0,"still offline");
                    Modes.home.homeSwitch.performClick();
                });
                awaitOverlay(false);
                main(()->verify(!Modes.allowed(Modes.home)&&!Modes.home.homeSwitch.isChecked(),"overlay stopped"));
            }else{sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);awaitHome();}
            main(()->{verify(Modes.home!=null&&Modes.home.resumed&&Modes.panels==0,"return from dashboard");Modes.home.finish();});
            result.putString("stream","\n"+checks+" Android UI checks passed\n");code=Activity.RESULT_OK;
        }catch(Throwable error){
            result.putString("stream",android.util.Log.getStackTraceString(error));
        }finally{
            if(temporary&&testOverlay){
                main(()->Modes.stopFloat(getTargetContext()));
                prefs.edit().remove("locked").commit();
            }
            if(temporary)prefs.edit().remove("notice4").remove("language").commit();
            finish(code,result);
        }
    }
}

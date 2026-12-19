package cn.cellfloat.monitor;
import android.app.Activity;
import android.provider.Settings;
import java.util.Arrays;
import static android.content.Context.*;
class Main extends Activity {
    boolean resumed;int opens;
    void enableOverlay(boolean value){
        if(Modes.panels!=0||!resumed)throw new AssertionError("early start");
        opens++;prefs.putBoolean("float",value);calls.add("enable");
    }
}
class Dashboard extends Activity {}
class LockDisplay extends Activity {}
class Overlay {
    static Overlay active=new Overlay();
    void dismiss(){calls.add("dismiss");}
}
public class ModeTest {
    static int checks;
    static void ok(boolean state){if(!state)throw new AssertionError("lifecycle "+checks+" "+calls);checks++;}
    public static void main(String[] args){
        Modes app=new Modes();app.onCreate();
        Main home=new Main();Dashboard dash=new Dashboard();PanelEditor editor=new PanelEditor();
        app.onActivityStarted(home);home.resumed=true;Modes.home=home;
        prefs.putBoolean("float",true);
        ok(Modes.allowed(home));Settings.granted=false;ok(!Modes.allowed(home));Settings.granted=true;
        Modes.enter(home,Dashboard.class);
        ok(calls.equals(Arrays.asList("dismiss","stop Overlay","start Dashboard")));
        ok(!Modes.allowed(home));
        home.resumed=false;app.onActivityStarted(dash);app.onActivityStopped(home);
        prefs.putBoolean("float",true);ok(!Modes.allowed(home));
        app.onActivityStarted(editor);ok(Modes.panels==2);
        Modes.back(editor,true);ok(editor.finished);
        app.onActivityStarted(home);home.resumed=true;Modes.resumeSwitch();ok(home.opens==0);
        app.onActivityStopped(editor);ok(home.opens==0);
        app.onActivityStopped(dash);ok(home.opens==1&&Modes.allowed(home));
        Modes.resumeSwitch();ok(home.opens==1);
        LockDisplay guard=new LockDisplay();home.resumed=false;
        app.onActivityStarted(guard);app.onActivityStopped(home);ok(!Modes.allowed(home));
        app.onActivityStopped(guard);app.onActivityStarted(home);
        home.resumed=true;Modes.resumeSwitch();ok(!Modes.allowed(home)&&home.opens==1);
        prefs.putLong("lockUntil",-1);
        home.rotating=true;app.onActivityStopped(home);app.onActivityStarted(home);
        ok(prefs.getLong("lockUntil",0)==-1);
        home.rotating=false;app.onActivityStopped(home);app.onActivityStarted(home);
        ok(prefs.getLong("lockUntil",0)==0);
        prefs.putLong("lockUntil",999L);app.onActivityStopped(home);app.onActivityStarted(home);
        ok(prefs.getLong("lockUntil",0)==999L);
        app.onActivityDestroyed(home);ok(Modes.home==null);
        System.out.println(checks+" simulated activity lifecycle checks passed");
    }
}

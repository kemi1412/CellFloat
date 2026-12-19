package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.Button;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/** Exercises Android's actual GPS subscription and overlay on an isolated emulator. */
public final class GpsCheck extends Instrumentation {
    private int checks;
    private Main app;
    private Overlay first;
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
        long until=SystemClock.elapsedRealtime()+80000;
        boolean[] result={false};
        do{
            main(()->result[0]=ready.getAsBoolean());
            if(result[0])break;
            SystemClock.sleep(250);
        }while(SystemClock.elapsedRealtime()<until);
        verify(result[0],what);
    }
    private void step(String label){
        Bundle b=new Bundle();b.putString("stream","\n"+label+"\n");sendStatus(0,b);
    }
    private boolean lockAlive(){
        return Overlay.active!=null&&Overlay.active.bar.lock!=null
            &&Overlay.active.bar.lock.isAttachedToWindow()&&Overlay.active.bar.lock.isShown();
    }
    private boolean hold;
    private Button find(View node,String caption){
        if(!node.isShown())return null;
        if(node instanceof Button&&caption.contentEquals(((Button)node).getText()))return (Button)node;
        if(node instanceof ViewGroup){
            ViewGroup parent=(ViewGroup)node;
            for(int i=0;i<parent.getChildCount();i++){
                Button child=find(parent.getChildAt(i),caption);
                if(child!=null)return child;
            }
        }
        return null;
    }
    private Button button(String text){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(root==app.getWindow().getDecorView())continue;
            Button b=find(root,text);if(b!=null)return b;
        }
        return null;
    }
    private void tapButton(String name){
        int[] point=new int[2];
        main(()->{
            Button b=button(name);
            verify(b!=null&&b.isEnabled()&&b.hasWindowFocus()&&b.getWidth()>0&&b.getHeight()>0,"button visible");
            b.getLocationOnScreen(point);point[0]+=b.getWidth()/2;point[1]+=b.getHeight()/2;
        });
        long time=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent tap=MotionEvent.obtain(time,SystemClock.uptimeMillis(),action,point[0],point[1],0);
            tap.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            try{sendPointerSync(tap);}finally{tap.recycle();}
            SystemClock.sleep(70);
        }
    }
    private void guide(boolean hasFix){
        await("updated field count",()->app.stateText.getText().toString().contains(hasFix?"3/11":"查看原因"));
        String[] position={null};
        main(()->{position[0]=first.bar.positionKey;verify(app.stateText.performClick(),"open reading guide");});
        await("reading guidance",()->button("连接保护板")!=null&&button("选择信息")!=null);
        main(()->{
            verify((button("打开定位设置")!=null)==!hasFix,"provider-specific action");
            verify(button("允许精准定位")==null,"already precise");
            verify(button("开启骑行定位")==null,"enabled in app");
            verify(ReadingHelp.selected(app)==2047,"selected fields unchanged");
        });
        await("remove floating windows",()->app.dialogInFront()&&!first.bar.windowsAttached()&&button("连接保护板").hasWindowFocus());
        step(hasFix?"GUIDE_PARTIAL":"GUIDE_EMPTY");
        if(hold)SystemClock.sleep(14000);
        main(()->{
            verify(!first.bar.windowsAttached()&&first==Overlay.active,"guide remains clear");
            verify(first.bar.effectiveMask==(hasFix?7<<8:0),"data still active");
        });
        tapButton(hasFix?"选择信息":"连接保护板");
        await("guide action",()->app.hasWindowFocus()&&app.currentPage==(hasFix?2:1));
        await("overlay restored",()->!app.dialogInFront()&&lockAlive());
        main(()->{
            verify(java.util.Objects.equals(position[0],first.bar.positionKey),"layout preserved");
            verify(Monitor.active==null&&Overlay.active==first,"no automatic scan or service restart");
            app.showTab(0);
        });
    }
    private void showFix(String label){
        step(label);
        await("GPS subscription",()->Overlay.active==first&&first.gpsReady&&"gps".equals(first.gps.provider));
        step(label+"_SUBSCRIBED");
        await("GPS-only window mask",()->lockAlive()&&first.bar.effectiveMask==(7<<8));
        main(()->{
            verify(first==Overlay.active&&app.homeSwitch.isChecked()&&Monitor.active==null,"same service, no BMS");
            verify(first.bar.order.length==3&&first.bar.positionKey!=null,"three visible GPS fields");
            verify(first.bar.readings[8]!=null&&Double.isFinite(Double.parseDouble(first.bar.readings[8])),"speed is numeric");
            for(int i=0;i<8;i++)verify(first.bar.readings[i]==null,"no battery values");
        });
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);hold=b!=null&&"yes".equals(b.getString("hold"));start();}
    @Override public void onStart(){
        Bundle result=new Bundle();int code=Activity.RESULT_CANCELED;
        Context c=getTargetContext();SharedPreferences p=c.getSharedPreferences("ui",0);
        boolean temporary=false;
        try{
            verify(Build.VERSION.SDK_INT>=29&&"cn.cellfloat.monitor.preview2".equals(c.getPackageName()),"preview2 only");
            verify(Build.HARDWARE.startsWith("ranchu")||Build.HARDWARE.startsWith("goldfish"),"emulator only");
            verify(!c.getSystemService(KeyguardManager.class).isKeyguardLocked(),"open the emulator first");
            verify("[]".equals(p.getString("deviceHistory","[]"))&&!p.contains("language")&&!p.contains("notice4")
                &&!p.getBoolean("float",false)&&p.getBoolean("gpsEnabled",true),"use a fresh emulator");
            verify(Settings.canDrawOverlays(c)&&c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED,"allow overlay and precise location on the emulator");
            verify(new TripSource(c).target()==null,"start with system location off");
            temporary=true;p.edit().putInt("language",1).putBoolean("notice4",true).commit();
            app=(Main)startActivitySync(new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            await("home",()->app.resumed&&app.hasWindowFocus());
            main(()->app.homeSwitch.performClick());
            await("lock without GPS",this::lockAlive);
            main(()->{
                first=Overlay.active;
                verify(first.bar.effectiveMask==0&&first.gps.provider==null&&Monitor.active==null,"starts offline");
                verify(first.gps.allowed(),"precise permission retained");
            });
            guide(false);
            showFix("GPS_ON");
            guide(true);
            main(()->app.confirmDevice("02:00:00:00:00:29","模拟设备",Protocol.ANT,"蚂蚁 ANT"));
            await("confirmation protected",()->app.dialogInFront()&&!first.bar.windowsAttached()&&!app.hasWindowFocus());
            waitForIdleSync();SystemClock.sleep(800);sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            await("confirmation closed with same readings",()->!app.dialogInFront()&&app.hasWindowFocus()&&lockAlive()&&first.bar.effectiveMask==(7<<8));
            step("RESTORED");
            if(hold)SystemClock.sleep(14000);
            step("GPS_OFF");
            await("no position after disabling GPS",()->lockAlive()&&first.gps.provider==null&&first.bar.effectiveMask==0);
            main(()->{
                verify(Overlay.active==first&&first.gps.fix==0,"lock stays, last sample invalidated");
                verify(Monitor.active==null&&app.homeSwitch.isChecked(),"switch stays on with no BMS");
            });
            showFix("GPS_AGAIN");
            main(()->{
                verify(app.resumed&&app.history.last()==null,"no device stored");
                app.homeSwitch.performClick();
            });
            await("stop overlay",()->Overlay.active==null&&!app.homeSwitch.isChecked());
            main(()->app.finish());
            result.putString("stream","\n"+checks+" Android GPS overlay checks passed\n");code=Activity.RESULT_OK;
        }catch(Throwable t){
            result.putString("stream",android.util.Log.getStackTraceString(t));
        }finally{
            if(temporary){
                main(()->Modes.stopFloat(c));
                p.edit().remove("notice4").remove("language").commit();
            }
            finish(code,result);
        }
    }
}

package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.*;
import android.view.*;
import android.widget.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;
import static org.junit.Assert.*;
import static cn.cellfloat.monitor.ScreenTest.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,qualifiers="zh-rCN-w360dp-h800dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AccessScreenTest {
    void verify(String tag,boolean dark) throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("ui",0).edit().clear()
            .putBoolean("notice4",true).putBoolean("dark",dark).commit();
        try(ActivityController<Main> c=Robolectric.buildActivity(Main.class).setup()){
            Main a=c.get();a.permissions();settle();
            AlertDialog dialog=ShadowAlertDialog.getLatestAlertDialog();View decor=dialog.getWindow().getDecorView();
            int rows=0;
            for(int i=0;i<a.grants.getChildCount();i++){
                View v=a.grants.getChildAt(i);
                if(v.isClickable()){assertTrue(v.getHeight()>=a.dp(48));rows++;}
            }
            assertEquals(10,rows);int count=a.grants.getChildCount();a.refreshGrants();settle();
            assertEquals(count,a.grants.getChildCount());capture(decor,tag+"-permissions");
            a.accessSheet.scroll.fullScroll(View.FOCUS_DOWN);capture(decor,tag+"-permissions-end");
            dialog.getButton(-1).performClick();settle();assertNull(a.grants);
        }
        try(ActivityController<Dashboard> c=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard a=c.get();ShadowPackageManager pm=Shadows.shadowOf(a.getPackageManager());
            ComponentName target=new ComponentName(NavLaunch.PKG,"mock.Maps");
            pm.addActivityIfNotPresent(target);IntentFilter f=new IntentFilter(Intent.ACTION_MAIN);
            f.addCategory(Intent.CATEGORY_LAUNCHER);pm.addIntentFilterForActivity(target,f);
            assertNotNull(a.getPackageManager().getLaunchIntentForPackage(NavLaunch.PKG));
            NavLab.open(a);settle();AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();View v=d.getWindow().getDecorView();
            android.graphics.Rect visible=new android.graphics.Rect();
            Button close=d.getButton(AlertDialog.BUTTON_NEGATIVE);
            assertTrue("close button is clipped",close.getGlobalVisibleRect(visible)&&visible.height()==close.getHeight());
            View tools=v.findViewWithTag("nav.diagnostics"),toggle=v.findViewWithTag("nav.toggle");
            assertEquals(View.GONE,tools.getVisibility());capture(v,tag+"-map");
            toggle.performClick();settle();assertTrue(tools.isShown());capture(v,tag+"-tools");
            toggle.performClick();settle();assertEquals(View.GONE,tools.getVisibility());assertNull(a.lab);d.dismiss();
        }
    }
    @Test public void zh()throws Exception{verify("zh",true);}
    @Test @Config(qualifiers="en-rUS-w320dp-h640dp-port-mdpi") public void largeText()throws Exception{
        RuntimeEnvironment.setFontScale(1.4f);verify("en",false);
    }
    @Test @Config(qualifiers="zh-rCN-w800dp-h360dp-land-mdpi") public void wide()throws Exception{verify("land",true);}
}

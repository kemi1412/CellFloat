package cn.cellfloat.monitor;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import java.io.*;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,qualifiers="zh-rCN-w360dp-h800dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenTest {
    static void settle(){
        androidx.compose.runtime.snapshots.Snapshot.Companion.sendApplyNotifications();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(440));
    }
    static void shot(Activity activity,String tag)throws Exception{
        capture(activity.getWindow().getDecorView(),tag);
    }
    static Bitmap render(View view){
        settle();
        Bitmap image=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(image));
        return image;
    }
    static void capture(View view,String tag)throws Exception{
        Bitmap image=render(view);
        File dir=new File(System.getProperty("cell.shots"));dir.mkdirs();
        try(FileOutputStream stream=new FileOutputStream(new File(dir,tag+".png"))){assertTrue(image.compress(Bitmap.CompressFormat.PNG,100,stream));}
        image.recycle();
    }
    void tabs(String tag,boolean classic,boolean dark)throws Exception{
        RuntimeEnvironment.getApplication().getSharedPreferences("ui",0).edit().clear().putBoolean("notice4",true).putBoolean("classicHome",classic).putBoolean("dark",dark).commit();
        try(ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup()){
            controller.windowFocusChanged(true);
            Main a=controller.get();assertEquals(!classic,a.modernHome);
            for(int i=0;i<5;i++){
                a.dock.items[i].performClick();shot(a,tag+i);
                assertEquals(i,a.currentPage);assertTrue(a.pages[i].isShown());assertTrue(a.dock.items[i].isSelected());
                assertTrue("dock covers scrolling content",a.scroll.getBottom()<=a.dock.getTop()||a.scroll.getLeft()>=a.dock.getRight());
                for(View item:a.dock.items){assertTrue(item.getWidth()>=a.dp(48));assertTrue(item.getHeight()>=a.dp(48));}
                if(i==0){
                    int before=a.pages[0].getHeight();
                    a.toggleDemo();settle();shot(a,tag+"-demo");assertTrue(a.demo);
                    assertTrue("demo readings must expand home",a.pages[0].getHeight()>before);
                    a.toggleDemo();assertFalse(a.demo);
                }
                a.scroll.fullScroll(View.FOCUS_DOWN);shot(a,tag+"-end-"+i);
            }
            controller.recreate();assertEquals(4,controller.get().currentPage);
        }
    }
    @Test public void regular()throws Exception{tabs("normal",false,true);}
    @Test public void classic()throws Exception{tabs("classic",true,false);}
    static void inspectDialog(String tag)throws Exception{
        android.app.AlertDialog dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(dialog.isShowing());capture(dialog.getWindow().getDecorView(),tag);dialog.dismiss();settle();
    }
    @Test public void editor()throws Exception{
        try(ActivityController<PanelEditor> controller=Robolectric.buildActivity(PanelEditor.class).setup()){
            PanelEditor a=controller.get();shot(a,"editor");assertFalse(a.draft.dirty());
            a.chooseTheme();inspectDialog("editor-theme");a.chooseDirection();inspectDialog("editor-direction");
            a.fields();inspectDialog("editor-fields");a.choosePreview();inspectDialog("editor-preview");
            a.cardSettings(-1);inspectDialog("editor-cards");
            a.setPreview(DashLayout.GPS_ONLY);shot(a,"editor-gps");
            a.setPreview(DashLayout.BMS_ONLY);shot(a,"editor-bms");
            a.setPreview(DashLayout.OFFLINE);shot(a,"editor-offline");
            String key=a.stage.scaleKey(8);a.draft.resize(key,110);a.layoutChanged();assertTrue(a.applyButton.isEnabled());
            a.defaultLayout();inspectDialog("editor-reset");
            a.onBackPressed();assertFalse(a.isFinishing());
            org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().cancel();
            assertTrue(a.draft.dirty());a.applyButton.performClick();assertFalse(a.draft.dirty());
        }
    }
    @Test public void ride()throws Exception{
        try(ActivityController<Dashboard> controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard a=controller.get();shot(a,"dashboard");assertTrue(a.stage.isShown());
            for(int i=0;i<4;i++){
                a.panels.begin(i);a.panels.settle(i,true,0);shot(a,"side-"+i);
                assertTrue(a.panels.back());settle();
            }
            NavLab.open(a);inspectDialog("nav-lab");
            controller.pause().stop();assertFalse(a.visible);
            controller.restart().start().resume().visible();shot(a,"dashboard-return");assertTrue(a.visible);
        }
    }
}

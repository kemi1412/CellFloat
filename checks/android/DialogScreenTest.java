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

import static cn.cellfloat.monitor.ScreenTest.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,qualifiers="zh-rCN-w360dp-h800dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DialogScreenTest {
    @Test public void dialogs()throws Exception{
        RuntimeEnvironment.getApplication().getSharedPreferences("ui",0).edit().clear().putBoolean("notice4",true).commit();
        try(ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup()){
            Main a=controller.get();a.permissions();inspectDialog("permissions");
            a.chooseGroup();inspectDialog("groups");a.selectMetrics();inspectDialog("fields");
            a.lockOptions();inspectDialog("floating-lock");a.lockDisplay();inspectDialog("lock-consent");
            assertFalse(a.prefs.getBoolean("keyguard",false));
            a.terms();inspectDialog("terms");
            a.showTab(1);shot(a,"jk");Bitmap jk=render(a.pages[1]);
            a.select(3);settle();assertEquals(3,a.prefs.getInt("mode",-1));shot(a,"jbd");
            Bitmap jbd=render(a.pages[1]);
            // Both protocol rows must change their selected background, not only the hint.
            int switched=0;
            for(int y=118;y<220;y++)for(int x=16;x<96;x++){
                if(jk.getPixel(x,y)!=jbd.getPixel(x,y))switched++;
            }
            assertTrue("Selected protocol must change highlight",switched>3000);
            jk.recycle();jbd.recycle();
            a.deviceControls(3,false,"Demo 01");shot(a,"device-recent");
            a.deviceControls(3,true,"Demo 01");shot(a,"device-monitoring-controls");
            a.updateControls();
            a.showTab(2);a.chooseGroup();inspectDialog("group-switch");
            OverlayPreview.choose(a.prefs,a.groupPrefix(),OverlayPreview.CYCLE);a.syncFormats();shot(a,"overlay-cycle");
            assertEquals(OverlayPreview.CYCLE,OverlayPreview.mode(a.prefs,a.groupPrefix()));
            a.createGroup();inspectDialog("group-add");assertEquals(1,a.groupCount());
            a.showTab(3);a.themes[2].performClick();settle();assertTrue(a.themes[2].isSelected());shot(a,"theme");
        }
    }
}

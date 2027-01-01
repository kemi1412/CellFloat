package cn.cellfloat.monitor;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static cn.cellfloat.monitor.ScreenTest.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,qualifiers="zh-rCN-w392dp-h850dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class OrbitScreenTest {
    @Test public void windowLifecycle()throws Exception{
        android.app.Application app=RuntimeEnvironment.getApplication();
        org.robolectric.shadows.ShadowSettings.setCanDrawOverlays(true);
        android.content.SharedPreferences prefs=app.getSharedPreferences("ui",0);
        prefs.edit().clear().putBoolean("float",true).putInt("group.0.orbitCount",4).putInt("group.0.mask",2047).apply();
        FloatBar bar=new FloatBar(app);String[] values=new String[11];java.util.Arrays.fill(values,"12");
        java.lang.reflect.Field field=FloatBar.class.getDeclaredField("dots");field.setAccessible(true);
        android.view.View[] dots=(android.view.View[])field.get(bar);
        try{
            bar.render(values,true);settle();assertFalse(bar.failed);assertTrue(bar.windowsAttached());assertNotNull(dots[0]);
            for(android.view.View dot:dots)if(dot!=null){
                android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)dot.getLayoutParams();
                assertTrue((lp.flags&android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)!=0);
                assertTrue(lp.alpha<1);assertFalse(dot.isClickable());
            }
            assertEquals(11,bar.order.length);
            for(int mode:new int[]{OverlayPreview.RAIL,OverlayPreview.CYCLE,OverlayPreview.TILES}){
                OverlayPreview.choose(prefs,"group.0.",mode);bar.render(values,true);settle();assertFalse(bar.failed);
                assertEquals(mode==OverlayPreview.TILES,dots[0]!=null);
            }
            bar.render(new String[11],true);for(android.view.View dot:dots)assertNull(dot);
        }finally{bar.hide();org.robolectric.shadows.ShadowSettings.setCanDrawOverlays(false);}
        assertFalse(bar.windowsAttached());
    }
    @Test public void scene()throws Exception{
        RuntimeEnvironment.getApplication().getSharedPreferences("ui",0).edit().clear().putBoolean("notice4",true).putInt("skin",1).putInt("outline",1).commit();
        try(ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup()){
            Main a=controller.get();a.showTab(2);settle();String k=a.groupPrefix();
            for(int i=0;i<8;i++){
                a.templates[i].performClick();settle();assertTrue(a.templates[i].isSelected());
                capture(a.overlaySample,"orbit-"+i);
            }
            a.templates[0].performClick();a.prefs.edit().putBoolean(k+"orbitNight",false).apply();a.preview();shot(a,"orbit-light");
            a.prefs.edit().putBoolean(k+"orbitNight",true).putInt(k+"orbitCount",4).apply();a.preview();shot(a,"orbit-night");
            a.orbitButton.performClick();settle();OrbitEditor e=a.orbitEditor;assertNotNull(e);
            capture(e.dialog.getWindow().getDecorView(),"orbit-settings");e.choose(0);inspectDialog("orbit-gallery");
            e.dialog.dismiss();settle();assertNull(a.orbitEditor);
            a.prefs.edit().putInt(k+"mask",(1<<8)|7).apply();a.preview();capture(a.overlaySample,"orbit-four");
            a.prefs.edit().putInt(k+"mask",0).apply();a.preview();capture(a.overlaySample,"orbit-empty");
            OverlayPreview.choose(a.prefs,k,OverlayPreview.CYCLE);a.syncFormats();settle();assertFalse(a.orbitButton.isShown());
        }
    }
}

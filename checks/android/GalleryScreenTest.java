package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import static cn.cellfloat.monitor.ScreenTest.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=36,qualifiers="zh-rCN-w392dp-h850dp-port-xhdpi")
public class GalleryScreenTest {
    @Test public void chooseAll()throws Exception{exercise("gallery");}
    @Test @Config(qualifiers="en-rUS-w320dp-h640dp-port-mdpi") public void small()throws Exception{
        RuntimeEnvironment.setFontScale(1.4f);exercise("compact");
    }
    @Test @Config(qualifiers="zh-rCN-w800dp-h360dp-land-mdpi") public void wide()throws Exception{exercise("land");}
    void exercise(String tag)throws Exception{
        RuntimeEnvironment.getApplication().getSharedPreferences("ui",0).edit().clear().putBoolean("notice4",true).commit();
        try(ActivityController<Main> ctrl=Robolectric.buildActivity(Main.class).setup()){
            Main a=ctrl.get();a.showTab(3);settle();DashGallery g=a.gallery;
            SharedPreferences p=Weather.prefs(a);int original=Dashboard.sharedTheme(p);
            g.tabs[1].performClick();settle();assertEquals(original,Dashboard.sharedTheme(p));
            p.edit().putInt("cockpit",1).apply();a.refreshThemes();assertEquals(1,Cabin.mode(p));
            for(int family=1;family>=0;family--){
                g.tabs[family].performClick();settle();int i=0;
                for(LinearLayout tile:family==1?a.scenes:a.themes){
                    assertTrue(tile.isShown());assertTrue(tile.getHeight()>=a.dp(48));
                    tile.performClick();settle();assertTrue(tile.isSelected());assertEquals(0,Cabin.mode(p));
                    assertEquals(family==1?SkyLayout.ID:i,Dashboard.sharedTheme(p));
                    if(family==1){assertEquals(i,SkyFace.scene(p));assertNotNull(g.hero.art);}
                    assertEquals(g.name(family*8+i),g.active.getText().toString());
                    int count=0;for(DashGallery.Tile f:g.faces)if(f.isSelected())count++;assertEquals(1,count);
                    if(i==(family==1?5:2)){
                        shot(a,tag+"-hero-"+family);capture(g.grids[family],tag+"-grid-"+family);
                    }
                    i++;
                }
            }
            a.previewAxis=Dashboard.LAND;a.refreshThemes();assertTrue(a.editWide());
            a.previewAxis=Dashboard.TALL;a.refreshThemes();assertFalse(a.editWide());
            a.scenes[4].performClick();settle();ctrl.recreate();settle();assertTrue(ctrl.get().scenes[4].isSelected());
        }
    }
}

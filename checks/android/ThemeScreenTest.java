package cn.cellfloat.monitor;

import android.graphics.*;
import android.content.SharedPreferences;
import android.view.*;
import android.widget.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import java.io.*;
import static cn.cellfloat.monitor.ScreenTest.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,qualifiers="zh-rCN-w392dp-h850dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ThemeScreenTest {
    static void save(Bitmap b,String name)throws Exception{
        File dir=new File(System.getProperty("cell.shots"));dir.mkdirs();
        try(FileOutputStream stream=new FileOutputStream(new File(dir,name+".png"))){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,stream));}
        b.recycle();
    }
    static LinearLayout gallery(Main a){
        LinearLayout root=a.box(false);root.setBackgroundColor(Main.WHITE);root.setPadding(a.dp(12),a.dp(10),a.dp(12),a.dp(10));
        a.palette(root,-1);
        root.measure(View.MeasureSpec.makeMeasureSpec(a.dp(a.getResources().getConfiguration().screenWidthDp-56),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        root.layout(0,0,root.getMeasuredWidth(),root.getMeasuredHeight());return root;
    }
    @Test @Config(qualifiers="en-rUS-w320dp-h640dp-port-mdpi") public void narrow()throws Exception{
        RuntimeEnvironment.setFontScale(1.4f);
        RuntimeEnvironment.getApplication().getSharedPreferences("ui",0).edit().clear().putBoolean("notice4",true).commit();
        try(ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup()){
            Main a=controller.get();assertEquals(3,TileShape.columns(a));LinearLayout root=gallery(a);
            capture(root,"orb-small");
            ((LinearLayout)((LinearLayout)root.getChildAt(1)).getChildAt(4)).getChildAt(1).performClick();
            assertEquals(13,FloatSkin.theme(a.prefs,8));
            ((LinearLayout)root.getChildAt(8)).getChildAt(0).performClick();assertEquals(15,TileShape.get(a.prefs,8));
        }
    }
    @Test public void themes()throws Exception{
        SharedPreferences p=RuntimeEnvironment.getApplication().getSharedPreferences("ui",0);
        p.edit().clear().putBoolean("notice4",true).commit();
        try(ActivityController<Main> controller=Robolectric.buildActivity(Main.class).setup()){
            Main a=controller.get();a.showTab(2);settle();
            assertEquals(14,FloatSkin.COUNT);assertEquals(16,TileShape.paths.length);
            assertEquals(1,TileShape.get(p,-1));assertEquals(1,TileShape.get(p,8));
            LinearLayout root=gallery(a);capture(root,"orb-palette");
            LinearLayout rows=(LinearLayout)root.getChildAt(1);
            for(int index=0;index<14;index++){
                View item=((LinearLayout)rows.getChildAt(index/4)).getChildAt(index%4);item.performClick();
                assertEquals(index,FloatSkin.theme(p,8));assertEquals(1,TileShape.get(p,8));assertTrue(item.isSelected());
            }
            p.edit().putInt("outline",3).putInt("outline8",5).putInt("fg8",0xffeffefe).apply();
            assertEquals(3,TileShape.get(p,2));assertEquals(5,TileShape.get(p,8));
            TileShape.allRound(p);assertEquals(1,TileShape.get(p,8));assertEquals(0xffeffefe,p.getInt("fg8",0));
            p.edit().remove("fg8").apply();
            Paint pen=new Paint(3);Bitmap atlas=Bitmap.createBitmap(1120,1280,Bitmap.Config.ARGB_8888);Canvas sheet=new Canvas(atlas);sheet.drawColor(0xff0a1627);
            Paint name=new Paint(3);name.setTextAlign(Paint.Align.CENTER);name.setColor(0xffe1f0ff);name.setTextSize(29);
            for(int theme=0;theme<14;theme++){
                p.edit().putInt("skin",theme).apply();
                for(int shape=0;shape<16;shape++){
                    p.edit().putInt("outline",shape).apply();
                    for(int mode=0;mode<2;mode++){
                        Bitmap frame=Bitmap.createBitmap(220,220,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(frame);c.scale(2.2f,2.2f);
                        if(mode==0)FloatSkin.tile(c,pen,p,8,8,"36.8",a.overlaySample,1,-1);
                        else OrbitArt.metric(a.overlaySample,c,pen,p,8,"36.8",true);
                        assertTrue(Color.alpha(frame.getPixel(110,110))>0);
                        if(shape<=1){assertEquals(0,Color.alpha(frame.getPixel(20,20)));assertEquals(0,Color.alpha(frame.getPixel(198,198)));}
                        if(mode==0&&shape==1){
                            int x=140+280*(theme%4)+(theme>=12?280:0),y=138+320*(theme/4);
                            sheet.drawBitmap(frame,x-110,y-110,null);sheet.drawText(FloatSkin.name(theme),x,y+152,name);
                        }
                        frame.recycle();
                    }
                }
            }
            save(atlas,"orb-themes");
            Bitmap shapes=Bitmap.createBitmap(1120,1280,Bitmap.Config.ARGB_8888);Canvas shapesCanvas=new Canvas(shapes);shapesCanvas.drawColor(0xff0a1627);
            p.edit().putInt("skin",4).apply();
            for(int i=0;i<16;i++){
                int x=140+280*(i%4),y=138+320*(i/4);p.edit().putInt("outline",i).apply();
                shapesCanvas.save();shapesCanvas.translate(x-110,y-110);shapesCanvas.scale(2.2f,2.2f);
                FloatSkin.tile(shapesCanvas,pen,p,8,8,"36.8",a.overlaySample,1,-1);shapesCanvas.restore();shapesCanvas.drawText(TileShape.labels()[i],x,y+152,name);
            }
            save(shapes,"orb-shapes");TileShape.allRound(p);a.preview();capture(a.overlaySample,"orb-lunar");
        }
    }
}

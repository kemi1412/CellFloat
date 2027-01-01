package cn.cellfloat.monitor;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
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
public class DockScreenTest {
    private long down;
    private Main main;
    private Dock dock;
    private int number;
    private void start(ActivityController<Main> controller){
        RuntimeEnvironment.getApplication().getSharedPreferences("ui",0).edit().putBoolean("notice4",true).commit();
        controller.setup().windowFocusChanged(true);main=controller.get();dock=main.dock;ScreenTest.settle();
    }
    private void send(int action,float page,float offset){
        long at=SystemClock.uptimeMillis();if(action==MotionEvent.ACTION_DOWN)down=at;
        float inset=dock.getPaddingLeft();
        float xy=inset+((dock.rail?dock.getHeight():dock.getWidth())-2*inset)*(page+.5f)/5;
        float x=dock.rail?dock.getWidth()/2f+offset:xy,y=dock.rail?xy:dock.getHeight()/2f+offset;
        MotionEvent e=MotionEvent.obtain(down,at,action,x,y,0);
        try{assertTrue(dock.dispatchTouchEvent(e));}finally{e.recycle();}
    }
    private void check(int target){
        ScreenTest.settle();assertEquals(target,main.currentPage);assertEquals(target,dock.selected,.01f);
        for(int i=0;i<5;i++){
            assertEquals(i==target,dock.items[i].isSelected());assertEquals(i==target,main.pages[i].isShown());
            assertEquals(1f,dock.items[i].getChildAt(0).getScaleX(),.01f);
        }
    }
    private void sequence(){
        send(0,0,0);send(2,2.25f,0);assertEquals(0,main.currentPage);
        assertEquals(2.25f,dock.selected,.02f);send(1,4,0);check(4);
        send(0,4,0);send(2,1,0);send(2,3,0);send(1,3,0);check(3);
        send(0,2,0);send(1,2,0);check(2);
        send(0,2,0);send(2,0,0);send(3,0,0);check(2);
        send(0,2,0);send(2,2,120);send(1,1,0);check(2);
        send(0,2,0);send(2,5,0);send(1,5,0);check(4);
        send(0,4,0);send(2,-2,0);send(1,-2,0);check(0);
        send(0,0,0);send(2,3,0);dock.resetTouch();send(1,3,0);check(0);
        send(0,4,0);send(1,4,0);send(0,2,0);send(1,2,0);check(2);
        send(0,2,0);send(2,3.6f,0);send(2,2.2f,0);send(1,2.2f,0);check(2);
        send(0,2,0);send(2,4,0);
        MotionEvent.PointerProperties[] pp=new MotionEvent.PointerProperties[2];
        MotionEvent.PointerCoords[] xy=new MotionEvent.PointerCoords[2];
        for(int i=0;i<2;i++){
            pp[i]=new MotionEvent.PointerProperties();pp[i].id=i;
            xy[i]=new MotionEvent.PointerCoords();xy[i].x=24+i*22;xy[i].y=24;
        }
        MotionEvent multi=MotionEvent.obtain(down,SystemClock.uptimeMillis(),MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),2,pp,xy,0,0,1,1,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
        try{dock.dispatchTouchEvent(multi);}finally{multi.recycle();}
        send(1,4,0);check(2);
        dock.items[1].performClick();check(1);
    }
    @Test public void across(){try(ActivityController<Main> c=Robolectric.buildActivity(Main.class)){start(c);assertFalse(dock.rail);sequence();}}
    @Test @Config(qualifiers="zh-rCN-w800dp-h360dp-land-mdpi") public void rail(){try(ActivityController<Main> c=Robolectric.buildActivity(Main.class)){start(c);assertTrue(dock.rail);sequence();}}
    private void frame()throws Exception{
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(33));
        Bitmap bitmap=Bitmap.createBitmap(dock.getWidth(),dock.getHeight(),Bitmap.Config.ARGB_8888);
        dock.draw(new Canvas(bitmap));
        File dir=new File(System.getProperty("cell.shots"),"dock");dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,String.format(java.util.Locale.ROOT,"%03d.png",number++)))){
            bitmap.compress(Bitmap.CompressFormat.PNG,100,out);
        }finally{bitmap.recycle();}
    }
    @Test public void preview()throws Exception{
        try(ActivityController<Main> c=Robolectric.buildActivity(Main.class)){
            start(c);main.showTab(4);check(4);
            for(int i=0;i<8;i++)frame();
            send(0,4,0);for(int i=0;i<6;i++)frame();
            float start=4;
            for(float to:new float[]{0,4,1,3,0,3.8f}){
                for(int i=1;i<=14;i++){
                    float k=i/14f;send(2,start+(to-start)*k*k*(3-2*k),0);frame();
                }
                start=to;
            }
            send(1,start,0);for(int i=0;i<12;i++)frame();check(4);
        }
    }
}

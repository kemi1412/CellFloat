package cn.cellfloat.monitor;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.FrameLayout;
import static cn.cellfloat.monitor.Lang.t;

/** A separate task lets the real live dashboard slide away without exposing Main. */
public final class SlideDashboard extends Dashboard {
    private boolean returning,enter=true;
    private View handle;
    private float start,peak;
    private boolean dragging;
    private final Runnable recover=()->{
        if(returning&&!isFinishing()&&visible){
            returning=false;startingMode=-1;
            restore();
            say(t("无法恢复侧边入口，请检查悬浮窗权限","Check overlay permission"));
        }
    };
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(panels==null)return;
        overridePendingTransition(0,0);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        panels.setBackgroundColor(0xff07111d);
        handle=new View(this){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas c){
                float w=getWidth(),h=getHeight();
                p.setColor(0xb00b1729);
                c.drawRoundRect(w*.4f,h*.09f,w*1.4f,h*.91f,w*.29f,w*.29f,p);
                p.setColor(Color.WHITE);
                for(float x:new float[]{.6f,.77f})c.drawRoundRect(w*x,h*.28f,w*(x+.085f),h*.72f,dp(2),dp(2),p);
            }
        };
        handle.setTranslationZ(dp(12));
        handle.setContentDescription(t("向左滑回地图","Swipe left to return"));
        handle.setOnTouchListener(this::pull);
        if(Build.VERSION.SDK_INT>=29)handle.setSystemGestureExclusionRects(
            java.util.Collections.singletonList(new Rect(0,0,dp(36),dp(88))));
        panels.addView(handle,new FrameLayout.LayoutParams(dp(36),dp(88),Gravity.RIGHT|Gravity.TOP));
        panels.returnGrip=handle;
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);setIntent(intent);enter=true;
    }
    @Override protected void onResume(){
        super.onResume();
        if(panels==null||isFinishing())return;
        if(enter){
            enter=false;
            panels.animate().cancel();
            panels.setTranslationX(-getResources().getDisplayMetrics().widthPixels);
            panels.post(()->{if(visible&&!isFinishing())restore();});
        }else if(!returning)restore();
    }
    private void restore(){
        panels.animate().cancel();
        panels.animate().translationX(0).setInterpolator(Motion.ease).setDuration(240).start();
    }
    private boolean pull(View v,MotionEvent e){
        if(returning)return true;
        float delta=start-e.getRawX();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                panels.animate().cancel();start=e.getRawX()+Math.max(0,-panels.getTranslationX());
                peak=0;dragging=false;
                v.getParent().requestDisallowInterceptTouchEvent(true);break;
            case MotionEvent.ACTION_MOVE:
                if(delta>dp(4))dragging=true;
                peak=Math.max(peak,delta);
                if(dragging)panels.setTranslationX(-Math.min(panels.getWidth(),Math.max(0,delta)));
                break;
            case MotionEvent.ACTION_UP:
                if(delta>dp(18)&&peak-delta<dp(20))closeDashboard();
                else{
                    restore();
                    if(!dragging)say(t("抓住双线向左滑回地图","Swipe left from the double bar"));
                }
                break;
            case MotionEvent.ACTION_CANCEL:restore();break;
        }
        return true;
    }
    @Override public void onBackPressed(){
        if(lab!=null){super.onBackPressed();return;}
        if(panels==null||!panels.back())closeDashboard();
    }
    private void closeDashboard(){
        if(returning||startingMode>=0||!visible)return;
        if(!Settings.canDrawOverlays(this)){
            say(t("悬浮窗权限已关闭，请重新选择地图","Allow overlays and select a map again"));
            finish();return;
        }
        returning=true;pendingMap=null;
        switchToOverlay(0);
        ui.postDelayed(recover,3500);
    }
    @Override void overlayReady(){
        if(!returning){super.overlayReady();return;}
        startingMode=-1;ui.removeCallbacks(recover);
        try{
            Overlay.active.bar.attachSideTab();
            getSharedPreferences("ui",0).edit().putBoolean("float",true).apply();
        }catch(RuntimeException denied){
            Modes.stopFloat(this);recover.run();return;
        }
        panels.animate().cancel();
        panels.animate().translationX(-panels.getWidth()).setInterpolator(Motion.ease)
            .setDuration(210).withEndAction(()->{
                returning=false;enter=true;
                if(!moveTaskToBack(true))finish();
                overridePendingTransition(0,0);
            }).start();
    }
    @Override protected void onDestroy(){
        ui.removeCallbacks(recover);super.onDestroy();
    }
}

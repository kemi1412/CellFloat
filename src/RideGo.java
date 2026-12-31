package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.graphics.*;
import android.view.*;
import static cn.cellfloat.monitor.Lang.t;

/** Drag in screen coordinates, store positions relative to the usable dashboard. */
final class RideGo extends View {
    final Dashboard host;
    final RideBook book;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF bounds=new RectF();
    float x0,y0,dx,dy;
    String axis;
    boolean dragging,held,mini;
    private final Runnable fold=()->collapse(true);
    void collapse(boolean small){
        mini=small;
        float scale=small?.57f:1;
        animate().cancel();
        animate().scaleX(scale).scaleY(scale).alpha(small&&!book.ride.manual?.78f:1)
            .setDuration(210).setInterpolator(Motion.ease).start();
        invalidate();
    }
    void schedule(){
        removeCallbacks(fold);
        if(!mini&&book.prefs.getBoolean("go.hide",true))postDelayed(fold,5500);
    }
    protected void onAttachedToWindow(){super.onAttachedToWindow();schedule();}
    protected void onDetachedFromWindow(){removeCallbacks(fold);animate().cancel();super.onDetachedFromWindow();}
    void autoHide(boolean enabled){
        book.prefs.edit().putBoolean("go.hide",enabled).apply();collapse(false);schedule();
    }
    RideGo(Dashboard a){
        super(a);host=a;book=RideBook.get(a);
        p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);
        setOnClickListener(v->{if(mini)collapse(false);else toggle();schedule();});
        setOnLongClickListener(v->{held=true;options();return true;});
    }
    void arrange(int w,int h,Rect safe){
        int m=host.dp(12);
        bounds.set(safe.left+m,safe.top+m,w-safe.right-getWidth()-m,h-safe.bottom-getHeight()-m);
        boolean cabin=Cabin.mode(host.p)!=0;
        axis=(cabin?"cabin.":"")+(w>h?"go.wide.":"go.tall.");
        float left=cabin&&w>h?1:0,top=cabin&&w>h?0:1;
        if(!dragging){
            setPivotX(getWidth()*book.prefs.getFloat(axis+"x",left));
            setPivotY(getHeight()*book.prefs.getFloat(axis+"y",top));
            setX(bounds.left+bounds.width()*book.prefs.getFloat(axis+"x",left));
            setY(bounds.top+bounds.height()*book.prefs.getFloat(axis+"y",top));
        }
    }
    void options(){
        new AlertDialog.Builder(host).setTitle(t("GO 分段记录","GO recording"))
            .setItems(new String[]{t("恢复左下角","Reset position"),book.automatic()?t("切换为手动记录","Manual recording"):t("恢复自动记录","Automatic recording"),t("全屏特效","Screen effects"),book.prefs.getBoolean("go.hide",true)?t("始终展开 GO","Keep GO expanded"):t("自动收起 GO","Auto-hide GO")},(d,i)->{
                if(i==3){autoHide(!book.prefs.getBoolean("go.hide",true));return;}
                if(i==2){DashEffects.options(host);return;}
                if(i==0){book.prefs.edit().remove(axis+"x").remove(axis+"y").apply();requestLayout();}
                else{
                    if(book.ride.manual){host.say(t("请先结束本段","Finish this segment first"));return;}
                    book.finish();book.prefs.edit().putBoolean("automatic",!book.automatic()).apply();
                    host.say(book.automatic()?t("已恢复自动记录","Automatic recording"):t("已切换手动记录","Manual recording"));
                }
            }).show();
    }
    void toggle(){
        if(book.ride.manual){
            boolean saved=book.canSave();double km=book.ride.km;
            book.finish();
            host.say(saved?t("行程已保存  ","Saved  ")+RideReport.f("%.2f km",km):t("已结束，未检测到有效移动","Stopped without movement"));
        }else{
            if(host.gps.target()==null){
                host.say(t("请开启 GPS、应用定位和精准位置权限","Enable GPS and precise location"));
                if(host.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                    host.requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION},6951);
                return;
            }
            host.gps.sync();book.start();
            host.say(t("手动记录中 · 再点结束，长按恢复自动模式","Recording · tap to end, hold for auto mode"));
        }
        host.stage.invalidate();invalidate();
    }
    public boolean onTouchEvent(MotionEvent e){
        float x=e.getRawX(),y=e.getRawY();
        switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:
            removeCallbacks(fold);
            dragging=held=false;x0=x;y0=y;dx=x-getX();dy=y-getY();
            getParent().requestDisallowInterceptTouchEvent(true);
            break;
        case MotionEvent.ACTION_MOVE:
            if(!mini&&!held&&Math.hypot(x-x0,y-y0)>ViewConfiguration.get(host).getScaledTouchSlop()){
                dragging=true;cancelLongPress();setPressed(false);
            }
            if(dragging){
                setX(Math.max(bounds.left,Math.min(bounds.right,x-dx)));
                setY(Math.max(bounds.top,Math.min(bounds.bottom,y-dy)));return true;
            }
            break;
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
            schedule();
            if(dragging){
                dragging=false;
                if(e.getActionMasked()==MotionEvent.ACTION_UP)book.prefs.edit()
                    .putFloat(axis+"x",(getX()-bounds.left)/Math.max(1,bounds.width()))
                    .putFloat(axis+"y",(getY()-bounds.top)/Math.max(1,bounds.height())).apply();
                requestLayout();
                return true;
            }
        }
        return super.onTouchEvent(e);
    }
    protected void onDraw(Canvas c){
        boolean active=book.ride.manual;float r=getWidth()/2f;
        int accent=host.accent();
        int fg=FloatSkin.light(accent)?0xff072333:Color.WHITE;
        p.setStyle(Paint.Style.FILL);p.setColor(0x40041223);c.drawCircle(r,r*1.04f,.95f*r,p);
        p.setColor(accent);c.drawCircle(r,r,.91f*r,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(r*.035f);p.setColor(0x88ffffff);
        c.drawCircle(r,r,.89f*r,p);p.setStyle(Paint.Style.FILL);
        setContentDescription(mini?t("展开 GO","Expand GO"):active?t("结束记录","Stop recording"):t("开始记录","Start recording"));
        p.setColor(fg);
        if(active){
            float y=mini?r:r*.67f,half=mini?.38f*r:.24f*r;
            c.drawRoundRect(r-half,y-half,r+half,y+half,r*.10f,r*.10f,p);
            p.setColor(0xffff344e);
            c.drawCircle(r*1.6f,r*.4f,r*.16f,p);
            if(!mini){
                p.setColor(fg);p.setTextSize(.41f*r);
                String distance=RideReport.f("%.2f",book.ride.km);
                p.setTextSize(p.getTextSize()*Math.min(1,1.45f*r/p.measureText(distance)));
                c.drawText(distance,r,1.46f*r,p);
            }
        }else{
            p.setTextSize(.94f*r);p.setTextSkewX(-.12f);
            c.drawText("GO",r*.96f,r-(p.ascent()+p.descent())*.5f,p);
            p.setTextSkewX(0);
        }
        postInvalidateDelayed(750);
    }
}

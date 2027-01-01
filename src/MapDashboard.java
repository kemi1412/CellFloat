package cn.cellfloat.monitor;

import android.animation.ValueAnimator;
import android.content.*;
import android.graphics.*;
import android.hardware.input.InputManager;
import android.os.Build;
import android.view.*;
import android.widget.FrameLayout;
import static cn.cellfloat.monitor.Lang.t;

/** The body accepts input when expanded. Handles remain active in pass-through mode. */
final class MapDashboard extends FrameLayout {
    private final SharedPreferences prefs;
    private final WindowManager wm;
    private final WindowManager.LayoutParams window;
    private final Dashboard.Surface stage;
    private final NowPlaying music;
    private final MapPlayer player;
    private final Handle grip,corner;
    private final Rect area=new Rect();
    private final float unit;
    private final int designWidth;
    private MapFrame frame;
    private Handle dragging;
    private float fold;
    private boolean queued,closed;
    private ValueAnimator animation;
    private final Runnable recover=()->animateTo(0);
    private final Runnable commit=()->{queued=false;place();};
    private String key;
    MapDashboard(Context c,FloatBar bar){
        super(c);
        prefs=c.getSharedPreferences("ui",0);wm=c.getSystemService(WindowManager.class);
        unit=getResources().getDisplayMetrics().density;
        window=bar.params(1);
        pass=prefs.getBoolean("mapStartPass",false);
        float cap=Build.VERSION.SDK_INT>=31?c.getSystemService(InputManager.class).getMaximumObscuringOpacityForTouch():.8f;
        window.alpha=MapLayout.opacity(prefs.getInt("mapOpacity",70),cap);

        designWidth=dp(800);
        int designHeight=Math.round(designWidth/MapFrame.ASPECT);
        stage=new Dashboard.Surface(c,null);
        music=stage.mapMusic=new NowPlaying(stage);
        music.interactiveMap=true;
        stage.setOnTouchListener(new OnTouchListener(){
            float x,y;
            boolean tap;
            public boolean onTouch(View v,MotionEvent e){
                int a=e.getActionMasked();
                if(a==MotionEvent.ACTION_DOWN){
                    tap=true;x=e.getX();y=e.getY();
                }
                if(e.getPointerCount()!=1||Math.hypot(e.getX()-x,e.getY()-y)*v.getScaleX()>ViewConfiguration.get(c).getScaledTouchSlop())tap=false;
                if(a==MotionEvent.ACTION_UP&&tap){
                    if(stage.mapFocus>=0)focus(-1);
                    else for(int i=0;i<11;i++){
                        RectF r=stage.boxes[i];
                        if(r==null||!r.contains(x-stage.left,y-stage.top))continue;
                        if(i==9){stage.average=!stage.average;stage.invalidate();}
                        else focus(i);
                        break;
                    }
                }
                return true;
            }
        });
        for(View child:new View[]{new RideFX(stage),stage,music}){
            child.setPivotX(0);child.setPivotY(0);
            addView(child,new LayoutParams(designWidth,designHeight,Gravity.TOP|Gravity.LEFT));
        }
        addView(player=new MapPlayer(c,stage.accent()),-1,-1);
        setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),Math.min(dp(14),v.getHeight()*.09f));}
        });
        setClipToOutline(true);
        grip=new Handle(c,bar,false);corner=new Handle(c,bar,true);
    }
    boolean unavailable(){return closed;}
    private boolean touching,pass;
    private long lastTouch=-1000;
    private int savedWidth,ratio;
    private final Runnable shrink=this::shrink;
    private void focus(int id){
        stage.mapFocus=id;
        music.setVisibility(id<0?VISIBLE:INVISIBLE);
        stage.invalidate();
    }
    private void inside(){
        lastTouch=android.os.SystemClock.uptimeMillis();
        removeCallbacks(shrink);removeCallbacks(recover);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){touching=true;inside();}
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)touching=false;
        return super.dispatchTouchEvent(event);
    }
    int dp(int n){return Math.round(n*unit);}
    void update(Rect safe,int tabWidth,String[] fields){
        if(closed)return;
        int left=safe.left+tabWidth+dp(3);
        if(safe.right-left<dp(80)||safe.height()<dp(64))return;
        boolean wide=safe.width()>safe.height();
        stage.mapFields=fields;
        key=wide?"mapFull.land.":"mapFull.tall.";
        int size=prefs.getInt(key+"w",-1),small=prefs.getInt(key+"fold",48);
        if(frame==null||savedWidth!=size||(dragging==null&&ratio!=small)||area.left!=left||area.top!=safe.top||area.right!=safe.right||area.bottom!=safe.bottom||frame.wide!=wide){
            area.set(left,safe.top,safe.right,safe.bottom);
            savedWidth=size;ratio=small;
            frame=new MapFrame(area.width(),area.height(),wide,unit,prefs.getInt(key+"w",-1),
                prefs.getInt(key+"x",-1),prefs.getInt(key+"y",-1));
            place();
        }
        stage.invalidate();music.invalidate();
    }
    private void place(){
        if(closed||frame==null)return;
        int w=frame.displayed(fold,ratio,unit);
        if(pass||fold>0)window.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else window.flags&=~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        int h=Math.round(w/MapFrame.ASPECT);
        window.x=area.left+frame.x;window.y=area.top+frame.y;window.width=w;window.height=h;
        float scale=w/(float)designWidth;
        for(int i=0;i<3;i++){
            View v=getChildAt(i);
            v.setScaleX(scale);v.setScaleY(scale);v.setAlpha(1-.78f*fold);
        }
        try{
            if(getParent()==null){
                wm.addView(this,window);
                stage.loadMapArt(false);stage.loadMapArt(true);
            }else wm.updateViewLayout(this,window);
            grip.place(window.x+(w-grip.lp.width)/2,window.y);
            corner.place(window.x+w-corner.lp.width,window.y+h-corner.lp.height);
        }catch(RuntimeException e){
            detach();
            android.widget.Toast.makeText(getContext(),t("完整仪表浮窗不可用，请尝试紧凑卡片","Dashboard unavailable. Try compact cards."),0).show();
        }
    }
    private void animateTo(float target){
        if(animation!=null)animation.cancel();
        if(closed||target==fold)return;
        animation=ValueAnimator.ofFloat(fold,target);
        animation.setDuration(target>0?150:240);
        animation.setInterpolator(Motion.ease);
        animation.addUpdateListener(a->{fold=(float)a.getAnimatedValue();place();});
        animation.start();
    }
    void mapPressed(){
        // The side tab can also report presses on our own three windows, in either order.
        removeCallbacks(shrink);
        if(!closed&&!touching&&dragging==null&&android.os.SystemClock.uptimeMillis()-lastTouch>70)
            postDelayed(shrink,55);
    }
    private void shrink(){
        if(closed||touching||dragging!=null||frame==null)return;
        player.collapse();if(stage.mapFocus>=0)focus(-1);
        removeCallbacks(recover);
        animateTo(1);
        postDelayed(recover,1000L*prefs.getInt("mapDelay",5));
    }
    void detach(){
        closed=true;
        if(animation!=null)animation.cancel();
        removeCallbacks(recover);removeCallbacks(commit);removeCallbacks(shrink);
        for(View v:new View[]{grip,corner,this}){
            if(v.getParent()!=null)try{wm.removeViewImmediate(v);}catch(RuntimeException ignored){}
        }
    }
    private final class Handle extends View {
        final boolean resize;
        final WindowManager.LayoutParams lp;
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        float startX,startY;
        int x0,y0,w0,ratio0;
        boolean foldedResize;
        boolean moved;
        Handle(Context c,FloatBar bar,boolean resize){
            super(c);this.resize=resize;
            lp=bar.params(dp(resize?32:60));lp.height=dp(resize?32:22);
            setContentDescription(resize?t("拖动缩放仪表","Resize dashboard"):t("拖动移动仪表","Move dashboard"));
        }
        void place(int x,int y){
            lp.x=x;lp.y=y;
            lp.alpha=1-.48f*fold;
            if(getParent()==null)wm.addView(this,lp);else wm.updateViewLayout(this,lp);
        }
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();
            pen.setStrokeCap(Paint.Cap.ROUND);
            for(int pass=0;pass<2;pass++){
                pen.setColor(pass==0?0xaa091523:MapDashboard.this.pass?0xffffbc61:0xe5ffffff);
                pen.setStrokeWidth(unit*(pass==0?4:2));
                if(resize){
                    for(int n=8;n<=16;n+=8)c.drawLine(w-dp(7+n),h-dp(7),w-dp(7),h-dp(7+n),pen);
                }else c.drawLine(w*.24f,dp(5),w*.76f,dp(5),pen);
            }
        }
        public boolean onTouchEvent(MotionEvent e){
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN){
                if(dragging!=null||closed)return false;
                dragging=this;moved=false;inside();
                if(animation!=null)animation.cancel();
                startX=e.getRawX();startY=e.getRawY();
                x0=frame.x;y0=frame.y;w0=frame.w;ratio0=ratio;
                foldedResize=resize&&fold>=.5f;
                return true;
            }
            if(dragging!=this)return false;
            if(e.getPointerCount()>1)a=MotionEvent.ACTION_CANCEL;
            if(a==MotionEvent.ACTION_MOVE||a==MotionEvent.ACTION_UP){
                float dx=e.getRawX()-startX,dy=e.getRawY()-startY;
                if(Math.hypot(dx,dy)>ViewConfiguration.get(getContext()).getScaledTouchSlop())moved=true;
                if(moved){
                    if(foldedResize){
                        fold=1;
                        int target=frame.draggedWidth(frame.displayed(1,ratio0,unit),dx,dy);
                        ratio=Math.min(90,Math.max(20,Math.round(100f*target/w0)));
                    }else if(resize){
                        float scale=frame.displayed(fold,ratio,unit)/(float)frame.w;
                        frame.resize(frame.draggedWidth(w0,dx/scale,dy/scale));frame.move(x0,y0);
                    }else frame.move(x0+Math.round(dx),y0+Math.round(dy));
                    if(!queued){queued=true;MapDashboard.this.postOnAnimation(commit);}
                }
            }
            if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
                dragging=null;
                if(a==MotionEvent.ACTION_CANCEL){ratio=ratio0;frame.resize(w0);frame.move(x0,y0);}
                else if(!moved&&!resize&&fold==0){
                    pass=!pass;if(pass)player.collapse();invalidate();
                    android.widget.Toast.makeText(getContext(),pass?t("触控交给地图，再点顶条恢复","Tap top bar to restore controls"):t("可操作仪表","Dashboard controls on"),0).show();
                }
                else if(!moved&&fold>0){pass=false;invalidate();}
                else if(moved&&foldedResize)prefs.edit().putInt(key+"fold",ratio).apply();
                else if(moved)prefs.edit().putInt(key+"w",frame.size()).putInt(key+"x",frame.left()).putInt(key+"y",frame.top()).apply();
                MapDashboard.this.removeCallbacks(commit);queued=false;MapDashboard.this.place();
                if(moved&&foldedResize)MapDashboard.this.postDelayed(recover,1000L*prefs.getInt("mapDelay",5));
                else if(fold>0)animateTo(0);
            }
            return true;
        }
    }
}

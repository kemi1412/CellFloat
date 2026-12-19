package cn.cellfloat.monitor;

import android.app.KeyguardManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Small independent edge tab. It stays interactive while the data windows are locked. */
final class FloatHandle extends View {
    final FloatBar bar;
    final SharedPreferences p;
    final WindowManager wm;
    final WindowManager.LayoutParams lp;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Rect safe=new Rect();
    LinearLayout sheet;
    boolean down,moving,held,folded;
    int sy,sx;float startY,startX;
    final Runnable close=this::closeMenu;
    final Runnable hold=()->{
        if(down&&!moving){held=true;performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);performLongClick();}
    };
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    FloatHandle(Context c,FloatBar bar){
        super(c);this.bar=bar;p=c.getSharedPreferences("ui",0);
        wm=c.getSystemService(WindowManager.class);lp=bar.params(dp(42));lp.height=dp(56);
        setOnClickListener(v->{closeMenu();if(usable())bar.toggle();});
        setOnLongClickListener(v->{menu();return true;});
    }
    boolean usable(){return Modes.allowed(getContext())&&!getContext().getSystemService(KeyguardManager.class).isKeyguardLocked();}
    void place(Rect r,boolean collapsed){
        safe.set(r);folded=collapsed;
        lp.width=Math.min(dp(40),safe.width());lp.height=Math.min(dp(56),safe.height());
        if(!down){
            lp.x=p.getBoolean(bar.axis()+"tabLeft",false)?safe.left:safe.right-lp.width;
            lp.y=safe.top+Rail.anchor(safe.height()-lp.height,p.getInt(bar.axis()+"tabY",680));
        }
        setContentDescription(collapsed?t("展开浮窗，长按切换模式","Expand, hold for modes"):t("收起浮窗，长按切换模式","Collapse, hold for modes"));
        if(getParent()==null)wm.addView(this,lp);else if(!down)wm.updateViewLayout(this,lp);
        invalidate();
    }
    void detach(){
        down=false;removeCallbacks(hold);closeMenu();animate().cancel();
        try{wm.removeViewImmediate(this);}catch(RuntimeException ignored){}
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),x=w/2,y=h/2;
        boolean left=lp.x<safe.centerX();
        c.save();if(left)c.scale(-1,1,x,y);
        paint.setStyle(Paint.Style.FILL);paint.setColor(folded?0xf077f3d9:0xed102333);
        c.drawRoundRect(w*.28f,h*.045f,w*1.34f,h*.955f,w*.49f,w*.49f,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));paint.setColor(0x60ffffff);
        c.drawRoundRect(w*.28f,h*.045f,w*1.34f,h*.955f,w*.49f,w*.49f,paint);
        if(folded)c.scale(-1,1,.66f*w,y);
        Ink.icon(c,paint,12,w*.66f,y,w*.52f,folded?0xff072336:0xff87f8e1);c.restore();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                down=true;moving=held=false;startY=e.getRawY();startX=e.getRawX();sy=lp.y;sx=lp.x;
                postDelayed(hold,ViewConfiguration.getLongPressTimeout());break;
            case MotionEvent.ACTION_MOVE:
                if(!down||held)break;
                float dx=e.getRawX()-startX,dy=e.getRawY()-startY;
                if(!moving&&Math.hypot(dx,dy)<bar.touchSlop)break;
                moving=true;removeCallbacks(hold);closeMenu();
                lp.y=Math.min(safe.bottom-lp.height,Math.max(safe.top,sy+Math.round(dy)));
                lp.x=sx+dx+lp.width/2f<safe.centerX()?safe.left:safe.right-lp.width;
                try{wm.updateViewLayout(this,lp);invalidate();}catch(RuntimeException ignored){}break;
            case MotionEvent.ACTION_UP:
                removeCallbacks(hold);down=false;
                if(moving)p.edit().putBoolean(bar.axis()+"tabLeft",lp.x==safe.left)
                    .putInt(bar.axis()+"tabY",Rail.encode(safe.height()-lp.height,lp.y-safe.top,680)).apply();
                else if(!held)performClick();break;
            case MotionEvent.ACTION_CANCEL:removeCallbacks(hold);down=false;break;
        }
        return true;
    }
    void closeMenu(){
        removeCallbacks(close);
        if(sheet!=null){try{wm.removeViewImmediate(sheet);}catch(RuntimeException ignored){}sheet=null;}
    }
    void action(LinearLayout parent,String label,boolean active,Runnable job){
        TextView b=new TextView(getContext());b.setText(label);b.setTextSize(13);
        b.setTextColor(active?0xff092837:0xffe9fbff);b.setGravity(Gravity.CENTER);b.setTypeface(FloatSkin.medium);
        GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(13));g.setColor(active?0xff76eed7:0xff20384f);
        b.setBackground(g);Motion.press(b);b.setFocusable(true);b.setOnClickListener(v->{closeMenu();if(usable())job.run();});
        LinearLayout.LayoutParams dim=new LinearLayout.LayoutParams(0,dp(46),1);dim.setMargins(dp(2),dp(3),dp(2),dp(3));parent.addView(b,dim);
    }
    void menu(){
        if(sheet!=null){closeMenu();return;}
        if(!usable())return;
        Context ctx=getContext();
        sheet=new LinearLayout(ctx){
            public boolean onTouchEvent(MotionEvent e){
                if(e.getActionMasked()==MotionEvent.ACTION_OUTSIDE){post(close);return true;}
                return super.onTouchEvent(e);
            }
        };
        sheet.setOrientation(LinearLayout.VERTICAL);sheet.setPadding(dp(8),dp(7),dp(8),dp(7));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xfa122d42,0xfc081422});
        bg.setCornerRadius(dp(23));bg.setStroke(dp(1),0x5599dfef);sheet.setBackground(bg);
        LinearLayout first=new LinearLayout(ctx),second=new LinearLayout(ctx);
        sheet.addView(first,-1,-2);sheet.addView(second,-1,-2);
        for(int i=0;i<3;i++){
            int id=i;action(first,OverlayPreview.name(i),i==bar.format(),()->{bar.format(id);if(bar.folded)bar.toggle();});
        }
        action(second,folded?t("展开","Expand"):t("收起","Collapse"),false,bar::toggle);
        action(second,t("全屏仪表","Dashboard"),false,()->launch(Dashboard.class));
        action(second,t("应用","App"),false,()->launch(Main.class));
        WindowManager.LayoutParams win=bar.params(Math.min(safe.width(),dp(326)));
        win.flags|=WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        win.height=WindowManager.LayoutParams.WRAP_CONTENT;
        win.x=lp.x==safe.left?safe.left:safe.right-win.width;
        win.y=Math.max(safe.top,Math.min(safe.bottom-dp(118),lp.y+lp.height/2-dp(59)));
        try{wm.addView(sheet,win);FloatBar.appear(sheet);postDelayed(close,8000);}
        catch(RuntimeException denied){closeMenu();}
    }
    void launch(Class<?> type){
        Intent i=new Intent(getContext(),type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try{getContext().startActivity(i);}
        catch(RuntimeException denied){Toast.makeText(getContext(),t("请从通知栏打开","Open from the notification"),0).show();}
    }
}

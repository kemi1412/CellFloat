package cn.cellfloat.monitor;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Independent draggable style shortcut with a temporary edge position while idle. */
final class LiveStyle extends View {
    final Dashboard host;
    final RidePanels panel;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF area=new RectF();
    View[] grips;
    String axis;
    boolean hidden,dragging,down;
    float startX,startY,offsetX,offsetY,homeX,homeY;
    final Runnable fade=()->{if(!down&&isShown()){hidden=true;place(true);}};
    LiveStyle(Dashboard a,RidePanels owner){
        super(a);host=a;panel=owner;
        setContentDescription(t("仪表定制","Customize dashboard"));
        setOnClickListener(v->{hidden=false;place(true);show();});
    }
    void schedule(){
        removeCallbacks(fade);
        if(host.p.getBoolean("style.hide",true))postDelayed(fade,4500);
    }
    protected void onAttachedToWindow(){super.onAttachedToWindow();schedule();}
    protected void onDetachedFromWindow(){removeCallbacks(fade);animate().cancel();super.onDetachedFromWindow();}
    void arrange(int w,int h,Rect safe,View[] handles){
        grips=handles;
        boolean cabin=Cabin.mode(host.p)!=0;
        String next=(cabin?"cabin.":"")+(w>h?"style.land.":"style.tall.");
        if(!next.equals(axis)){down=dragging=false;axis=next;}
        area.set(safe.left,safe.top,Math.max(safe.left,w-safe.right-getWidth()),Math.max(safe.top,h-safe.bottom-getHeight()));
        if(down)return;
        homeX=area.left+area.width()*host.p.getFloat(axis+"x",cabin&&w<=h?.5f:1);
        homeY=area.top+area.height()*host.p.getFloat(axis+"y",cabin?(w>h?.5f:1):.25f);
        place(false);
    }
    void place(boolean smooth){
        if(grips==null)return;
        float x=homeX,y=homeY;
        int side=RideGeometry.nearestEdge(x-area.left,y-area.top,area.width(),area.height());
        float gap=side<2?Math.min(x-area.left,area.right-x):Math.min(y-area.top,area.bottom-y);
        if(hidden||gap<host.dp(6)){
            View g=grips[side];
            float shift=hidden?host.dp(17):0;
            if(side<2){
                x=side==0?area.left-shift:area.right+shift;
                y=area.top+RideGeometry.avoidGrip(y-area.top,area.height(),g.getTop()-area.top,g.getBottom()-area.top,getHeight());
            }else{
                y=side==2?area.top-shift:area.bottom+shift;
                x=area.left+RideGeometry.avoidGrip(x-area.left,area.width(),g.getLeft()-area.left,g.getRight()-area.left,getWidth());
            }
        }
        animate().cancel();
        float alpha=hidden?.54f:1;
        if(smooth)animate().x(x).y(y).alpha(alpha).setDuration(240).setInterpolator(Motion.ease).start();
        else{setX(x);setY(y);setAlpha(alpha);}
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getRawX(),y=e.getRawY();
        switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:
            down=true;dragging=false;removeCallbacks(fade);animate().cancel();
            startX=x;startY=y;offsetX=x-getX();offsetY=y-getY();
            getParent().requestDisallowInterceptTouchEvent(true);return true;
        case MotionEvent.ACTION_MOVE:
            if(!down)return false;
            if(Math.hypot(x-startX,y-startY)>ViewConfiguration.get(host).getScaledTouchSlop())dragging=true;
            if(dragging){
                setAlpha(1);
                setX(Math.max(area.left,Math.min(area.right,x-offsetX)));
                setY(Math.max(area.top,Math.min(area.bottom,y-offsetY)));
            }
            return true;
        case MotionEvent.ACTION_CANCEL:
        case MotionEvent.ACTION_UP:
            if(!down)return false;
            down=false;
            if(e.getActionMasked()==MotionEvent.ACTION_UP){
                if(!dragging){performClick();return true;}
                hidden=false;homeX=getX();homeY=getY();
                host.p.edit().putFloat(axis+"x",(homeX-area.left)/Math.max(1,area.width()))
                    .putFloat(axis+"y",(homeY-area.top)/Math.max(1,area.height())).apply();
            }
            place(true);schedule();return true;
        }
        return true;
    }
    protected void onDraw(Canvas c){
        float u=getWidth()/48f;
        pen.setStyle(Paint.Style.FILL);pen.setColor(0xeb0b1c2c);c.drawCircle(24*u,24*u,19*u,pen);
        pen.setColor(panel.base==Color.WHITE?0xff91ceff:host.accent());pen.setStrokeWidth(1.75f*u);pen.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<3;i++){
            float cy=(17+7*i)*u;
            c.drawLine(15*u,cy,33*u,cy,pen);c.drawCircle((i==1?28:20)*u,cy,2.7f*u,pen);
        }
    }
    void show(){
        int tint=panel.base==Color.WHITE?0xff91ceff:panel.accent;
        Dialog d=new Dialog(host,android.R.style.Theme_Material_Dialog_NoActionBar);
        ScrollView scroll=new ScrollView(host);
        LinearLayout body=new LinearLayout(host);body.setOrientation(1);
        int pad=host.dp(16);body.setPadding(pad,pad,pad,pad);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff132d3c,0xff0c1729});
        bg.setCornerRadius(host.dp(24));body.setBackground(bg);scroll.addView(body);
        TextView heading=panel.label(t("仪表定制","Customize"),18,Color.WHITE);
        body.addView(heading,-1,host.dp(38));
        String[] names={t("座舱样式","Cockpit"),t("图片主题","Photos"),t("布局优先级","Priorities"),t("仪表动画","Motion"),t("骑行音效","Ride sounds"),t("全屏特效","Effects"),t("主题风景","Themes"),t("速度表","Speed dial"),t("信息组合","Layouts"),
            t("显示组件","Fields"),t("卡片背景","Cards"),t("留白间距","Spacing"),t("骑行联动","Indicators"),
            t("仪表亮度","Brightness"),t("GO 设置","GO options"),t("骑行伙伴","Companions"),t("导航实验室","Navigation lab")};
        Runnable[] jobs={()->Cabin.choose(host),()->PhotoShelf.open(host),()->DialFlow.settings(host),()->RideFX.options(host,false),()->RideFX.options(host,true),()->DashEffects.options(host),host::chooseTheme,host::speedSettings,host::layouts,
            host::fields,()->host.cardSettings(-1),()->ThemeControls.spacing(host),()->RideLook.options(host),
            ()->RideLook.lightDialog(host),panel.go::options,()->PalPicker.open(host),()->NavLab.open(host)};
        LinearLayout row=null;
        for(int i=0;i<names.length;i++){
            if(i%2==0){row=new LinearLayout(host);body.addView(row,-1,-2);}
            int k=i;
            TextView v=panel.label(names[i],14,i<2?tint:0xffebf3ff);
            v.setBackground(panel.surface(RidePanels.alpha(panel.accent,i<2?40:12),14));
            v.setOnClickListener(view->{d.dismiss();jobs[k].run();});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,host.dp(48),1);
            int gap=host.dp(4);lp.setMargins(gap,gap,gap,gap);row.addView(v,lp);
        }
        Switch hide=new Switch(host);hide.setText(t("GO 闲置后自动收起","Auto-hide GO"));
        hide.setChecked(panel.go.book.prefs.getBoolean("go.hide",true));
        hide.setOnCheckedChangeListener((v,on)->panel.go.autoHide(on));body.addView(hide,-1,host.dp(52));
        Switch auto=new Switch(host);auto.setText(t("设置图标自动贴边隐藏","Auto-hide settings icon"));
        auto.setChecked(host.p.getBoolean("style.hide",true));
        auto.setOnCheckedChangeListener((v,on)->host.p.edit().putBoolean("style.hide",on).apply());
        body.addView(auto,-1,host.dp(48));
        TextView reset=panel.label(t("恢复图标位置","Reset shortcut position"),14,tint);
        reset.setOnClickListener(v->{host.p.edit().remove(axis+"x").remove(axis+"y").apply();requestLayout();d.dismiss();});
        body.addView(reset,-1,host.dp(42));
        d.setOnDismissListener(x->schedule());
        TextView done=panel.label(t("完成","Done"),15,tint);
        done.setOnClickListener(v->d.dismiss());body.addView(done,-1,host.dp(44));
        d.setContentView(scroll);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);d.show();
        w.setLayout(Math.min(host.dp(440),Math.max(host.dp(230),panel.getWidth()-host.dp(20))),-2);
    }
}

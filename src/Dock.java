package cn.cellfloat.monitor;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

final class Dock extends LinearLayout{
    final Main a;final LinearLayout[] items=new LinearLayout[5];
    final Paint brush=new Paint(3);final Path clip=new Path();final RectF pill=new RectF();
    Shader tint,glass,rim;boolean rail;
    private final int slop;
    private int tracking=-1,preview=-1,lit=-1;
    private float start,crossStart,lift;
    private boolean dragged,touchCommit;
    private long lastTick=-100;
    private android.animation.ValueAnimator pressure;
    private final RectF lens=new RectF();
    private final Ink.Glyph[] icons=new Ink.Glyph[items.length];
    private final TextView[] labels=new TextView[items.length];
    Dock(Main owner){
        super(owner);a=owner;setWillNotDraw(false);
        slop=ViewConfiguration.get(owner).getScaledTouchSlop();
        int edge=a.dp(5);setPadding(edge,edge,edge,edge);
        String[] names={t("首页","Home"),t("设备","Devices"),t("浮窗","Overlay"),t("仪表","Dash"),t("我的","Me")};
        for(int i=0;i<5;i++){
            int n=i;LinearLayout item=items[i]=a.box(false);item.setGravity(Gravity.CENTER);item.setFocusable(true);
            item.setContentDescription(names[i]);icons[i]=new Ink.Glyph(a,i,Color.WHITE);
            item.addView(icons[i],a.dp(28),a.dp(28));
            TextView label=labels[i]=a.txt(names[i],12,Color.WHITE,false);label.setSingleLine();label.setGravity(Gravity.CENTER);
            label.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            item.addView(label,-1,a.dp(19));item.setOnClickListener(v->a.showTab(n));
            addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
    }
    void orient(boolean vertical){
        if(rail==vertical)return;
        resetTouch();
        rail=vertical;setOrientation(rail?VERTICAL:HORIZONTAL);
        for(View item:items)item.setLayoutParams(new LinearLayout.LayoutParams(rail?-1:0,rail?0:-1,1));
    }
    void refresh(){invalidate();}
    float selected=-1;
    android.animation.ValueAnimator slide;
    private void illuminate(int index){
        if(index==lit)return;
        lit=index;
        for(int i=0;i<items.length;i++){
            int ink=i==index?0xff96ffec:0xffe4eff9;
            icons[i].color=ink;icons[i].invalidate();labels[i].setTextColor(ink);
        }
    }
    private void updateLift(float amount){
        lift=amount;
        for(int i=0;i<items.length;i++){
            float k=amount*Math.max(0,1-Math.abs(selected-i));
            icons[i].setScaleX(1+.11f*k);icons[i].setScaleY(1+.11f*k);
            icons[i].setTranslationY(-a.dp(2)*k);
        }
        invalidate();
    }
    private void press(boolean down){
        if(pressure!=null)pressure.cancel();
        if(!Motion.enabled()){updateLift(0);return;}
        // A tap can end before the first animator frame. Give it a visible response too.
        if(down&&lift<.30f)updateLift(.30f);
        pressure=android.animation.ValueAnimator.ofFloat(lift,down?1:0);
        pressure.setDuration(down?105:195);pressure.setInterpolator(Motion.ease);
        pressure.addUpdateListener(v->updateLift((float)v.getAnimatedValue()));pressure.start();
    }
    private void aim(float target,boolean animate){
        if(slide!=null)slide.cancel();
        if(!animate||selected<0||getWidth()==0||Math.abs(selected-target)<.002f){selected=target;updateLift(lift);}
        else{
            slide=android.animation.ValueAnimator.ofFloat(selected,target);
            slide.setDuration(155+Math.round(Math.min(1,Math.abs(selected-target))*60));
            slide.setInterpolator(Motion.ease);
            slide.addUpdateListener(v->{selected=(float)v.getAnimatedValue();updateLift(lift);});
            slide.start();
        }
    }
    void choose(int page){
        if(tracking!=-1)releaseTouch();
        illuminate(page);aim(page,Motion.enabled()&&(touchCommit||isInTouchMode()));
        for(int i=0;i<5;i++){
            items[i].setSelected(i==page);
        }
        refresh();
    }
    private float position(float along){
        float edge=rail?getPaddingTop():getPaddingLeft();
        float step=((rail?getHeight():getWidth())-2*edge)/items.length;
        return Math.max(0,Math.min(items.length-1,(along-edge)/Math.max(1,step)-.5f));
    }
    private void tick(long time){
        if(time-lastTick<45)return;
        lastTick=time;performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }
    private void releaseTouch(){
        tracking=-1;preview=-1;dragged=false;press(false);
        if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
    }
    void resetTouch(){
        if(tracking!=-1&&getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);
        if(slide!=null)slide.cancel();if(pressure!=null)pressure.cancel();
        tracking=preview=-1;dragged=false;selected=a.currentPage;illuminate(a.currentPage);updateLift(0);
    }
    private void abort(){
        if(tracking==-1)return;
        releaseTouch();illuminate(a.currentPage);aim(a.currentPage,Motion.enabled());
    }
    @Override protected void onDetachedFromWindow(){resetTouch();super.onDetachedFromWindow();}
    @Override public boolean onInterceptTouchEvent(MotionEvent e){return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1){abort();return true;}
        float along=rail?e.getY():e.getX(),cross=rail?e.getX():e.getY();
        if(action==MotionEvent.ACTION_DOWN){
            tracking=e.getPointerId(0);dragged=false;start=along;crossStart=cross;
            preview=Math.round(position(start));
            getParent().requestDisallowInterceptTouchEvent(true);
            illuminate(preview);aim(preview,Motion.enabled());press(true);
            return true;
        }
        if(tracking<0||tracking!=e.getPointerId(0))return true;
        if(cross< -slop||cross>(rail?getWidth():getHeight())+slop ||
            (!dragged&&Math.abs(cross-crossStart)>slop*2&&Math.abs(cross-crossStart)>Math.abs(along-start))){abort();return true;}
        if(Math.abs(along-start)>slop)dragged=true;
        if(dragged){
            float pos=position(along);
            if(Math.abs(pos-preview)>.54f||action==MotionEvent.ACTION_UP){
                int next=Math.round(pos);
                if(next!=preview){preview=next;illuminate(next);tick(e.getEventTime());}
            }
            aim(Motion.enabled()?pos:preview,false);
        }
        if(action==MotionEvent.ACTION_UP){
            int target=preview;boolean moved=dragged;
            if(!moved&&target!=a.currentPage)tick(e.getEventTime());
            releaseTouch();
            if(moved&&target==a.currentPage){illuminate(target);aim(target,Motion.enabled());}
            else{
                touchCommit=true;
                try{items[target].performClick();}finally{touchCommit=false;}
            }
        }
        return true;
    }
    protected void onSizeChanged(int w,int h,int ow,int oh){
        super.onSizeChanged(w,h,ow,oh);if(w*h==0)return;
        if(ow>0&&oh>0)resetTouch();
        float radius=rail?a.dp(26):h*.5f;
        pill.set(1,1,w-1,h-1);clip.reset();clip.addRoundRect(pill,radius,radius,Path.Direction.CW);
        tint=new LinearGradient(0,0,w,h,0xff263f59,0xff102238,Shader.TileMode.CLAMP);
        float depth=rail?w:h;
        glass=new LinearGradient(0,0,rail?depth:0,rail?0:depth,new int[]{0xff547489,0xff243c55,0xff182d45,0xff355474},new float[]{0,.22f,.76f,1},Shader.TileMode.CLAMP);
        rim=new LinearGradient(0,0,rail?depth:0,rail?0:depth,new int[]{0xffc3faff,0x3b9ddbef,0x18caffff,0xaa90c5f2},null,Shader.TileMode.CLAMP);
    }
    protected void onDraw(Canvas c){
        if(tint==null)return;
        c.save();c.clipPath(clip);brush.setStyle(Paint.Style.FILL);brush.setAlpha(255);
        brush.setShader(tint);c.drawRect(pill,brush);brush.setShader(null);
        float inset=getPaddingTop(),width=(getWidth()-2*inset)/(rail?1:5),height=(getHeight()-2*inset)/(rail?5:1);
        float x=inset+(rail?0:selected*width),y=inset+(rail?selected*height:0),radius=rail?a.dp(21):height*.5f;
        float grow=lift*inset*.78f;
        lens.set(x-grow,y-grow,x+width+grow,y+height+grow);
        radius+=grow;
        if(lift>0){
            c.save();c.translate(0,a.dp(2)*lift);brush.setColor(0x56030e1a);
            brush.setAlpha((int)(86*lift));c.drawRoundRect(lens,radius,radius,brush);c.restore();
        }
        brush.setColor(0x42c4e5fc);c.drawRoundRect(lens,radius,radius,brush);
        if(lift>0){
            brush.setShader(glass);brush.setAlpha((int)(240*lift));c.drawRoundRect(lens,radius,radius,brush);brush.setShader(null);
        }
        brush.setColor(0x52e7ffff);brush.setStrokeWidth(Math.max(1,a.dp(1)*.85f));brush.setStyle(Paint.Style.STROKE);
        if(lift>0){brush.setShader(rim);brush.setAlpha((int)(82+lift*173));}
        c.drawRoundRect(lens,radius,radius,brush);brush.setShader(null);
        c.restore();
        brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(Math.max(1,a.dp(1)*.7f));brush.setColor(0x54d3efff);c.drawPath(clip,brush);
    }
}
final class PassView extends View{
    Paint p=new Paint(1);Path clip=new Path();float radius;
    Shader sky=new LinearGradient(0,0,0,216,new int[]{0xff101c43,0xff2056a1,0xff66e5ef,0xff0e506c,0xff05132a},new float[]{0,.32f,.53f,.73f,1},Shader.TileMode.CLAMP);
    Shader halo=new RadialGradient(255,76,71,0xcab4ffff,0x00a4fbff,Shader.TileMode.CLAMP);
    Shader shade=new LinearGradient(0,0,252,0,new int[]{0xf0091530,0x9d0c2046,0x00071a36},null,Shader.TileMode.CLAMP);
    PassView(Main a){super(a);radius=a.dp(28);}
    protected void onSizeChanged(int w,int h,int u,int v){clip.reset();clip.addRoundRect(new RectF(0,0,w,h),radius,radius,Path.Direction.CW);}
    protected void onDraw(Canvas c){
        c.save();c.clipPath(clip);float sx=getWidth()/360f,sy=getHeight()/216f;c.scale(sx,sy);
        p.setShader(sky);c.drawRect(0,0,360,216,p);p.setShader(halo);c.drawRect(0,0,360,216,p);p.setShader(null);
        p.setColor(0xffebffff);c.drawOval(234,76-21*sx/sy,276,76+21*sx/sy,p);
        for(int i=0;i<Ink.ridge.length;i++){p.setColor(Marks.colors[i]);c.drawPath(Ink.ridge[i],p);}
        p.setShader(shade);c.drawRect(0,0,360,216,p);p.setShader(null);
        p.setColor(0xafffffff);for(int i=0;i<26;i++)c.drawCircle(131+(i*37)%155,(i*i*11)%67,.4f+i%3*.16f,p);
        c.restore();
    }
}

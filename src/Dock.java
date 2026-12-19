package cn.cellfloat.monitor;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

final class Dock extends LinearLayout{
    final Main a;final ScrollView behind;final LinearLayout[] items=new LinearLayout[5];
    final Paint brush=new Paint(3);final Path clip=new Path();final RectF pill=new RectF();
    Bitmap small;Canvas sampler;int[] pix,tmp;Shader tint;boolean dirty=true;
    Dock(Main owner,ScrollView scroll){
        super(owner);a=owner;behind=scroll;setWillNotDraw(false);
        int edge=a.dp(5);setPadding(edge,edge,edge,edge);
        String[] names={t("首页","Home"),t("设备","Devices"),t("浮窗","Overlay"),t("仪表","Dash"),t("我的","Me")};
        for(int i=0;i<5;i++){
            int n=i;LinearLayout item=items[i]=a.box(false);item.setGravity(Gravity.CENTER);item.setFocusable(true);
            item.setContentDescription(names[i]);item.addView(new Ink.Glyph(a,i,Color.WHITE),a.dp(28),a.dp(28));
            TextView label=a.txt(names[i],12,Color.WHITE,false);label.setSingleLine();label.setGravity(Gravity.CENTER);
            label.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            item.addView(label,-1,a.dp(19));item.setOnClickListener(v->a.showTab(n));
            addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
        scroll.setOnScrollChangeListener((v,x,y,u,w)->refresh());
        scroll.getViewTreeObserver().addOnGlobalLayoutListener(this::refresh);
    }
    void refresh(){dirty=true;invalidate();}
    float selected=-1;
    android.animation.ValueAnimator slide;
    void choose(int page){
        if(slide!=null)slide.cancel();
        if(selected<0||!Motion.enabled()||getWidth()==0)selected=page;
        else{
            slide=android.animation.ValueAnimator.ofFloat(selected,page);slide.setDuration(265);
            slide.setInterpolator(Motion.ease);
            slide.addUpdateListener(v->{selected=(float)v.getAnimatedValue();invalidate();});
            slide.start();
        }
        for(int i=0;i<5;i++){
            items[i].setSelected(i==page);
            items[i].animate().alpha(i==page?1f:.80f).scaleX(i==page?1f:.94f)
                .scaleY(i==page?1f:.94f).setDuration(195).setInterpolator(Motion.ease).start();
        }
        refresh();
    }
    protected void onSizeChanged(int w,int h,int ow,int oh){
        super.onSizeChanged(w,h,ow,oh);if(w*h==0)return;
        int x=Math.max(1,w/8),y=Math.max(1,h/8);
        small=Bitmap.createBitmap(x,y,Bitmap.Config.ARGB_8888);sampler=new Canvas(small);pix=new int[x*y];tmp=new int[x*y];
        pill.set(1,1,w-1,h-1);clip.reset();clip.addRoundRect(pill,h,h,Path.Direction.CW);
        tint=new LinearGradient(0,0,w,h,0xa1355577,0xd009213a,Shader.TileMode.CLAMP);dirty=true;
    }
    protected void onDraw(Canvas c){
        if(small==null)return;
        int w=small.getWidth(),h=small.getHeight();
        if(dirty){
            dirty=false;small.eraseColor(Main.BG);sampler.save();
            sampler.scale(w/(float)getWidth(),h/(float)getHeight());sampler.translate(-getLeft(),-getTop()-behind.getScrollY());
            try{behind.getChildAt(0).draw(sampler);}catch(RuntimeException e){small.eraseColor(Main.BG);}finally{sampler.restore();}
            small.getPixels(pix,0,w,0,0,w,h);
            for(int i=0;i<2;i++){Frost.blur(pix,tmp,w,h);Frost.blur(tmp,pix,h,w);}
            small.setPixels(pix,0,w,0,0,w,h);
        }
        c.save();c.clipPath(clip);brush.setStyle(Paint.Style.FILL);brush.setAlpha(255);c.drawBitmap(small,null,pill,brush);
        brush.setShader(tint);c.drawRect(pill,brush);brush.setShader(null);
        float top=getPaddingTop(),width=(getWidth()-2*getPaddingLeft())/5f;
        float x=getPaddingLeft()+selected*width;
        brush.setColor(0x38c7f2ff);c.drawRoundRect(x,top,x+width,getHeight()-top,h*8,h*8,brush);
        brush.setColor(0x52e7ffff);brush.setStrokeWidth(1);brush.setStyle(Paint.Style.STROKE);
        c.drawRoundRect(x,top,x+width,getHeight()-top,h*8,h*8,brush);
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

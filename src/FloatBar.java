package cn.cellfloat.monitor;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.TextView;
import java.io.File;
import java.util.Arrays;

import static cn.cellfloat.monitor.Lang.t;
final class FloatBar {
    private static final int COUNT=11,ALL=2047,DARK=0xff0a1f26,MINT=0xff8affd2;
    private static final String POSITION_GENERATION="bubbleLayoutGeneration";
    private final Context ctx;private final SharedPreferences prefs;private final WindowManager wm;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Bubble[] bubbles=new Bubble[COUNT];private final WindowManager.LayoutParams[] windows=new WindowManager.LayoutParams[COUNT];
    private final View[] dots=new View[4];
    private final WindowManager.LayoutParams[] dotFrames=new WindowManager.LayoutParams[4];
    private void dropDot(int i){
        if(dots[i]==null)return;
        try{wm.removeViewImmediate(dots[i]);}catch(RuntimeException ignored){}
        dots[i]=null;dotFrames[i]=null;
    }
    private boolean dotsReady;
    private void clearDots(){dotsReady=false;for(int i=0;i<4;i++)dropDot(i);}
    private void placeDots(){
        if(folded||merged||currentCarousel||shownMask<=0||!OrbitArt.modern(prefs)||OrbitArt.count(prefs)==0||
            ctx.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()){clearDots();return;}
        int[] plan=OrbitLayout.accents(safe.left,safe.top,safe.right,safe.bottom,x,y,size,order,
            OrbitArt.count(prefs),OrbitArt.diameter(prefs),OrbitArt.phase(prefs),PlacementPreview.layout(prefs,prefix()+axis())==0);
        dotsReady=true;
        for(int j=0;j<4;j++){
            int side=plan[3*j+2];if(side==0){dropDot(j);continue;}
            final int index=j;
            boolean create=dots[j]==null;
            if(create){
                dots[j]=new View(ctx){
                    final Paint pen=new Paint(3);
                    protected void onDraw(Canvas c){
                        float z=getWidth()/100f;c.save();c.scale(z,z);
                        OrbitArt.draw(this,c,pen,prefs,index,OrbitArt.kind(prefs,index),OrbitArt.hue(prefs,index));c.restore();
                    }
                };
                dots[j].setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                dotFrames[j]=params(side);dotFrames[j].flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            }
            WindowManager.LayoutParams lp=dotFrames[j];lp.width=lp.height=side;lp.x=plan[3*j];lp.y=plan[3*j+1];
            lp.alpha=Math.min(.75f,limit(prefs.getInt("opacity",88),10,100)/100f);
            try{if(create)wm.addView(dots[j],lp);else wm.updateViewLayout(dots[j],lp);dots[j].invalidate();}
            catch(RuntimeException denied){dropDot(j);}
        }
    }
    private final int[] x=new int[COUNT],y=new int[COUNT],size=new int[COUNT],requested=new int[COUNT];
    private final Rect safe=new Rect();private int screenWidth,screenHeight,rotation=-1,insetLeft,insetTop,insetRight,insetBottom,generation,shownMask=-1;
    boolean haveInsets,relayoutPosted,currentCarousel,failed;
    int touchSlop,effectiveMask,selectedId=-1,signature,configHash;
    String positionKey;
    boolean merged; Rail rail;
    int width(int i){return merged?rail.width:size[i];}
    int height(int i){return merged?rail.height:size[i];}
    String prefix(){return "group."+prefs.getInt("activeGroup",0)+".";}
    int format(){return OverlayPreview.mode(prefs,prefix());}
    void format(int mode){
        if(ctx.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())return;
        OverlayPreview.choose(prefs,prefix(),mode);
        if(Modes.home!=null)Modes.home.syncFormats();
        redraw(true);
    }
    String[] readings=new String[11];
    int[] order=new int[0];
    Padlock lock;
    FloatHandle tab;
    private MapReadings mapView;
    private MapDashboard fullMap;
    private boolean compactFallback;
    private boolean fullMode(){return !compactFallback&&prefs.getBoolean("mapLandscape",true);}
    boolean mapHidden;
    private boolean checking,detected;
    private long lastCheck;
    private void removeReadings(){
        if(mapView!=null){mapView.detach();mapView=null;}
        if(fullMap!=null){fullMap.detach();fullMap=null;}
    }
    void mapPressed(){if(fullMap!=null)fullMap.mapPressed();else if(mapView!=null)mapView.mapPressed();}
    void toggleMap(){
        if(!fullMode()&&prefs.getInt("mapMode",0)==MapLayout.TAB){
            android.widget.Toast.makeText(ctx,t("右滑打开完整仪表","Swipe right for dashboard"),0).show();return;
        }
        mapHidden=!mapHidden;
        if(mapHidden)removeReadings();
        else redraw(false);
        if(Overlay.active!=null)Overlay.active.refreshNotice();
        android.widget.Toast.makeText(ctx,mapHidden?t("已隐藏读数，再点侧条恢复","Hidden. Tap again to show"):
            t("已恢复地图仪表设置","Map display restored"),0).show();
    }
    private boolean guidance(){
        if(!prefs.getBoolean("mapGuidanceOnly",false))return true;
        if(!RouteNotice.connected()){detected=false;return false;}
        long now=SystemClock.elapsedRealtime();
        if(!checking&&(lastCheck==0||now-lastCheck>=2500)){
            lastCheck=now;checking=true;
            String pkg=ctx.getSharedPreferences("dashboard",0).getString("lastMap",RouteNotice.PACKAGES[0]);
            new Thread(()->{
                boolean result=RouteNotice.guiding(pkg);
                main.post(()->{checking=false;detected=result;});
            },"map-status").start();
        }
        return detected;
    }
    private void showReadings(String[] fields){
        int mode=prefs.getInt("mapMode",0);
        if(!returnToDash||mapHidden||(!fullMode()&&mode==MapLayout.TAB)||!guidance()){removeReadings();return;}
        try{
            if(fullMode()){
                try{
                    if(fullMap==null)fullMap=new MapDashboard(ctx,this);
                    fullMap.update(safe,tab.lp.width,fields);
                    if(!fullMap.unavailable())return;
                }catch(RuntimeException denied){
                    if(fullMap!=null)fullMap.detach();
                }
                fullMap=null;compactFallback=true;
                if(mode==MapLayout.TAB)return;
            }
            if(mapView==null)mapView=new MapReadings(ctx,this);
            mapView.update(safe,tab.lp.width,fields,mode);
        }catch(RuntimeException denied){
            removeReadings();mapHidden=true;
            android.widget.Toast.makeText(ctx,t("读数浮窗不可用，保留侧条","Map overlay unavailable"),0).show();
        }
    }
    boolean folded,folding,returnToDash;
    static void appear(View v){
        v.animate().cancel();v.setAlpha(0f);v.setScaleX(.84f);v.setScaleY(.84f);
        v.animate().alpha(1).scaleX(1).scaleY(1).setDuration(220)
            .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
    }
    private void fold(View v){
        if(v==null)return;
        v.animate().cancel();
        v.animate().alpha(0).scaleX(.72f).scaleY(.72f).setDuration(165)
            .setInterpolator(new android.view.animation.AccelerateInterpolator()).start();
    }
    final Runnable finishFold=()->{
        folding=false;if(!folded)return;
        for(int i=0;i<COUNT;i++)remove(i);removeLock();shownMask=0;
    };
    void toggle(){
        if(!Modes.allowed(ctx)||ctx.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())return;
        clearDots();
        main.removeCallbacks(finishFold);main.removeCallbacks(rotate);
        removeReadings();returnToDash=false;folded=!folded;
        if(folded){
            folding=true;
            for(Bubble b:bubbles)if(b!=null){
                b.tracking=false;main.removeCallbacks(b.longPress);main.removeCallbacks(b.delayedClick);fold(b);
            }
            if(lock!=null){main.removeCallbacks(lock.hold);lock.tracking=false;fold(lock);}
            if(android.animation.ValueAnimator.areAnimatorsEnabled())main.postDelayed(finishFold,180);else finishFold.run();
        }else if(folding){
            folding=false;for(int i=0;i<COUNT;i++)remove(i);removeLock();shownMask=0;
        }
        if(tab!=null){tab.closeMenu();tab.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);appear(tab);}
        if(Overlay.active!=null)Overlay.active.refreshNotice();
        redraw(true);
    }
    void removeTab(){removeReadings();if(tab!=null){tab.detach();tab=null;}}
    void attachSideTab(){
        compactFallback=false;folded=returnToDash=true;
        if(!Settings.canDrawOverlays(ctx)||
            ctx.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())
            throw new IllegalStateException("Side tab unavailable");
        safe.set(readSafeBounds());
        placeTab(false);
    }
    void placeTab(boolean screen){
        if(screen){removeTab();return;}
        if(tab==null){tab=new FloatHandle(ctx,this);tab.place(safe,folded);appear(tab);}
        else tab.place(safe,folded);
    }
    void actions(){
        if(tab!=null&&!folded)tab.menu();
    }
    WindowManager.LayoutParams lockWindow;
    final Runnable rotate=()->{
        if(!currentCarousel||order.length<2)return;
        int i=0;while(i<order.length&&order[i]!=selectedId)i++;
        selectedId=order[(i+1)%order.length];redraw(true);
    };
    void redraw(boolean style){if(Overlay.active!=null&&Overlay.active.bar==this)Overlay.active.draw(style);}
    FloatBar(Context context){ctx=context.getApplicationContext();prefs=ctx.getSharedPreferences("ui",0);wm=ctx.getSystemService(WindowManager.class);touchSlop=ViewConfiguration.get(ctx).getScaledTouchSlop();}
    private int dp(int n){return Math.max(1,Math.round(ctx.getResources().getDisplayMetrics().density*n));}
    private static int limit(int n,int low,int high){return Math.max(low,Math.min(high,n));}
    // Detach touchable windows without touching the selected metrics, GPS or saved positions.
    private void clearWindows(){
        clearDots();
        if(pendingMask!=0){Choreographer.getInstance().removeFrameCallback(moveFrame);pendingMask=0;}
        for(int i=0;i<COUNT;i++)remove(i);
        removeLock();removeTab();shownMask=0;folding=false;main.removeCallbacks(finishFold);
    }
    boolean windowsAttached(){
        if(lock!=null||tab!=null)return true;
        for(Bubble bubble:bubbles)if(bubble!=null)return true;
        return false;
    }
    void hide(){
        main.removeCallbacksAndMessages(null);relayoutPosted=false;
        clearWindows();effectiveMask=0;selectedId=-1;positionKey=null;
        order=new int[0];readings=new String[11];
    }
    private void remove(int i){
        Bubble b=bubbles[i];if(b==null)return;
        main.removeCallbacks(b.longPress);main.removeCallbacks(b.delayedClick);b.tracking=false;b.animate().cancel();
        try{wm.removeViewImmediate(b);}catch(RuntimeException ignored){}
        bubbles[i]=null;windows[i]=null;
    }
    WindowManager.LayoutParams params(int d){
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(d,d,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT;return lp;
    }
    void render(String[] fields,boolean restyle){
        boolean screen=ctx.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked();
        if(!Modes.allowed(ctx)||screen&&!prefs.getBoolean("keyguard",false)){hide();return;}
        readings=fields;failed=false;
        String prefix="group."+prefs.getInt("activeGroup",0)+".";
        int selected=prefs.getInt(prefix+"mask",prefs.getInt("mask",ALL))&ALL;
        int mask=DisplayPolicy.visible(selected,DisplayPolicy.available(fields),prefs.getBoolean(DisplayPolicy.KEEP,false),screen);
        int format=format();
        boolean carousel=format==OverlayPreview.CYCLE,joined=format==OverlayPreview.RAIL;
        boolean change=restyle||effectiveMask!=mask||carousel!=currentCarousel||merged!=joined;
        if(merged!=joined||carousel!=currentCarousel){
            for(int i=0;i<COUNT;i++)remove(i);
            positionKey=null;shownMask=0;
        }
        merged=joined;
        effectiveMask=mask;currentCarousel=carousel;
        if(change){
            main.removeCallbacks(rotate);
            order=BubbleGrid.ordered(joined||carousel?-1:PlacementPreview.layout(prefs,prefix+axis()),mask,prefs.getString(prefix+"order",""));
            if(selectedId<0||(mask&1<<selectedId)==0)selectedId=order.length==0?-1:order[0];
            if(!folded&&carousel&&order.length>1)main.postDelayed(rotate,1000L*limit(prefs.getInt(prefix+"seconds"+selectedId,3),1,30));
        }
        if(!returnToDash&&Modes.home!=null&&Modes.home.dialogInFront()){
            if(windowsAttached())clearWindows();
            return;
        }
        int physical=(merged||carousel)&&mask!=0?1:mask;
        if(screen||folded||physical==0||merged||carousel)clearDots();
        int previousConfig=configHash;boolean geometryChanged=shownMask!=physical;
        try{
            Rect bounds=readSafeBounds();
            geometryChanged|=!safe.equals(bounds);
            if(folded){
                if(screen){clearWindows();return;}
                safe.set(bounds);placeTab(false);showReadings(fields);return;
            }
            if(physical!=0&&merged)prepareRail(bounds,prefix,change);
            else if(physical!=0)prepare(bounds,prefix,selected,mask,physical);
            else{safe.set(bounds);positionKey=null;}
            boolean frozen=screen||prefs.getBoolean("locked",false),added=(physical&~shownMask)!=0;
            for(int i=0;i<COUNT;i++){
                if((physical&1<<i)==0){remove(i);continue;}
                boolean create=bubbles[i]==null;
                if(create){bubbles[i]=new Bubble(i);windows[i]=params(size[i]);}
                WindowManager.LayoutParams lp=windows[i];
                if(frozen)lp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                else lp.flags&=~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                if(prefs.getBoolean("keyguard",false))lp.flags|=WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED;
                else lp.flags&=~WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED;
                lp.x=x[i];lp.y=y[i];lp.width=width(i);lp.height=height(i);
                lp.alpha=limit(prefs.getInt("opacity",88),10,frozen?78:100)/100f;
                Bubble b=bubbles[i];int id=merged?order[0]:carousel?selectedId:i;
                if(!create&&carousel&&!frozen&&b.metric!=id)Motion.swap(b);
                if(frozen||b.metric!=id){main.removeCallbacks(b.longPress);b.tracking=false;}
                b.metric=id;b.value=DisplayPolicy.text(fields[id]);
                if(merged){
                    StringBuilder description=new StringBuilder();
                    for(int item:order)description.append(Protocol.labels[item]).append(" ").append(DisplayPolicy.text(fields[item])).append(Protocol.units[item]).append("  ");
                    b.setContentDescription(description);
                }else b.setContentDescription(Protocol.labels[id]+" "+b.value+" "+Protocol.units[id]);
                if(create){wm.addView(b,lp);b.requestApplyInsets();if(!screen)appear(b);}else wm.updateViewLayout(b,lp);
                b.invalidate();
            }
            shownMask=physical;
            if(!screen&&physical!=0&&!merged&&!carousel&&(change||geometryChanged||previousConfig!=configHash||!dotsReady&&OrbitArt.modern(prefs)&&OrbitArt.count(prefs)>0))placeDots();
            if(!screen&&DisplayPolicy.showLock(prefs.getLong("lockUntil",0),System.currentTimeMillis())){
                if(lock!=null&&added&&!lock.tracking)removeLock();
                ensureLock();
            }else removeLock();
            if(added&&tab!=null&&!tab.down&&tab.sheet==null)removeTab();
            placeTab(screen);
        }catch(RuntimeException e){hide();failed=true;}
    }
    String axis(){return ctx.getResources().getConfiguration().orientation==2?"wide.":"";}
    void prepareRail(Rect bounds,String prefix,boolean change){
        String k=prefix+axis()+"bar.";
        int scale=prefs.getInt(prefix+"scale",100);
        if(!change&&positionKey!=null&&positionKey.equals(k)&&safe.equals(bounds)&&configHash==scale)return;
        if(bubbles[0]!=null)bubbles[0].tracking=false;
        configHash=scale;positionKey=k;safe.set(bounds);
        rail=new Rail(order.length,bounds.width(),bounds.height(),ctx.getResources().getDisplayMetrics().density,scale);
        x[0]=safe.left+Rail.anchor(safe.width()-rail.width,prefs.getInt(k+"x",500));
        y[0]=safe.top+Rail.anchor(safe.height()-rail.height,prefs.getInt(k+"y",140));
        size[0]=rail.height;
    }
    void prepare(Rect bounds,String prefix,int selected,int mask,int physical){
        String base=prefix+axis(),slot=BubbleGrid.slot(base,selected,mask,currentCarousel);
        int gen=prefs.getInt(base+"layoutGeneration",0),layout=PlacementPreview.layout(prefs,base);
        int scale=limit(prefs.getInt(prefix+"scale",100),50,160);
        int sig=BubbleGrid.signature(selected,mask,currentCarousel);
        for(int i=0;i<COUNT;i++)requested[i]=dp(limit(prefs.getInt("size"+i,72),44,130)*scale/100);
        if(currentCarousel)requested[0]=requested[selectedId];
        int gap=currentCarousel?0:BubbleGrid.gap(prefs.getInt(base+"gap",BubbleGrid.DEFAULT_GAP));
        boolean modern=!currentCarousel&&OrbitArt.modern(prefs);
        if(modern)slot+="orbit.";
        int hash=31*(31*Arrays.hashCode(requested)+layout)+gap;
        if(modern)hash=31*hash+OrbitArt.emphasis(prefs);
        if(!currentCarousel)hash=31*hash+Arrays.hashCode(order);
        if(safe.equals(bounds)&&slot.equals(positionKey)&&generation==gen&&signature==sig&&hash==configHash&&shownMask==physical)return;
        safe.set(bounds);generation=gen;signature=sig;positionKey=slot;configHash=hash;
        int[] ids=currentCarousel?new int[]{0}:order;
        BubbleGeometry.Layout fresh=modern?OrbitLayout.plan(safe.left,safe.top,safe.right,safe.bottom,requested,gap==0?0:dp(gap),layout,ids,OrbitArt.emphasis(prefs)):
            BubbleGrid.arrange(safe.left,safe.top,safe.right,safe.bottom,requested,gap==0?0:dp(gap),layout,ids);
        boolean saved=prefs.getInt(slot+POSITION_GENERATION,-1)==gen&&prefs.getInt(slot+"signature",sig)==sig;
        if(!currentCarousel&&prefs.getInt(slot+"orbitPlan",0)!=(modern?OrbitArt.emphasis(prefs):0))saved=false;
        if(!prefs.contains(slot+"signature")&&(!base.equals(slot)||layout!=3&&selected!=ALL))saved=false;
        for(int id:ids)saved&=prefs.contains(slot+"x"+id)&&prefs.contains(slot+"y"+id);
        String anchor=saved?slot:modern&&prefs.contains(base+"orbit.centerX")?base+"orbit.":base;
        if(!currentCarousel&&(prefs.getInt(slot+"savedGap",BubbleGrid.DEFAULT_GAP)!=gap||
                layout!=3&&prefs.getInt(slot+"savedScale",scale)!=scale))saved=false;
        int dx=0,dy=0;
        if(!saved&&!currentCarousel&&prefs.getInt(anchor+POSITION_GENERATION,-1)==gen){
            // Reflow around the user's saved centre, including temporary subsets.
            int n=0,sx=0,sy=0;
            for(int i=0;i<COUNT;i++)if((selected&1<<i)!=0&&prefs.contains(anchor+"x"+i)){
                sx+=prefs.getInt(anchor+"x"+i,0)+requested[i]/2;
                sy+=prefs.getInt(anchor+"y"+i,0)+requested[i]/2;n++;
            }
            if(n>0){
                dx=prefs.getInt(anchor+"centerX",sx/n)-safe.centerX();
                dy=prefs.getInt(anchor+"centerY",sy/n)-safe.centerY();
            }
        }
        for(int id:ids){
            size[id]=fresh.size[id];
            x[id]=saved?prefs.getInt(slot+"x"+id,0):fresh.x[id]+dx;
            y[id]=saved?prefs.getInt(slot+"y"+id,0):fresh.y[id]+dy;
        }
        BubbleGeometry.fit(x,y,size,physical,safe.left,safe.top,safe.right,safe.bottom);
        for(Bubble b:bubbles)if(b!=null)b.tracking=false;
    }
    // Only a user drag writes a layout. No automatic reflow can overwrite the full group.
    private int pendingMask;
    private final Choreographer.FrameCallback moveFrame=time->flushMove();
    private void queueMove(int mask){
        if(pendingMask==0)Choreographer.getInstance().postFrameCallback(moveFrame);
        pendingMask|=mask;
    }
    private void flushMove(){
        int mask=pendingMask;
        pendingMask=0;
        if(mask!=0)updateWindows(mask);
    }
    void savePositions(){
        if(pendingMask!=0){
            Choreographer.getInstance().removeFrameCallback(moveFrame);
            flushMove();
        }
        if(positionKey==null||shownMask==0)return;
        String k=positionKey;
        if(merged){
            prefs.edit().putInt(k+"x",Rail.encode(safe.width()-rail.width,x[0]-safe.left,prefs.getInt(k+"x",500)))
                .putInt(k+"y",Rail.encode(safe.height()-rail.height,y[0]-safe.top,prefs.getInt(k+"y",140))).apply();
            return;
        }
        SharedPreferences.Editor e=prefs.edit().putInt(k+POSITION_GENERATION,generation)
            .putInt(k+"signature",signature).putInt(k+"savedScale",prefs.getInt("group."+prefs.getInt("activeGroup",0)+".scale",100));
        int left=safe.right,right=safe.left,top=safe.bottom,bottom=safe.top;
        for(int i=0;i<COUNT;i++)if((shownMask&1<<i)!=0){
            e.putInt(k+"x"+i,x[i]).putInt(k+"y"+i,y[i]);
            left=Math.min(left,x[i]);right=Math.max(right,x[i]+size[i]);
            top=Math.min(top,y[i]);bottom=Math.max(bottom,y[i]+size[i]);
        }
        if(!currentCarousel)e.putInt(k+"orbitPlan",OrbitArt.modern(prefs)?OrbitArt.emphasis(prefs):0).putInt(k+"savedGap",BubbleGrid.gap(prefs.getInt(prefix()+axis()+"gap",BubbleGrid.DEFAULT_GAP)))
            .putInt(k+"centerX",(left+right)/2).putInt(k+"centerY",(top+bottom)/2);
        e.apply();
        if(dotsReady)placeDots();
    }
    @SuppressWarnings("deprecation") private Rect readSafeBounds(){Display d=wm.getDefaultDisplay();android.util.DisplayMetrics m=new android.util.DisplayMetrics();d.getRealMetrics(m);int rot=d.getRotation();
        if(screenWidth!=m.widthPixels||screenHeight!=m.heightPixels||rotation!=rot){screenWidth=Math.max(1,m.widthPixels);screenHeight=Math.max(1,m.heightPixels);rotation=rot;haveInsets=false;}
        int l=0,t, r=0,b=0;if(haveInsets){l=insetLeft;t=insetTop;r=insetRight;b=insetBottom;}else{t=dim("status_bar_height",dp(24));if(screenWidth>screenHeight)r=dim("navigation_bar_width",dp(24));else b=dim("navigation_bar_height",dp(24));}
        int margin=dp(4);return new Rect(limit(l+margin,0,screenWidth-1),limit(t+margin,0,screenHeight-1),Math.max(1,screenWidth-r-margin),Math.max(1,screenHeight-b-margin));}
    private int dim(String name,int fallback){int id=ctx.getResources().getIdentifier(name,"dimen","android");return id==0?fallback:ctx.getResources().getDimensionPixelSize(id);}
    @SuppressWarnings("deprecation") private void onInsets(WindowInsets wi){int l,t,r,b;if(Build.VERSION.SDK_INT>=30){android.graphics.Insets in=wi.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());l=in.left;t=in.top;r=in.right;b=in.bottom;}
        else{l=wi.getSystemWindowInsetLeft();t=wi.getSystemWindowInsetTop();r=wi.getSystemWindowInsetRight();b=wi.getSystemWindowInsetBottom();}
        if(haveInsets&&l==insetLeft&&t==insetTop&&r==insetRight&&b==insetBottom)return;haveInsets=true;insetLeft=l;insetTop=t;insetRight=r;insetBottom=b;requestRelayout();}
    private void requestRelayout(){if(relayoutPosted)return;relayoutPosted=true;main.post(()->{relayoutPosted=false;for(Bubble b:bubbles)if(b!=null){redraw(false);break;}});}
    private void updateWindows(int mask){try{
        int dx=0,dy=0;boolean delta=false;
        for(int i=0;i<COUNT;i++)if((mask&(1<<i))!=0&&bubbles[i]!=null&&(windows[i].x!=x[i]||windows[i].y!=y[i])){
            dx=x[i]-windows[i].x;dy=y[i]-windows[i].y;delta=true;
            windows[i].x=x[i];windows[i].y=y[i];wm.updateViewLayout(bubbles[i],windows[i]);
        }
        if(!delta||!dotsReady)return;
        if(mask!=shownMask){placeDots();return;}
        for(int j=0;j<4;j++)if(dots[j]!=null){
            WindowManager.LayoutParams frame=dotFrames[j];frame.x+=dx;frame.y+=dy;
            if(!safe.contains(frame.x,frame.y,frame.x+frame.width,frame.y+frame.height)){dropDot(j);continue;}
            try{wm.updateViewLayout(dots[j],frame);}catch(RuntimeException ignored){dropDot(j);}
        }
    }
        catch(RuntimeException e){hide();failed=true;}}
    void ensureLock(){
        int d=Math.min(dp(46),Math.min(safe.width(),safe.height()));boolean create=lock==null;
        if(create){lock=new Padlock();lockWindow=params(d);}
        lockWindow.width=lockWindow.height=d;
        if(!lock.tracking){
            lockWindow.x=safe.left+Math.round((safe.width()-d)*limit(prefs.getInt(axis()+"lockX",970),0,1000)/1000f);
            // A fresh portrait lock sits below the home toggle. Keep user positions per orientation.
            int defaultY=screenHeight>screenWidth?250:110;
            lockWindow.y=safe.top+Math.round((safe.height()-d)*limit(prefs.getInt(axis()+"lockY",defaultY),0,1000)/1000f);
        }
        lockWindow.alpha=limit(prefs.getInt("lockOpacity",90),10,100)/100f;
        lock.setContentDescription(prefs.getBoolean("locked",false)?t("解锁浮窗","Unlock"):t("锁定浮窗","Lock"));
        if(create){wm.addView(lock,lockWindow);appear(lock);}else wm.updateViewLayout(lock,lockWindow);
        lock.invalidate();
    }
    void removeLock(){
        if(lock==null)return;
        main.removeCallbacks(lock.hold);lock.animate().cancel();
        try{wm.removeViewImmediate(lock);}catch(RuntimeException ignored){}
        lock=null;lockWindow=null;
    }
    final class Padlock extends View{
        final Paint paint=new Paint(1);boolean tracking,dragged,held;
        float dx,dy;int sx,sy;
        final Runnable hold=()->{
            if(!tracking||dragged)return;
            held=true;performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);Modes.requestLock=true;
            try{ctx.startActivity(new Intent(ctx,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));}
            catch(RuntimeException e){Modes.requestLock=false;}
        };
        Padlock(){super(ctx);setOnClickListener(v->{
            prefs.edit().putBoolean("locked",!prefs.getBoolean("locked",false)).apply();
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);Motion.swap(this);redraw(false);
        });}
        protected void onDraw(Canvas c){
            float r=getWidth()*.5f;boolean locked=prefs.getBoolean("locked",false);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xf20c192b);c.drawCircle(r,r,r*.93f,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));paint.setColor(0x77ffffff);c.drawCircle(r,r,r*.93f,paint);
            Ink.icon(c,paint,locked?5:6,r,r,r*1.1f,locked?0xffffd28b:0xff87f4de);
        }
        public boolean onTouchEvent(MotionEvent e){
            if(folded)return true;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    tracking=true;dragged=held=false;dx=e.getRawX();dy=e.getRawY();sx=lockWindow.x;sy=lockWindow.y;
                    main.postDelayed(hold,ViewConfiguration.getLongPressTimeout());break;
                case MotionEvent.ACTION_MOVE:
                    if(!tracking||held)break;
                    float ax=e.getRawX()-dx,ay=e.getRawY()-dy;
                    if(!dragged&&Math.hypot(ax,ay)<touchSlop)break;
                    dragged=true;main.removeCallbacks(hold);
                    lockWindow.x=limit(sx+Math.round(ax),safe.left,safe.right-getWidth());
                    lockWindow.y=limit(sy+Math.round(ay),safe.top,safe.bottom-getHeight());
                    try{wm.updateViewLayout(this,lockWindow);}catch(RuntimeException ignored){}break;
                case MotionEvent.ACTION_UP:
                    main.removeCallbacks(hold);tracking=false;
                    if(dragged){
                        prefs.edit().putInt(axis()+"lockX",Math.round(1000f*(lockWindow.x-safe.left)/Math.max(1,safe.width()-getWidth())))
                          .putInt(axis()+"lockY",Math.round(1000f*(lockWindow.y-safe.top)/Math.max(1,safe.height()-getHeight()))).apply();
                    }else if(!held)performClick();break;
                case MotionEvent.ACTION_CANCEL:main.removeCallbacks(hold);tracking=false;break;
            }
            return true;
        }
    }
    private final class Bubble extends View{
        final int index;int metric;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);String value="—",status="";boolean tracking,dragging;
        float downX,downY;int[] startX=new int[COUNT],startY=new int[COUNT];int dragMask,heldId;boolean longFired;long lastTap;
        final Runnable longPress=()->{if(tracking&&!dragging){longFired=true;AudioDeck.toggle(ctx,merged?heldId:metric);}};
        final Runnable delayedClick=()->performClick();
        Bubble(int i){super(ctx);index=i;setOnClickListener(v->actions());}
        @Override public WindowInsets onApplyWindowInsets(WindowInsets wi){onInsets(wi);return super.onApplyWindowInsets(wi);}
        @Override protected void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);requestRelayout();}
        protected void onDraw(Canvas c){
            if(merged){if(rail!=null&&order.length==rail.count)OverlayPreview.rail(this,c,paint,prefs,rail,order,readings);return;}
            float d=Math.min(getWidth(),getHeight());
            c.save();c.scale(d/100,d/100);
            int font=limit(prefs.getInt("font"+metric,16),10,28);
            if(!currentCarousel&&OrbitArt.modern(prefs))OrbitArt.metric(this,c,paint,prefs,metric,value,order.length>0&&metric==order[0]);
            else FloatSkin.tile(c,paint,prefs,metric,metric,value,this,font/16f,-1);c.restore();
        }
        @Override public boolean onTouchEvent(MotionEvent e){if(folded||prefs.getBoolean("locked",false)||ctx.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())return true;switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                tracking=true;dragging=false;longFired=false;downX=e.getRawX();downY=e.getRawY();
                if(merged)heldId=order[rail.at(e.getX()/getWidth(),e.getY()/getHeight())];
                dragMask=prefs.getBoolean("groupMove",true)?shownMask:1<<index;
                System.arraycopy(x,0,startX,0,COUNT);System.arraycopy(y,0,startY,0,COUNT);
                main.postDelayed(longPress,ViewConfiguration.getLongPressTimeout());return true;
            case MotionEvent.ACTION_POINTER_DOWN:if(tracking&&dragging)savePositions();tracking=false;return true;
             case MotionEvent.ACTION_MOVE:if(tracking){if(Math.abs(e.getRawX()-downX)+Math.abs(e.getRawY()-downY)>touchSlop)main.removeCallbacks(longPress);move(e);}return true;
             case MotionEvent.ACTION_UP:if(tracking){main.removeCallbacks(longPress);move(e);if(dragging)savePositions();else if(!longFired){long now=android.os.SystemClock.elapsedRealtime();if(currentCarousel){if(now-lastTap<350){main.removeCallbacks(delayedClick);AudioDeck.skip(ctx);lastTap=0;}else{lastTap=now;main.postDelayed(delayedClick,350);}}else performClick();}}tracking=false;return true;
             case MotionEvent.ACTION_CANCEL:main.removeCallbacks(longPress);if(tracking&&dragging)savePositions();tracking=false;return true;default:return true;}}
        void move(MotionEvent e){int dx=Math.round(e.getRawX()-downX),dy=Math.round(e.getRawY()-downY);dragging|=(long)dx*dx+(long)dy*dy>(long)touchSlop*touchSlop;if(!dragging)return;
             if(dragMask==0)return;int minDx=Integer.MIN_VALUE,maxDx=Integer.MAX_VALUE,minDy=Integer.MIN_VALUE,maxDy=Integer.MAX_VALUE;
            for(int i=0;i<COUNT;i++)if((dragMask&(1<<i))!=0){minDx=Math.max(minDx,safe.left-startX[i]);maxDx=Math.min(maxDx,safe.right-width(i)-startX[i]);minDy=Math.max(minDy,safe.top-startY[i]);maxDy=Math.min(maxDy,safe.bottom-height(i)-startY[i]);}
            dx=limit(dx,minDx,Math.max(minDx,maxDx));dy=limit(dy,minDy,Math.max(minDy,maxDy));for(int i=0;i<COUNT;i++)if((dragMask&(1<<i))!=0){x[i]=startX[i]+dx;y[i]=startY[i]+dy;}queueMove(dragMask);}
    }
}

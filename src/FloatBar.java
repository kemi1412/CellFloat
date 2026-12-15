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

/** Six separate round overlay windows; the central gap remains touch-through. */
final class FloatBar {
    private static final int COUNT=11,ALL=2047,DARK=0xff0a1f26,MINT=0xff8affd2;
    private static final String POSITION_GENERATION="bubbleLayoutGeneration";
    private final Context ctx;private final SharedPreferences prefs;private final WindowManager wm;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Bubble[] bubbles=new Bubble[COUNT];private final WindowManager.LayoutParams[] windows=new WindowManager.LayoutParams[COUNT];
    private final int[] x=new int[COUNT],y=new int[COUNT],size=new int[COUNT],requested=new int[COUNT];
    private final int[] dragGroupX=new int[COUNT],dragGroupY=new int[COUNT];
    private final Rect safe=new Rect();private int screenWidth,screenHeight,rotation=-1,insetLeft,insetTop,insetRight,insetBottom,generation,shownMask=-1;
    private boolean haveInsets,positioned,relayoutPosted,lastExample,currentCarousel;private int touchSlop,positionGroup=-1,carouselIndex=-1;
    private Protocol.Data lastData;private String lastStatus="";volatile boolean failed;
    private TextView lockView;private WindowManager.LayoutParams lockWindow;
    private final Handler carouselHandler=new Handler(Looper.getMainLooper());
    private final Runnable rotate=new Runnable(){public void run(){int[] seq=sequence();if(seq.length>0){carouselIndex=(carouselIndex+1)%seq.length;render(lastData,lastStatus,true,lastExample);}scheduleCarousel();}};
    FloatBar(Context context){ctx=context.getApplicationContext();prefs=ctx.getSharedPreferences("ui",0);wm=ctx.getSystemService(WindowManager.class);touchSlop=ViewConfiguration.get(ctx).getScaledTouchSlop();}
    private int dp(int n){return Math.max(1,Math.round(ctx.getResources().getDisplayMetrics().density*n));}
    private static int limit(int n,int low,int high){return Math.max(low,Math.min(high,n));}
    static void style(TextView v,SharedPreferences p,boolean live){GradientDrawable g=new GradientDrawable();int alpha=limit(p.getInt("opacity",88),0,100)*255/100;
        int bg=p.getInt("bg0",DARK);g.setColor((bg&0xffffff)|(alpha<<24));g.setCornerRadius(36*v.getResources().getDisplayMetrics().density);v.setBackground(g);
        v.setTextColor(p.getInt("fg0",live?MINT:0xffffdf99));v.setTypeface(Typeface.create("sans-serif-medium",0));v.setTextSize(p.getInt("font0",16));v.setGravity(Gravity.CENTER);}
    void hide(){if(Looper.myLooper()!=Looper.getMainLooper()){main.post(this::hide);return;}carouselHandler.removeCallbacks(rotate);for(int i=0;i<COUNT;i++)remove(i);removeLock();shownMask=-1;failed=false;}
    private void remove(int i){Bubble b=bubbles[i];if(b==null)return;try{wm.removeViewImmediate(b);}catch(RuntimeException ignored){}b.releaseImage();bubbles[i]=null;windows[i]=null;}
    void render(Protocol.Data data,String status,boolean restyle,boolean example){
        if(Looper.myLooper()!=Looper.getMainLooper()){main.post(()->render(data,status,restyle,example));return;}
        lastData=data;lastStatus=status==null?"":status;lastExample=example;int group=prefs.getInt("activeGroup",0);String prefix="group."+group+".";int mask=prefs.getInt(prefix+"mask",prefs.getInt("mask",ALL))&ALL;
         boolean carousel=prefs.getBoolean(prefix+"carousel",false);currentCarousel=carousel;
        if(!prefs.getBoolean("float",false)||mask==0){hide();return;}
        try{
            if(wm==null||!Settings.canDrawOverlays(ctx)){hide();failed=true;return;}
            if(positionGroup!=group){positioned=false;positionGroup=group;carouselIndex=-1;}
            int[] order=sequence();if(carousel&&order.length>0){if(carouselIndex<0||carouselIndex>=order.length)carouselIndex=0;}
             preparePositions(mask,group,placementOrder(order));
            Protocol.Data display=data!=null?data:example?Protocol.EXAMPLE:null;
            ensureLock();
            for(int i=0;i<COUNT;i++){
                boolean visible=carousel?i==0&&(mask!=0):(mask&(1<<i))!=0;
                if(!visible){remove(i);continue;}
                boolean create=bubbles[i]==null;
                if(create){Bubble b=new Bubble(i);bubbles[i]=b;WindowManager.LayoutParams lp=new WindowManager.LayoutParams(size[i],size[i],WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
                    lp.gravity=Gravity.TOP|Gravity.LEFT;windows[i]=lp;}
                WindowManager.LayoutParams lp=windows[i];lp.x=x[i];lp.y=y[i];lp.width=lp.height=size[i];lp.alpha=limit(prefs.getInt("opacity",88),10,100)/100f;
                Bubble b=bubbles[i];int metric=carousel?order[carouselIndex]:i;b.metric=metric;b.restyle(create||restyle);b.value=display==null?"—":display.value(metric);b.status=display==null?(lastStatus.isEmpty()?"等待数据":lastStatus):example?"示例":"";
                b.setContentDescription(Protocol.labels[metric]+" "+b.value+" "+Protocol.units[metric]+(b.status.isEmpty()?"":" "+b.status));
                if(create){wm.addView(b,lp);b.requestApplyInsets();}else wm.updateViewLayout(b,lp);b.invalidate();
            }
            shownMask=mask;failed=false;scheduleCarousel();
        }catch(RuntimeException e){hide();failed=true;}
    }
    private void preparePositions(int mask,int group,int[] order){Rect bounds=readSafeBounds();String prefix="group."+group+".";int gen=prefs.getInt(prefix+"layoutGeneration",0);int[] desired=new int[COUNT];
        for(int i=0;i<COUNT;i++)desired[i]=dp(limit(prefs.getInt("size"+i,72),44,130));
        boolean changed=!safe.equals(bounds),sizes=!Arrays.equals(requested,desired),reset=positioned&&generation!=gen,first=!positioned;int layout=prefs.getInt(prefix+"layout",0);
        if(!first&&!changed&&!sizes&&shownMask==mask&&!reset)return;
        safe.set(bounds);BubbleGeometry.Layout ring=BubbleGeometry.arrange(safe.left,safe.top,safe.right,safe.bottom,desired,dp(10),layout,order);
        if(first){boolean saved=prefs.getInt(prefix+POSITION_GENERATION,-1)==gen;for(int i=0;i<COUNT;i++)saved&=prefs.contains(prefix+"x"+i)&&prefs.contains(prefix+"y"+i);
            for(int i=0;i<COUNT;i++){size[i]=ring.size[i];x[i]=saved?prefs.getInt(prefix+"x"+i,ring.x[i]):ring.x[i];y[i]=saved?prefs.getInt(prefix+"y"+i,ring.y[i]):ring.y[i];}}
        else if(reset){System.arraycopy(ring.x,0,x,0,COUNT);System.arraycopy(ring.y,0,y,0,COUNT);System.arraycopy(ring.size,0,size,0,COUNT);}
        else if(changed||sizes){for(int i=0;i<COUNT;i++){x[i]+=(size[i]-ring.size[i])/2;y[i]+=(size[i]-ring.size[i])/2;size[i]=ring.size[i];}}
        BubbleGeometry.fit(x,y,size,mask,safe.left,safe.top,safe.right,safe.bottom);System.arraycopy(desired,0,requested,0,COUNT);generation=gen;positioned=true;
        for(Bubble b:bubbles)if(b!=null)b.tracking=false;savePositions();}
    private void savePositions(){int group=positionGroup;String p="group."+group+".";SharedPreferences.Editor e=prefs.edit().putInt(p+POSITION_GENERATION,generation);for(int i=0;i<COUNT;i++)e.putInt(p+"x"+i,x[i]).putInt(p+"y"+i,y[i]);e.apply();}
    @SuppressWarnings("deprecation") private Rect readSafeBounds(){Display d=wm.getDefaultDisplay();android.util.DisplayMetrics m=new android.util.DisplayMetrics();d.getRealMetrics(m);int rot=d.getRotation();
        if(screenWidth!=m.widthPixels||screenHeight!=m.heightPixels||rotation!=rot){screenWidth=Math.max(1,m.widthPixels);screenHeight=Math.max(1,m.heightPixels);rotation=rot;haveInsets=false;}
        int l=0,t, r=0,b=0;if(haveInsets){l=insetLeft;t=insetTop;r=insetRight;b=insetBottom;}else{t=dim("status_bar_height",dp(24));if(screenWidth>screenHeight)r=dim("navigation_bar_width",dp(24));else b=dim("navigation_bar_height",dp(24));}
        int margin=dp(4);return new Rect(limit(l+margin,0,screenWidth-1),limit(t+margin,0,screenHeight-1),Math.max(1,screenWidth-r-margin),Math.max(1,screenHeight-b-margin));}
    private int dim(String name,int fallback){int id=ctx.getResources().getIdentifier(name,"dimen","android");return id==0?fallback:ctx.getResources().getDimensionPixelSize(id);}
    @SuppressWarnings("deprecation") private void onInsets(WindowInsets wi){int l,t,r,b;if(Build.VERSION.SDK_INT>=30){android.graphics.Insets in=wi.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());l=in.left;t=in.top;r=in.right;b=in.bottom;}
        else{l=wi.getSystemWindowInsetLeft();t=wi.getSystemWindowInsetTop();r=wi.getSystemWindowInsetRight();b=wi.getSystemWindowInsetBottom();}
        if(haveInsets&&l==insetLeft&&t==insetTop&&r==insetRight&&b==insetBottom)return;haveInsets=true;insetLeft=l;insetTop=t;insetRight=r;insetBottom=b;requestRelayout();}
    private void requestRelayout(){if(relayoutPosted)return;relayoutPosted=true;main.post(()->{relayoutPosted=false;for(Bubble b:bubbles)if(b!=null){render(lastData,lastStatus,false,lastExample);break;}});}
    private void updateWindows(int mask){try{for(int i=0;i<COUNT;i++)if((mask&(1<<i))!=0&&bubbles[i]!=null){windows[i].x=x[i];windows[i].y=y[i];wm.updateViewLayout(bubbles[i],windows[i]);}}
        catch(RuntimeException e){hide();failed=true;}}
    private int[] sequence(){int group=prefs.getInt("activeGroup",0),mask=prefs.getInt("group."+group+".mask",prefs.getInt("mask",ALL))&ALL;String raw=prefs.getString("group."+group+".order","");boolean[] used=new boolean[COUNT];int[] a=new int[Integer.bitCount(mask)];int n=0;
        if(!raw.isEmpty())for(String part:raw.split(","))try{int i=Integer.parseInt(part);if(i>=0&&i<COUNT&&(mask&(1<<i))!=0&&!used[i]){a[n++]=i;used[i]=true;}}catch(NumberFormatException ignored){}
        for(int i=0;i<COUNT;i++)if((mask&(1<<i))!=0&&!used[i])a[n++]=i;return a;}
    private int[] placementOrder(int[] visible){boolean[] used=new boolean[COUNT];int[] all=new int[COUNT];int n=0;for(int i:visible)if(i>=0&&i<COUNT&&!used[i]){all[n++]=i;used[i]=true;}for(int i=0;i<COUNT;i++)if(!used[i])all[n++]=i;return all;}
    private void scheduleCarousel(){carouselHandler.removeCallbacks(rotate);int group=prefs.getInt("activeGroup",0);String p="group."+group+".";if(!prefs.getBoolean(p+"carousel",false))return;int[] seq=sequence();if(seq.length<2)return;int m=seq[Math.max(0,Math.min(carouselIndex,seq.length-1))];carouselHandler.postDelayed(rotate,limit(prefs.getInt(p+"seconds"+m,3),1,60)*1000L);}
    private void ensureLock(){if(lockView==null){lockView=new TextView(ctx);lockView.setGravity(Gravity.CENTER);lockView.setTextSize(16);lockView.setBackground(new GradientDrawable(){ {setColor(0xdd102c33);setShape(GradientDrawable.OVAL);} });lockView.setOnClickListener(v->{prefs.edit().putBoolean("locked",!prefs.getBoolean("locked",false)).apply();updateLock();});lockView.setContentDescription("锁定或解锁浮窗移动");lockWindow=new WindowManager.LayoutParams(dp(32),dp(32),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);lockWindow.gravity=Gravity.TOP|Gravity.LEFT;try{wm.addView(lockView,lockWindow);}catch(RuntimeException e){lockView=null;lockWindow=null;throw e;}}
        updateLock();lockWindow.x=Math.max(safe.left,safe.right-dp(38));lockWindow.y=safe.top;try{wm.updateViewLayout(lockView,lockWindow);}catch(RuntimeException ignored){}}
    private void updateLock(){if(lockView!=null){boolean locked=prefs.getBoolean("locked",false);lockView.setText(locked?"▣":"◈");lockView.setTextColor(locked?0xffffd76a:Color.WHITE);}}
    private void removeLock(){if(lockView!=null){try{wm.removeViewImmediate(lockView);}catch(RuntimeException ignored){}lockView=null;lockWindow=null;}}
    private final class Bubble extends View{
        final int index;int metric;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Matrix matrix=new Matrix();Bitmap bitmap;BitmapShader shader;String imagePath="",value="—",status="";int bg=DARK,fg=MINT,font=16;boolean shadow=true,tracking,dragging;
        float downX,downY;int[] startX=new int[COUNT],startY=new int[COUNT];int dragMask;boolean longFired;long lastTap;
        final Runnable longPress=()->{if(tracking&&!dragging){longFired=true;AudioDeck.toggle(ctx,metric);}};
        final Runnable delayedClick=()->performClick();
        Bubble(int i){super(ctx);index=i;setOnClickListener(v->{try{ctx.startActivity(new Intent(ctx,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));}catch(RuntimeException ignored){}});}
        @Override public WindowInsets onApplyWindowInsets(WindowInsets wi){onInsets(wi);return super.onApplyWindowInsets(wi);}
         void restyle(boolean reload){bg=prefs.getInt("bg"+metric,DARK);fg=prefs.getInt("fg"+metric,MINT);font=limit(prefs.getInt("font"+metric,16),10,28);shadow=prefs.getBoolean("shadow"+metric,true);
             String path=prefs.getString("image"+metric,"");if(path==null)path="";if(reload||!path.equals(imagePath)){releaseImage();imagePath=path;bitmap=loadPrivateBitmap(path);if(bitmap!=null)shader=new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);}}
        void releaseImage(){paint.setShader(null);shader=null;if(bitmap!=null){bitmap.recycle();bitmap=null;}imagePath="";}
        @Override protected void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);requestRelayout();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float d=Math.min(getWidth(),getHeight()),cx=getWidth()/2f,cy=getHeight()/2f,rad=Math.max(0,d/2f-.5f);
            paint.clearShadowLayer();paint.setShader(null);paint.setColor(bg);c.drawCircle(cx,cy,rad,paint);
            if(shader!=null&&bitmap!=null){float s=Math.max(d/bitmap.getWidth(),d/bitmap.getHeight());matrix.setScale(s,s);matrix.postTranslate(cx-bitmap.getWidth()*s/2,cy-bitmap.getHeight()*s/2);shader.setLocalMatrix(matrix);paint.setShader(shader);paint.setAlpha(255);c.drawCircle(cx,cy,rad,paint);paint.setShader(null);paint.setColor(0x30000000);c.drawCircle(cx,cy,rad,paint);}
            paint.setColor(fg);paint.setTypeface(Typeface.create("sans-serif-medium",0));paint.setTextAlign(Paint.Align.CENTER);if(shadow)paint.setShadowLayer(Math.max(1,d*.022f),0,Math.max(1,d*.01f),0xe0000000);
             float base=font*getResources().getDisplayMetrics().scaledDensity*Math.min(1.7f,d/dp(72));draw(c,Protocol.labels[metric],cx,cy-d*.235f,Math.min(base*.66f,d*.155f),d*.77f);
             draw(c,value,cx,cy+(status.isEmpty()?.015f:-.025f)*d,Math.min(base*1.2f,d*.28f),d*.86f);draw(c,Protocol.units[metric],cx,cy+d*(status.isEmpty()?.25f:.17f),Math.min(base*.65f,d*.14f),d*.75f);
            if(!status.isEmpty())draw(c,status,cx,cy+d*.325f,Math.min(base*.48f,d*.105f),d*.65f);paint.clearShadowLayer();}
        void draw(Canvas c,String s,float cx,float cy,float ts,float width){paint.setTextSize(Math.max(1,ts));float measured=paint.measureText(s);if(measured>width&&measured>0)paint.setTextSize(paint.getTextSize()*width/measured);Paint.FontMetrics fm=paint.getFontMetrics();c.drawText(s,cx,cy-(fm.ascent+fm.descent)/2,paint);}
        @Override public boolean onTouchEvent(MotionEvent e){switch(e.getActionMasked()){
             case MotionEvent.ACTION_DOWN:float dx=e.getX()-getWidth()/2f,dy=e.getY()-getHeight()/2f,rad=Math.min(getWidth(),getHeight())/2f;if(dx*dx+dy*dy>rad*rad)return false;
                 tracking=true;dragging=false;longFired=false;downX=e.getRawX();downY=e.getRawY();int group=prefs.getInt("activeGroup",0);String prefix="group."+group+".";int mask=prefs.getInt(prefix+"mask",prefs.getInt("mask",ALL))&ALL;dragMask=prefs.getBoolean("locked",false)?0:prefs.getBoolean("groupMove",true)?currentCarousel?1:mask:1<<index;System.arraycopy(x,0,startX,0,COUNT);System.arraycopy(y,0,startY,0,COUNT);main.postDelayed(longPress,ViewConfiguration.getLongPressTimeout());return true;
            case MotionEvent.ACTION_POINTER_DOWN:if(tracking&&dragging)savePositions();tracking=false;return true;
             case MotionEvent.ACTION_MOVE:if(tracking){if(Math.abs(e.getRawX()-downX)+Math.abs(e.getRawY()-downY)>touchSlop)main.removeCallbacks(longPress);move(e);}return true;
             case MotionEvent.ACTION_UP:if(tracking){main.removeCallbacks(longPress);move(e);if(dragging)savePositions();else if(!longFired){long now=android.os.SystemClock.elapsedRealtime();if(currentCarousel){if(now-lastTap<350){main.removeCallbacks(delayedClick);AudioDeck.skip(ctx);lastTap=0;}else{lastTap=now;main.postDelayed(delayedClick,350);}}else performClick();}}tracking=false;return true;
             case MotionEvent.ACTION_CANCEL:main.removeCallbacks(longPress);if(tracking&&dragging)savePositions();tracking=false;return true;default:return true;}}
        void move(MotionEvent e){int dx=Math.round(e.getRawX()-downX),dy=Math.round(e.getRawY()-downY);dragging|=(long)dx*dx+(long)dy*dy>(long)touchSlop*touchSlop;if(!dragging)return;
             if(dragMask==0)return;int minDx=Integer.MIN_VALUE,maxDx=Integer.MAX_VALUE,minDy=Integer.MIN_VALUE,maxDy=Integer.MAX_VALUE;
            for(int i=0;i<COUNT;i++)if((dragMask&(1<<i))!=0){minDx=Math.max(minDx,safe.left-startX[i]);maxDx=Math.min(maxDx,safe.right-size[i]-startX[i]);minDy=Math.max(minDy,safe.top-startY[i]);maxDy=Math.min(maxDy,safe.bottom-size[i]-startY[i]);}
            dx=limit(dx,minDx,Math.max(minDx,maxDx));dy=limit(dy,minDy,Math.max(minDy,maxDy));for(int i=0;i<COUNT;i++)if((dragMask&(1<<i))!=0){x[i]=startX[i]+dx;y[i]=startY[i]+dy;}updateWindows(dragMask);}
    }
    private Bitmap loadPrivateBitmap(String path){if(path.isEmpty())return null;try{File file=new File(path).getCanonicalFile(),root=new File(ctx.getApplicationInfo().dataDir).getCanonicalFile();if(!file.getPath().startsWith(root.getPath()+File.separator)||!file.isFile()||file.length()>16L*1024*1024)return null;
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getPath(),o);if(o.outWidth<=0||o.outHeight<=0||(long)o.outWidth*o.outHeight>100_000_000L)return null;int sample=1;while((o.outWidth+(long)sample-1)/sample>512||(o.outHeight+(long)sample-1)/sample>512)sample*=2;o.inJustDecodeBounds=false;o.inSampleSize=sample;o.inPreferredConfig=Bitmap.Config.ARGB_8888;Bitmap decoded=BitmapFactory.decodeFile(file.getPath(),o);if(decoded!=null&&(decoded.getWidth()>512||decoded.getHeight()>512)){decoded.recycle();return null;}return decoded;
        }catch(Exception|OutOfMemoryError ex){return null;}}
}

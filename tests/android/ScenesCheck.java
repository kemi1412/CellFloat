package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.view.inspector.WindowInspector;
import android.widget.*;
import android.graphics.*;
import android.provider.Settings;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/** Disposable Android 13 emulator, preview2 only. No live GPS, board, photo or contacts. */
public final class ScenesCheck extends Instrumentation {
    int checks;
    private Main app;
    private Overlay service;
    private PanelEditor edit;
    private Context c;
    private SharedPreferences prefs,d;
    private File dir;
    private void verify(boolean ok,String what){
        if(!ok)throw new AssertionError(what);
        checks++;
    }
    private void main(Runnable action){
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw new AssertionError(error.get());
    }
    private void await(String what,BooleanSupplier ready){
        long until=SystemClock.elapsedRealtime()+60000;
        boolean[] result={false};
        do{
            main(()->result[0]=ready.getAsBoolean());
            if(result[0])break;
            SystemClock.sleep(200);
        }while(SystemClock.elapsedRealtime()<until);
        verify(result[0],what);
    }
    private void step(String label){
        Bundle b=new Bundle();b.putString("stream","\n"+label+"\n");sendStatus(0,b);
    }
    private boolean background,checkReflow,checkRotation;
    @Override public void onCreate(Bundle args){
        super.onCreate(args);
        background=args!=null&&"1".equals(args.getString("background"));
        checkReflow=args!=null&&"1".equals(args.getString("reflow"));
        checkRotation=args!=null&&"1".equals(args.getString("rotation"));
        start();
    }

    private int dataWindows(){
        int count=0;
        for(View v:WindowInspector.getGlobalWindowViews())
            if(v.isAttachedToWindow()&&v.getClass().getName().endsWith("FloatBar$Bubble"))count++;
        return count;
    }
    private void save(String name,Bitmap b)throws IOException{
        try(FileOutputStream file=new FileOutputStream(new File(dir,name+".png"))){
            verify(b.compress(Bitmap.CompressFormat.PNG,100,file),"write "+name);
        }finally{b.recycle();}
        step(name);
    }
    private void sample(String label)throws Exception{
        final Bitmap[] bit={null};
        main(()->{
            Dashboard.Stage s=edit.stage;
            int w=(int)s.w,h=(int)s.h;
            Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(result);canvas.translate(-s.left,-s.top);
            s.draw(canvas);bit[0]=result;
            verify(s.activeMask==(DashLayout.DATA_FIELDS|(1<<DashLayout.DATE)),"all readings and clock");
            for(int i=0;i<DashLayout.DATE;i++)verify(s.boxes[i]!=null,"default metric "+i);
            verify(s.sky.image!=null&&s.boxes[8]!=null&&s.boxes[11]!=null,"picture, speed and time");
        });
        save(label,bit[0]);
    }
    private void homeShot(String name)throws Exception{
        SystemClock.sleep(1200);
        final Bitmap[] bit={null};
        main(()->{
            View root=app.getWindow().getDecorView();
            bit[0]=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(bit[0]));
        });
        save(name,bit[0]);
    }
    private void pick(int line,int id){
        FloatHandle tab=service.bar.tab;
        verify(tab!=null&&tab.performLongClick()&&tab.sheet!=null,"open menu");
        ((LinearLayout)tab.sheet.getChildAt(line)).getChildAt(id).performClick();
    }
    private void tapTab(){
        View tab=service.bar.tab;
        if(!background){tab.performClick();return;}
        long now=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent e=MotionEvent.obtain(now,now+action*48L,action,tab.getWidth()*.65f,tab.getHeight()*.5f,0);
            try{verify(tab.dispatchTouchEvent(e),"edge touch "+action);}finally{e.recycle();}
        }
    }
    private ListView menuList(View view){
        if(view instanceof ListView)return (ListView)view;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++){
                ListView found=menuList(group.getChildAt(i));if(found!=null)return found;
            }
        }
        return null;
    }
    private ListView modeList(){
        for(View root:WindowInspector.getGlobalWindowViews()){
            ListView list=menuList(root);
            if(list!=null&&list.isShown()&&list.getCount()==4&&list.getChildCount()>1)return list;
        }
        return null;
    }
    /** Comparison sheet drawn by the same sample View that is on the settings page. */
    private void styles()throws Exception{
        Bitmap b=Bitmap.createBitmap(1264,1352,Bitmap.Config.ARGB_8888);
        main(()->{
            Canvas canvas=new Canvas(b);canvas.drawColor(0xff080f1b);
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(FloatSkin.bold);paint.setTextSize(41);paint.setColor(Color.WHITE);
            canvas.drawText("BMS Float   /   悬浮窗主题",48,69,paint);
            paint.setTextSize(26);paint.setColor(0xffafc5db);paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText("样式预览  ·  示例读数",1216,66,paint);
            paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(28);
            for(int m=0;m<2;m++)canvas.drawText(OverlayPreview.name(m),334+m*596,129,paint);
            OverlayPreview sample=new OverlayPreview(app);
            sample.layout(0,0,572,218);
            String key=app.groupPrefix();
            for(int n=0;n<FloatSkin.COUNT;n++){
                prefs.edit().putInt("skin",n).apply();
                int y=199+n*297;
                paint.setTextAlign(Paint.Align.LEFT);paint.setColor(n==1?0xffbbdeff:FloatSkin.accent[n]);
                canvas.drawText(FloatSkin.name(n),48,y-18,paint);
                for(int m=0;m<2;m++){
                    OverlayPreview.choose(prefs,key,m);
                    canvas.save();canvas.translate(48+m*596,y);sample.draw(canvas);canvas.restore();
                }
            }
            prefs.edit().remove("skin").apply();OverlayPreview.choose(prefs,key,OverlayPreview.TILES);
        });
        save("styles",b);
    }
    private void migration(){
        d.edit().putBoolean("wide.0.3.on",false).putInt("wide.0.1.ink",0xffcc4422)
            .putInt("portrait",3).putBoolean("tall.3.8.on",false).commit();
        verify(DashFields.style(d,true)==4&&DashFields.count(d,true)==10,"inherit implicit Daily manual choices");
        verify(d.getInt("wide.4.1.ink",0)==0xffcc4422&&!d.getBoolean("wide.0.3.on",true),"keep edits and original");
        verify(DashFields.style(d,false)==3&&DashFields.count(d,false)==4,"explicit preset kept");
        d.edit().clear().commit();
    }
    private View allButton(){
        for(View root:WindowInspector.getGlobalWindowViews()){
            View b=root.findViewById(android.R.id.button3);
            if(b!=null&&b.isShown()&&b.getWidth()>0)return b;
        }
        return null;
    }
    private void checkCells(int readings){
        Dashboard.Stage s=edit.stage;
        int expected=readings|(1<<DashLayout.DATE);
        verify(s.activeMask==expected,"visible rows "+s.activeMask+" vs "+expected);
        for(int i=0;i<16;i++){
            RectF box=s.boxes[i];
            verify((box!=null)==((expected&(1<<i))!=0),"present "+i);
            if(box==null)continue;
            verify(box.width()>0&&box.height()>0&&box.left>=-.01f&&box.top>=-.01f&&box.right<=s.w+.01f&&box.bottom<=s.h+.01f,"field bounds "+i);
            for(int j=0;j<i;j++)if(s.boxes[j]!=null)
                verify(!RectF.intersects(box,s.boxes[j]),"overlapping fields "+i+" and "+j);
        }
    }
    private Bitmap capture(int mode,int mask){
        final Bitmap[] result={null};
        main(()->{
            Dashboard.Stage s=edit.stage;
            edit.previewMode=mode;
            Bitmap b=Bitmap.createBitmap((int)s.w,(int)s.h,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(b);canvas.translate(-s.left,-s.top);s.draw(canvas);
            checkCells(mask);result[0]=b;
        });
        return result[0];
    }
    private void compare(String filename,int theme)throws Exception{
        main(()->edit.theme=theme);
        boolean landscape=edit.wide;
        int w=(int)edit.stage.w,h=(int)edit.stage.h;
        int stepX=w+24,stepY=h+76;
        Bitmap panel=Bitmap.createBitmap(landscape?w+48:stepX*3+24,landscape?stepY*3+24:stepY+24,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(panel);c.drawColor(0xff080f1b);
        Paint header=new Paint(Paint.ANTI_ALIAS_FLAG);header.setTypeface(FloatSkin.medium);header.setTextSize(25);
        int[] modes={DashLayout.FULL,DashLayout.BMS_ONLY,DashLayout.GPS_ONLY};
        int[] mask={2047,63,1792};
        String[] text={"全部 11 项","仅保护板  ·  6 项","仅 GPS  ·  3 项"};
        RectF initial=null;
        for(int i=0;i<3;i++){
            Bitmap shot=capture(modes[i],mask[i]);
            int x=24+(landscape?0:stepX*i),y=landscape?stepY*i:0;
            header.setTextAlign(Paint.Align.LEFT);header.setColor(0xffe9f7ff);
            c.drawText(text[i],x,y+53,header);
            header.setColor(0xff94cfe3);header.setTextAlign(Paint.Align.RIGHT);
            c.drawText("示例读数",x+w,y+53,header);
            c.drawBitmap(shot,x,y+76,null);
            if(i==0)initial=new RectF(edit.stage.boxes[8]);
            if(i==2){
                RectF gps=edit.stage.boxes[8];
                verify(gps.width()*gps.height()>initial.width()*initial.height(),"larger GPS area");
            }
            shot.recycle();
        }
        String temporary=edit.stage.scaleKey(8);
        main(()->d.edit().putInt(temporary,82).apply());
        Bitmap restored=capture(DashLayout.FULL,2047);restored.recycle();
        verify(initial.equals(edit.stage.boxes[8])&&!temporary.equals(edit.stage.scaleKey(8)),"full geometry restored");
        main(()->d.edit().remove(temporary).apply());
        save(filename,panel);
    }
    private void reflow()throws Exception{
        migration();
        app=(Main)startActivitySync(new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        await("home",()->app.resumed&&app.hasWindowFocus());
        main(()->{
            app.showTab(3);app.previewDirections[Dashboard.LAND].performClick();
            verify(app.dashMetrics.getText().toString().contains("11 / 11"),"11 on main");
            verify(DashFields.count(d,false)==11,"portrait default");
            d.edit().putBoolean("wide.4.3.on",false).apply();app.refreshThemes();
            verify(app.dashMetrics.getText().toString().contains("10 / 11"),"count follows selections");
            verify(app.dashMetrics.performClick(),"open checklist");
        });
        await("select all button",()->allButton()!=null);
        main(()->allButton().performClick());
        await("all selected",()->DashFields.count(d,true)==11&&app.hasWindowFocus());
        main(()->{app.skyTile.performClick();app.editor();});
        await("full landscape",()->Dashboard.foreground instanceof PanelEditor&&Dashboard.foreground.stage.w>Dashboard.foreground.stage.h&&Dashboard.foreground.stage.sky.image!=null);
        main(()->edit=(PanelEditor)Dashboard.foreground);
        save("all-wide",capture(DashLayout.FULL,2047));
        compare("orbit-wide",0);compare("sky-wide",8);
        main(()->edit.previewDirection(Dashboard.TALL));
        await("portrait",()->!edit.wide&&edit.stage.w>0&&edit.stage.h>edit.stage.w&&edit.theme==8);
        compare("sky-tall",8);
        capture(DashLayout.OFFLINE,0).recycle();
        main(()->prefs.edit().putBoolean(DisplayPolicy.KEEP,true).apply());
        capture(DashLayout.LIVE,2047).recycle();
        main(()->prefs.edit().putBoolean(DisplayPolicy.KEEP,false).apply());
        capture(DashLayout.LIVE,0).recycle();
        main(()->{verify(Monitor.active==null&&Overlay.active==null,"no real connection");edit.finish();});
        await("back from dashboard",()->app.resumed&&Modes.panels==0);
    }
    private boolean inDirection(boolean wide){
        Dashboard panel=Dashboard.foreground;
        return panel!=null&&panel.visible&&panel.hasWindowFocus()&&panel.stage.w>0&&panel.stage.h>0&&
            panel.wide==wide&&(panel.stage.w>panel.stage.h)==wide&&panel.theme==2;
    }
    private void sensor(String command,Dashboard panel,boolean landscape){
        step(command);
        await(command,()->inDirection(landscape));
        main(()->{
            verify(panel==Dashboard.foreground,"same dashboard instance");
            verify(panel.getRequestedOrientation()==android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR,"automatic orientation");
            verify(panel.stage.activeMask==4095,"clock and eleven slots after turning");
        });
        step(command+"_DONE");
    }
    private List<Rect> positions(){
        List<Rect> cards=new ArrayList<>();
        for(View view:WindowInspector.getGlobalWindowViews()){
            if(!view.isAttachedToWindow()||!view.getClass().getName().endsWith("FloatBar$Bubble"))continue;
            WindowManager.LayoutParams lp=(WindowManager.LayoutParams)view.getLayoutParams();
            cards.add(new Rect(lp.x,lp.y,lp.x+lp.width,lp.y+lp.height));
        }
        return cards;
    }
    private int checkPacked(int expected,int centre){
        List<Rect> cards=positions();
        verify(cards.size()==expected,"window count "+cards.size()+" expected "+expected);
        verify(service.bar.order[0]==centre,"first metric "+centre);
        int gap=Integer.MAX_VALUE;
        Rect union=new Rect();for(Rect r:cards)union.union(r);
        boolean filled=false;
        for(Rect a:cards){
            if(a.contains(union.centerX(),union.centerY()))filled=true;
            for(Rect b:cards)if(a!=b){
                verify(!Rect.intersects(a,b),"distinct touch areas");
                gap=Math.min(gap,Math.max(Math.max(a.left-b.right,b.left-a.right),Math.max(a.top-b.bottom,b.top-a.bottom)));
            }
        }
        verify(filled,"centre occupied");
        return gap;
    }
    private void comparisons(String name,boolean spacing)throws Exception{
        int w=706,h=690;
        Bitmap b=Bitmap.createBitmap(2*w+72,h+104,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);canvas.drawColor(0xff080e19);
        main(()->{
            String base=app.groupPrefix()+app.axis();
            Paint caption=new Paint(Paint.ANTI_ALIAS_FLAG);
            caption.setTextSize(30);caption.setTypeface(FloatSkin.medium);
            for(int j=0;j<2;j++){
                int layout=spacing||j==0?4:0;
                int gap=spacing?(j==0?0:24):6;
                prefs.edit().putInt(base+"layout",layout).putInt(base+"gap",gap).apply();
                canvas.save();canvas.translate(24+j*(w+24),0);
                caption.setTextAlign(Paint.Align.LEFT);caption.setColor(0xffe3f4ff);
                canvas.drawText(spacing?"间距  "+gap+" dp":j==0?"圆形密排":"空心环形",0,54,caption);
                caption.setTextAlign(Paint.Align.RIGHT);caption.setColor(0xff9cb7cb);
                canvas.drawText("示例读数",w,54,caption);
                canvas.translate(0,80);app.placement.drawSample(canvas,w,h);canvas.restore();
            }
            prefs.edit().putInt(base+"layout",4).remove(base+"gap").apply();
        });
        save(name,b);
    }
    private void rotation()throws Exception{
        d.edit().putBoolean("upright",true).putInt("land.theme",1).putInt("portrait.theme",2).commit();
        prefs.edit().putInt("group.0.layout",1).putInt("group.0.wide.layout",1)
            .putInt("group.1.layout",0).putInt("group.1.wide.layout",1).putInt("group.1.wide.layoutGeneration",2)
            .putInt("group.2.layout",1).putInt("group.2.bubbleLayoutGeneration",0).putInt("group.2.x0",104).commit();
        PlacementPreview.defaults(prefs,3);
        verify(prefs.getInt("group.0.layout",-1)==4&&prefs.getInt("group.0.wide.layout",-1)==4,"old untouched groups");
        verify(prefs.getInt("group.1.layout",-1)==0&&prefs.getInt("group.1.wide.layout",-1)==1,"explicit layouts");
        verify(prefs.getInt("group.2.layout",-1)==1&&prefs.getInt("group.2.x0",-1)==104,"manual coordinates");
        prefs.edit().clear().putInt("language",1).putBoolean("notice4",true).putBoolean("gpsEnabled",false)
            .putBoolean(DisplayPolicy.KEEP,true).commit();
        app=(Main)startActivitySync(new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        await("main screen",()->app.resumed&&app.hasWindowFocus());
        main(()->{
            verify(PlacementPreview.layout(prefs,"group.0.")==4&&PlacementPreview.layout(prefs,"group.0.wide.")==4,"fresh defaults");
            app.showTab(2);
        });
        homeShot("packed");
        comparisons("spacing",true);comparisons("samples",false);
        main(()->app.homeSwitch.performClick());
        await("eleven attached",()->Overlay.active!=null&&dataWindows()==11);
        main(()->{
            service=Overlay.active;
            checkPacked(11,8);
            app.adjustGap(0);
            int near=checkPacked(11,8);
            app.adjustGap(24);
            int far=checkPacked(11,8);
            verify(near<=1&&far>near+10,"gap applied on screen "+near+" to "+far);
            step("GAP_PX "+near+" "+far);
            app.refreshGroup();
            verify(app.gapControl.getProgress()==24&&prefs.getInt("group.0.wide.gap",-1)==-1,"portrait spacing");
            prefs.edit().putInt("group.0.mask",63).apply();service.draw(true);checkPacked(6,2);
            prefs.edit().putString("group.0.order","4,1,2").apply();service.draw(true);checkPacked(6,4);
            prefs.edit().putInt("group.0.mask",2047).remove("group.0.order").apply();service.draw(true);
        });
        // New overlay roots attach during the next traversal, after this UI callback returns.
        await("eleven restored",()->dataWindows()==11);
        main(()->{
            checkPacked(11,8);app.adjustGap(6);checkPacked(11,8);
            app.dashboard();
        });
        step("CARDS_OK");
        await("portrait startup",()->inDirection(false)&&Overlay.active==null);
        Dashboard panel=Dashboard.foreground;
        sensor("TURN_LEFT",panel,true);
        sensor("TURN_UP",panel,false);
        sensor("TURN_RIGHT",panel,true);
        sensor("TURN_BACK",panel,false);
        main(()->{verify(dataWindows()==0,"no double display");panel.finish();});
        await("home after turning",()->Modes.home!=null&&Modes.home.resumed&&Modes.panels==0);
        main(()->{
            app=Modes.home;app.previewDirections[Dashboard.LAND].performClick();app.editor();
        });
        await("temporary landscape preview",()->Dashboard.foreground instanceof PanelEditor&&inDirection(true));
        main(()->{
            edit=(PanelEditor)Dashboard.foreground;
            verify(edit.previewAxis==Dashboard.LAND,"fixed preview only");
            Modes.enter(edit,Dashboard.class);
        });
        await("live back to portrait",()->inDirection(false)&&!Dashboard.foreground.editor);
        main(()->{
            verify(Dashboard.foreground.getRequestedOrientation()==android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR,"no preview lock");
            verify(Monitor.active==null,"no hardware used");
        });
    }
    private void scenes()throws Exception{
        app=(Main)startActivitySync(new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        await("home",()->app.resumed&&app.hasWindowFocus());
        if(background){styles();return;}
        main(()->{app.showTab(3);app.previewDirections[Dashboard.LAND].performClick();app.skyTile.performClick();});
        await("theme",()->Dashboard.sharedTheme(d)==8&&app.skyTile.isSelected());
        homeShot("themes");
        main(app::editor);
        await("editor landscape",()->Dashboard.foreground instanceof PanelEditor&&Dashboard.foreground.stage.w>Dashboard.foreground.stage.h);
        main(()->{edit=(PanelEditor)Dashboard.foreground;edit.previewMode=DashLayout.FULL;edit.stage.invalidate();});
        await("image",()->edit.stage.sky.image!=null&&edit.stage.boxes[8]!=null);
        sample("dora-wide");
        main(()->edit.previewDirection(Dashboard.TALL));
        await("portrait",()->!edit.wide&&edit.stage.w>0&&edit.stage.h>edit.stage.w&&edit.theme==8);
        sample("dora-tall");
        main(()->{edit.finish();});
        await("back from editor",()->app.resumed&&Modes.panels==0&&app.hasWindowFocus());
        main(()->{app.showTab(2);app.formats[1].performClick();});
        homeShot("rail");
        main(()->app.formats[0].performClick());
        homeShot("tiles");
    }
    private void overlay()throws Exception{
        main(()->app.homeSwitch.performClick());
        await("handle",()->Overlay.active!=null&&Overlay.active.bar.tab!=null&&Overlay.active.bar.tab.getWidth()>0);
        main(()->{
            service=Overlay.active;
            verify(!service.bar.folded&&dataWindows()==0&&service.bar.effectiveMask==0,"no missing readings by default");
            app.keepSwitches.get(0).performClick();
            verify(app.keepSwitches.get(1).isChecked(),"shared switch");
        });
        await("eleven placeholders",()->service.bar.effectiveMask==2047&&dataWindows()==11);
        if(background){
            main(()->verify(app.moveTaskToBack(true),"send main task to background"));
            await("windows on desktop",()->!app.resumed&&!app.hasWindowFocus()&&dataWindows()==11);
            step("DESKTOP");
        }
        main(()->{
            verify(DisplayPolicy.available(service.bar.readings)==0,"no fake values");
            tapTab();
        });
        await("fold",()->service.bar.folded&&dataWindows()==0&&service.bar.lock==null&&service.bar.tab.isShown());
        main(()->{verify(Overlay.active==service,"same service");tapTab();});
        await("expand",()->dataWindows()==11&&service.bar.lock!=null);
        main(()->pick(0,1));
        await("rail",()->service.bar.merged&&dataWindows()==1&&service.bar.rail.count==11);
        main(()->{verify(service.bar.order.length==11,"all fields in one window");pick(0,2);});
        await("carousel",()->!service.bar.merged&&service.bar.currentCarousel&&dataWindows()==1);
        main(()->{pick(0,0);service.bar.tab.performClick();service.bar.tab.performClick();});
        await("rapid reversal",()->!service.bar.folded&&dataWindows()==11);
        main(()->{
            if(background)verify(!app.resumed&&Overlay.active==service,"stay on desktop");
            app.keepSwitches.get(1).performClick();verify(dataWindows()==0,"collapse restored");
        });
        step("OVERLAY_OK");
        main(()->pick(1,1));
        await("dashboard",()->Dashboard.foreground!=null&&Dashboard.foreground.visible&&Dashboard.foreground.hasWindowFocus()&&Dashboard.foreground.stage.w>0);
        main(()->{
            verify(Overlay.active==null&&dataWindows()==0&&Modes.panels==1,"exclusive dashboard");
            verify(Dashboard.foreground.stage.activeMask==(1<<DashLayout.DATE),"only available fields");
            if(background)verify(Dashboard.foreground.stage.performLongClick(),"long press dashboard");
            else Dashboard.foreground.switchToOverlay(OverlayPreview.RAIL);
        });
        if(background){
            await("display choices",()->modeList()!=null);
            main(()->{
                ListView list=modeList();
                verify(list.performItemClick(list.getChildAt(1),1,list.getItemIdAtPosition(1)),"choose rail from menu");
            });
        }
        await("direct handoff",()->Overlay.active!=null&&Modes.panels==0&&Overlay.active.bar.tab!=null&&Overlay.active.bar.tab.isShown());
        main(()->{
            verify(Dashboard.foreground==null&&!app.resumed&&Overlay.active.bar.merged,"no home bounce");
            verify(Monitor.active==null&&dataWindows()==0,"no extra sources");
            Modes.stopFloat(c);
        });
        await("no residual windows",()->Overlay.active==null&&dataWindows()==0);
    }
    private void restore(SharedPreferences target,Map<String,?> copy){
        SharedPreferences.Editor e=target.edit().clear();
        for(Map.Entry<String,?> pair:copy.entrySet()){
            Object v=pair.getValue();String k=pair.getKey();
            if(v instanceof Integer)e.putInt(k,(int)v);
            else if(v instanceof Float)e.putFloat(k,(float)v);
            else if(v instanceof Boolean)e.putBoolean(k,(boolean)v);
            else if(v instanceof Long)e.putLong(k,(long)v);
            else if(v instanceof String)e.putString(k,(String)v);
        }
        e.commit();
    }
    @Override public void onStart(){
        c=getTargetContext();prefs=c.getSharedPreferences("ui",0);d=Weather.prefs(c);
        Map<String,?> old=prefs.getAll(),dash=d.getAll();
        boolean setup=false;
        Bundle result=new Bundle();int code=Activity.RESULT_CANCELED;
        try{
            verify(Build.VERSION.SDK_INT>=29&&Build.HARDWARE.startsWith("ranchu")&&c.getPackageName().equals("cn.cellfloat.monitor.preview2"),"emulator only");
            verify(!c.getSystemService(KeyguardManager.class).isKeyguardLocked()&&Settings.canDrawOverlays(c),"unlock and grant overlays");
            verify("[]".equals(prefs.getString("deviceHistory","[]"))&&!prefs.getBoolean("float",false)&&!d.contains("city"),"use fresh test app");
            setup=true;dir=c.getExternalFilesDir(null);verify(dir!=null,"test storage");
            prefs.edit().clear().putInt("language",1).putBoolean("notice4",true).putBoolean("gpsEnabled",false).commit();
            d.edit().clear().commit();
            if(checkRotation)rotation();else if(checkReflow)reflow();else{scenes();overlay();}
            result.putString("stream","\n"+checks+" Android 0.8 scene checks passed\n");code=Activity.RESULT_OK;
        }catch(Throwable t){result.putString("stream",android.util.Log.getStackTraceString(t));}
        finally{
            if(setup){
                main(()->{
                    Modes.stopFloat(c);
                    if(Dashboard.foreground!=null)Dashboard.foreground.finish();
                    if(app!=null&&!app.isFinishing())app.finish();
                });
                restore(d,dash);restore(prefs,old);
            }
            finish(code,result);
        }
    }
}

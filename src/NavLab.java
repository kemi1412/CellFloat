package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.display.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Ordinary preview and opt-in interactive Shizuku window. */
final class NavLab extends FrameLayout implements TextureView.SurfaceTextureListener {
    static boolean secondary(Dashboard a){
        return a.getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS);
    }
    static void open(Dashboard a){
        if(a.lockPanel||a.editor||!a.visible)return;
        if(a.lab!=null&&a.lab.compact){
            NavLab current=a.lab;
            new AlertDialog.Builder(a)
                .setTitle(current.status.getText())
                .setItems(new String[]{current.fused?"切换独立小窗":"恢复融合布局",t("地图主题色浓度","Map tint"),"重置速表大小和位置","信息卡合并","重置融合地图位置和高度","调整地图位置与高度","收起地图",t("骑行视图 · 融合模式","Ride view · Fusion"),a.p.getBoolean("navFocus",false)?t("恢复地图上方特效","Restore map effects"):t("地图专注 · 特效避让","Map focus · keep effects clear")},(dialog,index)->{
                    if(current.closed)return;
                    if(index==8){
                        a.p.edit().putBoolean("navFocus",!a.p.getBoolean("navFocus",false)).apply();
                        if(a.panels!=null)a.panels.effects.invalidate();
                        if(a.stage.fx!=null)a.stage.fx.invalidate();
                        return;
                    }
                    if(index==7){current.profiles();return;}
                    if(index==6){if(!current.folded)current.fold();return;}
                    if(index==3){
                        new AlertDialog.Builder(a).setTitle("每框最多显示（同排相邻项）")
                            .setSingleChoiceItems(new String[]{"单独显示","2 项","3 项","4 项","整行"},Math.min(5,a.p.getInt("navGroup",1))-1,(d,i)->{
                                a.p.edit().putInt("navGroup",i+1).apply();a.stage.invalidate();d.dismiss();
                            }).show();return;
                    }
                    if(index==4){a.p.edit().remove("mapScaleW").remove("mapFYW").remove("mapScaleT").remove("mapFYT").apply();current.positionCard();return;}
                    if(index==5){if(current.active())current.showTools();else a.say("请先显示融合地图");return;}
                    if(index==1){current.pickTint();return;}
                    if(index==2){if(current.active())a.stage.flow.reset();else a.say("请先显示融合地图");return;}
                    current.configure(!current.fused);
                    current.folded=false;current.setVisibility(VISIBLE);current.resumeMap();
                })
                .setPositiveButton("显示小窗",(d,i)->{
                    if(current.closed||!current.folded)return;
                    current.folded=false;current.setVisibility(VISIBLE);current.resumeMap();
                })
                .setNeutralButton("送回手机并释放",(d,i)->current.close())
                .setNegativeButton(android.R.string.cancel,null).show();
            return;
        }
        if(a.lab!=null)a.lab.close();
        RideSheet sheet=new RideSheet(a,a.getSharedPreferences("ui",0).getBoolean("dark",true));
        LinearLayout list=sheet.body;
        AlertDialog d=sheet.dialog(t("导航实验室","Navigation lab"));
        d.setButton(AlertDialog.BUTTON_NEGATIVE,t("关闭","Close"),(v,i)->{});
        boolean overlay=Settings.canDrawOverlays(a);
        boolean amap=a.getPackageManager().getLaunchIntentForPackage(NavLaunch.PKG)!=null;
        NavAccess access=new NavAccess(a,sheet);
        sheet.note(list,t("请停车后操作。普通悬浮导航无需 Shizuku。","Adjust while parked. Map overlays work without Shizuku."));
        if(amap){
            sheet.section(t("仪表内打开高德","Amap in the dashboard"));
            list.addView(access,-1,-2);
            sheet.add(list,sheet.action(t("从首页打开高德","Open Amap home"),true,v->access.launch(d,false,false)));
            sheet.add(list,sheet.action(t("接续当前高德（实验）","Resume Amap (experimental)"),false,v->access.launch(d,false,true)));
            sheet.note(list,t("点地图下沿的三点调整或收起。收起后导航可能继续。","Use the three dots below the map to adjust or hide it. Guidance may continue."));
        }
        sheet.section(t("手机地图","Maps on this phone"));
        String[] names={t("高德地图","Amap"),t("百度地图","Baidu Maps"),t("腾讯地图","Tencent Maps")};
        int foundCount=0;
        for(int i=0;i<3;i++){
            String pkg=RouteNotice.PACKAGES[i];
            boolean found=a.getPackageManager().getLaunchIntentForPackage(pkg)!=null;
            if(!found)continue;
            foundCount++;
            sheet.add(list,sheet.text(names[i],sheet.ink,17,true));
            LinearLayout row=new LinearLayout(a);row.setOrientation(sheet.narrow?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
            Button[] choices={sheet.action(t("悬浮导航","Overlay"),false,v->{d.dismiss();a.openMap(pkg);}),
                sheet.action(t("试投仪表","Preview"),false,v->{d.dismiss();start(a,pkg);}),
                sheet.action(t("仅地图","Map only"),false,v->{d.dismiss();plain(a,pkg);})};
            for(Button b:choices){
                if(sheet.narrow)sheet.add(row,b);
                else {LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(row.getChildCount()!=0)lp.leftMargin=a.dp(8);row.addView(b,lp);}
            }
            sheet.add(list,row);
        }
        if(foundCount==0)sheet.note(list,t("未找到可打开的地图。请确认当前用户已安装高德、百度或腾讯地图，再重新打开此页。","No map launcher found. Check that Amap, Baidu Maps or Tencent Maps is installed for this user, then reopen this page."));
        else sheet.note(list,t("试投仅显示画面，选路线请回地图操作。","Preview is view-only. Choose routes in the map app."));
        sheet.add(list,sheet.action(t("悬浮设置","Overlay settings"),false,v->{d.dismiss();MapReadings.settings(a);}));
        if(!amap){sheet.section(t("高德内嵌与授权","Amap access"));list.addView(access,-1,-2);}
        LinearLayout diagnostics=new LinearLayout(a);diagnostics.setOrientation(LinearLayout.VERTICAL);
        diagnostics.setVisibility(View.GONE);diagnostics.setTag("nav.diagnostics");
        Button more=sheet.action(t("展开设备与测试工具","Show device & tests"),false,v->{
            boolean show=diagnostics.getVisibility()!=View.VISIBLE;
            diagnostics.setVisibility(show?View.VISIBLE:View.GONE);
            ((Button)v).setText(show?t("收起设备与测试工具","Hide device & tests"):t("展开设备与测试工具","Show device & tests"));
            if(show)diagnostics.post(()->sheet.scroll.smoothScrollTo(0,v.getTop()));
        });
        more.setTag("nav.toggle");sheet.add(list,more);sheet.add(list,diagnostics);
        sheet.note(diagnostics,Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE+"\n"
            +(secondary(a)?t("系统声明支持副屏","Secondary displays advertised"):t("系统未声明副屏能力","No secondary display feature"))
            +" · "+(overlay?t("已允许悬浮","Overlay allowed"):t("无悬浮权限","No overlay permission")));
        TextView last=sheet.text(a.p.getString("navLabResult",t("还没有试投记录","No preview yet")),sheet.muted,14,false);
        last.setTextIsSelectable(true);
        diagnostics.addView(last);
        sheet.add(diagnostics,sheet.action(t("增强模式 · 验证触控","Test enhanced touch"),false,v->access.launch(d,true,false)));
        sheet.add(diagnostics,sheet.action(t("检测虚拟屏与手势","Test display and gestures"),false,v->{d.dismiss();start(a,null);}));
        d.show();
    }
    static void plain(Dashboard a,String pkg){
        try{
            Intent i=a.getPackageManager().getLaunchIntentForPackage(pkg);
            if(i==null)throw new ActivityNotFoundException();
            a.startActivity(i);
        }catch(RuntimeException ex){a.say(t("地图启动失败","Cannot open map"));}
    }
    static void start(Dashboard a,String pkg){start(a,pkg,false,false);}
    static void start(Dashboard a,String pkg,boolean enhanced,boolean resume){
        if(a.lab!=null)a.lab.close();
        a.lab=new NavLab(a,pkg,enhanced,resume);
        if(a.panels!=null){
            a.panels.addView(a.lab,a.panels.indexOfChild(a.panels.effects),new FrameLayout.LayoutParams(-1,-1));
            if(a.lab.compact)a.panels.addView(a.lab.tools,a.panels.indexOfChild(a.panels.nowPlaying)+1);
        }
        else a.addContentView(a.lab,new FrameLayout.LayoutParams(-1,-1));
    }

    final Dashboard host;
    final String pkg;
    final LinearLayout card;
    final TextView status;
    final TextureView screen;
    final NavViewport view=new NavViewport();
    final Matrix matrix=new Matrix();
    VirtualDisplay display;
    Surface output;
    Presentation sample;
    final boolean enhanced,resume,compact;
    NavEngine engine;
    boolean closed,received,fused;
    final LinearLayout controls;
    TextView hide;
    View wash;
    int lastTint;
    private static final int[] TINT={0,6,12,20,26};
    private int tintLevel(){
        return host.p.getBoolean("mapTint",true)?Math.max(1,Math.min(4,host.p.getInt("mapTintLevel",2))):0;
    }
    private void pickTint(){
        String[] steps={t("地图原色","Original"),"2%",t("5% · 默认","5% · Default"),"8%","10%"};
        new AlertDialog.Builder(host).setTitle(t("地图主题色浓度","Map tint"))
            .setSingleChoiceItems(steps,tintLevel(),(dialog,i)->{
                host.p.edit().putBoolean("mapTint",i>0).putInt("mapTintLevel",i).apply();
                tint(host.accent());dialog.dismiss();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    void tint(int color){
        int level=tintLevel();
        int next=level==0?0:(color&0xffffff)|(TINT[level]<<24);
        if(wash==null||next==lastTint)return;
        lastTint=next;
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setColor(next);g.setCornerRadius(host.dp(10));
        if(next!=0)g.setStroke(host.dp(1),(color&0xffffff)|0x64000000);
        wash.setBackground(g);
        ((android.graphics.drawable.GradientDrawable)hide.getBackground()).setStroke(host.dp(1),color);
    }
    void profiles(){
        boolean wide=host.stage.w>host.stage.h;
        String key=wide?"navProfileW":"navProfileT";
        String[] names={t("跟随原仪表","Original dashboard"),t("通勤 · 电量、续航、里程、时钟","Commute · charge, range, trip, clock"),
            t("长途 · 里程、时长、能耗、天气","Tour · trip, duration, efficiency, weather"),t("电池 · 电压、电流、压差、功率","Battery · voltage, current, delta, power")};
        new AlertDialog.Builder(host).setTitle(wide?t("横屏骑行视图","Landscape ride view"):t("竖屏骑行视图","Portrait ride view"))
            .setSingleChoiceItems(names,host.p.getInt(key,0),(d,i)->{
                host.p.edit().putInt(key,i).apply();host.stage.invalidate();d.dismiss();
                host.say(t("仅筛选融合仪表已开启的项目","Filters enabled fields in Fusion only"));
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    boolean active(){return fused&&!closed&&!folded;}
    TextView moveBar,handle;
    LinearLayout tools;
    final Runnable fadeBar=()->tools.setVisibility(GONE);
    void showTools(){tools.setVisibility(VISIBLE);removeCallbacks(fadeBar);postDelayed(fadeBar,9000);}
    final Path mapHole=new Path();
    boolean covers(float x,float y){return active()&&x>=card.getLeft()&&x<card.getRight()&&y>=card.getTop()&&y<card.getBottom();}
    void cut(Canvas c){
        if(!active()||host.panels==null)return;
        float r=host.dp(10);mapHole.rewind();
        mapHole.addRoundRect(card.getLeft(),card.getTop(),card.getRight(),card.getBottom(),r,r,Path.Direction.CW);
        c.clipOutPath(mapHole);
    }
    float dragScale,dragY;String dragging;
    private NavFusion cachedGeometry;
    private int lastW,lastH;
    private float lastScale,lastY;
    NavFusion geometry(int w,int h){
        String k=w>h?"W":"T";
        float scale=k.equals(dragging)?dragScale:host.p.getFloat(w>h?"mapScaleW":"mapScaleT",1);
        float y=k.equals(dragging)?dragY:host.p.getFloat(w>h?"mapFYW":"mapFYT",-1);
        if(cachedGeometry==null||lastW!=w||lastH!=h||lastScale!=scale||lastY!=y){
            cachedGeometry=new NavFusion(w,h,scale,y);
            lastW=w;lastH=h;lastScale=scale;lastY=y;
        }
        return cachedGeometry;
    }
    void initBar(Dashboard a,FrameLayout viewport){
        handle=new TextView(a);handle.setText("•••");handle.setTextSize(13);
        handle.setGravity(Gravity.CENTER);handle.setTextColor(Color.WHITE);
        handle.setContentDescription(t("调节地图位置和高度","Map controls"));
        android.graphics.drawable.GradientDrawable tab=new android.graphics.drawable.GradientDrawable();
        tab.setColor(0x99081726);tab.setCornerRadius(a.dp(12));
        tab.setBounds(0,0,a.dp(40),a.dp(16));
        handle.setBackground(new android.graphics.drawable.InsetDrawable(tab,a.dp(4),a.dp(16),a.dp(4),a.dp(16)));
        handle.setOnClickListener(v->{if(tools.getVisibility()==VISIBLE)fadeBar.run();else showTools();});
        viewport.addView(handle,new LayoutParams(a.dp(48),a.dp(48),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
        handle.setOnLongClickListener(v->{
            String k=host.stage.w>host.stage.h?"W":"T";
            new AlertDialog.Builder(host).setTitle(t("复位当前方向地图？","Reset map for this orientation?"))
                .setPositiveButton(android.R.string.ok,(d,i)->{
                    if(!active())return;
                    host.p.edit().remove("mapScale"+k).remove("mapFY"+k).apply();positionCard();
                }).setNegativeButton(android.R.string.cancel,null).show();return true;
        });
        tools=new LinearLayout(a);
        moveBar=new TextView(a);moveBar.setText(t("↕ 移动","↕ Move"));moveBar.setTextSize(13);
        moveBar.setTextColor(Color.WHITE);moveBar.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
        shape.setColor(0xe0111b29);shape.setCornerRadius(a.dp(20));shape.setStroke(a.dp(1),a.accent());
        tools.setBackground(shape);tools.setVisibility(GONE);
        LayoutParams lp=new LayoutParams(a.dp(244),a.dp(48),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        if(a.panels==null)addView(tools,lp);else tools.setLayoutParams(lp);
        TextView size=new TextView(a);size.setText(t("↕ 高度","↕ Size"));size.setTextColor(Color.WHITE);size.setGravity(Gravity.CENTER);
        for(TextView item:new TextView[]{moveBar,size}){
            item.setMaxLines(2);
            item.setAutoSizeTextTypeUniformWithConfiguration(12,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        tools.addView(moveBar,new LinearLayout.LayoutParams(0,-1,1));tools.addView(size,new LinearLayout.LayoutParams(0,-1,1));
        OnTouchListener slide=new OnTouchListener(){
            float start,oy,scale;String axis;CharSequence caption;
            public boolean onTouch(View v,MotionEvent e){
                View s=host.stage;int l=s.getPaddingLeft(),t=s.getPaddingTop();
                int w=NavLab.this.getWidth()-l-s.getPaddingRight(),h=NavLab.this.getHeight()-t-s.getPaddingBottom();
                String k=w>h?"W":"T";
                if(w<32||h<32||e.getPointerCount()>1||e.getActionMasked()!=MotionEvent.ACTION_DOWN&&!k.equals(axis)){
                    if(axis!=null){((TextView)v).setText(caption);axis=dragging=null;positionCard();postDelayed(fadeBar,6000);}
                    return true;
                }
                switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    axis=k;caption=((TextView)v).getText();
                    removeCallbacks(fadeBar);start=e.getRawY();oy=card.getTop()-t;scale=host.p.getFloat("mapScale"+k,1);break;
                case MotionEvent.ACTION_MOVE:
                    if(dragging==null&&Math.abs(e.getRawY()-start)<ViewConfiguration.get(host).getScaledTouchSlop())break;
                    dragging=k;float dy=e.getRawY()-start;
                    dragScale=v==size?Math.max(.80f,Math.min(1.22f,scale+dy/new NavFusion(w,h).height)):scale;
                    dragY=Math.max(0,(oy+(v==size?0:dy))/h);
                    int percent=Math.round(100*(v==size?dragScale:geometry(w,h).y/(float)h));
                    ((TextView)v).setText(caption+" "+percent+"%");
                    positionCard();break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if(e.getActionMasked()==MotionEvent.ACTION_UP&&k.equals(dragging)){
                        NavFusion f=geometry(w,h);host.p.edit().putFloat("mapScale"+k,dragScale).putFloat("mapFY"+k,f.y/(float)h).apply();
                    }
                    ((TextView)v).setText(caption);axis=dragging=null;positionCard();postDelayed(fadeBar,6000);break;
                }
                return true;
            }
        };
        moveBar.setOnTouchListener(slide);size.setOnTouchListener(slide);
    }
    void configure(boolean enabled){
        tools.setVisibility(GONE);
        fused=enabled;
        handle.setVisibility(enabled?VISIBLE:GONE);
        setTranslationZ(enabled?-1f:0f);
        controls.setVisibility(enabled?GONE:VISIBLE);hide.setVisibility(enabled?VISIBLE:GONE);
        card.setClipToOutline(enabled);
        if(enabled){
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
            bg.setColor(0xff111622);bg.setCornerRadius(host.dp(10));card.setBackground(bg);
        }else card.setBackgroundColor(0xff0a1d2d);
        host.stage.flow.cancel();host.stage.invalidate();positionCard();
    }
    protected void onVisibilityChanged(View v,int state){
        super.onVisibilityChanged(v,state);if(host!=null&&host.stage!=null)host.stage.invalidate();
    }
    final Runnable timeout=this::timedOut;
    void timedOut(){
        if(compact&&engine!=null&&!engine.ready&&engine.remote==null){fail("导航服务连接超时，请在 Shizuku 中检查 BMS Float 权限后重试");return;}
        fail(enhanced?"增强超时 · "+status.getText():t("未确认画面输出","No visible output confirmed"));
    }
    TextView loading;
    boolean updated;
    final int[] pixels=new int[144];
    void loading(String message,boolean done){
        if(done){loading.setVisibility(GONE);removeCallbacks(sampleFrame);return;}
        loading.setText(message+"…");loading.setVisibility(VISIBLE);
    }
    final Runnable sampleFrame=this::sampleImage;
    void checkImage(){removeCallbacks(sampleFrame);postDelayed(sampleFrame,80);}
    void sampleImage(){
        if(closed||detached||folded||engine==null||!engine.ready||engine.frame)return;
        if(updated&&screen.isAvailable()){
            updated=false;
            Bitmap b=null;
            try{
                b=screen.getBitmap(16,9);
                if(b!=null){
                    b.getPixels(pixels,0,16,0,0,16,9);
                    if(NavPixels.visible(pixels)){engine.frame=true;engine.show();return;}
                }else updated=true;
            }catch(RuntimeException ignored){updated=true;}
            finally{if(b!=null)b.recycle();}
        }
        postDelayed(sampleFrame,300);
    }
    NavLab(Dashboard a,String target,boolean enhanced,boolean resume){
        super(a);host=a;pkg=target;this.enhanced=enhanced;this.resume=resume;compact=enhanced&&pkg!=null;
        card=new LinearLayout(a);card.setOrientation(LinearLayout.VERTICAL);card.setBackgroundColor(0xff0a1d2d);
        card.setElevation(a.dp(10));addView(card,new LayoutParams(1,1,Gravity.TOP|Gravity.LEFT));
        status=new TextView(a);status.setGravity(Gravity.CENTER);status.setTextColor(0xff90f5e1);status.setTextSize(12);
        status.setText(t("正在检测 · 拖顶栏移动","Checking · drag header"));
        screen=new TextureView(a);screen.setSurfaceTextureListener(this);
        controls=new LinearLayout(a);
        TextView grip=new TextView(a);grip.setText("◢");grip.setTextSize(18);grip.setTextColor(0xaa90f5e1);
        grip.setGravity(Gravity.CENTER);grip.setContentDescription(t("拖动调整大小","Drag to resize"));
        if(compact){
            TextView closeIcon=new TextView(a);closeIcon.setText("×");closeIcon.setTextSize(22);
            closeIcon.setGravity(Gravity.CENTER);closeIcon.setTextColor(0xffdceafa);
            closeIcon.setContentDescription(t("收起地图","Hide map"));closeIcon.setOnClickListener(v->fold());
            controls.addView(closeIcon,a.dp(44),-1);
            controls.addView(status,new LinearLayout.LayoutParams(0,-1,1));
            controls.addView(grip,a.dp(44),-1);
            card.addView(controls,-1,a.dp(34));
            FrameLayout viewport=new FrameLayout(a);
            card.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                if(!closed){a.stage.invalidate();if(a.stage.fx!=null)a.stage.fx.invalidate();}
            });
            viewport.addView(screen,-1,-1);
            wash=new View(a);viewport.addView(wash,-1,-1);
            initBar(a,viewport);
            loading=new TextView(a);loading.setGravity(Gravity.CENTER);loading.setTextColor(Color.WHITE);
            loading.setBackgroundColor(0xff172237);loading.setClickable(true);
            loading("准备地图窗口",false);viewport.addView(loading,-1,-1);
            card.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
            hide=new TextView(a);hide.setText("×");hide.setTextSize(23);hide.setTextColor(Color.WHITE);
            hide.setGravity(Gravity.CENTER);hide.setContentDescription(t("收起地图","Hide map"));
            android.graphics.drawable.GradientDrawable pill=new android.graphics.drawable.GradientDrawable();
            pill.setShape(android.graphics.drawable.GradientDrawable.OVAL);pill.setColor(0x99091120);
            pill.setStroke(a.dp(1),a.accent());hide.setBackground(pill);hide.setOnClickListener(v->fold());
            tools.addView(hide,a.dp(48),-1);
            tint(a.accent());configure(true);
        }else{
            card.addView(status,-1,a.dp(38));
            card.addView(screen,new LinearLayout.LayoutParams(-1,0,1));
            if(pkg!=null)host.bar(controls,host.button(t("操作地图","Open map"),v->{close();fallback();}));
            if(!enhanced)host.bar(controls,host.button(t("复位","Reset"),v->{view.reset();apply();}));
            host.bar(controls,host.button(t("关闭","Close"),v->close()));
            controls.addView(grip,a.dp(40),a.dp(48));card.addView(controls,-1,a.dp(48));
        }
        status.setOnTouchListener(new Drag(false));grip.setOnTouchListener(new Drag(true));
        ScaleGestureDetector pinch=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            public boolean onScale(ScaleGestureDetector d){
                view.zoom(d.getScaleFactor(),d.getFocusX(),d.getFocusY(),screen.getWidth(),screen.getHeight());
                apply();return true;
            }
        });
        screen.setOnTouchListener(new OnTouchListener(){
            float x,y;
            public boolean onTouch(View v,MotionEvent e){
                pinch.onTouchEvent(e);
                if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&e.getPointerCount()==1){
                    view.move(e.getX()-x,e.getY()-y,v.getWidth(),v.getHeight());apply();
                }
                int i=e.getActionMasked()==MotionEvent.ACTION_POINTER_UP&&e.getActionIndex()==0?1:0;
                x=e.getX(i);y=e.getY(i);return true;
            }
        });
        if(enhanced)screen.setOnTouchListener((v,e)->{
            return engine==null||engine.touch(e);
        });
        postDelayed(timeout,enhanced?18000:8500);
    }
    void apply(){
        matrix.setScale(view.scale,view.scale);
        matrix.postTranslate(view.x,view.y);screen.setTransform(matrix);
        if(received&&!enhanced)status.setText(t("仅画面 · 拖顶栏移动  ","View only · drag header  ")+Math.round(view.scale*100)+"%");
    }
    protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        positionCard();
    }
    public WindowInsets onApplyWindowInsets(WindowInsets insets){
        positionCard();return super.onApplyWindowInsets(insets);
    }
    void positionCard(){
        int w=getWidth(),h=getHeight();
        if(w<=0||h<=0)return;
        post(()->{
            if(closed||w!=getWidth()||h!=getHeight())return;
            if(fused){
                View s=host.stage;int l=s.getPaddingLeft(),t=s.getPaddingTop();
                int sw=w-l-s.getPaddingRight(),sh=h-t-s.getPaddingBottom();
                if(sw<32||sh<32)return;
                NavFusion f=geometry(sw,sh);
                LayoutParams lp=(LayoutParams)card.getLayoutParams();
                lp.width=f.width;lp.height=f.height;lp.leftMargin=l+f.x;lp.topMargin=t+f.y;card.setLayoutParams(lp);
                LayoutParams bar=(LayoutParams)tools.getLayoutParams();
                bar.gravity=Gravity.TOP|Gravity.LEFT;bar.width=Math.min(host.dp(244),sw);
                bar.leftMargin=l+Math.max(0,Math.min(sw-bar.width,f.x+(f.width-bar.width)/2));
                bar.topMargin=t+(f.wide?sh-bar.height-host.dp(4):host.dp(4));tools.setLayoutParams(bar);
                if(host.stage.fx!=null)host.stage.fx.invalidate();
                if(engine!=null)engine.queueSize();
                s.invalidate();return;
            }
            if(compact){
                String key=w>h?"mapWide":"mapTall";
                int width=Math.round(host.p.getFloat(key+"W",w>h?.46f:.94f)*w);
                width=Math.min(w,Math.max(Math.min(host.dp(220),w),Math.min(width,(h-host.dp(34))*16/9)));
                int height=width*9/16+host.dp(34);
                place((w-width)/2,
                    Math.round((h-height)*host.p.getFloat(key+"Y",.97f)),width);
                return;
            }
            int width=Math.min(w,Math.max(host.dp(285),Math.min(w*9/10,(h-host.dp(86))*16/9)));
            int height=Math.min(h,width*9/16+host.dp(86));
            place((w-width)/2,(h-height)/2,width);
        });
    }
    void place(int x,int y,int w){
        int h;
        int pad=host.dp(compact?34:86);
        w=Math.min(getWidth(),Math.max(host.dp(compact?220:260),Math.min(w,(getHeight()-pad)*16/9)));
        h=Math.min(getHeight(),pad+w*9/16);
        LayoutParams lp=(LayoutParams)card.getLayoutParams();
        lp.width=w;lp.height=h;
        lp.leftMargin=compact?(getWidth()-w)/2:Math.max(0,Math.min(x,getWidth()-w));lp.topMargin=Math.max(0,Math.min(y,getHeight()-h));
        card.setLayoutParams(lp);
    }
    final class Drag implements OnTouchListener{
        final boolean resize;
        float x,y;int left,top,width;
        Drag(boolean r){resize=r;}
        public boolean onTouch(View v,MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                x=e.getRawX();y=e.getRawY();left=card.getLeft();top=card.getTop();width=card.getWidth();
            }else if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
                int dx=Math.round(e.getRawX()-x),dy=Math.round(e.getRawY()-y);
                if(resize)place(left,top,width+Math.round(compact?dy*16f/9:.75f*dx+.44f*dy));
                else place(left+dx,top+dy,width);
            }else if(compact&&e.getActionMasked()==MotionEvent.ACTION_UP&&getWidth()>0){
                LayoutParams lp=(LayoutParams)card.getLayoutParams();
                String key=getWidth()>getHeight()?"mapWide":"mapTall";
                host.p.edit().putFloat(key+"W",lp.width/(float)getWidth())
                    .putFloat(key+"X",lp.leftMargin/(float)Math.max(1,getWidth()-lp.width))
                    .putFloat(key+"Y",lp.topMargin/(float)Math.max(1,getHeight()-lp.height)).apply();
            }
            return true;
        }
    }
    void report(String text){
        host.p.edit().putString("navLabResult",(pkg==null?"":pkg+"\n")+text).apply();
    }
    void fallback(){
        if(pkg==null||!host.visible||host.isFinishing())return;
        if(Settings.canDrawOverlays(host))host.openMap(pkg);
        else plain(host,pkg);
    }
    void fail(String reason){
        if(closed)return;
        report(reason);close();
        if(pkg==null||!host.visible||host.isFinishing()){host.say(reason);return;}
        ScrollView scroll=new ScrollView(host);
        TextView message=new TextView(host);
        message.setPadding(host.dp(20),host.dp(12),host.dp(20),host.dp(12));
        message.setTextSize(15);
        message.setText(reason+"\n\n"+t("长按可复制诊断信息","Long press to copy details"));
        message.setTextIsSelectable(true);
        scroll.addView(message);
        new AlertDialog.Builder(host).setTitle(enhanced?"增强模式未能完成":t("地图试投未完成","Preview incomplete"))
            .setView(scroll)
            .setPositiveButton(t("留在仪表","Stay here"),null)
            .setNeutralButton(t("悬浮导航","Overlay"),(d,i)->host.openMap(pkg))
            .setNegativeButton(t("仅地图","Map only"),(d,i)->plain(host,pkg)).show();
    }
    void launch(SurfaceTexture texture,int w,int h){
        if(closed||engine!=null||display!=null||w<64||h<36||texture!=screen.getSurfaceTexture())return;
        try{
            int dpi=Math.min(320,Math.max(160,getResources().getDisplayMetrics().densityDpi));
            int width=NavSurface.width(dpi);
            texture.setDefaultBufferSize(width,NavSurface.height(dpi));
            output=new Surface(texture);
            if(enhanced){engine=new NavEngine(this,dpi);engine.bind();return;}
            DisplayManager dm=host.getSystemService(DisplayManager.class);
            display=dm.createVirtualDisplay("CellFloat Nav",width,NavSurface.height(dpi),NavSurface.mapDensity(dpi),output,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY|DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION);
            if(display==null||display.getDisplay()==null){fail(t("无法创建虚拟屏","Display unavailable"));return;}
            if(pkg==null){
                sample=new Presentation(host,display.getDisplay());
                sample.setContentView(new View(sample.getContext()){
                    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
                    protected void onDraw(Canvas c){
                        int w=getWidth(),h=getHeight();c.drawColor(0xff102839);pen.setColor(0xff24485b);pen.setStrokeWidth(2);
                        for(int i=0;i<w;i+=w/12+1)c.drawLine(i,0,i,h,pen);
                        for(int i=0;i<h;i+=h/7+1)c.drawLine(0,i,w,i,pen);
                        pen.setStrokeWidth(h*.025f);pen.setColor(0xff56e7ce);
                        c.drawLines(new float[]{0,h*.7f,w*.4f,h*.7f,w*.4f,h*.7f,w*.6f,h*.4f,w*.6f,h*.4f,w,h*.4f},pen);
                        pen.setTextSize(h*.07f);pen.setColor(Color.WHITE);pen.setTextAlign(Paint.Align.CENTER);
                        c.drawText(t("测试图 · 双指缩放后拖动","Test · pinch then drag"),w*.5f,h*.23f,pen);
                    }
                });
                sample.show();return;
            }
            Intent intent=host.getPackageManager().getLaunchIntentForPackage(pkg);
            if(intent==null){fail(t("找不到地图入口","Missing map"));return;}
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            int id=display.getDisplay().getDisplayId();
            boolean allowed=Build.VERSION.SDK_INT>=29&&secondary(host)&&
                host.getSystemService(ActivityManager.class).isActivityStartAllowedOnDisplay(host,id,intent);
            if(!NavViewport.mayLaunch(Build.VERSION.SDK_INT,secondary(host),allowed)){
                fail(t("系统未允许副屏启动","Secondary launch unavailable"));return;
            }
            report(t("已请求启动，待确认画面","Launch requested, output unconfirmed"));
            host.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
        }catch(RuntimeException ex){fail(t("虚拟屏或地图启动受限","Virtual display or launch blocked"));}
    }
    boolean background,detached,folded;
    void fold(){
        if(closed||folded)return;
        if(engine==null||!engine.ready){host.say("地图正在启动，请稍后收起");return;}
        tools.setVisibility(GONE);folded=true;suspendMap();setVisibility(GONE);
        host.say("地图已收起，可在导航实验室重新显示");
    }
    void suspendMap(){background=true;detachMap();}
    void detachMap(){
        if(detached)return;
        detached=true;removeCallbacks(timeout);removeCallbacks(sampleFrame);updated=false;engine.frame=false;
        engine.output(null);
        if(output!=null){output.release();output=null;}
    }
    void resumeMap(){if(folded)return;background=false;attachMap(screen.getSurfaceTexture());}
    void attachMap(SurfaceTexture s){
        if(closed||background||!detached||engine==null||s==null||s.isReleased())return;
        s.setDefaultBufferSize(NavSurface.width(engine.dpi),engine.pixels);
        detached=false;engine.frame=false;
        engine.stage("恢复原屏 · 高德 #"+engine.selected);
        engine.output(new Surface(s));
        checkImage();
        postDelayed(timeout,18000);
    }
    public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){
        if(detached)attachMap(s);else post(()->launch(s,w,h));
    }
    public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){
        if(engine!=null){s.setDefaultBufferSize(NavSurface.width(engine.dpi),engine.pixels);engine.queueSize();}
        post(()->launch(s,w,h));view.reset();apply();
    }
    public boolean onSurfaceTextureDestroyed(SurfaceTexture s){
        if(!closed&&compact&&engine!=null&&engine.ready)detachMap();else release();
        return true;
    }
    public void onSurfaceTextureUpdated(SurfaceTexture s){
        if(detached)return;
        if(enhanced){
            if(!closed&&engine!=null&&!engine.frame){
                if(compact)updated=true;
                else{engine.frame=true;engine.show();}
            }
            return;
        }
        if(received||closed||display==null)return;
        received=true;removeCallbacks(timeout);apply();
        report(pkg==null?t("测试屏已收到帧，手势请看测试图","Test frame received"):
            t("已收到帧，请目视确认地图内容","Frame received, verify map visually"));
    }
    void showProbe(int id){
        Display target=host.getSystemService(DisplayManager.class).getDisplay(id);
        if(target==null)throw new IllegalStateException();
        sample=new Presentation(host,target);
        sample.setContentView(new View(sample.getContext()){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            float x=-1,y=-1;
            int count;
            protected void onDraw(Canvas c){
                float w=getWidth(),h=getHeight();c.drawColor(0xff102839);
                p.setColor(0xff56e7ce);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);
                c.drawCircle(w/2,h/2,h*.18f,p);
                p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(h*.08f);
                c.drawText(count==0?"点圆心，检查触控落点":"已收到 "+count+" 指触控",w/2,h*.2f,p);
                if(x>=0)c.drawCircle(x,y,h*.045f,p);
            }
            public boolean onTouchEvent(MotionEvent e){
                x=e.getX();y=e.getY();
                if(e.getPointerCount()>count){
                    count=e.getPointerCount();
                    if(engine!=null)engine.stage("测试屏实际收到 "+count+" 指触控");
                }
                invalidate();return true;
            }
        });
        sample.show();
    }
    void release(){
        removeCallbacks(sampleFrame);updated=false;
        removeCallbacks(timeout);
        if(engine!=null){engine.close();engine=null;}
        if(sample!=null){try{sample.dismiss();}catch(RuntimeException ignored){}sample=null;}
        if(display!=null){display.release();display=null;}
        if(output!=null){output.release();output=null;}
    }
    void close(){
        if(closed)return;
        closed=true;removeCallbacks(timeout);release();
        if(host.lab==this)host.lab=null;
        removeCallbacks(fadeBar);
        if(tools!=null&&tools.getParent() instanceof ViewGroup)((ViewGroup)tools.getParent()).removeView(tools);
        if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);
    }
}

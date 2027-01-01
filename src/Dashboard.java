package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.net.*;
import org.json.*;
import static cn.cellfloat.monitor.Lang.t;
import static cn.cellfloat.monitor.DashLayout.*;
import static cn.cellfloat.monitor.DisplayPolicy.clamp;

public class Dashboard extends Activity {
    RidePanels panels;
    String pendingMap;
    NavLab lab;
    SharedPreferences p;
    TripSource gps;
    Stage stage;
    int style;
    boolean edit,wide,visible;
    static Dashboard foreground;
    final Handler ui=new Handler(Looper.getMainLooper());
    final int mint=0xff76efd0,blue=0xff8ecaff;
    String[] styles;

    String base(){return DashFields.base(wide,style);}
    String key(int i){return base()+i+".";}
    String label(int i){
        if(i<11)return Protocol.labels[i];
        return new String[]{t("日期与时间","Date & time"),t("天气","Weather"),t("室外温度","Outdoor"),t("相对湿度","Humidity"),t("虚拟形象","Companion")}[i-11];
    }
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    void say(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void put(String k,int v){
        SharedPreferences.Editor e=p.edit().putInt(k,v);
        if(k.equals("opacity")&&p.getInt("photoTheme",-1)==theme)e.putInt("amount."+file(false).getName(),v);
        e.apply();stage.invalidate();
    }
    boolean shown(int i){return DashFields.shown(p,base(),style,i);}
    void show(int i,boolean on){p.edit().putBoolean(i==PET?key(i)+"enabled6":key(i)+"on",on).apply();stage.invalidate();}
    Button button(String text,View.OnClickListener listener){
        Button b=new Button(this);b.setText(text);b.setTextSize(13);b.setTextColor(mint);b.setAllCaps(false);
        b.setPadding(0,0,0,0);b.setBackgroundColor(0xff10212d);b.setOnClickListener(listener);Motion.press(b);return b;
    }
    void bar(LinearLayout l,Button b){l.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));}
    boolean editor,studio;
    int previewMode=LIVE;
    static final int ROAD_DEMO=5;
    LinearLayout demoRow;
    boolean autoDemo=true;
    int demoSpeed=36,demoWatts=1100,demoBattery=72;
    void setPreview(int mode){
        previewMode=mode;previewButton.setText(previewLabel());
        demoRow.setVisibility(mode==ROAD_DEMO?View.VISIBLE:View.GONE);
        if(!studio&&mode==LIVE&&visible)gps.sync();else gps.stop();
        stage.selected=-1;stage.invalidate();
    }
    void demoValues(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(20),dp(14),dp(20),0);
        int[] values={demoSpeed,demoWatts/100,demoBattery},min={0,-300,0},max={180,300,100};
        String[] labels={t("速度 km/h","Speed km/h"),t("功率 × 100 W","Power × 100 W"),t("电量 %","Battery %")};
        for(int i=0;i<3;i++){
            int n=i;TextView title=new TextView(this);box.addView(title);title.setText(labels[n]+"   "+values[n]);
            SeekBar bar=new SeekBar(this);bar.setMax(max[n]-min[n]);bar.setProgress(values[n]-min[n]);
            box.addView(bar,-1,dp(44));bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar v,int a,boolean user){values[n]=min[n]+a;title.setText(labels[n]+"   "+values[n]);}
                public void onStartTrackingTouch(SeekBar v){}
                public void onStopTrackingTouch(SeekBar v){}
            });
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        new AlertDialog.Builder(this).setTitle(t("模拟 · 正值放电，负值回充","Sample · Positive = output")).setView(scroll)
            .setPositiveButton(t("预览","Preview"),(d,i)->{
                autoDemo=false;demoSpeed=values[0];demoWatts=100*values[1];demoBattery=values[2];stage.invalidate();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    void demoFrame(String[] values){
        double phase=SystemClock.elapsedRealtime()%20000/20000.0;
        double speed=autoDemo?32*(1-Math.cos(phase*2*Math.PI)):demoSpeed;
        int power=autoDemo?(int)((phase<.5?3400:1350)*Math.sin(phase*2*Math.PI)):demoWatts;
        values[8]=String.format(Locale.US,"%.1f",speed);values[5]=String.valueOf(power);
        values[1]=String.format(Locale.US,"%.2f",power/52.76);
        values[2]=String.valueOf(autoDemo?72:demoBattery);
        if(autoDemo&&visible&&Motion.enabled())stage.postInvalidateDelayed(80);
    }
    Button previewButton,applyButton;
    final LayoutDraft draft=new LayoutDraft();
    void layoutChanged(){
        if(!editor){stage.invalidate();return;}
        applyButton.setEnabled(draft.dirty());
        applyButton.setAlpha(draft.dirty()?1f:.4f);
        stage.invalidate();
    }
    void applyLayout(){
        SharedPreferences.Editor batch=p.edit();
        draft.apply((k,v)->{
            if(v==null)batch.remove(k);
            else if(v instanceof Integer)batch.putInt(k,v.intValue());
            else batch.putFloat(k,v.floatValue());
        });
        batch.apply();layoutChanged();
        say(t("布局已生效","Layout applied"));
    }
    void defaultLayout(){
        stage.selected=-1;stage.petPointer=-1;stage.corner(false);
        Runnable undo=draft.checkpoint();
        draft.reset(base(),stage.geometry(),p.getAll().keySet());
        layoutChanged();
        if(!draft.dirty()){say(t("已是默认布局","Already using the default layout"));return;}
        Runnable restore=()->{undo.run();layoutChanged();};
        new AlertDialog.Builder(this).setTitle(t("还原默认布局","Reset layout"))
            .setMessage(t("只更新当前布局草稿，点生效后才会保存。","This changes the draft only. Save with Apply."))
            .setPositiveButton(t("保留预览","Keep preview"),null)
            .setNegativeButton(t("撤销还原","Undo reset"),(d,i)->restore.run())
            .setOnCancelListener(d->restore.run()).show();
    }
    String[] previewNames;
    final boolean lockPanel=this instanceof LockDisplay;
    boolean permitted(){return true;}
    int theme;
    String[] themes;
    // Before S54 most themes were picked on the portrait settings page.
    private static final String SHARED_THEME="shared.theme";
    static int sharedTheme(SharedPreferences prefs){
        int id=prefs.getInt(SHARED_THEME,prefs.getInt("portrait.theme",prefs.getInt("land.theme",0)));
        return id>=0&&id<Cluster.accent.length?id:0;
    }
    static void saveTheme(SharedPreferences prefs,int id){
        prefs.edit().putInt(SHARED_THEME,id).remove("photoTheme").remove("photoId").apply();
    }
    static String themeTitle(){return t("仪表主题 · 横竖屏共用","Theme for both orientations");}
    static final String PREVIEW_AXIS="dashboardPreviewAxis";
    static final int AUTO=0,LAND=1,TALL=2;
    int previewAxis;
    Button direction;
    static String[] axisNames(){
        return Lang.en?new String[]{"Auto","Landscape","Portrait"}:new String[]{"跟随手机","横屏","竖屏"};
    }
    void previewDirection(int choice){
        if(!editor)return;
        previewAxis=choice==LAND||choice==TALL?choice:AUTO;
        if(direction!=null)direction.setText(axisNames()[previewAxis]+" ▾");
        int next=previewAxis==LAND?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:
            previewAxis==TALL?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR;
        if(getRequestedOrientation()!=next)setRequestedOrientation(next);
    }
    void chooseDirection(){
        new AlertDialog.Builder(this).setTitle(t("预览方向 · 全屏跟随手机","Preview only · live is automatic"))
            .setSingleChoiceItems(axisNames(),previewAxis,(dialog,i)->{dialog.dismiss();previewDirection(i);})
            .setNegativeButton(android.R.string.cancel,null).show();
    }
    void immersive(){
        if(editor)return;
        if(isInMultiWindowMode()){
            if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(true);
            return;
        }
        Window win=getWindow();
        win.setStatusBarColor(Color.TRANSPARENT);
        if(Build.VERSION.SDK_INT>=28){
            WindowManager.LayoutParams attrs=win.getAttributes();
            attrs.layoutInDisplayCutoutMode=Build.VERSION.SDK_INT>=30?
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS:
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            win.setAttributes(attrs);
        }
        if(Build.VERSION.SDK_INT>=30){
            win.setDecorFitsSystemWindows(false);
            WindowInsetsController ctrl=win.getInsetsController();
            if(ctrl!=null){
                ctrl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                ctrl.hide(WindowInsets.Type.systemBars());
            }
        }else{
            win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN|
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }
    public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
    static String[] themeNames(){return Lang.en?new String[]{"Orbit","Sprint","Glacier","Pulse","Sonar","Track","Dusk","Night","Luna · Blue Skies"}:
            new String[]{"极光环轨","赤焰竞速","冰川日光","紫电脉冲","深海双翼","赛道横尺","落日弧光","静夜数字","月岭 · 晴空之旅"};}
    int accent(){
        if(Cabin.mode(p)!=0)return Cabin.tone(p);
        if(theme==SkyLayout.ID)return SkyFace.accents[SkyFace.scene(p)];
        return p.getInt("photoTheme",-1)==theme?p.getInt("photoAccent",Cluster.accent[theme]):Cluster.accent[theme];
    }
    void readStyle(){
        wide=getResources().getConfiguration().orientation==2;
        style=DashFields.style(p,wide);theme=sharedTheme(p);
    }
    public void onConfigurationChanged(android.content.res.Configuration config){
        super.onConfigurationChanged(config);if(p==null)return;
        readStyle();immersive();
        if(stage!=null){
            stage.flow.cancel();stage.selected=-1;stage.dragKey=null;stage.petPointer=-1;stage.corner(false);
            stage.requestLayout();stage.requestApplyInsets();stage.invalidate();
        }
    }
    public void onCreate(Bundle state){
        super.onCreate(state);if(state!=null)permissionMode=state.getInt("permissionMode",-1);Lang.init(getSharedPreferences("ui",0));editor=this instanceof PanelEditor;edit=editor;studio="cn.cellfloat.studio".equals(getPackageName());
        if(state!=null){pendingMap=state.getString("pendingMap");}

        styles=Lang.en?new String[]{"Daily","Battery","Ride","Minimal","All","Weather"}:new String[]{"日常通勤","电池监测","骑行记录","极简信息","全部参数","户外天气"};
        themes=themeNames();
        if(!(this instanceof SlideDashboard))setTheme(android.R.style.Theme_Material_NoActionBar);
        getWindow().setStatusBarColor(0xff07111d);getWindow().setNavigationBarColor(0xff07111d);
        if(!lockPanel)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        p=getSharedPreferences("dashboard",0);gps=new TripSource(this);
        // Live and lock panels always use fullSensor from the very first frame.
        // A preview override lasts only for the editor task, never in shared settings.
        if(editor)previewDirection(state!=null?state.getInt(PREVIEW_AXIS,AUTO):getIntent().getIntExtra(PREVIEW_AXIS,AUTO));
        readStyle();stage=new Stage();
        if(editor){
            LinearLayout shell=new LinearLayout(this);shell.setOrientation(1);shell.setBackgroundColor(0xff07111d);
            LinearLayout buttons=new LinearLayout(this);
            HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
            strip.addView(buttons);shell.addView(strip);
            tools(buttons,t("返回","Back"),v->leaveEditor());
            tools(buttons,t("座舱","Cockpit"),v->Cabin.choose(this));
            tools(buttons,t("图片主题","Photos"),v->PhotoShelf.open(this));
            tools(buttons,t("模板","Templates"),v->ThemeExchange.menu(this));
            tools(buttons,t("主题","Theme"),v->chooseTheme());
            tools(buttons,t("全屏特效","Screen effects"),v->DashEffects.options(this));
            tools(buttons,t("骑行联动","Indicators"),v->RideLook.options(this));
            tools(buttons,t("仪表动画","Motion"),v->RideFX.options(this,false));
            if(!studio)tools(buttons,t("骑行音效","Ride sounds"),v->RideFX.options(this,true));
            tools(buttons,t("试车","Simulate"),v->{autoDemo=true;setPreview(ROAD_DEMO);});
            tools(buttons,t("速度表","Speed dial"),v->speedSettings());
            tools(buttons,t("布局优先级","Priorities"),v->DialFlow.settings(this));
            tools(buttons,t("卡片背景","Cards"),v->cardSettings(-1));
            tools(buttons,t("留白","Spacing"),v->ThemeControls.spacing(this));
            tools(buttons,t("组合","Sets"),v->layouts());
            tools(buttons,t("组件","Fields"),v->fields());
            direction=tools(buttons,axisNames()[previewAxis]+" ▾",v->chooseDirection());
            if(!studio)tools(buttons,t("天气","Weather"),v->city());
            tools(buttons,t("设置","Options"),v->menu());
            if(!studio)tools(buttons,t("全屏实况","Go live"),v->Modes.enter(this,Dashboard.class));
            previewNames=Lang.en?new String[]{"Live data","Sample • All","Sample • GPS only","Sample • BMS only","Sample • No ride data"}:
                new String[]{"实时数据","示例 · 全部读数","示例 · 仅 GPS","示例 · 仅保护板","示例 · 无骑行读数"};
            if(studio)previewNames[0]=t("示例 · 待连接","Sample · Waiting");
            previewNames=Arrays.copyOf(previewNames,6);previewNames[ROAD_DEMO]=t("模拟 · 试车","Demo ride");
            previewMode=FULL;
            previewButton=button(previewLabel(),v->choosePreview());
            previewButton.setSingleLine();previewButton.setTextSize(12);
            LinearLayout actions=new LinearLayout(this);
            previewButton.setEllipsize(android.text.TextUtils.TruncateAt.END);
            actions.addView(previewButton,new LinearLayout.LayoutParams(0,-1,1));
            Button reset=button(t("还原默认布局","Reset layout"),v->defaultLayout());
            reset.setTextSize(12);actions.addView(reset,dp(108),-1);
            applyButton=button(t("生效","Apply"),v->applyLayout());
            applyButton.setTextColor(0xff082732);
            android.graphics.drawable.GradientDrawable highlight=new android.graphics.drawable.GradientDrawable();
            highlight.setColor(mint);highlight.setCornerRadius(dp(10));applyButton.setBackground(highlight);
            LinearLayout.LayoutParams saveParams=new LinearLayout.LayoutParams(dp(64),-1);
            saveParams.setMargins(dp(4),dp(4),dp(8),dp(4));
            actions.addView(applyButton,saveParams);
            shell.addView(actions,-1,dp(46));layoutChanged();
            demoRow=new LinearLayout(this);
            bar(demoRow,button(t("循环演示","Loop"),v->{autoDemo=true;stage.invalidate();}));
            bar(demoRow,button(t("手动调节","Manual"),v->demoValues()));
            bar(demoRow,button(t("结束模拟","Exit demo"),v->setPreview(FULL)));
            shell.addView(demoRow,-1,dp(48));demoRow.setVisibility(View.GONE);
            FrameLayout previewPane=new FrameLayout(this);
            previewPane.addView(new RideFX(stage),-1,-1);previewPane.addView(stage,-1,-1);
            shell.addView(previewPane,new LinearLayout.LayoutParams(-1,0,1));setContentView(shell);
        }else{
            if(lockPanel){
                FrameLayout mirror=new FrameLayout(this);
                mirror.addView(new RideFX(stage),-1,-1);
                mirror.addView(stage,-1,-1);
                mirror.addView(stage.mapMusic=new NowPlaying(stage),-1,-1);
                setContentView(mirror);
            }
            else setContentView(panels=new RidePanels(this,stage));
            if(lockPanel)stage.setOnClickListener(v->finish());
            else {
                RideLook.brightness(this);
                stage.setOnLongClickListener(v->{chooseDisplay();return true;});
                stage.setOnClickListener(v->{
                    if(stage.tapTrip){
                        stage.average=!stage.average;stage.tapTrip=false;stage.invalidate();
                    }
                });
            }
            immersive();
            stage.setOnApplyWindowInsetsListener((v,insets)->{
                if(Build.VERSION.SDK_INT>=28){
                    DisplayCutout cut=insets.getDisplayCutout();
                    if(cut!=null)v.setPadding(cut.getSafeInsetLeft(),cut.getSafeInsetTop(),cut.getSafeInsetRight(),cut.getSafeInsetBottom());
                    else v.setPadding(0,0,0,0);
                }
                return insets;
            });
        }
        if(permitted()){syncPhoto();load(true);if(!editor&&!lockPanel)loadActions();}
        if(!lockPanel&&!(this instanceof SlideDashboard))Motion.enter(stage,0);
    }
    Button tools(LinearLayout l,String name,View.OnClickListener callback){
        Button b=button(name,callback);b.setPadding(dp(12),0,dp(12),0);b.setMinWidth(dp(54));b.setMinimumWidth(dp(54));
        l.addView(b,-2,dp(46));return b;
    }
    String previewLabel(){
        return previewNames[previewMode]+"  ▾";
    }
    void choosePreview(){
        new AlertDialog.Builder(this).setTitle(t("预览数据来源","Preview data source"))
            .setSingleChoiceItems(previewNames,previewMode,(dialog,id)->{
                setPreview(id);Motion.swap(stage);dialog.dismiss();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    void chooseTheme(){
        String[] scenery=SkyFace.names();
        String[] choices=Arrays.copyOf(themes,SkyLayout.ID+scenery.length);
        System.arraycopy(scenery,0,choices,SkyLayout.ID,scenery.length);
        int selected=p.getInt("photoTheme",-1)==theme?-1:theme==SkyLayout.ID?theme+SkyFace.scene(p):theme;
        new AlertDialog.Builder(this).setTitle(themeTitle()).setSingleChoiceItems(choices,selected,(d,i)->{
            p.edit().putInt("cockpit",0).apply();
            mediaGeneration[0]++;stage.bg=null;loadedPhoto="";
            if(i>=SkyLayout.ID){SkyFace.select(p,i-SkyLayout.ID);theme=SkyLayout.ID;}
            else{saveTheme(p,i);theme=i;}
            stage.invalidate();Motion.swap(stage);d.dismiss();
            if(panels!=null)panels.restyle();
        }).setNeutralButton(t("图片主题","Photos"),(v,i)->PhotoShelf.open(this)).show();
    }
    final Runnable tick=new Runnable(){public void run(){
        if(!permitted()){stage.setVisibility(View.INVISIBLE);finish();return;}
        if(!studio&&(!editor||previewMode==LIVE))gps.sync();
        stage.invalidate();
        if(panels!=null)panels.refresh();
        if(!studio)Weather.fetch(Dashboard.this,false);
        ui.postDelayed(this,1000);
    }};
    protected void onResume(){super.onResume();if(isFinishing())return;
        int before=theme;readStyle();
        boolean changed=syncPhoto();
        if(panels!=null&&(changed||before!=theme))panels.restyle();
        immersive();visible=true;foreground=this;ui.removeCallbacks(tick);tick.run();if(permissionMode>=0)stage.post(this::afterPermission);}
    protected void onPause(){if(foreground==this)foreground=null;if(!isInMultiWindowMode()||editor||lockPanel)pauseReadings();super.onPause();}
    private void pauseReadings(){if(stage.fx!=null)stage.fx.audio.stop();visible=false;ui.removeCallbacks(tick);gps.stop();}
    @Override protected void onStart(){super.onStart();if(lab!=null)lab.resumeMap();}
    @Override protected void onStop(){
        if(lab!=null){
            if(!isFinishing()&&lab.compact&&lab.engine!=null&&lab.engine.ready)lab.suspendMap();
            else lab.close();
        }
        if(visible)pauseReadings();super.onStop();
    }
    @Override protected void onDestroy(){if(lab!=null)lab.close();super.onDestroy();}
    void layouts(){
        new AlertDialog.Builder(this).setTitle(t("信息组合 · 独立保存","Field sets · saved separately"))
        .setSingleChoiceItems(styles,style,(d,i)->{style=i;put(wide?"land":"portrait",i);Motion.swap(stage);d.dismiss();})
        .setNeutralButton(t("重置当前组合","Reset set"),(d,w)->{
            SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith(base()))e.remove(k);
            e.apply();draft.discardSet(base());layoutChanged();
        }).show();
    }
    void fields(){
        String[] labels=new String[16];boolean[] checked=new boolean[16];
        for(int i=0;i<16;i++){labels[i]=label(i);checked[i]=shown(i);}
        new AlertDialog.Builder(this).setTitle(t("显示组件","Visible fields")).setMultiChoiceItems(labels,checked,(d,i,on)->show(i,on))
            .setNeutralButton(t("全选 11 项读数","All 11 readings"),(d,w)->{
                DashFields.selectAll(p,base());stage.invalidate();Motion.swap(stage);
            })
            .setPositiveButton(android.R.string.ok,null).show();
    }
    void menu(){
        String[] entries={t("图片生成主题","Theme from photo"),t("背景不透明度","Background opacity"),theme==SkyLayout.ID?t("恢复内置插画","Restore illustration"):t("移除背景","Remove background"),t("虚拟形象","Companion"),t("天气城市 · Open-Meteo","Weather city · Open-Meteo"),t("组件样式","Field styles"),t("天气来源 · Open-Meteo","Weather · Open-Meteo")};
        if(studio)entries=new String[]{entries[0],entries[1],entries[2],entries[3],entries[5]};
        new AlertDialog.Builder(this).setItems(entries,(d,j)->{
            if(studio&&j==4)j=5;
            if(j==6){
                try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://open-meteo.com/")));}catch(Exception ignored){}return;
            }
            if(j==0)PhotoShelf.open(this);
            if(j==1){LinearLayout b=new LinearLayout(this);slider(b,t("背景","Image"),theme==SkyLayout.ID?"skyOpacity":"opacity",0,100,theme==SkyLayout.ID?100:65);
                new AlertDialog.Builder(this).setView(b).setPositiveButton(android.R.string.ok,null).show();}
            if(j==2){
                mediaGeneration[0]++;
                if(theme==SkyLayout.ID)p.edit().putBoolean("skyCustom",false).putInt("skyOpacity",100).apply();
                else{stage.bg=null;loadedPhoto="";p.edit().remove("photoId").remove("photoTheme").apply();}
                stage.invalidate();
            }
            if(j==3)custom(PET);
            if(j==4)city();
            if(j==5){String[] l=new String[16];for(int i=0;i<16;i++)l[i]=label(i);
                new AlertDialog.Builder(this).setItems(l,(a,i)->custom(i)).show();}
        }).show();
    }
    void slider(LinearLayout panel,String name,String k,int lo,int hi,int def){
        panel.setOrientation(1);panel.setPadding(dp(18),dp(8),dp(18),dp(6));
        TextView title=new TextView(this);panel.addView(title);
        boolean geometry=editor&&k.endsWith(".size");
        int saved=p.getInt(k,def);
        SeekBar seek=new SeekBar(this);seek.setMax(hi-lo);seek.setProgress((geometry?draft.size(k,saved):saved)-lo);
        title.setText(name+"   "+(lo+seek.getProgress())+"%");panel.addView(seek,-1,dp(46));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int n,boolean user){if(user){if(geometry){draft.resize(k,n+lo);layoutChanged();}else put(k,n+lo);title.setText(name+"   "+(n+lo)+"%");}}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
    }
    void speedSettings(){new DialPicker(this);}
    int dialText(){
        if(Cabin.mode(p)!=0)return CabinArt.WHITE;
        int color=Frost.option(p,8,"color",Cluster.base[theme]);
        return FloatSkin.light(color)?0xff102641:0xfff8fdff;
    }
    void cardSettings(int id){
        String prefix=Frost.prefix(id);
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);
        body.setPadding(dp(16),dp(4),dp(16),dp(8));
        View preview=new View(this){
            final Paint paint=new Paint(3);
            protected void onDraw(Canvas c){
                Frost layer=stage.frost;
                if(layer.small==null)return;
                int w=getWidth(),h=getHeight();
                c.save();c.scale(w/(float)layer.width,h/(float)layer.height);
                layer.backdrop(c,layer.width,layer.height,layer.source,layer.opacity,layer.style);
                RectF r=new RectF(layer.width*.14f,layer.height*.08f,layer.width*.86f,layer.height*.92f);
                layer.panel(c,r,layer.height*.11f,p,id);layer.content(c,r,p,id);
                paint.setTextAlign(Paint.Align.CENTER);
                c.scale(layer.width/(float)w,layer.height/(float)h);
                FloatSkin.type(c,paint,id<0?t("背景预览","Preview"):label(id),w*.5f,h*.5f,w*.62f,h*.26f,theme==2?0xff102641:Color.WHITE,FloatSkin.bold);
                c.restore();
            }
        };
        body.addView(preview,-1,dp(78));
        Runnable refresh=()->{stage.invalidate();preview.invalidate();};
        LinearLayout colors=new LinearLayout(this);body.addView(colors);
        EditText hex=new EditText(this);hex.setSingleLine();hex.setHint("#RRGGBB");
        int saved=Frost.option(p,id,"color",0);
        if(saved!=0)hex.setText(String.format(Locale.US,"#%06X",saved&0xffffff));
        for(int col:new int[]{0xff0a1522,0xff0b4467,0xff0b594f,0xff44386d,0xff8a453e,0xffe2ecfa}){
            Button b=button("",v->{hex.setText(String.format(Locale.US,"#%06X",col&0xffffff));put(prefix+"color",col);refresh.run();});
            b.setBackgroundColor(col);bar(colors,b);
        }
        LinearLayout colorRow=new LinearLayout(this);body.addView(colorRow);
        colorRow.addView(hex,new LinearLayout.LayoutParams(0,dp(52),1));
        bar(colorRow,button(t("应用底色","Apply color"),v->{
            String code=hex.getText().toString().trim();
            if(!code.matches("#[0-9A-Fa-f]{6}")){hex.setError("#RRGGBB");return;}
            put(prefix+"color",Color.parseColor(code));refresh.run();
        }));
        Switch glass=new Switch(this);glass.setText(t("毛玻璃高光与边缘","Glass highlights & edges"));
        glass.setChecked(Frost.option(p,id,"glass",1)!=0);
        glass.setOnClickListener(v->{put(prefix+"glass",glass.isChecked()?1:0);refresh.run();});body.addView(glass,-1,dp(46));
        for(String field:new String[]{"opacity","blur"}){
            boolean blur=field.equals("blur");
            int value=Frost.option(p,id,field,blur?3:100);
            String name=blur?t("背景模糊","Blur"):t("背景不透明度","Background opacity");
            TextView caption=new TextView(this);body.addView(caption);
            SeekBar slider=new SeekBar(this);slider.setMax(blur?10:100);slider.setProgress(value);
            caption.setText(name+"   "+value+(blur?" / 10":"%"));body.addView(slider,-1,dp(46));
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar bar,int v,boolean user){
                    if(user){put(prefix+field,v);caption.setText(name+"   "+v+(blur?" / 10":"%"));refresh.run();}
                }
                public void onStartTrackingTouch(SeekBar b){}
                public void onStopTrackingTouch(SeekBar b){}
            });
        }
        ThemeControls.card(this,body,id,refresh);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        new AlertDialog.Builder(this).setTitle(id<0?t("默认卡片背景","Default card surface"):label(id))
            .setView(scroll).setPositiveButton(t("完成","Done"),null)
            .setNeutralButton(id<0?t("恢复主题","Theme defaults"):t("跟随默认","Use defaults"),(dialog,n)->{
                SharedPreferences.Editor reset=p.edit();
                for(String k:p.getAll().keySet())if(k.startsWith(prefix)&&ThemeFile.range(k)!=null)reset.remove(k);
                reset.apply();stage.invalidate();
            }).show();
    }
    void custom(int id){
        String k=key(id);LinearLayout box=new LinearLayout(this);
        String sizeKey=stage.scaleKey(id);
        if(id!=PET&&stage.flow.automatic){
            box.addView(button(t("恢复速表位置和大小","Reset dial bounds"),v->stage.flow.reset()));
        }else slider(box,t("大小","Size"),sizeKey,40,220,100);
        slider(box,id==PET?t("不透明度","Opacity"):t("组件整体不透明度","Entire field opacity"),k+"alpha",5,100,100);
        if(id==PET){
            TextView tip=new TextView(this);tip.setText(t("实况和编辑页都能拖动形象。轻点形象，再拖右下角调整大小。支持透明 PNG、WebP 和 GIF，GIF 最长边 1024 像素。","Drag to move or tap then pull the lower-right corner to resize in live and edit modes. PNG, WebP and GIF supported. GIF up to 1024 px."));box.addView(tip);
            box.addView(button(t("桌宠互动","Pet interactions"),v->PalPicker.interactions(this)));
            box.addView(button(t("选择骑行伙伴","Choose companion"),v->PalPicker.open(this)));
            box.addView(button(t("导入透明图片或 GIF","Import image / GIF"),v->pick(true)));
            if(file(true).exists())box.addView(button(t("使用已导入形象","Use saved image"),v->{put("pet",4);show(PET,true);}));
        }else{
            if(id==8)box.addView(button(t("速度表样式与量程","Speed dial & range"),v->speedSettings()));
            box.addView(button(t("单项背景与毛玻璃","Card background & glass"),v->cardSettings(id)));
            LinearLayout colors=new LinearLayout(this);box.addView(colors);
            for(int col:new int[]{mint,blue,Color.WHITE,0xffffcc80,0xffff99ac,0xffc6aeff}){
                Button b=button("",v->put(k+"ink",col));b.setBackgroundColor(col);bar(colors,b);
            }
            EditText hex=new EditText(this);hex.setSingleLine();hex.setHint("#RRGGBB");
            box.addView(hex);box.addView(button(t("应用色值","Apply hex"),v->{
                try{String z=hex.getText().toString().trim();if(z.length()!=7)throw new IllegalArgumentException();put(k+"ink",Color.parseColor(z));}
                catch(Exception ex){say("#RRGGBB");}
            }));
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(box);
        boolean fallback=id==DATE&&stage.temporaryClock;
        new AlertDialog.Builder(this).setTitle(label(id)).setView(scroll)
            .setNeutralButton(fallback?t("隐藏备用时钟","Hide idle clock"):shown(id)?t("隐藏","Hide"):t("显示","Show"),(d,w)->show(id,!fallback&&!shown(id)))
            .setNegativeButton(t("复位","Reset"),(d,w)->{p.edit().remove(k+"alpha").remove(k+"ink").apply();
                draft.resetField(stage.position(id),sizeKey);if(id==8)stage.flow.reset();layoutChanged();})
            .setPositiveButton(android.R.string.ok,null).show();
    }
    // Access only on the UI thread. Older loads or imports may finish after a new selection.
    final int[] mediaGeneration=new int[4];
    AlertDialog petDialog;
    File palFile(int slot){return slot==1?file(true):new File(getFilesDir(),"dash-pet-"+slot);}
    void pickPal(int slot){
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),8280+slot);}
        catch(Exception e){say(t("没有文件选择器","No picker available"));}
    }
    void loadActions(){
        for(int i=2;i<=3;i++){
            int slot=i;File f=palFile(slot);
            if(!f.exists())continue;
            int request=++mediaGeneration[slot];
            new Thread(()->{
                try{
                    Image image=decode(f,true);
                    runOnUiThread(()->{if(!isDestroyed()&&request==mediaGeneration[slot])stage.actions[slot]=image;});
                }catch(IOException|RuntimeException|OutOfMemoryError ignored){}
            },"pal-load").start();
        }
    }
    File file(boolean pet){return pet?new File(getFilesDir(),"dash-pet"):PhotoShelf.current(this,p);}
    void pick(boolean pet){
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),pet?501:502);}
        catch(Exception e){say(t("没有文件选择器","No picker available"));}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==WhalePack.PICK){
            if(!lockPanel&&result==RESULT_OK&&data!=null)WhalePack.receive(this,data.getData());
            return;
        }
        if(editor&&(code==ThemeExchange.SAVE||code==ThemeExchange.LOAD)){
            if(result==RESULT_OK&&data!=null)ThemeExchange.transfer(this,data.getData(),code==ThemeExchange.SAVE);
            return;
        }
        if(panels!=null&&panels.result(code,result,data))return;
        if(panels!=null&&AudioDeck.accept(this,code,result,data)){panels.refresh();return;}
        if(code==507){
            int mode=permissionMode;permissionMode=-1;
            if(mode>=0&&android.provider.Settings.canDrawOverlays(this)){
                permissionMode=mode;stage.post(this::afterPermission);
            }
            else {pendingMap=null;say(t("仍在使用仪表，尚未允许悬浮窗","Overlay permission missing. Dashboard kept open."));}
            return;
        }
        boolean pal=code>=8281&&code<=8283;
        if(lockPanel||(!pal&&code!=501&&code!=502)||result!=RESULT_OK||data==null||data.getData()==null)return;
        boolean pet=pal||code==501;int index=pal?code-8280:pet?1:0,request=++mediaGeneration[index];
        new Thread(()->{
            File tmp=null;
            try{
                tmp=File.createTempFile(file(pet).getName(),".part",getFilesDir());
                try(InputStream in=getContentResolver().openInputStream(data.getData());OutputStream out=new FileOutputStream(tmp)){
                    if(in==null)throw new IOException();
                    byte[] buf=new byte[8192];int n,total=0;
                    while((n=in.read(buf))!=-1){if((total+=n)>16*1024*1024)throw new IOException();out.write(buf,0,n);}
                }
                Image img=decode(tmp,pet);
                File ready=tmp;
                PhotoTheme palette=pet?null:new PhotoTheme(img.bitmap);
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing()||request!=mediaGeneration[index]){ready.delete();return;}
                    File dest=pet?palFile(index):PhotoShelf.next(this);
                    if(!ready.renameTo(dest)){ready.delete();importError();return;}
                    if(index>1)stage.actions[index]=img;
                    else if(pet){stage.avatar=img;put("pet",4);show(PET,true);}
                    else PhotoShelf.apply(this,dest,img.bitmap,palette);
                    if(pal&&petDialog!=null&&petDialog.isShowing()){
                        petDialog.dismiss();PalPicker.interactions(this);
                    }
                    stage.invalidate();
                });
            }catch(Exception|OutOfMemoryError e){
                if(tmp!=null)tmp.delete();
                runOnUiThread(()->{
                    if(!isDestroyed()&&!isFinishing()&&request==mediaGeneration[index]){
                        importError();
                        if(pet&&stage.avatar==null||!pet&&stage.bg==null)load(pet);
                    }
                });
            }
        },"dash-import").start();
    }
    private void importError(){say(t("导入失败，已保留原图。请检查格式和大小。","Could not import. Previous image kept. Check format and size."));}
    static class Image {
        Bitmap bitmap;Movie movie;Canvas frame;
        boolean animated(){return movie!=null&&movie.duration()>0;}
        Bitmap frameAt(long elapsed){
            if(movie!=null){
                movie.setTime((int)(Math.max(0,elapsed)%Math.max(1,movie.duration())));
                bitmap.eraseColor(Color.TRANSPARENT);
                movie.draw(frame,0,0);
            }
            return bitmap;
        }
    }
    static Image decode(File f,boolean pet)throws IOException{
        Image image=new Image();String path=f.getAbsolutePath();
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(path,o);
        if(o.outWidth<1||o.outHeight<1||(long)o.outWidth*o.outHeight>64000000L)throw new IOException();
        if(pet&&"image/gif".equals(o.outMimeType)){
            if(o.outWidth>1024||o.outHeight>1024)throw new IOException();
            image.movie=Movie.decodeFile(path);
            if(image.movie==null||image.movie.width()<1||image.movie.height()<1
                ||image.movie.width()>1024||image.movie.height()>1024)throw new IOException();
            image.bitmap=Bitmap.createBitmap(image.movie.width(),image.movie.height(),Bitmap.Config.ARGB_8888);
            image.frame=new Canvas(image.bitmap);
            image.frameAt(0);
            return image;
        }
        o.inJustDecodeBounds=false;o.inSampleSize=1;
        while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>(pet?1024:2048))o.inSampleSize*=2;
        image.bitmap=BitmapFactory.decodeFile(path,o);if(image.bitmap==null)throw new IOException();
        return image;
    }
    String loadedPhoto="";
    boolean syncPhoto(){
        String next=p.getInt("photoTheme",-1)==theme||p.getBoolean("skyCustom",false)?file(false).getName():"";
        if(next.equals(loadedPhoto))return false;
        loadedPhoto=next;mediaGeneration[0]++;stage.bg=null;
        if(!next.isEmpty())load(false);
        return true;
    }
    void load(boolean pet){
        File source=file(pet);
        if(!permitted()||!source.exists())return;
        int index=pet?1:0,request=++mediaGeneration[index];
        new Thread(()->{try{
            Image img=decode(source,pet);
            runOnUiThread(()->{if(isDestroyed()||isFinishing()||request!=mediaGeneration[index])return;if(pet)stage.avatar=img;else stage.bg=img.bitmap;stage.invalidate();});
        }catch(Exception|OutOfMemoryError ignored){}}).start();
    }
    void city(){Weather.show(this);}
    public void onRequestPermissionsResult(int code,String[] p,int[] results){
        super.onRequestPermissionsResult(code,p,results);if(code==Weather.REQUEST)Weather.permission(this);
        if(code==MusicLibrary.PERMISSION){
            if(results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)
                new MusicLibrary(this).scan(null);
            else say(t("未授予音乐权限，仍可手动选歌或选择文件夹","Choose files or a folder without library access"));
        }
    }
    @Override public void onSaveInstanceState(Bundle bundle){
        bundle.putString("pendingMap",pendingMap);
        bundle.putInt("permissionMode",permissionMode);
        if(editor)bundle.putInt(PREVIEW_AXIS,previewAxis);
        super.onSaveInstanceState(bundle);
    }
    int permissionMode=-1,startingMode=-1;
    private boolean leaving;
    void leaveEditor(){
        if(leaving||isFinishing())return;
        if(!editor||!draft.dirty()){finish();return;}
        leaving=true;
        new AlertDialog.Builder(this).setTitle(t("布局尚未生效","Pending layout"))
            .setMessage(t("保存本次位置和大小调整？已即时生效的主题设置不受影响。","Save pending positions and sizes? Applied theme settings stay unchanged."))
            .setPositiveButton(t("生效并退出","Apply & exit"),(d,i)->{applyLayout();finish();})
            .setNegativeButton(t("继续编辑","Keep editing"),null)
            .setNeutralButton(t("放弃布局","Discard layout"),(d,i)->finish())
            .setOnDismissListener(d->leaving=false).show();
    }
    @Override public void onBackPressed(){
        if(editor){leaveEditor();return;}
        if(lab!=null&&!lab.folded){if(lab.compact)lab.fold();else lab.close();return;}
        if(panels==null||!panels.back())super.onBackPressed();
    }
    void openMap(String pkg){
        if(startingMode>=0||!visible)return;
        if(getPackageManager().getLaunchIntentForPackage(pkg)==null){
            say(t("未安装该地图或没有可用入口","Map unavailable"));return;
        }
        pendingMap=pkg;
        say(android.provider.Settings.canDrawOverlays(this)?
            t("地图左侧白条向右滑，打开完整仪表","Swipe right from the left edge for the full dashboard"):
            t("请允许显示在其他应用上层，然后返回","Allow display over other apps, then return"));
        SharedPreferences prefs=getSharedPreferences("ui",0);
        switchToOverlay(OverlayPreview.mode(prefs,"group."+prefs.getInt("activeGroup",0)+"."));
    }
    void chooseDisplay(){
        pendingMap=null;
        if(lockPanel||editor||startingMode>=0)return;
        String[] choices=new String[7];choices[6]=t("全屏特效","Screen effects");choices[5]=t("仪表亮度","Brightness");choices[4]=t("骑行与能耗","Ride energy");
        for(int i=0;i<3;i++)choices[i]=t("悬浮窗  ·  ","Overlay  ·  ")+OverlayPreview.name(i);
        choices[3]=t("返回应用","Back to app");
        new AlertDialog.Builder(this).setTitle(t("切换显示方式","Switch display"))
            .setItems(choices,(d,i)->{if(i==6)DashEffects.options(this);else if(i==5)RideLook.lightDialog(this);else if(i==4)RideReport.show(this);else if(i==3)Modes.back(this,false);else switchToOverlay(i);})
            .setNegativeButton(t("继续使用仪表","Keep dashboard"),null).show();
    }
    void afterPermission(){
        if(permissionMode<0||!visible||foreground!=this||!android.provider.Settings.canDrawOverlays(this))return;
        int mode=permissionMode;permissionMode=-1;switchToOverlay(mode);
    }
    void switchToOverlay(int mode){
        if(lockPanel||editor||isFinishing()||startingMode>=0||mode<0||mode>2)return;
        if(!android.provider.Settings.canDrawOverlays(this)){
            permissionMode=mode;
            try{startActivityForResult(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:"+getPackageName())),507);}
            catch(RuntimeException ex){permissionMode=-1;say(t("请在系统设置中允许悬浮窗","Allow overlays in Android Settings"));}
            return;
        }
        if(foreground!=this||!visible)return;
        startingMode=mode;
        try{startForegroundService(new Intent(this,Overlay.class).setAction(Overlay.FROM_PANEL));}
        catch(RuntimeException blocked){startingMode=-1;say(t("启动失败，已保留仪表","Could not start overlay. Dashboard kept open."));}
    }
    // Called after service promotion. Windows remain detached until onActivityStopped.
    void overlayReady(){
        SharedPreferences pref=getSharedPreferences("ui",0);
        if(pendingMap!=null){
            String pkg=pendingMap;pendingMap=null;startingMode=-1;
            try{
                Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
                if(launch==null||!visible)throw new ActivityNotFoundException();
                try{Overlay.active.bar.attachSideTab();}
                catch(RuntimeException denied){
                    Modes.stopFloat(this);
                    say(t("无法显示仪表入口，请检查悬浮窗权限","Check overlay permission"));
                    return;
                }
                pref.edit().putBoolean("float",true).apply();
                startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                p.edit().putString("lastMap",pkg).apply();
                Modes.requestFloat=false;
                finish();
            }catch(RuntimeException e){
                Modes.stopFloat(this);
                say(t("地图启动失败，已保留仪表","Could not open map"));
            }
            return;
        }
        OverlayPreview.choose(pref,"group."+pref.getInt("activeGroup",0)+".",startingMode);
        pref.edit().putBoolean("float",true).apply();startingMode=-1;
        Modes.requestFloat=false;
        moveTaskToBack(true);finish();
    }
    /** Shared live renderer for the activity and the landscape-only map window. */
    static class Surface extends View {
        final Dashboard owner;
        final SharedPreferences p;
        final String landscape;
        final int landscapeStyle;
        String[] mapFields;
        NowPlaying mapMusic;
        RideFX fx;
        int mapFocus=-1;
        Surface(Context context,Dashboard activity){
            super(context);owner=activity;
            p=context.getSharedPreferences("dashboard",0);
            landscapeStyle=activity==null?DashFields.style(p,true):0;
            landscape=DashFields.base(true,landscapeStyle);
        }
        int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
        String key(int id){return owner==null?landscape+id+".":owner.key(id);}
        boolean shown(int id){return owner==null?DashFields.shown(p,landscape,landscapeStyle,id):owner.shown(id);}
        int themeId(){return owner==null?sharedTheme(p):owner.theme;}
        int accent(){
            if(Cabin.mode(p)!=0)return Cabin.tone(p);
            if(owner!=null)return owner.accent();
            int theme=themeId();
            if(theme==SkyLayout.ID)return SkyFace.accents[SkyFace.scene(p)];
            return p.getInt("photoTheme",-1)==theme?p.getInt("photoAccent",Cluster.accent[theme]):Cluster.accent[theme];
        }
        void loadMapArt(boolean pet){
            File file=pet?new File(getContext().getFilesDir(),"dash-pet"):PhotoShelf.current(getContext(),p);
            if(!file.isFile())return;
            new Thread(()->{
                try{
                    Image image=decode(file,pet);
                    new Handler(Looper.getMainLooper()).post(()->{
                        if(!isAttachedToWindow())return;
                        if(pet)avatar=image;else bg=image.bitmap;
                        invalidate();
                    });
                }catch(IOException|RuntimeException|OutOfMemoryError ignored){}
            },"map-art").start();
        }
        final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        final DialFlow flow=new DialFlow(this);
        final RectF[] boxes=new RectF[16];
        final Typeface racing=Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC);
        final Typeface figures=Typeface.create("sans-serif-condensed",Typeface.BOLD);
        final Typeface heavy=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        final Typeface normal=Typeface.create("sans-serif",Typeface.NORMAL);
        final Stickers stickers=new Stickers(); Bitmap bg;Image avatar;
        float w,h,top;
        int selected=-1;
        float downX,downY,startX,startY;
        boolean moved;

        final Frost frost=new Frost();
        final SkyFace sky=new SkyFace();
        final WeatherCanvas meteo=new WeatherCanvas();
        float left;
        final Instrument face=new Instrument();
        final class Instrument extends Cluster.Face {
            Canvas c;
            boolean cockpitFont;
            float length(String text,float size,int weight){
                brush.setTypeface(weight==1?(cockpitFont?figures:heavy):normal);brush.setTextSize(size);
                return brush.measureText(text);
            }
            void type(String s,float x,float y,float size,float max,int color,int weight){
                brush.setStyle(Paint.Style.FILL);brush.setColor(color);
                brush.setTypeface(weight==2?racing:weight==1?(cockpitFont?figures:heavy):normal);
                brush.setTextAlign(Paint.Align.CENTER);brush.setTextSize(size);
                float measured=brush.measureText(s);
                if(measured>max)brush.setTextSize(size*max/measured);
                c.drawText(s,x,y-(brush.ascent()+brush.descent())*.5f,brush);
            }
            void pen(float size,int color){
                brush.setColor(color);brush.setStyle(Paint.Style.STROKE);brush.setStrokeCap(Paint.Cap.ROUND);brush.setStrokeWidth(size);
            }
            void stroke(float x,float y,float u,float v,float width,int color){pen(width,color);c.drawLine(x,y,u,v,brush);}
            void arc(float x,float y,float radius,float start,float sweep,float width,int color){
                pen(width,color);c.drawArc(x-radius,y-radius,x+radius,y+radius,start,sweep,false,brush);
            }
            void block(float x,float y,float width,float height,float corner,int color){
                brush.setColor(color);brush.setStyle(Paint.Style.FILL);c.drawRoundRect(x,y,x+width,y+height,corner,corner,brush);
            }
        }
        final RideLook look=new RideLook();
        boolean tapTrip,average;
        int activeMask,chosenMask;
        long resizedAt;
        final Cabin cabin=new Cabin();
        boolean hadMusic;
        int geometry(){int m=Cabin.mode(p);return m==0?themeId():8+m;}
        String scaleKey(int id){if(Cabin.mode(p)!=0)return position(id)+"size";return DashLayout.sizeKey(key(id),id,themeId(),activeMask,chosenMask);}
        boolean temporaryClock;
        String dragKey;
        float dragX,dragY;
        String position(int i){return positionKey(key(i),i,geometry(),activeMask);}
        RectF bounds(int id,float cx,float cy,float rw,float rh){
            String sk=scaleKey(id),pos=position(id);
            LayoutDraft draft=owner!=null&&owner.editor?owner.draft:null;
            int saved=p.getInt(sk,100);
            float scale=(draft==null?saved:draft.size(sk,saved))*.01f;
            float a=Math.min(w,rw*scale),b=Math.min(h,rh*scale);
            float px=p.getFloat(pos+"x",cx/w),py=p.getFloat(pos+"y",cy/h);
            if(draft!=null){
                px=draft.coordinate(pos+"x",px,cx/w);py=draft.coordinate(pos+"y",py,cy/h);
                if(selected==id&&moved){px=dragX;py=dragY;}
            }
            float x=clamp(px*w,a/2,w-a/2),y=clamp(py*h,b/2,h-b/2);
            return new RectF(x-a/2,y-b/2,x+a/2,y+b/2);
        }
        final String[] sample={"52.76","-8.63","79","12","31.60","-455","56.4","1.78","36.8","18.42","42"};
        protected void onDraw(Canvas c){
            boolean lockPanel=owner!=null&&owner.lockPanel,editor=owner!=null&&owner.editor;
            boolean visible=owner==null?isShown():owner.visible;
            int previewMode=owner==null?LIVE:owner.previewMode,theme=themeId();
            if(lockPanel&&!owner.permitted())return;
            int ww=getWidth()-getPaddingLeft()-getPaddingRight(),hh=getHeight()-getPaddingTop()-getPaddingBottom();
            if(ww<20||hh<20)return;
            if(editor){
                android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();
                owner.getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
                float ratio=(float)metrics.widthPixels/Math.max(1,metrics.heightPixels);
                if(ww>hh*ratio)ww=Math.round(hh*ratio);else hh=Math.round(ww/ratio);
            }
            w=ww;h=hh;left=getPaddingLeft()+(getWidth()-getPaddingLeft()-getPaddingRight()-w)/2;
            top=getPaddingTop()+(getHeight()-getPaddingTop()-getPaddingBottom()-h)/2;
            c.save();
            boolean moon=theme==SkyLayout.ID;
            frost.scene=moon?SkyFace.scene(p):0;
            Bitmap art=Cabin.mode(p)!=0&&moon&&!p.getBoolean("skyCustom",false)?null:moon?(bg!=null&&p.getBoolean("skyCustom",false)?bg:sky.picture(getContext(),frost.scene)):
                p.getInt("photoTheme",-1)==theme?bg:null;
            int cockpit=Cabin.mode(p);
            if(cockpit==0)cabin.reset();
            frost.cabin=cockpit;
            if(cockpit!=0&&p.getInt("photoTheme",-1)!=theme&&!(moon&&p.getBoolean("skyCustom",false)))
                art=sky.picture(getContext(),CabinArt.scenes[cockpit]);
            Arrays.fill(boxes,null);
            long now=System.currentTimeMillis();
            String[] live=owner==null?mapFields:editor&&previewMode!=LIVE?null:owner.gps.fields(Monitor.active==null?null:Monitor.active.current());
            boolean demo=editor&&previewMode==ROAD_DEMO;
            String[] fields=DashLayout.readings(editor,demo?FULL:previewMode,live,sample),data=new String[15];
            if(demo)owner.demoFrame(fields);
            if(fx!=null)fx.update(fields==null?Float.NaN:RideLight.number(fields[8]));
            boolean keep=keepSlots(editor,previewMode,false,getContext().getSharedPreferences("ui",0).getBoolean("keepDashboard",true));
            int selectedMask=0,extras=0;
            for(int i=0;i<15;i++){
                if(!shown(i))continue;
                selectedMask|=1<<i;
                String v=i<11?fields[i]:i==DATE?android.text.format.DateFormat.format("HH:mm",now).toString():Weather.value(p,i);
                if(owner!=null&&owner.studio&&i>=WEATHER)v=i==WEATHER?t("晴","Clear"):i==TEMP?"21.5":"63";
                if(i<DATE)data[i]=DisplayPolicy.text(v);
                else if(Cluster.valid(v)){extras|=1<<i;data[i]=v;}
            }
            int mask=DashLayout.visible(selectedMask,fields,extras,keep,false,p.contains(key(DATE)+"on"));
            temporaryClock=(mask&(1<<DATE))!=0&&data[DATE]==null;
            if(temporaryClock)data[DATE]=android.text.format.DateFormat.format("HH:mm",now).toString();
            long frameTime=SystemClock.uptimeMillis();
            if(mask!=activeMask)resizedAt=visible&&!editor&&!lockPanel&&activeMask!=0&&Motion.enabled()?frameTime:0;
            activeMask=mask;chosenMask=selectedMask;
            float reveal=1;
            if(resizedAt!=0&&frameTime-resizedAt<180){
                reveal=.955f+.045f*Motion.ease.getInterpolation((frameTime-resizedAt)/180f);
                postInvalidateOnAnimation();
            }
            frost.skyOnly=moon&&(mask&DATA_FIELDS)==0;
            boolean full=owner!=null&&!editor;
            if(!full){c.translate(left,top);c.clipRect(0,0,w,h);}
            frost.wash=fx!=null&&fx.lit;
            c.save();
            if(full&&owner.lab!=null)owner.lab.cut(c);
            frost.begin(c,full?getWidth():ww,full?getHeight():hh,theme,art,cockpit!=0&&p.getInt("photoTheme",-1)!=theme&&!p.getBoolean("skyCustom",false)?100:moon?p.getInt("skyOpacity",100):p.getInt("opacity",65));
            c.restore();
            frost.insetX=full?left:0;frost.insetY=full?top:0;
            if(full){c.translate(left,top);c.clipRect(0,0,w,h);}
            face.c=c;face.cockpitFont=cockpit!=0;sky.portrait=h>w;
            boolean effects=p.getInt("light.mode",0)!=0||p.getInt("light.low",0)>0||p.getInt("light.fast",0)>0;
            if(effects&&fields!=null){
                int sign=demo?1:editor&&previewMode!=LIVE?0:RideBook.get(getContext()).sign();
                look.update(p,accent(),fields,sign);
            }else effects=false;
            if(selected>=0&&!position(selected).equals(dragKey))selected=-1;
            float spacing=Math.min(w,h)*.019f;
            float edge=spacing*p.getInt("diy.margin",100)/100f,gap=spacing*.55f*p.getInt("diy.gap",100)/100f;
            SharedPreferences uiPrefs=getContext().getSharedPreferences("ui",0);
            boolean studioWeather=owner!=null&&owner.studio;
            int skyCode=studioWeather?0:Weather.ready(p)?p.getInt("code",-1):-1;
            boolean sunnyHours=studioWeather||p.getInt("daylight",1)==1;
            boolean fusion=owner!=null&&owner.lab!=null&&owner.lab.active();
            java.util.List<Cluster.Cell> layout;
            if(fusion){
                edge=0;gap=spacing*.35f;
                layout=flow.navigation(owner.lab.geometry(ww,hh),mask);
                owner.lab.tint(accent());
            }else layout=flow.arrange(mask,edge,gap);
            if(cockpit!=0&&hadMusic!=!flow.song.isEmpty()){
                hadMusic=!flow.song.isEmpty();
                if(visible&&!editor&&Motion.enabled()){
                    resizedAt=frameTime;reveal=.955f;postInvalidateOnAnimation();
                }
            }
            if(!fusion&&cockpit!=0)cabin.panel(c,flow.cabin,accent(),edge,gap,w-2*edge,h-2*edge);
            int group=fusion?p.getInt("navGroup",1):1,until=0;
            for(int index=0;index<layout.size();index++){
                Cluster.Cell cell=layout.get(index);
                if(group>1&&index>=until&&cell.id!=8){
                    until=NavFusion.groupEnd(layout,index,group>=5?15:group);
                    Cluster.Cell last=layout.get(until-1);
                    RectF shared=new RectF(cell.x*w+gap,cell.y*h+gap,(last.x+last.w)*w-gap,(cell.y+cell.h)*h-gap);
                    float curve=Math.min(spacing*1.45f,shared.height()*.2f);
                    frost.panel(c,shared,curve,p,cell.id);
                    Paint line=new Paint();line.setColor((accent()&0xffffff)|0x44000000);line.setStrokeWidth(Math.max(1,spacing*.055f));
                    for(int j=index+1;j<until;j++){
                        float divider=layout.get(j).x*w;
                        c.drawLine(divider,shared.top+shared.height()*.22f,divider,shared.bottom-shared.height()*.22f,line);
                    }
                }
                int id=cell.id;
                float x=edge+(cell.x+cell.w/2)*(w-2*edge),y=edge+(cell.y+cell.h/2)*(h-2*edge);
                float cw=Math.max(1,cell.w*(w-2*edge)-2*gap),ch=Math.max(1,cell.h*(h-2*edge)-2*gap);
                RectF r=boxes[id]=flow.automatic?
                    new RectF(x-cw/2,y-ch/2,x+cw/2,y+ch/2):bounds(id,x,y,cw,ch);
                String title=owner==null?"":owner.label(id),unit="";
                if(id<11){
                    title=Caption.name(uiPrefs,id);unit=Caption.unit(uiPrefs,id);
                }
                if(id==9&&average){
                    RideBook book=RideBook.get(getContext());book.expire();
                    title=t("移动均速","Moving AVG");unit="km/h";
                    data[id]=book.ride.ms>0?RideReport.f("%.1f",book.ride.avg()):"—";
                }
                if(id==DATE)title=new java.text.SimpleDateFormat("MM/dd EEE",Lang.en?Locale.US:Locale.CHINA).format(new Date());
                if(id==WEATHER){
                    title=studioWeather?t("示例天气","Sample"):p.getString("place","");
                    if(title.isEmpty()||title.equals("附近")||title.equals("Nearby"))
                        title=t("本地天气","Local weather");
                }
                if(id==TEMP)title=t("室外气温","Air temp");
                if(id==HUM)title=t("相对湿度","Humidity");
                if(id==TEMP)unit="°C";
                if(id==HUM)unit="%";
                int ink=p.getInt(key(id)+"ink",accent());
                int alpha=p.getInt(key(id)+"alpha",100)*255/100;
                c.save();
                if(reveal<1)c.scale(reveal,reveal,r.centerX(),r.centerY());
                c.clipRect(r);if(alpha!=255)c.saveLayerAlpha(r,alpha);
                float radius=Math.min(Math.min(r.width(),r.height())*.19f,Math.min(w,h)*(theme==1||theme==5?.014f:.048f));
                if(moon&&h>w)radius=Math.min(radius,w*.032f);
                if(index>=until){
                    if(cockpit==0||p.contains("card."+id+".color")||p.contains("card."+id+".end")||p.contains("card."+id+".glass"))frost.panel(c,r,radius,p,id);
                    if(effects)look.outline(c,r,radius,id);
                }
                if(Frost.option(p,id,"title",1)==0)title="";
                if(Frost.option(p,id,"unit",1)==0)unit="";
                frost.content(c,r,p,id);
                c.translate(r.left,r.top);
                int dial=id==8?p.getInt(Cabin.dialKey(p),0):0;
                if(cockpit!=0&&dial==0){
                    int range=p.getInt("dialRange",120);
                    meteo.c=c;
                    int textColor=p.getInt(key(id)+"ink",CabinArt.mix(accent(),CabinArt.WHITE,.91f));
                    CabinArt.field(face,meteo,cockpit,id,title,DisplayPolicy.text(data[id]),unit,r.width(),r.height(),
                        accent(),textColor,skyCode,sunnyHours,range,id==8?cabin.trace(this,data[id],range):0);
                    if(id==8&&!editor&&!lockPanel&&visible)cabin.welcome(this,face,cockpit,r.width(),r.height(),accent(),frameTime);
                    meteo.c=null;
                }else if(id>=WEATHER&&id<=HUM&&data[id]!=null){
                    int caption=moon?SkyFace.ICE:theme==2?0xff395373:0xffc2d1e1;
                    SkyTile.classic(face,r.width(),r.height(),id,title,data[id],unit,skyCode,sunnyHours,ink,caption);
                }else if(dial>0)SpeedDial.draw(face,dial,p.getInt("dialRange",120),title,data[id],unit,r.width(),r.height(),ink,cockpit==0&&FloatSkin.light(Frost.option(p,8,"color",Cluster.base[theme]))?0xff102641:0xfff8fdff);
                else if(moon)sky.draw(c,cell.rank,id,title,data[id],unit,r.width(),r.height(),ink);
                else face.draw(theme,cell.rank,id,title,data[id],unit,r.width(),r.height(),ink);
                if(alpha!=255)c.restore();c.restore();
            }
            if(effects&&owner!=null)look.edges(c,w,h);
            if(shown(PET)&&(p.getInt("pet",0)!=4||avatar!=null)){
                float size=Math.min(w,h)*.15f;
                boolean openSky=h>w&&flow.song.isEmpty()&&boxes[8]!=null&&boxes[8].top>size&&
                    (moon||p.getInt("photoTheme",-1)==theme);
                for(int j=0;j<15&&openSky;j++)if(boxes[j]!=null&&boxes[j].top<size&&boxes[j].right>w-size*1.3f)openSky=false;
                if(cockpit!=0)size=Math.min(w,h)*.137f;
                float px=cockpit==0?w*.91f:w-size*.74f,py=cockpit==0?(openSky?size*.68f:h*.87f):h-size*.77f;
                RectF r=boxes[PET]=petPointer>=0?petRect:bounds(PET,px,py,size,size);
                if(fusion){
                    float side=Math.min(Math.min(w,h)*.115f,h*.068f);
                    r.set(w-side-spacing,h-side-spacing,w-spacing,h-spacing);
                }
                c.save();
                boolean petLive=owner!=null&&!editor&&!lockPanel&&visible&&Motion.enabled();
                if(!fusion&&petLive&&petPointer<0){
                    long petNow=SystemClock.uptimeMillis();
                    boolean roam=!cornerVisible&&flow.song.isEmpty()&&p.getBoolean("palRoam",false);
                    float anchorX=r.left,anchorY=r.top;
                    float min=-r.left,max=w-r.right;
                    if(roam){
                        for(int id:protectedFields){
                            RectF b=boxes[id];
                            if(b==null||r.bottom<=b.top||r.top>=b.bottom)continue;
                            if(b.right<=r.left)min=Math.max(min,b.right-r.left);
                            else if(b.left>=r.right)max=Math.min(max,b.left-r.right);
                            else {min=max=0;}
                        }
                    }
                    if(cornerVisible&&tapStart>0&&petNow-tapStart<3000){r.set(petRect);motion.x=r.left-anchorX;motion.y=r.top-anchorY;motion.last=motion.rest=petNow;}
                    else if(motion.step(petNow,min,-r.top,max,h-r.bottom,r.width(),roam)){
                        r.offset(motion.x,motion.y);
                        postInvalidateDelayed(Math.abs(motion.vx)+Math.abs(motion.vy)>r.width()?20:60);
                    }
                    long elapsed=petNow-tapStart;
                    if(tapStart>0&&elapsed<700&&p.getBoolean("palBounce",true)){
                        float z=(float)(.21*Math.sin(elapsed*.019)*Math.exp(-elapsed*.005));
                        c.scale(1+z*.6f,1-z,r.centerX(),r.bottom);
                        postInvalidateDelayed(20);
                    }
                }
                c.saveLayerAlpha(r,p.getInt(key(PET)+"alpha",100)*255/100);
                companion(c,r,fields==null?Float.NaN:RideLight.number(fields[8]));c.restore();c.restore();if(owner!=null&&!lockPanel&&cornerVisible)drawCorner(c,r);
            }
            flow.draw(c);
            if(owner!=null&&owner.panels!=null)owner.panels.nowPlaying.layoutMusic();
            if(mapMusic!=null)mapMusic.layoutMusic();
            if(owner==null&&mapFocus>=0&&mapFocus<11){
                boolean avg=mapFocus==9&&average;
                String label=avg?t("移动均速","Moving AVG"):Caption.name(uiPrefs,mapFocus);
                String suffix=avg?"km/h":Caption.unit(uiPrefs,mapFocus);
                c.drawColor(0xea081421);
                face.type(label,w*.5f,h*.28f,h*.12f,w*.88f,0xffd1e7f3,1);
                face.type((data[mapFocus]==null?"—":data[mapFocus])+" "+suffix,w*.5f,h*.60f,h*.31f,w*.86f,0xffffffff,1);
            }
            if(editor&&mask==0&&!shown(PET)){
                face.type(t("暂无读数 · 点上方切换预览或选择组件","No readings · Switch preview or choose fields"),w/2,h/2,dp(15),w*.88f,0xff9ac8de,1);
            }
            c.restore();
        }
        final int[] protectedFields={8,2,6};
        final PalMotion motion=new PalMotion();
        final Image[] actions=new Image[4];
        long tapStart,dragStart;
        Whale whale;
        void companion(Canvas c,RectF r,float speed){
            int which=p.getInt("pet",0);
            if(which>=Whale.AUTO&&which<=165){
                int pack=WhalePack.kind(getContext());
                if(whale==null||whale.pack!=pack)whale=new Whale(pack);
                if(which>65&&!WhaleStore.contains(pack,which-66))which=65;
                boolean interactive=owner!=null&&!owner.editor&&!owner.lockPanel;
                boolean play=(owner==null||owner.visible)&&isShown()&&getWindowVisibility()==VISIBLE&&Motion.enabled();
                whale.draw(this,c,r,which,interactive?tapStart:0,interactive&&petPointer>=0&&petMoved&&!resizing,speed,play);
                return;
            }
            whale=null;
            if(which!=4){
                stickers.draw(getResources(),c,r,which);
                if(which>=35&&which<=64&&isShown()&&getWindowVisibility()==VISIBLE&&(owner==null||owner.visible))
                    postInvalidateDelayed(66);
                return;
            }
            if(avatar==null)return;
            long now=SystemClock.uptimeMillis(),elapsed=now;
            Image active=avatar;
            if(owner!=null&&!owner.editor&&!owner.lockPanel){
                if(petPointer>=0&&petMoved&&!resizing&&actions[3]!=null){
                    active=actions[3];elapsed=now-dragStart;
                }else if(petPointer<0&&tapStart>0&&now-tapStart<2200&&actions[2]!=null){
                    active=actions[2];elapsed=now-tapStart;
                    if(!active.animated())postInvalidateDelayed(2200-elapsed);
                }
            }
            Bitmap image=active.frameAt(elapsed);
            float iw=image.getWidth(),ih=image.getHeight();
            float z=Math.min(r.width()/iw,r.height()/ih);
            c.save();c.translate(r.centerX()-iw*z/2,r.centerY()-ih*z/2);c.scale(z,z);
            c.drawBitmap(image,0,0,null);
            if((owner==null?isShown():owner.visible)&&active.animated())postInvalidateDelayed(66);
            c.restore();
        }
        final RectF petRect=new RectF(),origin=new RectF();
        final Paint corner=new Paint(Paint.ANTI_ALIAS_FLAG);
        int petPointer=-1,petScale;
        boolean resizing,petMoved,cornerVisible;
        float petX,petY;
        String petKey;
        void drawCorner(Canvas c,RectF r){
            float len=Math.min(dp(8),r.width()*.20f);
            float x=r.right-dp(2),y=r.bottom-dp(2);
            corner.setStrokeCap(Paint.Cap.ROUND);
            corner.setColor(0x55051422);
            c.drawCircle(x-len*.5f,y-len*.5f,len*.91f,corner);
            corner.setColor(resizing&&petPointer>=0?0xbe76efd0:0x99ffffff);
            corner.setStrokeWidth(getResources().getDisplayMetrics().density*1.15f);
            c.drawLine(x-len,y,x,y-len,corner);
            c.drawLine(x-len*.44f,y,x,y-len*.44f,corner);
        }
    }
    final class Stage extends Surface {
        Stage(){super(Dashboard.this,Dashboard.this);}
        long lastPetTap;
        VelocityTracker velocity;
        void releaseTracker(){
            if(velocity!=null){velocity.recycle();velocity=null;}
        }
        boolean petHeld;
        final Runnable hideCorner=()->{cornerVisible=false;invalidate();};
        void corner(boolean show){
            removeCallbacks(hideCorner);
            cornerVisible=show;
            if(show)postDelayed(hideCorner,3000);
            invalidate();
        }
        final Runnable holdPet=()->{
            if(!visible||petPointer<0||petMoved||!isAttachedToWindow())return;
            petHeld=true;lastPetTap=0;corner(false);
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            PalPicker.open(Dashboard.this);
        };
        protected void onDetachedFromWindow(){
            releaseTracker();removeCallbacks(holdPet);corner(false);super.onDetachedFromWindow();
        }
        boolean petTouch(MotionEvent event){
            if(lockPanel)return false;
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                removeCallbacks(holdPet);petPointer=-1;
                RectF r=boxes[PET];if(r==null)return false;
                petX=event.getX()-left;petY=event.getY()-top;
                float hit=Math.min(dp(22),r.width()*.42f);
                resizing=cornerVisible&&petX>=r.right-hit&&petY>=r.bottom-hit&&petX<=r.right+dp(15)&&petY<=r.bottom+dp(15);
                if(!resizing&&!r.contains(petX,petY)){if(cornerVisible)corner(false);return false;}
                selected=-1;petKey=position(PET);petPointer=event.getPointerId(0);
                petScale=p.getInt(scaleKey(PET),100);
                if(editor)petScale=draft.size(scaleKey(PET),petScale);
                petMoved=petHeld=false;
                releaseTracker();tapStart=0;dragStart=event.getEventTime();motion.reset(dragStart);
                if(!editor&&!resizing&&p.getBoolean("palThrow",true)){
                    velocity=VelocityTracker.obtain();velocity.addMovement(event);
                }
                removeCallbacks(hideCorner);
                if(!resizing)postDelayed(holdPet,ViewConfiguration.getLongPressTimeout());
                origin.set(r);petRect.set(r);invalidate();return true;
            }
            if(petPointer<0)return false;
            int i=event.findPointerIndex(petPointer);
            if(i<0||action==MotionEvent.ACTION_CANCEL||event.getPointerCount()>1||!petKey.equals(position(PET))||petHeld){
                removeCallbacks(holdPet);lastPetTap=0;
                releaseTracker();petPointer=-1;corner(false);return true;
            }
            if(velocity!=null)velocity.addMovement(event);
            float dx=event.getX(i)-left-petX,dy=event.getY(i)-top-petY;
            if(Math.hypot(dx,dy)>ViewConfiguration.get(getContext()).getScaledTouchSlop())petMoved=true;
            if(petMoved){
                removeCallbacks(holdPet);lastPetTap=0;
                float size=origin.width(),x=origin.left,y=origin.top;
                if(resizing){
                    float base=Math.min(w,h)*(Cabin.mode(p)==0?.15f:.137f);
                    petScale=Math.round(clamp(100*(size+(dx+dy)*.5f)/base,40,220));
                    size=base*petScale/100;
                }else{x+=dx;y+=dy;}
                x=clamp(x,0,w-size);y=clamp(y,0,h-size);
                petRect.set(x,y,x+size,y+size);
            }
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP&&event.getActionIndex()==i){
                removeCallbacks(holdPet);petPointer=-1;
                if(petMoved&&velocity!=null&&Motion.enabled()){
                    velocity.computeCurrentVelocity(1000);
                    int id=event.getPointerId(i);
                    motion.toss(event.getEventTime(),velocity.getXVelocity(id),velocity.getYVelocity(id),petRect.width());
                }
                releaseTracker();
                if(petMoved)corner(false);
                if(petMoved&&editor){
                    draft.move(petKey,petRect.centerX()/w,petRect.centerY()/h);
                    if(resizing)draft.resize(scaleKey(PET),petScale);
                    layoutChanged();
                }else if(petMoved){
                    SharedPreferences.Editor e=p.edit().putFloat(petKey+"x",petRect.centerX()/w).putFloat(petKey+"y",petRect.centerY()/h);
                    if(resizing)e.putInt(scaleKey(PET),petScale);
                    e.apply();
                }else{
                    long now=event.getEventTime();
                    if(editor&&resizing&&(lastPetTap==0||now-lastPetTap>ViewConfiguration.getDoubleTapTimeout())){
                        corner(false);custom(PET);
                    }else if(lastPetTap!=0&&now-lastPetTap<=ViewConfiguration.getDoubleTapTimeout()){
                        lastPetTap=0;performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        corner(false);PalPicker.next(Dashboard.this);
                    }else{
                        lastPetTap=now;if(!editor&&!resizing)tapStart=now;
                        corner(true);
                    }
                }
            }
            invalidate();return true;
        }
        public boolean onTouchEvent(MotionEvent ev){
            if(ev.getActionMasked()==MotionEvent.ACTION_DOWN&&owner!=null&&owner.lab!=null&&owner.lab.covers(ev.getX(),ev.getY()))return false;
            if(!flow.fused()&&flow.action==0&&petTouch(ev))return true;
            if(!lockPanel&&flow.touch(ev))return true;
            if(!editor){
                if(!lockPanel&&ev.getActionMasked()==MotionEvent.ACTION_DOWN){
                    downX=ev.getX();downY=ev.getY();
                    tapTrip=boxes[9]!=null&&boxes[9].contains(downX-left,downY-top);
                }
                if(ev.getActionMasked()==MotionEvent.ACTION_CANCEL||ev.getPointerCount()>1||
                   Math.hypot(ev.getX()-downX,ev.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())tapTrip=false;
                return super.onTouchEvent(ev);
            }
            float x=ev.getX()-left,y=ev.getY()-top;
            if(ev.getActionMasked()==MotionEvent.ACTION_DOWN){
                selected=-1;
                for(int i=15;i>=0;i--)if(boxes[i]!=null&&boxes[i].contains(x,y)){
                    selected=i;dragKey=position(i);downX=x;downY=y;startX=boxes[i].centerX();startY=boxes[i].centerY();moved=false;break;
                }return true;
            }
            if(selected<0)return true;
            if(ev.getActionMasked()==MotionEvent.ACTION_MOVE&&(edit||selected==PET)&&!flow.automatic){
                if(Math.hypot(x-downX,y-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())moved=true;
                if(moved){
                    if(!position(selected).equals(dragKey)){selected=-1;return true;}
                    dragX=clamp((startX+x-downX)/w,0,1);
                    dragY=clamp((startY+y-downY)/h,0,1);
                    invalidate();
                }
            }
            if(ev.getActionMasked()==MotionEvent.ACTION_UP){
                if(!moved)custom(selected);
                else if(position(selected).equals(dragKey)){draft.move(dragKey,dragX,dragY);layoutChanged();}
                selected=-1;
            }
            if(ev.getActionMasked()==MotionEvent.ACTION_CANCEL){selected=-1;invalidate();}
            return true;
        }
    }
}

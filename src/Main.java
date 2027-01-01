package cn.cellfloat.monitor;

import android.Manifest;
import static cn.cellfloat.monitor.Lang.t;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioDeviceInfo;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class Main extends HomeActivity {
    boolean modernHome;
    static int BG=0xffeff4f3,INK=0xff142d32,TEAL=0xff007661,MUTED=0xff58706f,MINT=0xff8affd2,WHITE=Color.WHITE;
    final Handler h=new Handler(Looper.getMainLooper());
    final TextView[] values=new TextView[11];
    final Button[] modes=new Button[5];
    SharedPreferences prefs;
    TextView status,hint,nameTitle,boardInfo,deviceStatus;
    Appearance appearance;
    DeviceStore history;
    LinearLayout historyList;
    Switch autoConnect;
    DeviceStore.Device selectedDevice;
    Switch gpsEnabled;
    OverlayPreview overlaySample;
    final Button[] formats=new Button[3];
    void syncFormats(){
        if(overlaySample==null)return;
        int mode=OverlayPreview.mode(prefs,groupPrefix());
        if(modernHome)overlayFormat(mode,groupName(prefs.getInt("activeGroup",0)));
        else for(int i=0;i<3;i++){paint(formats[i],i==mode);formats[i].setSelected(i==mode);}
        ViewGroup.LayoutParams params=overlaySample.getLayoutParams();
        int height=dp(mode==OverlayPreview.TILES?260:111);
        if(params!=null&&params.height!=height){params.height=height;overlaySample.requestLayout();}
        overlaySample.invalidate();
        if(templateGrid!=null){
            if(orbitButton!=null)orbitButton.setVisibility(mode==OverlayPreview.TILES?View.VISIBLE:View.GONE);
            templateGrid.setVisibility(mode==OverlayPreview.TILES?View.VISIBLE:View.GONE);
            int active=BubbleGrid.index(PlacementPreview.layout(prefs,groupPrefix()+axis()));
            for(int j=0;j<templates.length;j++){
                LinearLayout tile=templates[j];boolean on=j==active;
                tile.setSelected(on);
                tile.setBackground(on?glass(dark?0xff245966:0xffa9ecde,dark?0xff1b3d57:0xffb9ddfd,14):rect(dark?0x181c9db9:0x0d126674,14));
            }
        }
    }
    LinearLayout templateGrid;
    final LinearLayout[] templates=new LinearLayout[BubbleGrid.MENU.length];
    void showTemplates(LinearLayout parent){
        templateGrid=box(false);add(parent,templateGrid,12);
        add(templateGrid,txt(t("整体布局","Tile layout"),15,INK,true),0);
        for(int k=0;k<templates.length;k+=4){
            LinearLayout line=box(true);add(templateGrid,line,6);
            for(int j=k;j<k+4;j++){
                int index=j,mode=BubbleGrid.MENU[j];
                LinearLayout tile=templates[j]=box(false);tile.setGravity(Gravity.CENTER);tile.setFocusable(true);
                tile.setPadding(0,dp(4),0,dp(6));
                tile.addView(new PlacementPreview.Mini(this,mode),-1,dp(43));
                TextView label=txt(LAYOUTS[j],11,INK,true);label.setGravity(Gravity.CENTER);tile.addView(label);
                Motion.press(tile);tile.setOnClickListener(v->selectLayout(index));
                split(line,tile,j==k?0:4);
            }
        }
    }
    void selectLayout(int index){
        String base=groupPrefix()+axis();int mode=BubbleGrid.MENU[index];
        if(mode==PlacementPreview.layout(prefs,base))return;
        prefs.edit().putInt(base+"layout",mode).apply();
        layoutSpinner.setSelection(index);syncFormats();resetLayout();refreshOrder();Motion.swap(overlaySample);
    }
    Spinner layoutSpinner;
    PlacementPreview placement;
    LinearLayout orderList,audioList;
    Button groupButton;
    CheckBox[] metricChecks=new CheckBox[11];
    static final int GROUP_LIMIT=6;
    static String[] LAYOUTS;
    String historyStamp="";
    boolean autoChecked;
    Button lastDevice,scan,stop,pairAgain;
    final PairingController pairing=new PairingController(this);
    final AntPrompt antPrompt=new AntPrompt(this);
    final JbdPrompt jbdPrompt=new JbdPrompt(this);
    Switch homeSwitch;
    boolean resumed;
    void syncOverlay(){
        boolean on=Modes.allowed(this);
        if(!modernHome)homeSwitch.setChecked(on);floating.setChecked(on);
        Intent service=new Intent(this,Overlay.class);
        if(!on){
            if(Overlay.active==null||Overlay.active.waitingUntil==0)stopService(service);
            return;
        }
        try{startForegroundService(service);}catch(RuntimeException e){
            prefs.edit().putBoolean("float",false).apply();if(!modernHome)homeSwitch.setChecked(false);floating.setChecked(false);
            say(t("无法启动浮窗服务","Overlay unavailable"));
        }
    }
    final LinearLayout[] homeRows=new LinearLayout[6];
    final LinearLayout[] homeFields=new LinearLayout[11];
    void editor(){
        Modes.requestFloat=false;Modes.stopFloat(this);
        startActivity(new Intent(this,PanelEditor.class).putExtra(Dashboard.PREVIEW_AXIS,previewAxis));
    }
    void dashboard(){Modes.enter(this,Dashboard.class);}
    GradientDrawable glass(int from,int to,int radius){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{from,to});
        g.setCornerRadius(dp(radius));g.setStroke(dp(1),dark?0x19ffffff:0x66ffffff);return g;
    }
    Switch floating;
    int mode;
    boolean seekingOverlay,pendingLast,returnForGps;
    DevicePicker devicePicker;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void say(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
    GradientDrawable rect(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    LinearLayout box(boolean horizontal){LinearLayout b=new LinearLayout(this);b.setOrientation(horizontal?0:1);b.setGravity(Gravity.CENTER_VERTICAL);return b;}
    TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setIncludeFontPadding(false);return t;}
    void add(LinearLayout parent,View v,int gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);parent.addView(v,lp);}
    void split(LinearLayout parent,View v,int gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(gap);parent.addView(v,lp);}
    Button btn(String text,boolean primary,View.OnClickListener on){Button b=new Button(this);b.setTextSize(14);b.setAllCaps(false);b.setText(text);b.setMinHeight(dp(46));b.setMinimumHeight(dp(46));b.setPadding(dp(4),dp(8),dp(4),dp(8));b.setOnClickListener(on);Motion.press(b);paint(b,primary);return b;}
    void paint(Button b,boolean primary){b.setBackground(primary?glass(0xff047e89,0xff1653a4,16):glass(dark?0xff213651:0xffe5f4fc,dark?0xff182b43:0xffdcebf3,16));b.setTextColor(primary?Color.WHITE:dark?MINT:TEAL);}
    LinearLayout card(LinearLayout root,int color){LinearLayout p=box(false);p.setBackground(color==WHITE?glass(dark?0xff152337:0xfaffffff,dark?0xff101927:0xf2f8fdff,24):glass(0xff154650,0xff0b1d33,24));int pd=dp(17);p.setPadding(pd,pd,pd,pd);add(root,p,14);return p;}
    Switch toggle(String label){Switch s=new Switch(this);s.setText(label);s.setTextSize(16);s.setTextColor(INK);s.setMinHeight(dp(48));s.setThumbTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{TEAL,dark?0xff8896a7:0xffa3aebe}));s.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{dark?0xff226862:0xff93d2d7,0x668a96ad}));return s;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("ui",0);mode=Math.max(0,Math.min(4,prefs.getInt("mode",0)));
        Lang.init(prefs);LAYOUTS=Lang.en?new String[]{"Core","Fan","Arc","Ring","Wings","Rows","Columns","Free"}:new String[]{"星核","扇面","弧桥","空心环","双翼","横列","纵列","自由"};
        dark=prefs.getBoolean("dark",true);
        setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        BG=dark?0xff070d17:0xffeff4fa;INK=dark?0xffeef8fc:0xff142d32;
        MUTED=dark?0xffa6b7cf:0xff506277;TEAL=dark?0xff54dcd5:0xff006775;
        WHITE=dark?0xff111d2e:Color.WHITE;
        history=new DeviceStore(this);appearance=new Appearance(this);autoChecked=state!=null;
        if(!prefs.getBoolean("elevenMetricsMigrated",false)){

            prefs.edit().putInt("mask",prefs.getInt("mask",63)|1984).putBoolean("elevenMetricsMigrated",true).apply();
        }
        PlacementPreview.defaults(prefs,groupCount());
        if(state!=null){pairing.restore(state);previewAxis=state.getInt(Dashboard.PREVIEW_AXIS,Dashboard.AUTO);
            if(state.containsKey("selected.mac"))selectedDevice=history.find(state.getInt("selected.mode"),state.getString("selected.mac"));
            seekingOverlay=state.getBoolean("seeking");returnForGps=state.getBoolean("gpsSettings");pendingLast=state.getBoolean("last");appearance.imageTarget=state.getInt("imageTarget",-1);}
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setBackgroundColor(BG);
        LinearLayout content=box(false);content.setGravity(Gravity.TOP);content.setPadding(dp(16),dp(16),dp(16),dp(20));scroll.addView(content);
        for(int i=0;i<5;i++){pages[i]=box(false);add(content,pages[i],0);}
        LinearLayout root=pages[0];modernHome=composeHome(this,root);
        LinearLayout panel;
        if(!modernHome){
        home(root);
        panel=card(root,WHITE);link(panel,1,t("保护板","Battery monitor"),v->showTab(1)).setMinimumHeight(dp(32));
        status=txt(t("等待连接","Waiting for connection"),14,MUTED,false);add(panel,status,8);
        for(int i=0;i<11;i+=2){LinearLayout row=homeRows[i/2]=box(true);add(panel,row,14);for(int j=i;j<Math.min(11,i+2);j++){
            LinearLayout col=homeFields[j]=box(false);split(row,col,0);add(col,txt(Caption.name(prefs,j)+"  "+Caption.unit(prefs,j),13,MUTED,false),0);
            values[j]=txt("",30,INK,true);values[j].setSingleLine();values[j].setAutoSizeTextTypeUniformWithConfiguration(14,30,1,android.util.TypedValue.COMPLEX_UNIT_SP);values[j].setHeight(dp(44));add(col,values[j],3);
        }}
        homeTools(root);
        }else panel=null;
        root=pages[1];title(root,t("设备","Devices"));
        if(modernHome){mountDevices(this,root);select(mode);}else{
        LinearLayout connect=card(root,WHITE);add(connect,txt(Lang.t("选择保护板","Select BMS"),18,INK,true),0);
        LinearLayout tabs=box(true);add(connect,tabs,12);
        for(int i=0;i<5;i++){if(i==3){tabs=box(true);add(connect,tabs,5);}final int k=i;modes[i]=btn(Protocol.brands[i],false,v->select(k));modes[i].setTextSize(13);split(tabs,modes[i],i==0?0:5);}
        hint=txt("",13,MUTED,false);add(connect,hint,10);
        boardInfo=txt("",15,dark?MINT:TEAL,true);
        boardInfo.setTextIsSelectable(true);boardInfo.setSaveEnabled(false);
        boardInfo.setVisibility(View.GONE);add(connect,boardInfo,10);
        deviceStatus=txt("",14,INK,false);deviceStatus.setVisibility(View.GONE);
        deviceStatus.setSaveEnabled(false);add(connect,deviceStatus,6);
        scan=btn(Lang.t("扫描附近设备","Scan nearby"),true,v->prepare(false));add(connect,scan,12);
        lastDevice=btn("",false,v->{selectedDevice=history.last();prepare(true);});add(connect,lastDevice,9);
        stop=btn(Lang.t("停止监测","Stop monitoring"),false,v->{stopService(new Intent(this,Monitor.class));});stop.setTextColor(0xffab3f27);stop.setBackground(rect(0xffffeee9,12));add(connect,stop,10);select(mode);
        pairAgain=btn(t("需要蓝牙认证 · 查看配对选项","Authentication needed · Pairing options"),false,v->pairTarget());
        pairAgain.setVisibility(View.GONE);add(connect,pairAgain,8);
        }
        extras(panel,root);LinearLayout saved=card(root,WHITE);add(saved,txt(Lang.t("设备记忆与备注","Saved devices"),18,INK,true),0);
        autoConnect=toggle(Lang.t("打开软件自动连接上次成功设备","Connect to last device on startup"));autoConnect.setTextSize(14);autoConnect.setChecked(prefs.getBoolean("autoConnect",false));
        autoConnect.setOnClickListener(v->{
            if(autoConnect.isChecked()&&history.last()==null){autoConnect.setChecked(false);say(Lang.t("先成功连接一次设备，再开启自动连接","Connect once before enabling auto-connect"));return;}
            prefs.edit().putBoolean("autoConnect",autoConnect.isChecked()).apply();
        });add(saved,autoConnect,8);historyList=box(false);add(saved,historyList,4);refreshHistory();
        root=pages[2];title(root,t("悬浮窗","Overlay"));floatHead(root);
        LinearLayout display=section(root,t("信息与文字","Fields & labels"),false);
        add(display,txt(Lang.t("勾选读数，逐项设置文字和外观。","Show the selected fields in this group."),13,MUTED,false),0);
        final CheckBox[] checks=new CheckBox[11];
        add(display,btn(Lang.t("全部开启 · 十一项信息","Enable all 11 fields"),true,v->{
            prefs.edit().putInt(groupPrefix()+"mask",2047).apply();for(CheckBox cb:checks)cb.setChecked(true);
            refreshOrder();if(!floating.isChecked())floating.performClick();else preview();
        }),12);
        for(int i=0;i<11;i++){
            final int metric=i,bit=1<<i;LinearLayout row=box(true);CheckBox cb=new CheckBox(this);checks[i]=cb;metricChecks[i]=cb;
            cb.setText(Protocol.labels[i]+" ("+Protocol.units[i]+")");cb.setTextSize(15);cb.setTextColor(INK);cb.setMinHeight(dp(46));cb.setButtonTintList(ColorStateList.valueOf(TEAL));
            cb.setChecked((prefs.getInt(groupPrefix()+"mask",prefs.getInt("mask",2047))&bit)!=0);cb.setOnClickListener(v->{
                int mask=prefs.getInt(groupPrefix()+"mask",prefs.getInt("mask",2047));prefs.edit().putInt(groupPrefix()+"mask",cb.isChecked()?mask|bit:mask&~bit).apply();preview();refreshOrder();
            });split(row,cb,0);row.addView(btn(t("文字","Text"),false,v->editCaption(metric)),new LinearLayout.LayoutParams(dp(60),dp(44)));Button edit=btn(Lang.t("外观","Style"),false,v->appearance.show(metric));row.addView(edit,new LinearLayout.LayoutParams(dp(66),dp(40)));add(display,row,4);
        }
        display=section(root,t("分组、位置与缩放","Group & placement"),false);
        groupButton=btn("",false,v->chooseGroup());add(display,groupButton,8);
        Spinner layouts=new Spinner(this);layoutSpinner=layouts;
        layouts.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,LAYOUTS));
        layouts.setSelection(BubbleGrid.index(PlacementPreview.layout(prefs,groupPrefix()+axis())));
        layouts.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> a){}
            public void onItemSelected(AdapterView<?> a,View v,int pos,long id){
                if(pos==layouts.getSelectedItemPosition())selectLayout(pos);
            }
        });add(display,layouts,6);
        placement=new PlacementPreview(this);
        display.addView(placement,-1,dp(222));
        add(display,txt(t("独立卡片示例 · 圆形密排时可拖动排序，把想放在圆心的读数排到第一位。","Sample cards · For filled circles, move your preferred reading to the top of the order."),12,MUTED,false),6);
        scaleControls(display);
        add(display,btn(Lang.t("新建浮窗组","New group"),false,v->createGroup()),8);
        Switch group=toggle(Lang.t("整体移动模式","Move as a group"));group.setChecked(prefs.getBoolean("groupMove",true));group.setOnClickListener(v->saveBool("groupMove",group.isChecked()));add(display,group,12);
        add(display,txt(Lang.t("开启时拖动整组，关闭后可逐个移动。轻点读数打开快捷菜单。","Drag one to move all. Disable for individual placement. Tap for controls."),13,MUTED,false),0);
        add(display,btn(Lang.t("恢复本组预设布局","Reset layout"),false,v->resetLayout()),12);
        slider(display,Lang.t("整窗不透明度（含文字）","Window opacity incl. text"),"opacity",10,100,88,"%");
        display=section(root,t("轮播与顺序","Carousel & order"),false);
        add(display,txt(Lang.t("拖动下面的信息行调整顺序；每项显示时间独立设置。","Hold and drag to reorder. Adjust each duration below."),13,MUTED,false),0);orderList=box(false);add(display,orderList,3);refreshOrder();
        display=section(root,t("本地音频","Local audio"),false);
        add(display,txt(Lang.t("长按读数播放绑定的本地音频，轮播时双击切歌。","Hold a reading to play audio. Double tap in cycle mode to skip."),13,MUTED,false),10);
        add(display,btn(Lang.t("选择音频输出设备","Audio output"),false,v->chooseAudioOutput()),5);
        Spinner playMode=new Spinner(this);playMode.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{Lang.t("播完单曲循环","Repeat one"),Lang.t("播完随机下一首","Shuffle"),Lang.t("按指标顺序播放","Play in field order")}));playMode.setSelection(AudioDeck.getMode(this));playMode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){AudioDeck.setMode(Main.this,pos);}});add(display,playMode,5);
        audioList=box(false);add(display,audioList,2);refreshAudio();
        display=section(root,t("定位与行程","GPS & trip"),false);
        gpsEnabled=toggle(Lang.t("GPS 速度、骑行里程与时间","GPS speed, distance and time"));gpsEnabled.setTextSize(14);gpsEnabled.setChecked(prefs.getBoolean("gpsEnabled",true)&&hasLocationPermission());gpsEnabled.setOnClickListener(v->setGps(gpsEnabled.isChecked()));add(display,gpsEnabled,12);
        refreshGroup();
        root=pages[3];title(root,t("仪表","Dashboard"));dashTab(root);
        root=pages[4];title(root,t("我的","Settings"));
        if(!composeSettings(this,root)){
        if(hasCompose()) add(root,btn(modernHome?t("使用经典首页","Use classic home"):t("使用新版首页","Use new home"),false,v->{
            prefs.edit().putBoolean("classicHome",modernHome).apply();recreate();
        }),10);
        row(root,"中文 / EN",v->new AlertDialog.Builder(this).setItems(new String[]{"系统 / System","中文","English"},(d,i)->{prefs.edit().putInt("language",i).apply();recreate();}).show(),
            dark?"☀  "+t("浅色","Light"):"☾  "+t("深色","Dark"),v->{prefs.edit().putBoolean("dark",!dark).apply();recreate();});
        row(root,t("使用教程","Quick start"),v->help(),t("权限中心","Permissions"),v->permissions());
        LinearLayout identity=card(root,WHITE);add(identity,txt(Lang.t("名称与图片图标","Name and icon"),18,INK,true),0);
        add(identity,txt(Lang.t("自定义软件内名称，并创建同名、同图的桌面快捷入口。应用列表中的原始安装名称与图标保留。","Customize the app and shortcut. The installed launcher icon stays unchanged."),13,MUTED,false),8);
        add(identity,btn(Lang.t("设置名称与桌面入口图标","Customize shortcut"),false,v->Identity.show(this,()->{if(!modernHome)nameTitle.setText(Identity.name(this));if(Monitor.active!=null)Monitor.active.refresh();})),10);
        }
        TextView tips=txt(Lang.t("使用提示\n\n先断开微信小程序或厂商 App 的蓝牙连接。部分保护板一次只允许一个连接。\n\n剩余容量读取板端 Ah；运行功率为电压×电流，正负方向随协议。首次请与官方读数核对。数据失效时，相关浮窗会自动收起。\n\n软件启动自动连接只在本次新打开时触发，不影响手动停止。后台服务可能受系统省电限制。","Disconnect other BMS apps first. Check readings against the vendor app. Power is voltage times current. Old data expires after five seconds. Battery restrictions may stop background monitoring."),13,MUTED,false);tips.setLineSpacing(dp(3),1);add(root,tips,20);about(root);
        FrameLayout shell=new FrameLayout(this){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);
                boolean rail=w>=dp(600)&&h>=dp(274);
                dock.orient(rail);
                LayoutParams nav=(LayoutParams)dock.getLayoutParams();
                nav.width=rail?dp(84):Math.min(dp(480),Math.max(dp(250),w-dp(20)));
                nav.height=rail?Math.min(dp(440),h-dp(16)):dp(68);
                nav.gravity=rail?Gravity.LEFT|Gravity.CENTER_VERTICAL:Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;
                nav.setMargins(rail?dp(8):0,0,0,rail?0:dp(8));
                LayoutParams body=(LayoutParams)scroll.getLayoutParams();
                body.setMargins(rail?dp(94):0,0,0,rail?0:dp(80));
                int pad=Math.max(dp(16),(w-body.leftMargin-dp(840))/2);
                if(content.getPaddingLeft()!=pad)content.setPadding(pad,dp(16),pad,dp(20));
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        shell.setBackgroundColor(BG);shell.addView(scroll,-1,-1);
        dock=new Dock(this);shell.addView(dock,new FrameLayout.LayoutParams(-1,dp(68)));
        setContentView(shell);showTab(state==null?0:state.getInt("page",0));
        if(!prefs.getBoolean("notice4",false))terms();
    }
        void slider(LinearLayout parent,String label,String key,int min,int max,int def,String unit){
        if(key.startsWith("ride."))def=prefs.getInt(key.substring(key.lastIndexOf(46)+1),def);
        TextView t=txt(label+"   "+prefs.getInt(key,def)+unit,14,INK,false);add(parent,t,10);
        SeekBar seek=new SeekBar(this);seek.setMax(max-min);seek.setProgress(prefs.getInt(key,def)-min);seek.setProgressTintList(ColorStateList.valueOf(TEAL));seek.setThumbTintList(ColorStateList.valueOf(TEAL));seek.setMinimumHeight(dp(36));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int x,boolean user){if(user){t.setText(label+"   "+(x+min)+unit);prefs.edit().putInt(key,x+min).apply();preview();}}
            public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}
        });add(parent,seek,3);
    }
    void saveBool(String key,boolean b){prefs.edit().putBoolean(key,b).apply();preview();}
    String groupPrefix(){return "group."+prefs.getInt("activeGroup",0)+".";}
    int groupCount(){return Math.max(1,Math.min(GROUP_LIMIT,prefs.getInt("groupCount",1)));}
    String groupName(int i){return prefs.getString("group."+i+".name",i==0?Lang.t("默认组","Default"):Lang.t("浮窗组","Group ")+(i+1));}
    void refreshGroup(){String p=groupPrefix();gapControl.setProgress(groupGap());gapLabel(groupGap());scale.setProgress(prefs.getInt(p+"scale",100)-50);sizeText.setText(t("整组缩放","Group scale")+"   "+(scale.getProgress()+50)+"%");if(groupButton!=null)groupButton.setText(Lang.t("当前：","Current: ")+groupName(prefs.getInt("activeGroup",0))+Lang.t("  ·  点击切换"," · Switch"));syncFormats();if(layoutSpinner!=null)layoutSpinner.setSelection(BubbleGrid.index(PlacementPreview.layout(prefs,p+axis())));int mask=prefs.getInt(p+"mask",prefs.getInt("mask",2047));for(int i=0;i<metricChecks.length;i++)if(metricChecks[i]!=null)metricChecks[i].setChecked((mask&(1<<i))!=0);refreshOrder();preview();}
    void chooseGroup(){int n=groupCount();String[] labels=new String[n+1];for(int i=0;i<n;i++)labels[i]=groupName(i)+(i==prefs.getInt("activeGroup",0)?" ✓":"");labels[n]=Lang.t("管理当前组…","Manage group…");new AlertDialog.Builder(this).setTitle(Lang.t("浮窗组","Group ")).setItems(labels,(d,which)->{if(which<n){prefs.edit().putInt("activeGroup",which).apply();refreshGroup();}else manageGroup();}).show();}
    void createGroup(){int n=groupCount();if(n>=GROUP_LIMIT){say(Lang.t("最多保存六个浮窗组","Up to six groups"));return;}EditText e=new EditText(this);e.setSingleLine();e.setHint(Lang.t("例如：导航 / 夜间骑行","Example: Night ride"));new AlertDialog.Builder(this).setTitle(Lang.t("新建浮窗组","New group")).setView(e).setNegativeButton(Lang.t("取消","Cancel"),null).setPositiveButton(Lang.t("创建","Create"),(d,w)->{String name=e.getText().toString().trim();if(name.isEmpty())name=Lang.t("浮窗组","Group ")+(n+1);String p="group."+n+".";prefs.edit().putString(p+"name",name).putInt(p+"mask",prefs.getInt(groupPrefix()+"mask",prefs.getInt("mask",2047))).putInt(p+"layout",BubbleGrid.DISC).putInt(p+"wide.layout",BubbleGrid.DISC).putBoolean(p+"carousel",false).putString(p+"order","").putInt("groupCount",n+1).putInt("activeGroup",n).apply();refreshGroup();}).show();}
    void manageGroup(){int g=prefs.getInt("activeGroup",0);if(g==0){say(Lang.t("默认组保留；可重命名或复制创建新组","The default group is reserved"));return;}EditText e=new EditText(this);e.setSingleLine();e.setText(groupName(g));new AlertDialog.Builder(this).setTitle(Lang.t("重命名或删除组","Rename or delete")).setView(e).setNeutralButton(Lang.t("删除此组","Delete group"),(d,w)->new AlertDialog.Builder(this).setTitle(Lang.t("删除浮窗组？","Delete group?")).setMessage(Lang.t("该组的位置和显示设置将清除。其他组保留。","This removes positions and preferences for this group."))
            .setNegativeButton(Lang.t("取消","Cancel"),null).setPositiveButton(Lang.t("删除","Delete"),(x,y)->{int count=groupCount();SharedPreferences.Editor edit=prefs.edit();for(int i=g;i<count-1;i++)copyGroup(edit,i+1,i);clearGroup(edit,count-1);edit.putInt("groupCount",count-1).putInt("activeGroup",Math.max(0,g-1)).apply();refreshGroup();}).show()).setNegativeButton(Lang.t("取消","Cancel"),null).setPositiveButton(Lang.t("保存名称","Rename"),(d,w)->{prefs.edit().putString("group."+g+".name",e.getText().toString().trim()).apply();refreshGroup();}).show();}
    void copyGroup(SharedPreferences.Editor e,int from,int to){
        clearGroup(e,to);String a="group."+from+".",b="group."+to+".";
        for(Map.Entry<String,?> item:prefs.getAll().entrySet())if(item.getKey().startsWith(a)){
            String k=b+item.getKey().substring(a.length());Object v=item.getValue();
            if(v instanceof Integer)e.putInt(k,(Integer)v);else if(v instanceof String)e.putString(k,(String)v);else if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);
        }
    }
    void clearGroup(SharedPreferences.Editor e,int i){for(String k:prefs.getAll().keySet())if(k.startsWith("group."+i+"."))e.remove(k);}
    void resetLayout(){String p=groupPrefix()+axis();prefs.edit().putInt(p+"layoutGeneration",prefs.getInt(p+"layoutGeneration",0)+1).remove(p+"bar.x").remove(p+"bar.y").apply();preview();}
    int[] metricOrder(){
        String prefix=groupPrefix();
        int mask=prefs.getInt(prefix+"mask",prefs.getInt("mask",2047));
        return BubbleGrid.ordered(PlacementPreview.layout(prefs,prefix+axis()),mask,prefs.getString(prefix+"order",""));
    }
    void saveOrder(int[] order){StringBuilder b=new StringBuilder();for(int i:order){if(b.length()>0)b.append(',');b.append(i);}prefs.edit().putString(groupPrefix()+"order",b.toString()).apply();resetLayout();refreshOrder();}
    void reorder(int from,int to){int[] a=metricOrder();int fi=-1,ti=-1;for(int i=0;i<a.length;i++){if(a[i]==from)fi=i;if(a[i]==to)ti=i;}if(fi<0||ti<0||fi==ti)return;int v=a[fi];if(fi<ti)System.arraycopy(a,fi+1,a,fi,ti-fi);else System.arraycopy(a,ti,a,ti+1,fi-ti);a[ti]=v;saveOrder(a);}
    void refreshOrder(){if(orderList==null)return;orderList.removeAllViews();String p=groupPrefix();for(int i:metricOrder()){
        LinearLayout row=box(true);row.setTag(i);TextView title=txt("☰  "+Protocol.labels[i]+Lang.t(" (拖动排序)"," (drag)"),13,INK,true);split(row,title,0);SeekBar time=new SeekBar(this);time.setMax(29);time.setProgress(Math.max(0,Math.min(29,prefs.getInt(p+"seconds"+i,3)-1)));time.setMinimumWidth(dp(90));row.addView(time,new LinearLayout.LayoutParams(dp(115),dp(38)));TextView secs=txt((time.getProgress()+1)+Lang.t("秒","s"),12,MUTED,false);row.addView(secs);time.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){secs.setText((n+1)+Lang.t("秒","s"));if(user)prefs.edit().putInt(groupPrefix()+"seconds"+i,n+1).apply();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        row.setOnLongClickListener(v->{android.content.ClipData clip=android.content.ClipData.newPlainText("metric",Integer.toString(i));v.startDragAndDrop(clip,new View.DragShadowBuilder(v),null,0);return true;});row.setOnDragListener((v,event)->{if(event.getAction()==android.view.DragEvent.ACTION_DROP){try{reorder(Integer.parseInt(event.getClipData().getItemAt(0).getText().toString()),(int)v.getTag());}catch(Exception ignored){}}return true;});add(orderList,row,4);
    }}
    void refreshAudio(){if(audioList==null)return;audioList.removeAllViews();for(int i=0;i<11;i++){final int m=i;String status=AudioDeck.has(this,i)?Lang.t("已选音频","Audio set"):Lang.t("未设置","No audio");LinearLayout row=box(true);split(row,txt(Protocol.labels[i]+" · "+status,12,INK,false),0);Button pick=btn(Lang.t("选歌","Pick"),false,v->AudioDeck.choose(this,m));row.addView(pick,new LinearLayout.LayoutParams(dp(62),dp(38)));if(AudioDeck.has(this,i)){Button play=btn(Lang.t("试听","Play"),false,v->AudioDeck.play(this,m));row.addView(play,new LinearLayout.LayoutParams(dp(62),dp(38)));Button clear=btn(Lang.t("清除","Clear"),false,v->{AudioDeck.clear(this,m);refreshAudio();});row.addView(clear,new LinearLayout.LayoutParams(dp(62),dp(38)));}add(audioList,row,2);}}
    String outputName(AudioDeviceInfo d){String name=d.getProductName()==null?Lang.t("音频设备","Audio device"):d.getProductName().toString();int t=d.getType();String type=t==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER?Lang.t("本机扬声器","Speaker"):t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||t==AudioDeviceInfo.TYPE_WIRED_HEADSET?Lang.t("有线耳机","Headphones"):t==AudioDeviceInfo.TYPE_USB_HEADSET||t==AudioDeviceInfo.TYPE_USB_DEVICE?Lang.t("USB音频","USB"):t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP?Lang.t("蓝牙音箱/耳机","Bluetooth"):t==AudioDeviceInfo.TYPE_BLE_HEADSET||t==AudioDeviceInfo.TYPE_BLE_SPEAKER?Lang.t("蓝牙LE","BLE"): Lang.t("其他音频输出","Other");return type+" · "+name;}
    void chooseAudioOutput(){AudioDeviceInfo[] available=AudioDeck.outputs(this);ArrayList<AudioDeviceInfo> sinks=new ArrayList<>();for(AudioDeviceInfo d:available)if(d.isSink()&&d.getType()!=AudioDeviceInfo.TYPE_TELEPHONY) sinks.add(d);String selection=AudioDeck.outputSelection(this);boolean multi=AudioDeck.multiOutput(this);String[] labels=new String[sinks.size()+1];boolean[] checked=new boolean[labels.length];labels[0]=Lang.t("本机默认（系统路由）","System default");for(int i=0;i<sinks.size();i++){AudioDeviceInfo d=sinks.get(i);labels[i+1]=outputName(d);checked[i+1]=Arrays.asList(selection.split(",")).contains(Integer.toString(d.getId()));}if(selection.isEmpty())checked[0]=true;
        LinearLayout view=box(false);CheckBox simultaneous=new CheckBox(this);simultaneous.setText(Lang.t("尽力同时输出到多个已选设备","Try multiple outputs"));simultaneous.setChecked(multi);add(view,simultaneous,4);AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Lang.t("音频输出设备","Audio outputs")).setMultiChoiceItems(labels,checked,(d,w,is)->{if(w==0&&is)for(int i=1;i<checked.length;i++)((AlertDialog)d).getListView().setItemChecked(i,false);if(w>0&&is)((AlertDialog)d).getListView().setItemChecked(0,false);}).setView(view).setNegativeButton(Lang.t("取消","Cancel"),null).setPositiveButton(Lang.t("保存","Save"),(d,w)->{android.widget.ListView list=((AlertDialog)d).getListView();StringBuilder ids=new StringBuilder();for(int i=1;i<sinks.size()+1;i++)if(list.isItemChecked(i)){if(ids.length()>0)ids.append(',');ids.append(sinks.get(i-1).getId());}AudioDeck.setOutput(this,ids.toString());AudioDeck.setMultiOutput(this,simultaneous.isChecked());say(ids.length()==0?Lang.t("已设为手机本机扬声器","System default selected"):simultaneous.isChecked()?Lang.t("已保存多设备输出偏好","Outputs saved"):Lang.t("已保存输出设备","Output saved"));}).create();dialog.show();}
    boolean hasLocationPermission(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    void setGps(boolean enabled){if(!enabled){prefs.edit().putBoolean("gpsEnabled",false).apply();gpsEnabled.setChecked(false);if(resumed)syncOverlay();if(Monitor.active!=null)Monitor.active.setGps(false);return;}if(!hasLocationPermission()){gpsEnabled.setChecked(false);requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},9);return;}prefs.edit().putBoolean("gpsEnabled",true).apply();gpsEnabled.setChecked(true);if(resumed)syncOverlay();if(Monitor.active!=null)Monitor.active.setGps(true);}
    void preview(){
        if(orbitEditor!=null)orbitEditor.redraw();
        for(LinearLayout tile:templates)if(tile!=null)tile.getChildAt(0).invalidate();
        if(placement!=null)placement.invalidate();
        if(overlaySample!=null)overlaySample.invalidate();
        if(Overlay.active!=null)Overlay.active.draw(true);
        if(appearance!=null)appearance.refresh();
        if(Monitor.active!=null)Monitor.active.refresh();
    }
    void pairTarget(){
        Monitor.PairTarget target=Monitor.pairTarget;
        if(target!=null&&Monitor.active==null)confirmDevice(target.address,target.name,target.protocol,t("需要蓝牙认证","Bluetooth authentication required"));
    }
    boolean controlsRunning;
    String boardHint(int k){return k==3?"JBD · FF00 / FF01 / FF02":k==4?"DALY A5 · FFF0 / FFF1 / FFF2":k==0?Lang.t("适用 JK02，自动判断 24S / 32S 数据格式。","JK02 with 24S / 32S detection"):k==1?Lang.t("适用 ANT 蓝牙版。若没有读数，可尝试旧版。","ANT BLE. Try Classic if needed."):Lang.t("仅适用旧版 ANT 低功耗蓝牙设备。","Older ANT BLE devices only.");}
    void select(int k){mode=k;prefs.edit().putInt("mode",k).apply();
        if(!modernHome){for(int i=0;i<5;i++)paint(modes[i],i==k);hint.setText(boardHint(k));}
        updateControls();
    }
    void updateControls(){
        boolean running=Monitor.active!=null;
        if(running)demo=false;
        if(deviceAction!=null)deviceAction.setText(running?t("管理设备","Manage device"):t("连接设备","Devices"));
        if(demoButton!=null){demoButton.setVisibility(running?View.GONE:View.VISIBLE);demoButton.setText(demo?t("退出演示","Exit demo"):t("体验演示数据","Try demo"));}
        controlsRunning=running;
        DeviceStore.Device recent=history.last();
        if(modernHome){deviceControls(mode,running,recent==null?null:recent.title());return;}
        for(Button b:modes)b.setEnabled(!running);
        scan.setVisibility(running?View.GONE:View.VISIBLE);stop.setVisibility(running?View.VISIBLE:View.GONE);
        lastDevice.setVisibility(!running&&recent!=null?View.VISIBLE:View.GONE);
        lastDevice.setText(Lang.t("连接上次设备 · ","Last device · ")+(recent==null?"":recent.title()));
    }
    final Runnable pulse=new Runnable(){public void run(){
        boolean on=Modes.allowed(Main.this);
        if(Modes.requestLock){Modes.requestLock=false;showTab(2);lockOptions();}
        refreshStatus();
        if((currentPage==0||currentPage==3)&&SystemClock.elapsedRealtime()>=weatherCheck){
            weatherCheck=SystemClock.elapsedRealtime()+60000;Weather.fetch(Main.this,false);
        }
        if(!modernHome)homeSwitch.setChecked(on);floating.setChecked(on);
        Monitor m=Monitor.active;antPrompt.sync(m);jbdPrompt.sync(m);
        if(currentPage<=1){
        String s=m==null?Monitor.lastMessage():m.detail();
        if(currentPage==1){
        String label=m==null?"":m.jkLabel();
        if(modernHome)deviceReading(label,s,m==null&&Monitor.pairTarget!=null);else{
        if(!label.contentEquals(boardInfo.getText()))boardInfo.setText(label);
        boardInfo.setVisibility(label.isEmpty()?View.GONE:View.VISIBLE);
        if(!s.contentEquals(deviceStatus.getText()))deviceStatus.setText(s);
        deviceStatus.setVisibility(m==null&&s.equals(t("等待连接","Waiting for connection"))?View.GONE:View.VISIBLE);
        }
        }else{
        Protocol.Data d=m==null?null:m.current();
        if(m==null&&demo){s=t("演示数据 · 未连接","DEMO · Offline");d=Protocol.EXAMPLE.withRide(26,8.2,.56,56.4,1140).temp(32);}
        if(d!=null&&m!=null)s+="  "+m.log.warning;
        String detail=d==null?"":(Double.isFinite(d.temperature)?String.format(Locale.US,"%.1f °C   ",d.temperature):"")+(m==null?"4.59 Ah   0.56 Ah/km":m.consumption());
        if(modernHome)homeExtras(detail,m!=null);else update(stats,detail);
        boolean showingDemo=demo&&m==null&&d!=null;
        String[] fields=showingDemo?DisplayPolicy.readings(d,new String[]{d.value(8),d.value(9),d.value(10)},true):
            Overlay.active!=null?Overlay.active.bar.readings:m!=null?m.fields():new String[11];
        boolean keep=prefs.getBoolean(DisplayPolicy.KEEP,false);
        if(modernHome){updateHome(s,m!=null&&d!=null,fields,keep);}else{
        if(!s.contentEquals(status.getText()))status.setText(s);status.setTextColor(d==null||showingDemo?MUTED:TEAL);
        for(int i=0;i<11;i++){
            boolean valid=Cluster.valid(fields[i]);homeFields[i].setVisibility(valid||keep?View.VISIBLE:View.GONE);
            if(valid||keep)update(values[i],DisplayPolicy.text(fields[i]));
        }
        for(LinearLayout line:homeRows){
            boolean any=false;for(int j=0;j<line.getChildCount();j++)any|=line.getChildAt(j).getVisibility()==View.VISIBLE;
            line.setVisibility(any?View.VISIBLE:View.GONE);
        }
        }
        if(!modernHome)stats.setVisibility(d==null||stats.length()==0?View.GONE:View.VISIBLE);
        }
        }
        if(!modernHome)pairAgain.setVisibility(m==null&&Monitor.pairTarget!=null?View.VISIBLE:View.GONE);
        if(controlsRunning!=(m!=null))updateControls();
        h.removeCallbacks(this);if(resumed)h.postDelayed(this,500);
        if(!historyStamp.equals(prefs.getString("deviceHistory",""))){refreshHistory();updateControls();}
    }};
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);pairing.save(out);
        if(selectedDevice!=null){out.putString("selected.mac",selectedDevice.mac);out.putInt("selected.mode",selectedDevice.mode);}
        out.putInt(Dashboard.PREVIEW_AXIS,previewAxis);out.putInt("page",currentPage);out.putBoolean("seeking",seekingOverlay);out.putBoolean("gpsSettings",returnForGps);out.putBoolean("last",pendingLast);out.putInt("imageTarget",appearance.imageTarget);}
    @Override public void onResume(){super.onResume();resumed=true;
        if(returnForGps){
            returnForGps=false;
            if(hasLocationPermission())prefs.edit().putBoolean("gpsEnabled",true).apply();
        }
        refreshGrants();gpsEnabled.setChecked(hasLocationPermission()&&prefs.getBoolean("gpsEnabled",true));boolean ok=Settings.canDrawOverlays(this);
        Modes.home=this;weatherCheck=0;refreshThemes();syncFormats();
        if(seekingOverlay||!ok)prefs.edit().putBoolean("float",ok&&seekingOverlay).apply();seekingOverlay=false;syncOverlay();Modes.resumeSwitch();
        floating.setChecked(ok&&prefs.getBoolean("float",false));preview();updateControls();h.removeCallbacks(pulse);pulse.run();
        if(Monitor.active!=null&&gpsEnabled.isChecked())Monitor.active.setGps(true);
        pairing.resume();
        if(!autoChecked){autoChecked=true;if(prefs.getBoolean("autoConnect",false)&&Monitor.active==null&&history.last()!=null)h.post(()->prepare(true));}
    }
    @Override public void onPause(){resumed=false;if(dock!=null)dock.resetTouch();antPrompt.clear();jbdPrompt.clear();pairing.pause();h.removeCallbacks(pulse);super.onPause();}
    @Override public void onStop(){if(devicePicker!=null)devicePicker.close();super.onStop();}
    @Override public void onDestroy(){antPrompt.clear();jbdPrompt.clear();pairing.clear();super.onDestroy();}
    boolean has(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
    boolean allowed(){return Build.VERSION.SDK_INT>=31?has(Manifest.permission.BLUETOOTH_SCAN)&&has(Manifest.permission.BLUETOOTH_CONNECT):has(Manifest.permission.ACCESS_FINE_LOCATION);}
    void prepare(boolean last){
        if(!last)selectedDevice=null;
        if(last&&selectedDevice==null)selectedDevice=history.last();
        pendingLast=last;List<String> perms=new ArrayList<>();
        if(!allowed()){
            if(Build.VERSION.SDK_INT>=31){perms.add(Manifest.permission.BLUETOOTH_SCAN);perms.add(Manifest.permission.BLUETOOTH_CONNECT);}
            else perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if(Build.VERSION.SDK_INT>=33&&!has(Manifest.permission.POST_NOTIFICATIONS)&&!prefs.getBoolean("requested",false)){
            perms.add(Manifest.permission.POST_NOTIFICATIONS);prefs.edit().putBoolean("requested",true).apply();}
        if(!perms.isEmpty()){requestPermissions(perms.toArray(new String[0]),8);return;}
        search(last);
    }
    @Override public void onRequestPermissionsResult(int request,String[] p,int[] grant){super.onRequestPermissionsResult(request,p,grant);
        if(request==Weather.REQUEST){Weather.permission(this);return;}
        if(request!=PermissionFlow.SCAN&&!PermissionFlow.ride(request)&&(request<82||request>85))return;
        refreshGrants();
        boolean ride=PermissionFlow.ride(request);
        boolean full=request==PermissionFlow.SCAN?allowed():ride?hasLocationPermission():p.length>0&&has(p[0]);
        if(request==PermissionFlow.VIDEO)full=has(Manifest.permission.READ_MEDIA_VIDEO);
        PermissionFlow.State state=permissionState(request,full);
        boolean explain=false;
        for(String perm:p){
            // Optional notifications must not mask a blocked Bluetooth permission.
            if(request==PermissionFlow.SCAN&&perm.equals(Manifest.permission.POST_NOTIFICATIONS))continue;
            if(request==PermissionFlow.VIDEO&&perm.equals(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))continue;
            if(!has(perm)&&shouldShowRequestPermissionRationale(perm))explain=true;
        }
        if(ride&&!full)gpsEnabled.setChecked(false);
        switch(PermissionFlow.result(state,grant.length>0,explain)){
            case READY:
                if(ride)setGps(true);
                if(request==PermissionFlow.SCAN)search(pendingLast);
                return;
            case CANCELLED: return;
            case SELECTED_MEDIA:
                say(t("已允许所选视频，点视频可重新选择","Selected videos allowed. Tap Videos to change your selection."));return;
            default: break;
        }
        String message;
        if(ride)message=state==PermissionFlow.State.APPROXIMATE
            ?t("当前仅有大致位置。显示骑行速度和里程需要开启精准定位。","Only approximate location is available. Ride speed and distance need precise location.")
            :t("骑行速度和里程需要精准定位。其他可用读数仍可显示。","Speed and distance need precise location. Other readings remain available.");
        else if(request==PermissionFlow.SCAN||request==PermissionFlow.NEARBY)message=Build.VERSION.SDK_INT>=31
            ?t("搜索和连接保护板需要附近设备权限。","Scanning and connecting to a BMS requires Nearby devices.")
            :t("此版本的安卓系统需要定位权限才能搜索蓝牙设备。","This Android version requires location access to scan for Bluetooth devices.");
        else if(request==PermissionFlow.NOTICE)message=t("通知关闭时，通知栏可能无法显示监测状态。","Monitoring status may be hidden while notifications are off.");
        else message=t("媒体访问权限可选。仍可使用系统文件选择器选择单个文件。","Media access is optional. You can still pick an individual file.");
        if(explain){say(message);return;}
        if(isFinishing()||isDestroyed())return;
        new AlertDialog.Builder(this).setTitle(t("权限未完全开启","Access not fully granted"))
            .setMessage(message+"\n\n"+t("可在应用设置的“权限”中调整。","You can change this under Permissions in app settings."))
            .setPositiveButton(t("前往设置","Open settings"),(d,i)->{
                returnForGps=ride;
                if(request==PermissionFlow.NOTICE)notificationSettings();
                else if(!open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))))returnForGps=false;
            }).setNegativeButton(t("暂不开启","Not now"),null).show();
    }
    PermissionFlow.State permissionState(int id,boolean full){
        boolean partial=PermissionFlow.ride(id)?has(Manifest.permission.ACCESS_COARSE_LOCATION)
            :id==PermissionFlow.VIDEO&&Build.VERSION.SDK_INT>=34&&has(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
        return PermissionFlow.state(id,full,partial);
    }
    void notificationSettings(){
        if(!open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())))details();
    }
    void confirmDevice(String address,String name,int protocol,String detected){
        if(Monitor.active!=null){say(t("请先停止当前监测","Stop monitoring first."));return;}
        LinearLayout panel=box(false);int pad=dp(20);panel.setPadding(pad,dp(10),pad,dp(10));
        panel.setBackgroundColor(WHITE);
        add(panel,txt(name,17,INK,true),0);add(panel,txt(address,14,MUTED,false),4);
        add(panel,txt(detected,14,dark?MINT:TEAL,true),6);
        add(panel,txt(t("连接协议 · 按设备型号确认","Protocol · Check the model"),14,INK,true),14);
        Spinner protocolMenu=new Spinner(this,Spinner.MODE_DIALOG);
        ArrayAdapter<String> list=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,Protocol.brands){
            @Override public View getView(int pos,View reusable,ViewGroup group){
                TextView label=txt(getItem(pos)+"   ▾",16,dark?MINT:TEAL,true);
                label.setGravity(Gravity.CENTER_VERTICAL);label.setMinimumHeight(dp(46));return label;
            }
        };
        protocolMenu.setPrompt(t("选择保护板协议","Select BMS protocol"));
        protocolMenu.setAdapter(list);protocolMenu.setSelection(protocol);
        protocolMenu.setBackground(rect(dark?0xff213651:0xffe5f4fc,12));protocolMenu.setPadding(dp(12),0,dp(12),0);
        add(panel,protocolMenu,6);
        Switch level=toggle(t("蚂蚁一级只读验证","ANT level 1 access"));
        level.setTextSize(15);level.setChecked(prefs.getBoolean(AntLogin.key(address),false));
        add(panel,level,8);
        TextView help=txt(t("仅适用于需要验证的 7E A1 蚂蚁板。连接后输入 8 位一级密码，应用不保存。普通读数可先保持关闭。",
            "For ANT 7E A1 only. Leave off for normal readings. If required, enter the 8-character level 1 password after connection. It will not be saved."),13,MUTED,false);
        add(panel,help,3);
        TextView jkHelp=txt(t("极空 JK02 · 安卓配对码请在系统弹窗里输入。此版本尚不支持极空 App 专用连接密码，请勿输入参数设置密码。",
            "JK02 · Enter the pairing PIN in Android. JK app-only passwords are not supported yet. Never use the settings password."),13,MUTED,false);
        add(panel,jkHelp,6);
        TextView jbdHelp=txt(t("嘉佰达先尝试普通只读查询；若连续无响应且板子要求密码，会回到应用提示输入 6 位密码。可勾选加密记住此板的只读密码，以后自动验证。","JBD starts with normal read-only queries. If the board stays silent and requests a password, the app will prompt for its 6-character password. Optionally remember it securely for this board."),13,MUTED,false);
        add(panel,jbdHelp,6);
        protocolMenu.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> parent){visible(-1);}
            public void onItemSelected(AdapterView<?> parent,View item,int id,long row){visible(id);}
            void visible(int id){
                level.setVisibility(id==Protocol.ANT?View.VISIBLE:View.GONE);help.setVisibility(level.getVisibility());
                jkHelp.setVisibility(id==Protocol.JK?View.VISIBLE:View.GONE);
                jbdHelp.setVisibility(id==Protocol.JBD?View.VISIBLE:View.GONE);
            }
        });
        level.setVisibility(protocol==Protocol.ANT?View.VISIBLE:View.GONE);help.setVisibility(level.getVisibility());
        jkHelp.setVisibility(protocol==Protocol.JK?View.VISIBLE:View.GONE);
        jbdHelp.setVisibility(protocol==Protocol.JBD?View.VISIBLE:View.GONE);
        add(panel,txt(t("核对自己的设备地址。普通设备直接监测。需要安卓 PIN 时，选择配对并在系统提示中输入。","Verify your device address. Use Start for direct monitoring or Pair & connect for an Android PIN."),13,MUTED,false),12);
        ScrollView scroll=new ScrollView(this);scroll.addView(panel);
        AlertDialog confirm=new AlertDialog.Builder(this).setTitle(t("确认保护板","Confirm BMS")).setView(scroll)
            .setNegativeButton(android.R.string.cancel,null)
            .setNeutralButton(t("配对并连接","Pair & connect"),(d,w)->pairing.start(address,name,protocolMenu.getSelectedItemPosition(),level.isChecked()))
            .setPositiveButton(t("直接监测","Start"),(d,w)->{select(protocolMenu.getSelectedItemPosition());start(address,name,level.isChecked());}).show();
        bringForward(confirm);
    }
    void search(boolean last){
        BluetoothAdapter a;
        try{
            BluetoothManager manager=getSystemService(BluetoothManager.class);
            a=manager==null?null:manager.getAdapter();
            if(a==null||!a.isEnabled()){say(Lang.t("请先开启手机蓝牙","Turn on Bluetooth"));return;}
        }catch(SecurityException e){permissions();return;}
        if(last){DeviceStore.Device d=selectedDevice;selectedDevice=null;if(d==null){say(Lang.t("暂无成功连接的设备","No devices yet"));return;}select(d.mode);start(d.mac,d.name);return;}
        if(Build.VERSION.SDK_INT<31&&Settings.Secure.getInt(getContentResolver(),Settings.Secure.LOCATION_MODE,0)==0){say(Lang.t("此安卓版本扫描蓝牙需要开启定位开关","Turn on location to scan on this Android version"));return;}
        if(devicePicker!=null)devicePicker.close();
        devicePicker=new DevicePicker(this,a);devicePicker.open();
    }
    void start(String mac,String name){start(mac,name,prefs.getBoolean(AntLogin.key(mac),false));}
    void start(String mac,String name,boolean level1){
        try{startForegroundService(new Intent(this,Monitor.class).putExtra("mode",mode).putExtra("address",mac).putExtra("name",name).putExtra("ant.level1",mode==Protocol.ANT&&level1));}
        catch(RuntimeException ex){say(Lang.t("服务启动失败，请检查附近设备权限","Check Nearby devices permission"));}updateControls();
    }

    void refreshHistory(){
        if(historyList==null)return;historyList.removeAllViews();historyStamp=prefs.getString("deviceHistory","");
        List<DeviceStore.Device> saved=history.all();
        if(saved.isEmpty())add(historyList,txt(Lang.t("连接成功后，设备会自动记住。","Devices are saved after a successful connection."),13,MUTED,false),8);
        for(DeviceStore.Device d:saved){
            LinearLayout row=box(false);row.setPadding(0,dp(8),0,dp(8));
            add(row,txt(d.title(),16,INK,true),0);
            add(row,txt(Protocol.brands[d.mode]+" · "+d.mac+(d.lastConnected==0?Lang.t("\n旧版记录 · 尚未验证连接"," · Unverified"):Lang.t("\n最近连接："," · Last seen ")+new java.text.SimpleDateFormat("MM-dd HH:mm",Locale.getDefault()).format(new java.util.Date(d.lastConnected))),12,MUTED,false),4);
            if(!d.note.isEmpty()&&!d.name.equals(d.title()))add(row,txt(Lang.t("蓝牙名：","Bluetooth: ")+d.name,12,MUTED,false),3);
            LinearLayout actions=box(true);
            split(actions,btn(Lang.t("连接","Connect to "),false,v->{
                if(Monitor.active!=null){say(Lang.t("请先停止当前监测再切换设备","Stop monitoring to switch devices"));return;}
                selectedDevice=d;prepare(true);
            }),0);
            split(actions,btn(Lang.t("备注","Note"),false,v->editNote(d)),6);
            split(actions,btn(Lang.t("删除","Delete"),false,v->new AlertDialog.Builder(this).setTitle(Lang.t("删除设备记忆？","Forget device?")).setMessage(d.title()+Lang.t("\n仅删除本软件的记录；若正在监测此设备，会同时停止。"," Only the saved entry will be removed."))
                .setNegativeButton(Lang.t("取消","Cancel"),null).setPositiveButton(Lang.t("删除","Delete"),(dialog,which)->{
                    if(Monitor.active!=null&&Monitor.active.matches(d))stopService(new Intent(this,Monitor.class));
                    Monitor.PairTarget offered=Monitor.pairTarget;
                    if(offered!=null&&offered.address.equalsIgnoreCase(d.mac)&&offered.protocol==d.mode)Monitor.pairTarget=null;
                    if(d.mode==Protocol.ANT)prefs.edit().remove(AntLogin.key(d.mac)).apply();
                    if(d.mode==Protocol.JBD)JbdVault.forget(this,d.mac);
                    history.remove(d);autoConnect.setChecked(prefs.getBoolean("autoConnect",false));refreshHistory();updateControls();
                }).show()),6);add(row,actions,8);
            if(d.mode==Protocol.JBD)add(row,btn(t("清除此板记住的只读密码","Forget JBD password"),false,v->{
                if(Monitor.active!=null&&Monitor.active.matches(d))Monitor.active.dropJbdSecret();
                JbdVault.forget(this,d.mac);
                say(t("已清除，下次验证需重新输入","Password cleared for next connection"));
            }),6);
            add(historyList,row,6);
        }
    }
    void editNote(DeviceStore.Device d){
        EditText input=new EditText(this);input.setSingleLine();input.setHint(Lang.t("例如：通勤车 · 72V 40Ah","Example: City bike"));input.setText(d.note);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
        LinearLayout content=box(false);int p=dp(18);content.setPadding(p,p,p,p);add(content,input,0);
        new AlertDialog.Builder(this).setTitle(Lang.t("给设备添加备注","Device note")).setView(content).setNegativeButton(Lang.t("取消","Cancel"),null).setPositiveButton(Lang.t("保存","Save"),(dialog,which)->{
            history.note(d,input.getText().toString());refreshHistory();updateControls();if(Monitor.active!=null)Monitor.active.refresh();
        }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if(request==901||request==902){if(result==RESULT_OK&&intent!=null)transfer(request==901,intent.getData());return;}
        if(appearance.result(request,result,intent))return;
        if(AudioDeck.accept(this,request,result,intent)){refreshAudio();return;}
        Identity.onResult(this,request,result,intent,()->{if(!modernHome)nameTitle.setText(Identity.name(this));if(Monitor.active!=null)Monitor.active.refresh();});
    }
    String axis(){return getResources().getConfiguration().orientation==2?"wide.":"";}
    int currentPage;boolean demo,dark;
    LinearLayout grants;
    RideSheet accessSheet;
    TextView stats;
    Button demoButton;
    SeekBar scale;
    TextView sizeText,gapText;
    SeekBar gapControl;
    int groupGap(){return BubbleGrid.gap(prefs.getInt(groupPrefix()+axis()+"gap",BubbleGrid.DEFAULT_GAP));}
    void gapLabel(int n){
        gapText.setText(t("悬浮窗间距","Card spacing")+"   "+n+" dp");
    }
    void adjustGap(int n){
        int value=BubbleGrid.gap(n);
        prefs.edit().putInt(groupPrefix()+axis()+"gap",value).apply();
        gapLabel(value);
        if(placement!=null)placement.invalidate();
        if(overlaySample!=null)overlaySample.invalidate();
        if(Overlay.active!=null)Overlay.active.draw(false);
    }
    static final String repo="https://github.com/kemi1412/CellFloat";
    boolean open(Intent intent){
        try{startActivity(intent);return true;}catch(RuntimeException ex){say(t("请在系统设置中手动打开","Open manually in system settings"));return false;}
    }
    void details(){open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
    void info(String title,String msg){
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton(android.R.string.ok,null).show();
    }
    void help(){
        info("BMS Float",t("首页直接开启悬浮窗即可独立使用。在仪表编辑与预览中选择主题、方向和信息组合，拖动组件或轻触改样式。在首页右上角设置天气。进入仪表时会收起浮窗，停车后长按空白处可切换回来。\n\n① 断开厂商 App，唤醒保护板。在权限中心允许蓝牙。仅行程记录需要 GPS，新版 Android 可独立扫描。\n\n② 选择协议并扫描，可按名称、备注或地址搜索。核对地址，确认页可改协议。需要系统 PIN 时选“配对并连接”，在安卓提示中输入。若蚂蚁 7E A1 需要一级验证，请在连接前打开对应开关，连接后输入自己的 8 位一级密码。断开后需重新输入。极空支持系统配对。设备页如显示型号和固件，可长按复制，反馈时不要附密码。\n\n③ 打开浮窗总开关，勾选指标。轻点边缘箭头可收起或展开，长按箭头可切换布局或进入仪表。拖动调整位置，点锁图标防误触，拖动可移位，长按打开设置。隐藏后在浮窗页点悬浮锁即可找回。可在浮窗设置中修改名称、表情和单位。\n\n④ 锁屏前可打开锁屏仪表，允许通知并在系统中开启锁屏通知。厂商系统可能限制浮窗和后台运行。\n\n⑤ 停车后再操作，点击停止监测结束连接。",
        "Enable overlays without a BMS on Home. Use Edit & preview for themes, fields, orientation, city and companion. Hold the dashboard when parked to switch directly to an overlay layout.\n\n1. Wake your BMS and disconnect the vendor app. Allow Bluetooth. GPS is optional for trips on modern Android.\n\n2. Scan and filter by name, note or address. Check the protocol on the confirmation screen. For an Android PIN, use Pair & connect. Enable level 1 only if your ANT 7E A1 requires it. Enter your own 8-character read-only password after each connection. For JK, use system pairing when required. Long-press the model and versions on Devices to copy them for feedback. Do not send passwords.\n\n3. Enable overlays, select fields and drag to position. Tap the edge tab to fold or expand. Hold it to switch layouts or open the dashboard. Tap the lock to freeze placement, drag to move, hold for options. Restore hidden locks under Overlay. Customize labels, icons and units in overlay settings.\n\n4. Open the lock screen dashboard before locking. Enable lock screen notifications. Some phones restrict overlays and background tasks.\n\n5. Stop safely before interacting. Tap Stop to disconnect."));
    }
    void terms(){
        new AlertDialog.Builder(this).setTitle(t("使用须知与权利声明","Safety and rights")).setMessage(t(
        "本项目为独立开源工具，与所列品牌无隶属或授权关系。商标归各权利人所有，仅用于说明兼容性。如需反馈侵权，请附权属和相关内容发送邮件。\n\n仅连接获准使用的设备。读数、提醒与续航估算可能延迟或错误，不能替代保护板保护、专业检测或厂商告警。骑行中请勿操作。自定义单位仅改变文字。\n\n设备与行程统计保存在本机。检查更新会访问 GitHub。启用天气后向 Open-Meteo 发送城市名或取整到 0.1° 的坐标。锁屏显示可能让旁人看到数据。赞赏自愿。本说明不限制法定权利。",
        "Independent project. Brands belong to their owners and indicate compatibility only. Email rights claims with ownership details.\n\nUse authorized devices only. Readings, warnings and range may be inaccurate or delayed. Never replace BMS protection, vendor alarms or inspections. Stop before interacting. Custom units do not convert numbers.\n\nDevice and trip statistics stay local. Update checks contact GitHub. Weather sends the selected city or coordinates rounded to 0.1° to Open-Meteo. Lock screen data may be public. Tips are optional. Statutory rights remain unaffected."))
        .setNeutralButton(t("联系作者","Email"),(d,w)->email()).setPositiveButton(t("我知道了","Got it"),(d,w)->prefs.edit().putBoolean("notice4",true).apply()).show();
    }
    void email(){open(new Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:2625839028@qq.com?subject=BMS%20Float")));}
    void row(LinearLayout box,String a,View.OnClickListener x,String b,View.OnClickListener y){
        LinearLayout r=box(true);split(r,btn(a,false,x),0);split(r,btn(b,false,y),8);add(box,r,8);
    }
    void option(LinearLayout parent,String key,String text){
        Switch b=toggle(text);b.setChecked(prefs.getBoolean(key,false));b.setOnClickListener(v->saveBool(key,b.isChecked()));add(parent,b,5);
    }
    Switch publicReadings;
    void lockDisplay(){
        if(prefs.getBoolean("keyguard",false)&&prefs.getBoolean("mirrorLock89",false)){Modes.enter(this,LockDisplay.class);return;}
        new AlertDialog.Builder(this).setTitle(t("在锁屏显示完整仪表？","Show the full dashboard when locked?"))
            .setMessage(t("无需解锁就能看到普通仪表的全部读数、自定义名称、图片、天气地点和正在播放的歌词。也将允许监测通知和浮窗显示公开读数。轻点仪表退出，不会解锁手机。可在「设备 → 骑行与提醒」关闭锁屏公开显示。","Anyone can see all readings, labels, pictures, weather location and lyrics. Also enables public readings in notifications and overlays. Tap to exit without unlocking. Disable public readings in Devices → Ride & alerts."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("允许并打开","Allow and open"),(d,i)->{
                publicReadings.setChecked(true);saveBool("mirrorLock89",true);saveBool("keyguard",true);Modes.enter(this,LockDisplay.class);
            }).show();
    }
    void toggleDemo(){
        if(Monitor.active!=null)return;
        demo=!demo;updateControls();
        if(resumed){h.removeCallbacks(pulse);pulse.run();}
    }
    void extras(LinearLayout panel,LinearLayout root){
        if(!modernHome){
        stats=txt("",14,TEAL,true);add(panel,stats,12);
        demoButton=btn(t("体验演示数据","Try demo"),false,v->toggleDemo());
        LinearLayout actions=box(true);deviceAction=btn(t("连接设备","Devices"),true,v->showTab(1));split(actions,deviceAction,0);split(actions,demoButton,8);add(panel,actions,12);
        }
        LinearLayout ride=card(root,WHITE);
        add(ride,txt(t("骑行与提醒","Ride & alerts"),18,INK,true),0);
        row(ride,t("历史曲线","History"),v->chart(),t("锁屏仪表","Lock display"),v->lockDisplay());
        row(ride,t("骑行与能耗","Ride energy"),v->RideReport.show(this),t("行程记录","Trips"),v->RideReport.history(this));
        publicReadings=toggle(t("允许锁屏公开显示读数","Public lock screen readings"));
        publicReadings.setChecked(prefs.getBoolean("keyguard",false));
        publicReadings.setOnClickListener(v->{
            if(!publicReadings.isChecked())saveBool("mirrorLock89",false);
            saveBool("keyguard",publicReadings.isChecked());
        });
        add(ride,publicReadings,5);
        option(ride,"voice",t("语音预警 · 需要系统语音引擎","Speak warnings via system TTS"));
        add(ride,txt(t("连接时单独设置本电池阈值，未连接时修改默认值。","Connected changes apply to this battery. Offline changes set defaults."),13,MUTED,false),6);add(ride,btn(t("设置提醒阈值","Alert thresholds"),false,v->{
            String key=Monitor.active==null?"":Monitor.active.rideKey+".";LinearLayout a=box(false);slider(a,t("电量 ≤","Charge ≤"),key+"low",1,80,20,"%");slider(a,t("最大压差 ≥","Spread ≥"),key+"spread",10,500,100,"mV");slider(a,t("最高温度 ≥","Temperature ≥"),key+"hot",20,100,55,"°C");
            new AlertDialog.Builder(this).setView(a).setPositiveButton(android.R.string.ok,null).show();
        }),4);
    }
    void permissions(){
        if(accessSheet!=null)return;
        accessSheet=new RideSheet(this,dark);grants=accessSheet.body;refreshGrants();
        AlertDialog d=accessSheet.dialog(t("权限中心","Permissions"));
        d.setButton(AlertDialog.BUTTON_POSITIVE,t("完成","Done"),(dialog,i)->{});
        d.setOnDismissListener(dialog->{grants=null;accessSheet=null;});d.show();
    }
    void grant(String label,boolean yes,Runnable action){
        accessSheet.state(label,yes?t("已开启","On"):t("未开启","Off"),yes,action);
    }
    void ask(String label,int id,String... ps){
        boolean all=true;for(String permission:ps)all&=has(permission);
        PermissionFlow.State state=permissionState(id,all);
        String status;
        switch(state){
            case FULL: status=t("已允许","Allowed");break;
            case APPROXIMATE: status=t("仅大致位置","Approximate only");break;
            case LIMITED: status=t("部分授权 · 重新选择","Limited · Reselect");break;
            default: status=t("未开启","Off");break;
        }
        accessSheet.state(label,status,state==PermissionFlow.State.FULL,()->{
            if(state==PermissionFlow.State.FULL){details();return;}
            String[] list=ps;
            if(id==PermissionFlow.VIDEO&&Build.VERSION.SDK_INT>=34)
                list=new String[]{ps[0],Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED};
            requestPermissions(list,id);
        });
    }
    void refreshGrants(){
        if(grants==null)return;grants.removeAllViews();int sdk=Build.VERSION.SDK_INT;
        RideSheet sheet=accessSheet;
        sheet.note(grants,t("按需开启。点选一项可申请权限或查看系统设置。","Tap a row to request access or review settings. Enable only what you use."));
        sheet.section(t("连接保护板","Battery connection"));
        if(sdk>=31)ask(t("附近设备","Nearby devices"),82,Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT);
        else ask(t("蓝牙扫描定位","BLE scan location"),82,Manifest.permission.ACCESS_FINE_LOCATION);
        if(sdk>=31&&!has(Manifest.permission.BLUETOOTH_CONNECT)){
            sheet.state(t("蓝牙开关","Bluetooth"),t("授权后可检测","Access needed"),false,
                ()->open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        }else{
            boolean enabled=false;try{enabled=getSystemService(BluetoothManager.class).getAdapter().isEnabled();}catch(RuntimeException ignored){}
            grant(t("蓝牙开关","Bluetooth"),enabled,()->open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        }
        sheet.section(t("骑行定位","Ride tracking"));
        ask(t("精准定位","Precise location"),81,Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION);
        grant(t("定位服务","Location service"),Settings.Secure.getInt(getContentResolver(),Settings.Secure.LOCATION_MODE,0)!=0,()->open(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
        sheet.section(t("浮窗与后台提醒","Overlay & background alerts"));
        grant(t("悬浮窗","Overlay"),Settings.canDrawOverlays(this),()->open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
        if(sdk>=33&&!has(Manifest.permission.POST_NOTIFICATIONS))ask(t("通知","Notifications"),85,Manifest.permission.POST_NOTIFICATIONS);
        else grant(t("通知","Notifications"),getSystemService(NotificationManager.class).areNotificationsEnabled(),this::notificationSettings);
        grant(t("不限制电池优化","Battery exemption"),getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),()->open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        sheet.section(t("本地媒体（可选）","Local media (optional)"));
        if(sdk>=33){
            ask(t("音乐","Music"),83,Manifest.permission.READ_MEDIA_AUDIO);
            ask(t("视频","Videos"),84,Manifest.permission.READ_MEDIA_VIDEO);
        }else ask(t("视频与音乐","Media"),83,Manifest.permission.READ_EXTERNAL_STORAGE);
        sheet.note(grants,t("只选单个文件无需完整授权。系统不再弹窗时，可在应用设置中调整。","Picking one file does not require full access. If prompts stop, open app settings."));
        sheet.add(grants,sheet.action(t("应用设置","App settings"),false,v->details()));
    }
    void scaleControls(LinearLayout display){
        sizeText=txt("",15,INK,true);add(display,sizeText,10);
        scale=new SeekBar(this);scale.setMax(110);add(display,scale,4);
        scale.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int n,boolean user){
                sizeText.setText(t("整组缩放","Group scale")+"   "+(50+n)+"%");
                if(user){prefs.edit().putInt(groupPrefix()+"scale",n+50).apply();preview();}
            }
            public void onStartTrackingTouch(SeekBar s){
            }
            public void onStopTrackingTouch(SeekBar s){}
        });
        gapText=txt("",15,INK,true);add(display,gapText,8);
        gapControl=new SeekBar(this);gapControl.setMax(BubbleGrid.MAX_GAP);
        gapControl.setContentDescription(t("悬浮窗间距","Card spacing"));add(display,gapControl,4);
        gapControl.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int n,boolean user){if(user)adjustGap(n);else gapLabel(n);}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        add(display,txt(t("间距用于独立卡片。拖动可实时查看，屏幕放不下时整组等比缩小。每组分横竖屏记忆间距。","Spacing applies to separate cards. They scale down to fit. Each group remembers its spacing in both orientations."),13,MUTED,false),4);
        row(display,t("导出布局","Export"),v->files(true),t("导入布局","Import"),v->files(false));
    }
    void editCaption(int i){
        LinearLayout body=box(false);
        String[] keys={"alias","unit","emoji"};String[] hints={t("名称","Name"),t("单位（仅文字，不换算）","Unit (text only)"),t("表情符号","Emoji")};
        EditText[] fields=new EditText[3];CheckBox[] hide=new CheckBox[2];
        for(int j=0;j<3;j++){
            EditText f=fields[j]=new EditText(this);f.setSingleLine();f.setHint(hints[j]);f.setText(prefs.getString(keys[j]+i,""));f.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});add(body,f,4);
            if(j<2){CheckBox b=hide[j]=new CheckBox(this);b.setText(j==0?t("隐藏名称","Hide name"):t("隐藏单位","Hide unit"));b.setChecked(prefs.getBoolean((j==0?"hideLabel":"hideUnit")+i,false));add(body,b,2);}
        }
        new AlertDialog.Builder(this).setTitle(Protocol.labels[i]+" · "+Protocol.units[i]).setView(body)
        .setNeutralButton(t(Lang.t("恢复默认","Reset"),"Reset"),(d,w)->{for(String k:new String[]{"alias","unit","emoji","hideLabel","hideUnit"})prefs.edit().remove(k+i).apply();recreate();})
        .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{
            SharedPreferences.Editor e=prefs.edit();for(int j=0;j<3;j++)e.putString(keys[j]+i,fields[j].getText().toString().trim());
            e.putBoolean("hideLabel"+i,hide[0].isChecked()).putBoolean("hideUnit"+i,hide[1].isChecked()).apply();recreate();
        }).show();
    }
    void files(boolean out){
        Intent i=new Intent(out?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE);
        if(out)i.putExtra(Intent.EXTRA_TITLE,"BMS-Float.json");
        try{startActivityForResult(i,out?901:902);}catch(Exception e){say(e.toString());}
    }
    void transfer(boolean out,Uri uri){
        try{
            String prefix=groupPrefix();org.json.JSONObject obj=new org.json.JSONObject();
            if(out){
                for(Map.Entry<String,?> entry:prefs.getAll().entrySet())if(entry.getKey().startsWith(prefix))obj.put(entry.getKey().substring(prefix.length()),entry.getValue());
                obj.put("version",1);
                try(java.io.OutputStream stream=getContentResolver().openOutputStream(uri,"wt")){stream.write(obj.toString().getBytes("UTF-8"));}
                say(t("已导出当前组","Group exported"));return;
            }
            java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();
            try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                byte[] b=new byte[2048];int n;while((n=in.read(b))!=-1){if(buf.size()+n>32768)throw new Exception();buf.write(b,0,n);}
            }
            obj=new org.json.JSONObject(buf.toString("UTF-8"));
            if(obj.getInt("version")!=1)throw new Exception();
            SharedPreferences.Editor e=prefs.edit();clearGroup(e,prefs.getInt("activeGroup",0));
            for(Iterator<String> it=obj.keys();it.hasNext();){
                String k=it.next();Object x=obj.get(k);
                if(k.matches("name|order")&&x instanceof String&&x.toString().length()<128)e.putString(prefix+k,(String)x);
                if((k.equals("carousel")||k.equals("merged"))&&x instanceof Boolean)e.putBoolean(prefix+k,(Boolean)x);
                if((k.equals("orbitGlass")||k.equals("orbitNight"))&&x instanceof Boolean)e.putBoolean(prefix+k,(Boolean)x);
                if(x instanceof Integer&&k.matches("orbit(Count|Alpha|Size|Phase|Lead|Art[0-3]|Hue[0-3])|(wide[.])?(partial[.])?orbitPlan")){
                    if(k.startsWith("orbitArt")&&(Integer)x==OrbitArt.PHOTO)continue;
                    e.putInt(prefix+k,(Integer)x);
                }
                if(x instanceof Integer&&k.matches("(wide[.])?bar[.][xy]")){
                    int coord=(Integer)x;if(coord<0||coord>1000)throw new Exception();
                    e.putInt(prefix+k,coord);
                }
                if(x instanceof Integer&&k.matches("mask|scale|seconds([0-9]|10)|(wide[.])?((solo|cycle|partial)[.])?(orbit[.])?(layout|layoutGeneration|bubbleLayoutGeneration|signature|savedScale|gap|savedGap|centerX|centerY|[xy]([0-9]|10))")){
                    int a=(Integer)x;
                    if(a<0||a>(k.endsWith("signature")?4194303:100000)||(k.endsWith("gap")||k.endsWith("savedGap"))&&a>BubbleGrid.MAX_GAP||k.endsWith("layout")&&a>BubbleGrid.ORBIT||k.equals("scale")&&(a<50||a>160)||k.equals("mask")&&a>2047||k.startsWith("seconds")&&(a<1||a>30))throw new Exception();
                    e.putInt(prefix+k,a);
                }
            }
            new AlertDialog.Builder(this).setMessage(t("替换当前浮窗组？","Replace current group?")).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{e.apply();if(Overlay.active!=null)Overlay.active.reset();recreate();}).show();
        }catch(Exception ex){say(t("文件无效或无法访问","Invalid or inaccessible file"));}
    }
    void chart(){
        String key=Monitor.active!=null?Monitor.active.rideKey:history.last()==null?"":"ride."+history.last().mode+history.last().mac;
        RideReport.charts(this,key);
    }
    void updates(){
        say(t("正在查询 GitHub","Checking GitHub"));
        new Thread(()->{
            String message;
            try{
                java.net.URLConnection c=new java.net.URL("https://api.github.com/repos/kemi1412/CellFloat/releases/latest").openConnection();
                c.setConnectTimeout(6000);c.setReadTimeout(6000);c.setRequestProperty("User-Agent","BMS-Float");
                try(java.io.InputStream stream=c.getInputStream();Scanner input=new Scanner(stream,"UTF-8")){
                    String tag=new org.json.JSONObject(input.useDelimiter("\\A").next()).getString("tag_name");
                    message=t("当前 ","Installed ")+installedVersion()+t(" · 最新发布 "," · Latest ")+tag;
                }
            }catch(Exception ex){message=t("查询失败，请查看发布页面","Check failed. View releases manually.");}
            String result=message;runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())new AlertDialog.Builder(this).setMessage(result).setPositiveButton("GitHub",(d,w)->open(new Intent(Intent.ACTION_VIEW,Uri.parse(repo+"/releases")))).setNegativeButton(android.R.string.cancel,null).show();});
        }).start();
    }
    String installedVersion(){
        try{android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
            return info.versionName+" ("+info.versionCode+")";
        }catch(PackageManager.NameNotFoundException ignored){return "—";}
    }
    void about(LinearLayout root){
        LinearLayout card=card(root,WHITE);add(card,txt("BMS Float  "+installedVersion()+"  ·  kemi1412",18,INK,true),0);
        row(card,"GitHub",v->open(new Intent(Intent.ACTION_VIEW,Uri.parse(repo))),t("检查更新","Updates"),v->updates());
        row(card,t("免责声明","Disclaimer"),v->terms(),t("微信赞赏","WeChat tip"),v->{
            ImageView qr=new ImageView(this);qr.setAdjustViewBounds(true);qr.setImageResource(R.drawable.support);
            new AlertDialog.Builder(this).setTitle("kemi1412").setView(qr).setPositiveButton(android.R.string.ok,null).show();
        });
        add(card,btn(t("反馈建议","Feedback")+" · 2625839028@qq.com",false,v->email()),8);
    }
    LinearLayout[] pages=new LinearLayout[5],themes=new LinearLayout[8];
    final LinearLayout[] scenes=new LinearLayout[SkyFace.art.length];
    DashGallery gallery;
    Dock dock;
    ScrollView scroll;
    TextView weather,stateText,lockStatus,lockDetail,weatherDash;
    Switch lockSwitch;
    int previewAxis;
    final Button[] previewDirections=new Button[3];
    Button deviceAction;
    AlertDialog lockDialog;
    long weatherCheck;
    void showTab(int index){
        int before=currentPage;
        currentPage=Math.max(0,Math.min(4,index));
        for(int i=0;i<5;i++)pages[i].setVisibility(i==currentPage?View.VISIBLE:View.GONE);
        dock.choose(currentPage);scroll.scrollTo(0,0);
        Motion.enter(pages[currentPage],Integer.compare(currentPage,before),dock.rail);
        if(currentPage==3)refreshThemes();
        if(resumed&&currentPage!=before&&currentPage<2){h.removeCallbacks(pulse);h.post(pulse);}
    }
    void enableOverlay(boolean enable){
        if(!enable){Modes.requestFloat=false;Modes.stopFloat(this);syncOverlay();return;}
        if(Modes.panels>0){Modes.requestFloat=true;floating.setChecked(false);if(!modernHome)homeSwitch.setChecked(false);return;}
        if(!Settings.canDrawOverlays(this)){
            floating.setChecked(false);if(!modernHome)homeSwitch.setChecked(false);seekingOverlay=true;
            try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
            catch(RuntimeException e){seekingOverlay=false;details();}return;
        }
        prefs.edit().putBoolean("float",true).apply();syncOverlay();
    }
    void overlayHelp(){ReadingHelp.show(this);}
    // Only the listed dialogs get priority. Size and style controls retain live previews.
    private final Set<View> frontDialogs=new HashSet<>();
    boolean dialogInFront(){return resumed&&!frontDialogs.isEmpty();}
    void bringForward(Dialog box){
        View decor=box.getWindow().getDecorView();
        if(!frontDialogs.add(decor))return;
        decor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){
                v.removeOnAttachStateChangeListener(this);
                frontDialogs.remove(v);
                h.post(()->{if(Overlay.active!=null)Overlay.active.draw(false);});
            }
        });
        if(Overlay.active!=null)Overlay.active.draw(false);
    }
    void title(LinearLayout root,String title){add(root,txt(title,30,INK,true),4);}
    void glyph(LinearLayout row,int id,int color,int size){row.addView(new Ink.Glyph(this,id,color),dp(size),dp(size));}
    LinearLayout listCard(LinearLayout root){
        LinearLayout p=card(root,WHITE);p.setPadding(dp(17),dp(6),dp(15),dp(6));return p;
    }
    LinearLayout link(LinearLayout parent,int icon,String text,View.OnClickListener click){
        LinearLayout row=box(true);row.setMinimumHeight(dp(54));row.setFocusable(true);
        glyph(row,icon,dark?0xff89dfed:TEAL,25);split(row,txt(text,16,INK,true),12);glyph(row,12,MUTED,19);
        Motion.press(row);row.setOnClickListener(click);add(parent,row,0);return row;
    }
    void divide(LinearLayout root){View line=new View(this);line.setBackgroundColor(dark?0x18ffffff:0x1800273c);root.addView(line,-1,Math.max(1,dp(1)/2));}
    LinearLayout section(LinearLayout root,String text,boolean open){
        LinearLayout panel=listCard(root),header=box(true),body=box(false);
        header.setMinimumHeight(dp(55));header.setFocusable(true);split(header,txt(text,17,INK,true),0);
        Ink.Glyph arrow=new Ink.Glyph(this,12,MUTED);header.addView(arrow,dp(21),dp(21));
        add(panel,header,0);add(panel,body,1);body.setPadding(0,0,0,dp(12));
        body.setVisibility(open?View.VISIBLE:View.GONE);arrow.setRotation(open?90:0);
        Motion.press(header);Motion.expandable(header,body,arrow);return body;
    }
    void home(LinearLayout root){
        LinearLayout head=box(true);nameTitle=txt(Identity.name(this),29,INK,true);nameTitle.setSingleLine();
        nameTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);split(head,nameTitle,0);
        LinearLayout chip=box(true);chip.setBackground(glass(dark?0xff1b2c40:0xf4ffffff,dark?0xff11202e:0xffe4f5ff,28));
        chip.setMinimumHeight(dp(42));chip.setPadding(dp(13),0,dp(14),0);
        glyph(chip,7,dark?0xffa6dafe:TEAL,22);weather=txt("",14,INK,true);weather.setPadding(dp(7),0,0,0);chip.addView(weather);
        chip.setFocusable(true);chip.setOnClickListener(v->Weather.show(this));head.addView(chip);add(root,head,4);
        FrameLayout hero=new FrameLayout(this);hero.addView(new PassView(this),-1,-1);hero.setMinimumHeight(dp(214));
        LinearLayout layer=box(false);layer.setGravity(Gravity.TOP);layer.setPadding(dp(21),dp(17),dp(21),dp(17));
        homeSwitch=toggle(t("悬浮窗","Overlay"));homeSwitch.setTextSize(24);homeSwitch.setTextColor(Color.WHITE);
        homeSwitch.setTypeface(Typeface.DEFAULT_BOLD);homeSwitch.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        homeSwitch.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{0xff15cba7,0x60ffffff}));
        homeSwitch.setOnClickListener(v->enableOverlay(homeSwitch.isChecked()));add(layer,homeSwitch,0);
        stateText=txt("",14,0xffd8eeff,false);stateText.setMaxWidth(dp(190));stateText.setMinHeight(dp(38));stateText.setGravity(Gravity.CENTER_VERTICAL);
        stateText.setOnClickListener(v->overlayHelp());layer.addView(stateText,-2,-2);
        layer.addView(new View(this),new LinearLayout.LayoutParams(-1,dp(34),1));
        LinearLayout go=box(true);go.setPadding(dp(15),0,dp(15),0);go.setMinimumHeight(dp(49));go.setBackground(glass(0xe826506d,0xbd102645,26));
        glyph(go,3,0xff93ffee,25);TextView label=txt(t("全屏仪表","Ride fullscreen"),16,Color.WHITE,true);
        label.setPadding(dp(9),0,dp(14),0);go.addView(label);glyph(go,8,Color.WHITE,20);go.setOnClickListener(v->dashboard());
        go.setFocusable(true);layer.addView(go,-2,-2);hero.addView(layer,-1,-1);add(root,hero,19);
    }
    void homeTools(LinearLayout root){
        add(root,txt(t("常用工具","Quick access"),19,INK,true),23);
        LinearLayout tools=listCard(root);
        link(tools,9,t("骑行定位","Ride GPS"),v->{
            if(!hasLocationPermission())requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},9);
            else{setGps(true);open(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));}
        });divide(tools);
        link(tools,10,t("权限中心","Permissions"),v->permissions());divide(tools);
        link(tools,11,t("使用指南","Getting started"),v->help());
    }
    final List<Switch> keepSwitches=new ArrayList<>();
    final List<Switch> dashboardKeepSwitches=new ArrayList<>();
    void emptyFields(LinearLayout parent){
        Switch keep=toggle(t("缺少数据时保留位置","Keep missing fields"));
        keep.setChecked(prefs.getBoolean(DisplayPolicy.KEEP,false));keepSwitches.add(keep);
        keep.setOnClickListener(v->{
            boolean on=keep.isChecked();
            prefs.edit().putBoolean(DisplayPolicy.KEEP,on).apply();
            for(Switch other:keepSwitches)other.setChecked(on);
            preview();refreshStatus();
        });
        add(parent,keep,8);
        add(parent,txt(t("首页和悬浮窗用 — 显示暂缺的骑行和电池读数。关闭后自动收拢。","Show — for missing ride and battery readings on Home and overlays. Turn off to collapse gaps."),13,MUTED,false),1);
        Switch dashboardKeep=toggle(t("仪表单独保留暂缺读数的位置","Reserve missing dashboard readings"));
        dashboardKeep.setChecked(prefs.getBoolean("keepDashboard",true));
        dashboardKeepSwitches.add(dashboardKeep);
        dashboardKeep.setOnClickListener(v->{
            boolean enabled=dashboardKeep.isChecked();
            prefs.edit().putBoolean("keepDashboard",enabled).apply();
            for(Switch item:dashboardKeepSwitches)item.setChecked(enabled);
        });
        add(parent,dashboardKeep,8);
    }
    OrbitEditor orbitEditor;
    Button orbitButton;
    void floatHead(LinearLayout root){
        LinearLayout panel=card(root,WHITE);
        floating=toggle(t("开启悬浮窗","Enable overlay"));floating.setTypeface(Typeface.DEFAULT_BOLD);floating.setTextSize(18);
        add(panel,floating,0);floating.setOnClickListener(v->enableOverlay(floating.isChecked()));
        if(modernHome)mountOverlay(this,panel);else{
        LinearLayout selector=box(true);add(panel,selector,11);
        for(int i=0;i<3;i++){
            int mode=i;
            Button b=formats[i]=btn(OverlayPreview.name(i),false,v->{
                OverlayPreview.choose(prefs,groupPrefix(),mode);syncFormats();preview();Motion.swap(overlaySample);
            });b.setTextSize(13);split(selector,b,i==0?0:5);
        }
        }
        overlaySample=new OverlayPreview(this);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(111));lp.topMargin=dp(12);panel.addView(overlaySample,lp);
        orbitButton=btn(t("星轨与装饰球","Orbit & decorations"),false,v->new OrbitEditor(this));
        add(panel,orbitButton,8);
        overlaySample.setOnClickListener(v->{if(overlaySample.getVisibility()==View.VISIBLE&&orbitButton.isShown())orbitButton.performClick();});
        showTemplates(panel);
        add(panel,txt(t("示例读数  ·  在「分组、位置与缩放」调整间距和顺序","Sample · Change layout and spacing in Group & placement"),12,MUTED,false),6);
        add(panel,txt(t("轻点屏幕边缘的箭头收起或展开，拖动可换边。长按箭头或轻点读数可切换布局、进入仪表。","Tap the edge tab to collapse or expand. Drag to move. Hold the tab or tap a reading for layouts and dashboard."),13,INK,false),9);
        emptyFields(panel);
        LinearLayout item=box(true);item.setMinimumHeight(dp(48));item.setFocusable(true);
        glyph(item,5,dark?MINT:TEAL,24);split(item,txt(t("悬浮锁","Floating lock"),16,INK,true),9);
        lockStatus=txt("",13,MUTED,false);item.addView(lockStatus);glyph(item,12,MUTED,20);
        Motion.press(item);item.setOnClickListener(v->lockOptions());add(panel,item,8);
        palette(section(root,t("主题、形状与背景","Theme, shape & background"),true),-1);
    }
    SharedPreferences.Editor clearShape(SharedPreferences.Editor e,int n){return e.remove("skin"+n).remove("shape"+n).remove("outline"+n).remove("rim"+n).remove("fill"+n);}
    Ink.Sample palette(LinearLayout root,int id){
        String suffix=id<0?"":Integer.toString(id);
        LinearLayout summary=box(true),options=box(false);
        Ink.Sample sample=new Ink.Sample(this,id,-1);LinearLayout plate=box(true);plate.setBackground(rect(0xff0a1929,45));
        plate.addView(sample,dp(90),dp(90));summary.addView(plate);
        LinearLayout text=box(false);TextView title=txt("",17,INK,true);add(text,title,0);
        add(text,txt(id<0?t("样式预览 · 默认外观","Sample · Default style"):t("样式预览 · 仅此项","Sample · This field"),13,MUTED,false),5);
        split(summary,text,16);add(root,summary,6);add(root,options,14);
        Runnable shapes=TileShape.controls(this,root,id,sample);
        LinearLayout[] choices=new LinearLayout[FloatSkin.COUNT];Switch rim=toggle(t("显示边框","Show border")),fill=toggle(t("显示底色和图片","Show background"));
        Runnable refresh=()->{
            shapes.run();int active=FloatSkin.theme(prefs,id);title.setText(FloatSkin.name(active));
            for(int j=0;j<choices.length;j++){
                choices[j].setSelected(j==active);
                choices[j].setBackground(j==active?glass(dark?0xff245966:0xffa9ecde,dark?0xff1b3d57:0xffb9ddfd,15):null);
            }
            rim.setChecked(Ink.flag(prefs,"rim",id));fill.setChecked(Ink.flag(prefs,"fill",id));sample.invalidate();
        };
        int cols=TileShape.columns(this);
        for(int k=0;k<choices.length;k+=cols){
            LinearLayout row=box(true);add(options,row,k==0?0:5);
            for(int i=k;i<k+cols;i++){
                if(i>=choices.length){split(row,new Space(this),4);continue;}
                int index=i;LinearLayout choice=choices[i]=box(false);choice.setGravity(Gravity.CENTER);choice.setPadding(0,dp(5),0,dp(6));
                TextView caption=txt(FloatSkin.name(i),12,INK,true);caption.setGravity(Gravity.CENTER);
                choice.addView(new Ink.Sample(this,id,i),-1,dp(62));choice.addView(caption,-1,-2);
                choice.setContentDescription(FloatSkin.name(i));
                choice.setOnClickListener(v->{SharedPreferences.Editor e=prefs.edit().putInt("skin"+suffix,index);if(id<0)e.putBoolean(groupPrefix()+"orbitNight",false);e.apply();refresh.run();preview();Motion.swap(id<0?overlaySample:sample);});
                Motion.press(choice);choice.setFocusable(true);split(row,choice,i==k?0:4);
            }
        }
        rim.setOnClickListener(v->{saveBool("rim"+suffix,rim.isChecked());refresh.run();});
        fill.setOnClickListener(v->{saveBool("fill"+suffix,fill.isChecked());refresh.run();});
        add(root,rim,6);add(root,fill,0);refresh.run();add(root,txt(t("同时关闭两项即可只留文字。","Turn both off for text only."),13,MUTED,false),0);
        appearance.background(root,id,sample,fill);
        if(id<0)add(root,btn(t("统一主题和形状到 11 项","Apply theme & shape to all"),false,v->
            new AlertDialog.Builder(this).setMessage(t("统一主题、形状、边框和底色开关？各项颜色和图片会保留。","Replace individual themes, shapes and visibility settings? Colors and images stay."))
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,x)->{
                SharedPreferences.Editor e=prefs.edit();for(int j=0;j<11;j++)clearShape(e,j);e.apply();preview();say(t("已统一外观","Applied to all"));
            }).show()),12);
        else add(root,btn(t("跟随默认主题、形状和边框","Use default style"),false,v->{clearShape(prefs.edit(),id).apply();refresh.run();preview();}),8);
        return sample;
    }
    String lockLabel(){
        long end=prefs.getLong("lockUntil",0),now=System.currentTimeMillis();
        if(end==-1)return t("下次打开恢复","Until reopen");
        if(end>now)return t("已隐藏 ","Hidden ")+((end-now+999)/1000)+" s";
        return prefs.getBoolean("locked",false)?t("已锁定","Locked"):t("可移动","Unlocked");
    }
    void setUntil(long end){prefs.edit().putLong("lockUntil",end).apply();preview();refreshStatus();}
    void lockOptions(){
        if(lockDialog!=null&&lockDialog.isShowing())return;
        LinearLayout panel=box(false);int edge=dp(22);panel.setPadding(edge,0,edge,edge);
        ScrollView sc=new ScrollView(this);sc.addView(panel);
        lockDetail=txt("",14,MUTED,true);add(panel,lockDetail,4);
        lockSwitch=toggle(t("锁定信息浮窗，防止误触","Lock data bubbles"));add(panel,lockSwitch,5);
        lockSwitch.setOnClickListener(v->{saveBool("locked",lockSwitch.isChecked());refreshStatus();});
        add(panel,txt(t("轻点锁图标切换锁定，拖动改变位置，长按打开这里。横竖屏分别记忆位置。隐藏图标后仍可在这里解锁。","Tap to lock, drag to move, hold for settings. Each orientation saves its position. Unlock here while hidden."),13,MUTED,false),5);
        slider(panel,t("锁图标不透明度","Lock opacity"),"lockOpacity",10,100,90,"%");
        row(panel,t("定时隐藏","Hide for…"),v->{
            int[] secs={10,60,300,1800,3600};
            String[] titles={t("10 秒","10 seconds"),t("1 分钟","1 minute"),t("5 分钟","5 minutes"),t("30 分钟","30 minutes"),t("1 小时","1 hour")};
            new AlertDialog.Builder(this).setTitle(t("隐藏锁图标","Hide lock")).setItems(titles,(d,i)->setUntil(System.currentTimeMillis()+secs[i]*1000L)).show();
        },t("立即显示","Show now"),v->setUntil(0));
        add(panel,btn(t("隐藏至下次打开软件","Hide until next launch"),false,v->setUntil(-1)),7);
        add(panel,btn(t("恢复锁图标位置","Reset lock position"),false,v->{
            prefs.edit().remove("lockX").remove("lockY").remove("wide.lockX").remove("wide.lockY").apply();setUntil(0);
        }),7);
        lockDialog=new AlertDialog.Builder(this).setTitle(t("悬浮锁","Floating lock")).setView(sc)
            .setPositiveButton(t("完成","Done"),null).setOnDismissListener(d->{lockDialog=null;lockDetail=null;lockSwitch=null;}).show();
        refreshStatus();
    }
    Button dashMetrics;
    boolean editWide(){
        return previewAxis==Dashboard.AUTO?getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE:previewAxis==Dashboard.LAND;
    }
    void selectMetrics(){
        SharedPreferences p=Weather.prefs(this);
        boolean wide=editWide();
        int style=DashFields.style(p,wide);
        String base=DashFields.base(wide,style);
        String[] labels=new String[DashLayout.DATE];
        boolean[] checked=new boolean[labels.length];
        for(int id=0;id<labels.length;id++){
            labels[id]=Protocol.labels[id]+"  ·  "+Protocol.units[id];
            checked[id]=DashFields.shown(p,base,style,id);
        }
        AlertDialog dialog=new AlertDialog.Builder(this)
            .setTitle(wide?t("横屏仪表读数","Landscape readings"):t("竖屏仪表读数","Portrait readings"))
            .setMultiChoiceItems(labels,checked,(d,i,on)->p.edit().putBoolean(base+i+".on",on).apply())
            .setNeutralButton(t("全选 11 项","Select all 11"),(d,i)->DashFields.selectAll(p,base))
            .setPositiveButton(t("完成","Done"),null).create();
        dialog.setOnDismissListener(d->refreshThemes());bringForward(dialog);dialog.show();
    }
    void refreshThemes(){
        SharedPreferences d=Weather.prefs(this);
        boolean wide=editWide();
        if(modernHome)dashboardState(previewAxis,wide,DashFields.count(d,wide));else{
        for(int i=0;i<previewDirections.length;i++){
            paint(previewDirections[i],previewAxis==i);previewDirections[i].setSelected(previewAxis==i);
        }
        dashMetrics.setText((wide?t("横屏","Landscape"):t("竖屏","Portrait"))+"  "+DashFields.count(d,wide)+" / 11");
        }
        gallery.refresh();
    }
    void dashTab(LinearLayout root){
        gallery=new DashGallery(this,root);
        LinearLayout panel=listCard(root);
        if(modernHome)mountDashboard(this,panel);else{
            add(panel,txt(t("预览方向","Preview orientation"),15,INK,true),6);
            LinearLayout axes=box(true);add(panel,axes,6);
            for(int i=0;i<3;i++){
                int which=i;
                previewDirections[i]=btn(Dashboard.axisNames()[i],i==previewAxis,v->{previewAxis=which;refreshThemes();});
                split(axes,previewDirections[i],i==0?0:6);
            }
            LinearLayout editRow=box(true);add(panel,editRow,8);
            split(editRow,btn(t("编辑布局","Edit layout"),false,v->editor()),0);
            dashMetrics=btn("",false,v->selectMetrics());split(editRow,dashMetrics,8);
        }
        gallery.mount(root);refreshThemes();
        LinearLayout empty=section(root,t("缺少数据时的显示","Missing readings"),false);
        emptyFields(empty);
        add(empty,txt(t("暂缺的仪表读数显示为 —，关闭后自动收拢。","Missing readings show as — or collapse when disabled."),13,MUTED,false),6);
        LinearLayout lockCard=listCard(root);
        link(lockCard,5,t("锁屏仪表","Lock display"),v->lockDisplay());
        TextView note=txt(t("无需保护板。先打开仪表再锁屏，亮屏后可查看。轻点退出。","No BMS needed. Open before locking. Wake the screen to view, tap to exit."),13,MUTED,false);
        note.setPadding(0,0,0,dp(10));add(lockCard,note,0);
        divide(lockCard);link(lockCard,10,t("锁屏显示检查","Lock screen check"),v->LockSupport.show(this));
        LinearLayout weatherCard=listCard(root);
        link(weatherCard,7,t("设置仪表天气","Set weather"),v->Weather.show(this));
        weatherDash=txt("",13,MUTED,false);weatherDash.setPadding(0,0,0,dp(10));add(weatherCard,weatherDash,0);
    }
    static void update(TextView view,String s){if(view!=null&&!s.contentEquals(view.getText()))view.setText(s);}
    void refreshStatus(){
        boolean on=Modes.allowed(this);
        update(stateText,ReadingHelp.overview(this,on));
        String label=Weather.label(this);update(weather,label);
        boolean ready=Weather.ready(Weather.prefs(this));weatherDash.setVisibility(ready?View.VISIBLE:View.GONE);
        if(ready)update(weatherDash,label+"   ·   Open-Meteo");
        update(lockStatus,lockLabel());update(lockDetail,lockLabel());
        if(lockSwitch!=null)lockSwitch.setChecked(prefs.getBoolean("locked",false));
    }
}

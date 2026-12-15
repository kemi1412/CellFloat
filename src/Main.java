package cn.cellfloat.monitor;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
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

public final class Main extends Activity {
    static final int BG=0xffeff4f3,INK=0xff142d32,TEAL=0xff007661,MUTED=0xff58706f,MINT=0xff8affd2,WHITE=Color.WHITE;
    final Handler h=new Handler(Looper.getMainLooper());
    final TextView[] values=new TextView[11];
    final Button[] modes=new Button[3];
    SharedPreferences prefs;
    TextView status,example,hint,nameTitle;
    Appearance appearance;
    DeviceStore history;
    LinearLayout historyList;
    Switch autoConnect;
    DeviceStore.Device selectedDevice;
    Switch gpsEnabled,carouselEnabled;
    Spinner layoutSpinner;
    LinearLayout orderList,audioList;
    Button groupButton;
    CheckBox[] metricChecks=new CheckBox[11];
    static final int GROUP_LIMIT=6;
    static final String[] LAYOUTS={"环形","横向","竖向","自由布局"};
    String historyStamp="";
    boolean autoChecked;
    Button lastDevice,scan,stop,testFloat;
    FloatBar trial;
    final Runnable hideTrial=()->{if(trial!=null){trial.hide();trial=null;}if(testFloat!=null)testFloat.setText("在其他应用上预览 15 秒");};
    void showTrial(){
        if(trial!=null){hideTrial.run();return;}
        if(!floating.isChecked()||!Settings.canDrawOverlays(this)){say("请先开启上面的悬浮显示开关");return;}
        if(Monitor.active!=null)return;
        trial=new FloatBar(getApplicationContext());preview();
        if(trial.failed){hideTrial.run();say("系统未允许悬浮显示");return;}
        testFloat.setText("结束预览");h.removeCallbacks(hideTrial);h.postDelayed(hideTrial,15000);
    }
    Switch floating;
    int mode;
    boolean seekingOverlay,pendingLast;
    BluetoothLeScanner scanner;
    ScanCallback callback;
    AlertDialog picker;
    ArrayAdapter<String> devices;
    final ArrayList<String> addresses=new ArrayList<>(),names=new ArrayList<>();
    final Runnable stopSearch=()->endScan(false);
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void say(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
    GradientDrawable rect(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    LinearLayout box(boolean horizontal){LinearLayout b=new LinearLayout(this);b.setOrientation(horizontal?0:1);b.setGravity(Gravity.CENTER_VERTICAL);return b;}
    TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setIncludeFontPadding(false);return t;}
    void add(LinearLayout parent,View v,int gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);parent.addView(v,lp);}
    void split(LinearLayout parent,View v,int gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(gap);parent.addView(v,lp);}
    Button btn(String text,boolean primary,View.OnClickListener on){Button b=new Button(this);b.setTextSize(14);b.setAllCaps(false);b.setText(text);b.setMinHeight(dp(46));b.setMinimumHeight(dp(46));b.setPadding(dp(4),dp(8),dp(4),dp(8));b.setOnClickListener(on);b.setStateListAnimator(null);paint(b,primary);return b;}
    void paint(Button b,boolean primary){b.setBackground(rect(primary?TEAL:0xffe5f2ef,12));b.setTextColor(primary?WHITE:TEAL);}
    LinearLayout card(LinearLayout root,int color){LinearLayout p=box(false);p.setBackground(rect(color,22));int pd=dp(17);p.setPadding(pd,pd,pd,pd);add(root,p,14);return p;}
    Switch toggle(String label){Switch s=new Switch(this);s.setText(label);s.setTextSize(16);s.setTextColor(INK);s.setMinHeight(dp(48));s.setThumbTintList(ColorStateList.valueOf(TEAL));return s;}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("ui",0);mode=Math.max(0,Math.min(2,prefs.getInt("mode",0)));
        history=new DeviceStore(this);appearance=new Appearance(this);autoChecked=state!=null;
        if(!prefs.getBoolean("elevenMetricsMigrated",false)){
            prefs.edit().putInt("mask",prefs.getInt("mask",63)|1984).putBoolean("elevenMetricsMigrated",true).apply();
        }
        if(state!=null){seekingOverlay=state.getBoolean("seeking");pendingLast=state.getBoolean("last");appearance.imageTarget=state.getInt("imageTarget",-1);}
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(BG);LinearLayout root=box(false);root.setPadding(dp(16),dp(16),dp(16),dp(32));scroll.addView(root);
        LinearLayout title=box(true);nameTitle=txt(Identity.name(this),26,INK,true);split(title,nameTitle,0);title.addView(txt("蓝牙只读 / 0.3",12,TEAL,true));add(root,title,0);
        LinearLayout panel=card(root,INK);status=txt("等待连接",14,MINT,true);add(panel,status,0);
        for(int i=0;i<11;i+=2){LinearLayout row=box(true);add(panel,row,18);for(int j=i;j<Math.min(11,i+2);j++){
            LinearLayout col=box(false);split(row,col,0);add(col,txt(Protocol.labels[j]+"  /  "+Protocol.units[j],13,0xffb5cdca,false),0);
            values[j]=txt("—",30,WHITE,true);values[j].setSingleLine();values[j].setAutoSizeTextTypeUniformWithConfiguration(14,30,1,android.util.TypedValue.COMPLEX_UNIT_SP);values[j].setHeight(dp(44));add(col,values[j],3);
        }}
        LinearLayout connect=card(root,WHITE);add(connect,txt("选择保护板",18,INK,true),0);
        LinearLayout tabs=box(true);add(connect,tabs,12);
        for(int i=0;i<3;i++){final int k=i;modes[i]=btn(Protocol.brands[i],false,v->select(k));modes[i].setTextSize(13);split(tabs,modes[i],i==0?0:5);}
        hint=txt("",13,MUTED,false);add(connect,hint,10);
        scan=btn("扫描附近设备",true,v->prepare(false));add(connect,scan,12);
        lastDevice=btn("",false,v->prepare(true));add(connect,lastDevice,9);
        stop=btn("停止监测",false,v->{stopService(new Intent(this,Monitor.class));});stop.setTextColor(0xffab3f27);stop.setBackground(rect(0xffffeee9,12));add(connect,stop,10);select(mode);
        LinearLayout saved=card(root,WHITE);add(saved,txt("设备记忆与备注",18,INK,true),0);
        autoConnect=toggle("打开软件自动连接上次成功设备");autoConnect.setTextSize(14);autoConnect.setChecked(prefs.getBoolean("autoConnect",false));
        autoConnect.setOnClickListener(v->{
            if(autoConnect.isChecked()&&history.last()==null){autoConnect.setChecked(false);say("先成功连接一次设备，再开启自动连接");return;}
            prefs.edit().putBoolean("autoConnect",autoConnect.isChecked()).apply();
        });add(saved,autoConnect,8);historyList=box(false);add(saved,historyList,4);refreshHistory();
        LinearLayout display=card(root,WHITE);add(display,txt("浮窗组与轮播",18,INK,true),0);
        groupButton=btn("",false,v->chooseGroup());add(display,groupButton,8);
        add(display,btn("新建浮窗组",false,v->createGroup()),8);
        Spinner layouts=new Spinner(this);layoutSpinner=layouts;layouts.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,LAYOUTS));layouts.setSelection(prefs.getInt(groupPrefix()+"layout",0));
        layouts.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){String p=groupPrefix();if(pos!=prefs.getInt(p+"layout",0)){prefs.edit().putInt(p+"layout",pos).apply();resetLayout();}}});add(display,layouts,8);
        carouselEnabled=toggle("单窗轮播本组全部信息");carouselEnabled.setTextSize(14);carouselEnabled.setChecked(prefs.getBoolean(groupPrefix()+"carousel",false));carouselEnabled.setOnClickListener(v->{prefs.edit().putBoolean(groupPrefix()+"carousel",carouselEnabled.isChecked()).apply();preview();});add(display,carouselEnabled,8);
        add(display,txt("拖动下面的信息行调整顺序；每项显示时间独立设置。",13,MUTED,false),0);orderList=box(false);add(display,orderList,3);refreshOrder();
        add(display,txt("长按悬浮球播放该项绑定的本地音频；单窗轮播模式下双击切歌。",13,MUTED,false),10);
        add(display,btn("选择音频输出设备",false,v->chooseAudioOutput()),5);
        Spinner playMode=new Spinner(this);playMode.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"播完单曲循环","播完随机下一首","按指标顺序播放"}));playMode.setSelection(AudioDeck.getMode(this));playMode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){AudioDeck.setMode(Main.this,pos);}});add(display,playMode,5);
        audioList=box(false);add(display,audioList,2);refreshAudio();
        gpsEnabled=toggle("GPS 速度、骑行里程与时间");gpsEnabled.setTextSize(14);gpsEnabled.setChecked(prefs.getBoolean("gpsEnabled",true)&&hasLocationPermission());gpsEnabled.setOnClickListener(v->setGps(gpsEnabled.isChecked()));add(display,gpsEnabled,12);
        floating=toggle("悬浮窗总开关");floating.setTypeface(Typeface.DEFAULT_BOLD);add(display,floating,8);
        floating.setOnClickListener(v->{
            if(floating.isChecked()&&!Settings.canDrawOverlays(this)){
                floating.setChecked(false);seekingOverlay=true;
                try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
                catch(RuntimeException e){seekingOverlay=false;say("请在系统设置中允许电池浮窗显示在其他应用上层");}return;
            }
            saveBool("float",floating.isChecked());
        });
        add(display,txt("总开关控制本组已勾选项目；每项也可单独显示。",13,MUTED,false),0);
        final CheckBox[] checks=new CheckBox[11];
        add(display,btn("全部开启 · 十一项信息",true,v->{
            prefs.edit().putInt(groupPrefix()+"mask",2047).putInt("mask",2047).apply();for(CheckBox cb:checks)cb.setChecked(true);
            refreshOrder();if(!floating.isChecked())floating.performClick();else preview();
        }),12);
        for(int i=0;i<11;i++){
            final int metric=i,bit=1<<i;LinearLayout row=box(true);CheckBox cb=new CheckBox(this);checks[i]=cb;metricChecks[i]=cb;
            cb.setText(Protocol.labels[i]+" ("+Protocol.units[i]+")");cb.setTextSize(15);cb.setTextColor(INK);cb.setMinHeight(dp(46));cb.setButtonTintList(ColorStateList.valueOf(TEAL));
            cb.setChecked((prefs.getInt(groupPrefix()+"mask",prefs.getInt("mask",2047))&bit)!=0);cb.setOnClickListener(v->{
                int mask=prefs.getInt(groupPrefix()+"mask",prefs.getInt("mask",2047));prefs.edit().putInt(groupPrefix()+"mask",cb.isChecked()?mask|bit:mask&~bit).apply();preview();refreshOrder();
            });split(row,cb,0);Button edit=btn("外观",false,v->appearance.show(metric));row.addView(edit,new LinearLayout.LayoutParams(dp(66),dp(40)));add(display,row,4);
        }
        Switch group=toggle("整体移动模式");group.setChecked(prefs.getBoolean("groupMove",true));group.setOnClickListener(v->saveBool("groupMove",group.isChecked()));add(display,group,12);
        add(display,txt("开启：拖任意球移动整组；关闭：只移动当前球。轻点球返回软件。",13,MUTED,false),0);
        add(display,btn("恢复本组预设布局",false,v->resetLayout()),12);
        slider(display,"全部球体背景不透明度","opacity",10,100,88,"%");
        add(display,txt("示例预览 · 圆环、横向、竖向及手动自由布局",13,MUTED,false),14);example=txt("",14,TEAL,true);add(display,example,10);refreshGroup();
        testFloat=btn("在其他应用上预览 15 秒",false,v->showTrial());add(display,testFloat,14);updateControls();
        LinearLayout identity=card(root,WHITE);add(identity,txt("名称与图片图标",18,INK,true),0);
        add(identity,txt("自定义软件内名称，并创建同名、同图的桌面快捷入口。应用列表中的原始安装名称与图标保留。",13,MUTED,false),8);
        add(identity,btn("设置名称与桌面入口图标",false,v->Identity.show(this,()->{nameTitle.setText(Identity.name(this));if(Monitor.active!=null)Monitor.active.refresh();})),10);
        TextView tips=txt("使用提示\n\n先断开微信小程序或厂商 App 的蓝牙连接。部分保护板一次只允许一个连接。\n\n剩余容量读取板端 Ah；运行功率为电压×电流，正负方向随协议。首次请与官方读数核对。数据过期时所有信息球均显示为过期状态。\n\n软件启动自动连接只在本次新打开时触发，不影响手动停止。后台服务可能受系统省电限制。",13,MUTED,false);tips.setLineSpacing(dp(3),1);add(root,tips,20);setContentView(scroll);
    }
        void slider(LinearLayout parent,String label,String key,int min,int max,int def,String unit){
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
    String groupName(int i){return prefs.getString("group."+i+".name",i==0?"默认组":"浮窗组"+(i+1));}
    void refreshGroup(){String p=groupPrefix();if(groupButton!=null)groupButton.setText("当前："+groupName(prefs.getInt("activeGroup",0))+"  ·  点击切换");if(carouselEnabled!=null)carouselEnabled.setChecked(prefs.getBoolean(p+"carousel",false));if(layoutSpinner!=null)layoutSpinner.setSelection(prefs.getInt(p+"layout",0));int mask=prefs.getInt(p+"mask",prefs.getInt("mask",2047));for(int i=0;i<metricChecks.length;i++)if(metricChecks[i]!=null)metricChecks[i].setChecked((mask&(1<<i))!=0);refreshOrder();preview();}
    void chooseGroup(){int n=groupCount();String[] labels=new String[n+1];for(int i=0;i<n;i++)labels[i]=groupName(i)+(i==prefs.getInt("activeGroup",0)?" ✓":"");labels[n]="管理当前组…";new AlertDialog.Builder(this).setTitle("浮窗组").setItems(labels,(d,which)->{if(which<n){prefs.edit().putInt("activeGroup",which).apply();refreshGroup();}else manageGroup();}).show();}
    void createGroup(){int n=groupCount();if(n>=GROUP_LIMIT){say("最多保存六个浮窗组");return;}EditText e=new EditText(this);e.setSingleLine();e.setHint("例如：导航 / 夜间骑行");new AlertDialog.Builder(this).setTitle("新建浮窗组").setView(e).setNegativeButton("取消",null).setPositiveButton("创建",(d,w)->{String name=e.getText().toString().trim();if(name.isEmpty())name="浮窗组"+(n+1);String p="group."+n+".";prefs.edit().putString(p+"name",name).putInt(p+"mask",prefs.getInt(groupPrefix()+"mask",prefs.getInt("mask",2047))).putInt(p+"layout",0).putBoolean(p+"carousel",false).putString(p+"order","").putInt("groupCount",n+1).putInt("activeGroup",n).apply();refreshGroup();}).show();}
    void manageGroup(){int g=prefs.getInt("activeGroup",0);if(g==0){say("默认组保留；可重命名或复制创建新组");return;}EditText e=new EditText(this);e.setSingleLine();e.setText(groupName(g));new AlertDialog.Builder(this).setTitle("重命名或删除组").setView(e).setNeutralButton("删除此组",(d,w)->new AlertDialog.Builder(this).setTitle("删除浮窗组？").setMessage("该组的位置和显示设置将清除。其他组保留。")
            .setNegativeButton("取消",null).setPositiveButton("删除",(x,y)->{int count=groupCount();SharedPreferences.Editor edit=prefs.edit();for(int i=g;i<count-1;i++)copyGroup(edit,i+1,i);clearGroup(edit,count-1);edit.putInt("groupCount",count-1).putInt("activeGroup",Math.max(0,g-1)).apply();refreshGroup();}).show()).setNegativeButton("取消",null).setPositiveButton("保存名称",(d,w)->{prefs.edit().putString("group."+g+".name",e.getText().toString().trim()).apply();refreshGroup();}).show();}
    void copyGroup(SharedPreferences.Editor e,int from,int to){String a="group."+from+".",b="group."+to+".";e.putString(b+"name",prefs.getString(a+"name","浮窗组"+(to+1))).putInt(b+"mask",prefs.getInt(a+"mask",2047)).putInt(b+"layout",prefs.getInt(a+"layout",0)).putBoolean(b+"carousel",prefs.getBoolean(a+"carousel",false)).putString(b+"order",prefs.getString(a+"order","")).putInt(b+"layoutGeneration",prefs.getInt(a+"layoutGeneration",0)).putInt(b+"bubbleLayoutGeneration",prefs.getInt(a+"bubbleLayoutGeneration",-1));for(int i=0;i<11;i++)e.putInt(b+"seconds"+i,prefs.getInt(a+"seconds"+i,3)).putInt(b+"x"+i,prefs.getInt(a+"x"+i,0)).putInt(b+"y"+i,prefs.getInt(a+"y"+i,0));}
    void clearGroup(SharedPreferences.Editor e,int i){String p="group."+i+".";for(String suffix:new String[]{"name","mask","layout","carousel","order","layoutGeneration","bubbleLayoutGeneration"})e.remove(p+suffix);for(int j=0;j<11;j++)e.remove(p+"seconds"+j).remove(p+"x"+j).remove(p+"y"+j);}
    void resetLayout(){String p=groupPrefix();prefs.edit().putInt(p+"layoutGeneration",prefs.getInt(p+"layoutGeneration",0)+1).apply();preview();}
    int[] metricOrder(){String p=groupPrefix();int mask=prefs.getInt(p+"mask",prefs.getInt("mask",2047));boolean[] used=new boolean[11];int[] a=new int[Integer.bitCount(mask&2047)];int n=0;String order=prefs.getString(p+"order","");if(!order.isEmpty())for(String s:order.split(","))try{int x=Integer.parseInt(s);if(x>=0&&x<11&&(mask&(1<<x))!=0&&!used[x]){a[n++]=x;used[x]=true;}}catch(Exception ignored){}for(int i=0;i<11;i++)if((mask&(1<<i))!=0&&!used[i])a[n++]=i;return a;}
    void saveOrder(int[] order){StringBuilder b=new StringBuilder();for(int i:order){if(b.length()>0)b.append(',');b.append(i);}prefs.edit().putString(groupPrefix()+"order",b.toString()).apply();preview();refreshOrder();}
    void reorder(int from,int to){int[] a=metricOrder();int fi=-1,ti=-1;for(int i=0;i<a.length;i++){if(a[i]==from)fi=i;if(a[i]==to)ti=i;}if(fi<0||ti<0||fi==ti)return;int v=a[fi];if(fi<ti)System.arraycopy(a,fi+1,a,fi,ti-fi);else System.arraycopy(a,ti,a,ti+1,fi-ti);a[ti]=v;saveOrder(a);}
    void refreshOrder(){if(orderList==null)return;orderList.removeAllViews();String p=groupPrefix();for(int i:metricOrder()){
        LinearLayout row=box(true);row.setTag(i);TextView title=txt("☰  "+Protocol.labels[i]+" (拖动排序)",13,INK,true);split(row,title,0);SeekBar time=new SeekBar(this);time.setMax(29);time.setProgress(Math.max(0,Math.min(29,prefs.getInt(p+"seconds"+i,3)-1)));time.setMinimumWidth(dp(90));row.addView(time,new LinearLayout.LayoutParams(dp(115),dp(38)));TextView secs=txt((time.getProgress()+1)+"秒",12,MUTED,false);row.addView(secs);time.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){secs.setText((n+1)+"秒");if(user)prefs.edit().putInt(groupPrefix()+"seconds"+i,n+1).apply();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        row.setOnLongClickListener(v->{android.content.ClipData clip=android.content.ClipData.newPlainText("metric",Integer.toString(i));v.startDragAndDrop(clip,new View.DragShadowBuilder(v),null,0);return true;});row.setOnDragListener((v,event)->{if(event.getAction()==android.view.DragEvent.ACTION_DROP){try{reorder(Integer.parseInt(event.getClipData().getItemAt(0).getText().toString()),(int)v.getTag());}catch(Exception ignored){}}return true;});add(orderList,row,4);
    }}
    void refreshAudio(){if(audioList==null)return;audioList.removeAllViews();for(int i=0;i<11;i++){final int m=i;String status=AudioDeck.has(this,i)?"已选音频":"未设置";LinearLayout row=box(true);split(row,txt(Protocol.labels[i]+" · "+status,12,INK,false),0);Button pick=btn("选歌",false,v->AudioDeck.choose(this,m));row.addView(pick,new LinearLayout.LayoutParams(dp(62),dp(38)));if(AudioDeck.has(this,i)){Button play=btn("试听",false,v->AudioDeck.play(this,m));row.addView(play,new LinearLayout.LayoutParams(dp(62),dp(38)));Button clear=btn("清除",false,v->{AudioDeck.clear(this,m);refreshAudio();});row.addView(clear,new LinearLayout.LayoutParams(dp(62),dp(38)));}add(audioList,row,2);}}
    String outputName(AudioDeviceInfo d){String name=d.getProductName()==null?"音频设备":d.getProductName().toString();int t=d.getType();String type=t==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER?"本机扬声器":t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||t==AudioDeviceInfo.TYPE_WIRED_HEADSET?"有线耳机":t==AudioDeviceInfo.TYPE_USB_HEADSET||t==AudioDeviceInfo.TYPE_USB_DEVICE?"USB音频":t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP?"蓝牙音箱/耳机":t==AudioDeviceInfo.TYPE_BLE_HEADSET||t==AudioDeviceInfo.TYPE_BLE_SPEAKER?"蓝牙LE": "其他音频输出";return type+" · "+name;}
    void chooseAudioOutput(){AudioDeviceInfo[] available=AudioDeck.outputs(this);ArrayList<AudioDeviceInfo> sinks=new ArrayList<>();for(AudioDeviceInfo d:available)if(d.isSink()&&d.getType()!=AudioDeviceInfo.TYPE_TELEPHONY) sinks.add(d);String selection=AudioDeck.outputSelection(this);boolean multi=AudioDeck.multiOutput(this);String[] labels=new String[sinks.size()+1];boolean[] checked=new boolean[labels.length];labels[0]="本机默认（系统路由）";for(int i=0;i<sinks.size();i++){AudioDeviceInfo d=sinks.get(i);labels[i+1]=outputName(d);checked[i+1]=Arrays.asList(selection.split(",")).contains(Integer.toString(d.getId()));}if(selection.isEmpty())checked[0]=true;
        LinearLayout view=box(false);CheckBox simultaneous=new CheckBox(this);simultaneous.setText("尽力同时输出到多个已选设备");simultaneous.setChecked(multi);add(view,simultaneous,4);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("音频输出设备").setMultiChoiceItems(labels,checked,(d,w,is)->{if(w==0&&is)for(int i=1;i<checked.length;i++)((AlertDialog)d).getListView().setItemChecked(i,false);if(w>0&&is)((AlertDialog)d).getListView().setItemChecked(0,false);}).setView(view).setNegativeButton("取消",null).setPositiveButton("保存",(d,w)->{android.widget.ListView list=((AlertDialog)d).getListView();StringBuilder ids=new StringBuilder();for(int i=1;i<sinks.size()+1;i++)if(list.isItemChecked(i)){if(ids.length()>0)ids.append(',');ids.append(sinks.get(i-1).getId());}AudioDeck.setOutput(this,ids.toString());AudioDeck.setMultiOutput(this,simultaneous.isChecked());say(ids.length()==0?"已设为手机本机扬声器":simultaneous.isChecked()?"已保存多设备输出偏好":"已保存输出设备");}).create();dialog.show();}
    boolean hasLocationPermission(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    void setGps(boolean enabled){if(!enabled){prefs.edit().putBoolean("gpsEnabled",false).apply();gpsEnabled.setChecked(false);if(Monitor.active!=null)Monitor.active.setGps(false);return;}if(!hasLocationPermission()){gpsEnabled.setChecked(false);requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},9);return;}prefs.edit().putBoolean("gpsEnabled",true).apply();gpsEnabled.setChecked(true);if(Monitor.active!=null)Monitor.active.setGps(true);}
    void preview(){
        String line=Protocol.EXAMPLE.line(prefs.getInt(groupPrefix()+"mask",prefs.getInt("mask",2047)),true);
        example.setText(line.isEmpty()?"当前所有参数已独立关闭":line);
        if(trial!=null){if(!floating.isChecked()||Monitor.active!=null)hideTrial.run();else trial.render(Protocol.EXAMPLE,"示例",true,true);}
        if(Monitor.active!=null)Monitor.active.refresh();
    }
    @Override public void onDestroy(){h.removeCallbacks(hideTrial);hideTrial.run();super.onDestroy();}
    void select(int k){mode=k;prefs.edit().putInt("mode",k).apply();for(int i=0;i<3;i++)paint(modes[i],i==k);
        hint.setText(k==0?"适用 JK02，自动判断 24S / 32S 数据格式。":k==1?"适用 ANT 蓝牙版。若没有读数，可尝试旧版。":"仅适用旧版 ANT 低功耗蓝牙设备。");
        updateControls();
    }
    void updateControls(){
        boolean running=Monitor.active!=null;
        if(testFloat!=null)testFloat.setVisibility(running?View.GONE:View.VISIBLE);
        for(Button b:modes)b.setEnabled(!running);
        scan.setVisibility(running?View.GONE:View.VISIBLE);stop.setVisibility(running?View.VISIBLE:View.GONE);
        DeviceStore.Device recent=history.last();
        lastDevice.setVisibility(!running&&recent!=null?View.VISIBLE:View.GONE);
        lastDevice.setText("连接上次设备 · "+(recent==null?"":recent.title()));
    }
    final Runnable pulse=new Runnable(){public void run(){
        Monitor m=Monitor.active;Protocol.Data d=m==null?null:m.current();String s=m==null?Monitor.lastMessage:m.detail();
        if(!s.contentEquals(status.getText()))status.setText(s);status.setTextColor(d==null?0xffffdcaa:MINT);
        for(int i=0;i<6;i++){String value=d==null?"—":d.value(i);if(!value.contentEquals(values[i].getText()))values[i].setText(value);}
        if((stop.getVisibility()==View.VISIBLE)!=(m!=null))updateControls();h.postDelayed(this,500);
        if(!historyStamp.equals(prefs.getString("deviceHistory",""))){refreshHistory();updateControls();}
    }};
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putBoolean("seeking",seekingOverlay);out.putBoolean("last",pendingLast);out.putInt("imageTarget",appearance.imageTarget);}
    @Override public void onResume(){super.onResume();boolean ok=Settings.canDrawOverlays(this);
        if(seekingOverlay||!ok)prefs.edit().putBoolean("float",ok&&seekingOverlay).apply();seekingOverlay=false;
        floating.setChecked(ok&&prefs.getBoolean("float",false));preview();updateControls();h.removeCallbacks(pulse);pulse.run();
        if(!autoChecked){autoChecked=true;if(prefs.getBoolean("autoConnect",false)&&Monitor.active==null&&history.last()!=null)h.post(()->prepare(true));}
    }
    @Override public void onPause(){h.removeCallbacks(pulse);super.onPause();}
    @Override public void onStop(){endScan(true);super.onStop();}
    boolean has(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
    boolean allowed(){return Build.VERSION.SDK_INT>=31?has(Manifest.permission.BLUETOOTH_SCAN)&&has(Manifest.permission.BLUETOOTH_CONNECT):has(Manifest.permission.ACCESS_FINE_LOCATION);}
    void prepare(boolean last){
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
        if(request==8&&grant.length>0){if(allowed())search(pendingLast);else say(Build.VERSION.SDK_INT>=31?"请在应用权限中允许附近设备":"此安卓版本扫描蓝牙需要定位权限");}
        if(request==9){boolean ok=hasLocationPermission();if(ok){prefs.edit().putBoolean("gpsEnabled",true).apply();gpsEnabled.setChecked(true);if(Monitor.active!=null)Monitor.active.setGps(true);}else{prefs.edit().putBoolean("gpsEnabled",false).apply();gpsEnabled.setChecked(false);say("已保持电池监测，GPS行程功能关闭");}}}
    void search(boolean last){
        BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();
        if(a==null||!a.isEnabled()){say("请先开启手机蓝牙");return;}
        if(last){DeviceStore.Device d=selectedDevice;selectedDevice=null;if(d==null){say("暂无成功连接的设备");return;}select(d.mode);start(d.mac,d.name);return;}
        if(Build.VERSION.SDK_INT<31&&Settings.Secure.getInt(getContentResolver(),Settings.Secure.LOCATION_MODE,0)==0){say("此安卓版本扫描蓝牙需要开启定位开关");return;}
        scanner=a.getBluetoothLeScanner();if(scanner==null){say("蓝牙扫描暂不可用");return;}
        addresses.clear();names.clear();devices=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1);
        picker=new AlertDialog.Builder(this).setTitle("搜索中 · 只选自己的保护板").setAdapter(devices,(d,i)->{
            endScan(false);String mac=addresses.get(i),label=names.get(i);
            new AlertDialog.Builder(this).setTitle("连接"+Protocol.brands[mode]+"？").setMessage(label+"\n"+mac+"\n\n请核对名称和地址。确认后开始只读监测，切换到其他应用仍会继续。")
                .setNegativeButton("取消",null).setPositiveButton("开始监测",(dialog,w)->start(mac,label)).show();
        }).setNegativeButton("关闭",null).create();
        picker.setOnDismissListener(d->{endScan(false);picker=null;});picker.show();
        callback=new ScanCallback(){
            @Override public void onScanResult(int t,ScanResult result){
                if(this!=callback||picker==null)return;
                BluetoothDevice dev=result.getDevice();String mac=dev.getAddress();if(addresses.contains(mac))return;
                ScanRecord rec=result.getScanRecord();String n=rec==null?null:rec.getDeviceName();
                if(n==null)try{n=dev.getName();}catch(SecurityException ignored){}
                if(n==null||n.trim().isEmpty())n="未命名设备";
                n=n.replaceAll("[\\p{Cntrl}\\p{Cf}]","");if(n.length()>28)n=n.substring(0,28);
                boolean match=rec!=null&&rec.getServiceUuids()!=null&&rec.getServiceUuids().contains(new ParcelUuid(Monitor.SERVICE));
                addresses.add(mac);names.add(n);devices.add(n+(match?"   ·   FFE0":"")+"\n"+mac+"    "+result.getRssi()+" dBm");
            }
            @Override public void onScanFailed(int code){if(this==callback){endScan(false);say("扫描失败 ("+code+")，请稍后重试");}}
        };
        try{scanner.startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),callback);h.postDelayed(stopSearch,12000);}
        catch(RuntimeException e){endScan(true);say("无法扫描，请检查蓝牙和权限");}
    }
    void endScan(boolean close){h.removeCallbacks(stopSearch);if(scanner!=null&&callback!=null)try{scanner.stopScan(callback);}catch(RuntimeException ignored){}
        scanner=null;callback=null;if(picker!=null){picker.setTitle(addresses.isEmpty()?"未发现设备，请唤醒保护板":"选择自己的保护板");if(close)picker.dismiss();}}
    void start(String mac,String name){
        hideTrial.run();
        try{startForegroundService(new Intent(this,Monitor.class).putExtra("mode",mode).putExtra("address",mac).putExtra("name",name));}
        catch(RuntimeException ex){say("服务启动失败，请检查附近设备权限");}updateControls();
    }

    void refreshHistory(){
        if(historyList==null)return;historyList.removeAllViews();historyStamp=prefs.getString("deviceHistory","");
        List<DeviceStore.Device> saved=history.all();
        if(saved.isEmpty())add(historyList,txt("连接成功后，设备会自动记住。",13,MUTED,false),8);
        for(DeviceStore.Device d:saved){
            LinearLayout row=box(false);row.setPadding(0,dp(8),0,dp(8));
            add(row,txt(d.title(),16,INK,true),0);
            add(row,txt(Protocol.brands[d.mode]+" · "+d.mac+(d.lastConnected==0?"\n旧版记录 · 尚未验证连接":"\n最近连接："+new java.text.SimpleDateFormat("MM-dd HH:mm",Locale.getDefault()).format(new java.util.Date(d.lastConnected))),12,MUTED,false),4);
            if(!d.note.isEmpty()&&!d.name.equals(d.title()))add(row,txt("蓝牙名："+d.name,12,MUTED,false),3);
            LinearLayout actions=box(true);
            split(actions,btn("连接",false,v->{
                if(Monitor.active!=null){say("请先停止当前监测再切换设备");return;}
                selectedDevice=d;prepare(true);
            }),0);
            split(actions,btn("备注",false,v->editNote(d)),6);
            split(actions,btn("删除",false,v->new AlertDialog.Builder(this).setTitle("删除设备记忆？").setMessage(d.title()+"\n仅删除本软件的记录；若正在监测此设备，会同时停止。")
                .setNegativeButton("取消",null).setPositiveButton("删除",(dialog,which)->{
                    if(Monitor.active!=null&&Monitor.active.matches(d))stopService(new Intent(this,Monitor.class));
                    history.remove(d);autoConnect.setChecked(prefs.getBoolean("autoConnect",false));refreshHistory();updateControls();
                }).show()),6);add(row,actions,8);add(historyList,row,6);
        }
    }
    void editNote(DeviceStore.Device d){
        EditText input=new EditText(this);input.setSingleLine();input.setHint("例如：通勤车 · 72V 40Ah");input.setText(d.note);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
        LinearLayout content=box(false);int p=dp(18);content.setPadding(p,p,p,p);add(content,input,0);
        new AlertDialog.Builder(this).setTitle("给设备添加备注").setView(content).setNegativeButton("取消",null).setPositiveButton("保存",(dialog,which)->{
            history.note(d,input.getText().toString());refreshHistory();updateControls();if(Monitor.active!=null)Monitor.active.refresh();
        }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if(appearance.result(request,result,intent))return;
        if(AudioDeck.accept(this,request,result,intent)){refreshAudio();return;}
        Identity.onResult(this,request,result,intent,()->{nameTitle.setText(Identity.name(this));if(Monitor.active!=null)Monitor.active.refresh();});
    }
}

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
    SharedPreferences p;
    TripSource gps;
    Stage stage;
    int style;
    boolean edit,wide,visible;
    static Dashboard foreground;
    final Handler ui=new Handler(Looper.getMainLooper());
    final int mint=0xff76efd0,blue=0xff8ecaff;
    String[] styles;
    String[] pets;
    String base(){return DashFields.base(wide,style);}
    String key(int i){return base()+i+".";}
    String label(int i){
        if(i<11)return Protocol.labels[i];
        return new String[]{t("日期与时间","Date & time"),t("天气","Weather"),t("室外温度","Outdoor"),t("相对湿度","Humidity"),t("虚拟形象","Companion")}[i-11];
    }
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    void say(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void put(String k,int v){p.edit().putInt(k,v).apply();stage.invalidate();}
    boolean shown(int i){return DashFields.shown(p,base(),style,i);}
    void show(int i,boolean on){p.edit().putBoolean(i==PET?key(i)+"enabled6":key(i)+"on",on).apply();stage.invalidate();}
    Button button(String text,View.OnClickListener listener){
        Button b=new Button(this);b.setText(text);b.setTextSize(13);b.setTextColor(mint);b.setAllCaps(false);
        b.setPadding(0,0,0,0);b.setBackgroundColor(0xff10212d);b.setOnClickListener(listener);Motion.press(b);return b;
    }
    void bar(LinearLayout l,Button b){l.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));}
    boolean editor;
    int previewMode=LIVE;
    Button previewButton;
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
        prefs.edit().putInt(SHARED_THEME,id).apply();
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
        Window win=getWindow();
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
    static String[] themeNames(){return Lang.en?new String[]{"Orbit","Sprint","Glacier","Pulse","Sonar","Track","Dusk","Night","Dora · Blue Skies"}:
            new String[]{"极光环轨","赤焰竞速","冰川日光","紫电脉冲","深海双翼","赛道横尺","落日弧光","静夜数字","哆啦 · 晴空之旅"};}
    void readStyle(){
        wide=getResources().getConfiguration().orientation==2;
        style=DashFields.style(p,wide);theme=sharedTheme(p);
        if(lockPanel&&theme==SkyLayout.ID)theme=0;
    }
    public void onConfigurationChanged(android.content.res.Configuration config){
        super.onConfigurationChanged(config);if(p==null)return;
        readStyle();immersive();
        if(stage!=null){
            stage.selected=-1;stage.dragKey=null;stage.petPointer=-1;
            stage.requestLayout();stage.requestApplyInsets();stage.invalidate();
        }
    }
    public void onCreate(Bundle state){
        super.onCreate(state);if(state!=null)permissionMode=state.getInt("permissionMode",-1);Lang.init(getSharedPreferences("ui",0));editor=this instanceof PanelEditor;edit=editor;
        pets=Lang.en?new String[]{"Doraemon","Pikachu","Panda","Bunny"}:new String[]{"哆啦 A 梦","皮卡丘","熊猫","月兔"};
        styles=Lang.en?new String[]{"Daily","Battery","Ride","Minimal","All","Weather"}:new String[]{"日常通勤","电池监测","骑行记录","极简信息","全部参数","户外天气"};
        themes=themeNames();
        setTheme(android.R.style.Theme_Material_NoActionBar);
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
            tools(buttons,t("返回","Back"),v->finish());
            tools(buttons,t("主题","Theme"),v->chooseTheme());
            tools(buttons,t("速度表","Speed dial"),v->speedSettings());
            tools(buttons,t("卡片背景","Cards"),v->cardSettings(-1));
            tools(buttons,t("组合","Sets"),v->layouts());
            tools(buttons,t("组件","Fields"),v->fields());
            direction=tools(buttons,axisNames()[previewAxis]+" ▾",v->chooseDirection());
            tools(buttons,t("天气","Weather"),v->city());
            tools(buttons,t("设置","Options"),v->menu());
            tools(buttons,t("全屏实况","Go live"),v->Modes.enter(this,Dashboard.class));
            previewNames=Lang.en?new String[]{"Live data","Sample • All","Sample • GPS only","Sample • BMS only","Sample • No ride data"}:
                new String[]{"实时数据","示例 · 全部读数","示例 · 仅 GPS","示例 · 仅保护板","示例 · 无骑行读数"};
            previewMode=FULL;
            previewButton=button(previewLabel(),v->choosePreview());
            previewButton.setSingleLine();previewButton.setTextSize(12);
            shell.addView(previewButton,-1,dp(38));
            shell.addView(stage,new LinearLayout.LayoutParams(-1,0,1));setContentView(shell);
        }else{
            setContentView(stage);
            if(lockPanel)stage.setOnClickListener(v->finish());
            else stage.setOnLongClickListener(v->{chooseDisplay();return true;});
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
        if(!lockPanel){load(false);load(true);Motion.enter(stage,0);}
    }
    Button tools(LinearLayout l,String name,View.OnClickListener callback){
        Button b=button(name,callback);b.setPadding(dp(12),0,dp(12),0);b.setMinWidth(dp(54));b.setMinimumWidth(dp(54));
        l.addView(b,-2,dp(46));return b;
    }
    String previewLabel(){
        return previewNames[previewMode]+t("  ▾   拖动排版 · 轻触改样式","  ▾   Drag to move · Tap to style");
    }
    void choosePreview(){
        new AlertDialog.Builder(this).setTitle(t("预览数据来源","Preview data source"))
            .setSingleChoiceItems(previewNames,previewMode,(dialog,id)->{
                previewMode=id;previewButton.setText(previewLabel());
                if(id==LIVE&&visible)gps.sync();else gps.stop();
                stage.selected=-1;stage.invalidate();Motion.swap(stage);dialog.dismiss();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    void chooseTheme(){
        new AlertDialog.Builder(this).setTitle(themeTitle()).setSingleChoiceItems(themes,theme,(d,i)->{
            saveTheme(p,i);theme=i;stage.invalidate();Motion.swap(stage);d.dismiss();
        }).show();
    }
    final Runnable tick=new Runnable(){public void run(){
        if(!permitted()){stage.setVisibility(View.INVISIBLE);finish();return;}
        if(!editor||previewMode==LIVE)gps.sync();
        stage.invalidate();
        if(!lockPanel)Weather.fetch(Dashboard.this,false);
        ui.postDelayed(this,1000);
    }};
    protected void onResume(){super.onResume();if(isFinishing())return;readStyle();immersive();visible=true;foreground=this;tick.run();if(permissionMode>=0)stage.post(this::afterPermission);}
    protected void onPause(){if(foreground==this)foreground=null;visible=false;ui.removeCallbacks(tick);gps.stop();super.onPause();}
    void layouts(){
        new AlertDialog.Builder(this).setTitle(t("信息组合 · 独立保存","Field sets · saved separately"))
        .setSingleChoiceItems(styles,style,(d,i)->{style=i;put(wide?"land":"portrait",i);Motion.swap(stage);d.dismiss();})
        .setNeutralButton(t("重置当前组合","Reset set"),(d,w)->{
            SharedPreferences.Editor e=p.edit();for(String k:p.getAll().keySet())if(k.startsWith(base()))e.remove(k);
            e.apply();stage.invalidate();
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
        String[] entries={t("选择背景图片","Background image"),t("背景不透明度","Background opacity"),theme==SkyLayout.ID?t("恢复内置插画","Restore illustration"):t("移除背景","Remove background"),t("虚拟形象","Companion"),t("天气城市 · Open-Meteo","Weather city · Open-Meteo"),t("组件样式","Field styles"),t("天气来源 · Open-Meteo","Weather · Open-Meteo")};
        new AlertDialog.Builder(this).setItems(entries,(d,j)->{
            if(j==6){
                try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://open-meteo.com/")));}catch(Exception ignored){}return;
            }
            if(j==0)pick(false);
            if(j==1){LinearLayout b=new LinearLayout(this);slider(b,t("背景","Image"),theme==SkyLayout.ID?"skyOpacity":"opacity",0,100,theme==SkyLayout.ID?100:65);
                new AlertDialog.Builder(this).setView(b).setPositiveButton(android.R.string.ok,null).show();}
            if(j==2){
                mediaGeneration[0]++;
                if(theme==SkyLayout.ID)p.edit().putBoolean("skyCustom",false).putInt("skyOpacity",100).apply();
                else{file(false).delete();stage.bg=null;}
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
        SeekBar seek=new SeekBar(this);seek.setMax(hi-lo);seek.setProgress(p.getInt(k,def)-lo);
        title.setText(name+"   "+(lo+seek.getProgress())+"%");panel.addView(seek,-1,dp(46));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int n,boolean user){if(user){put(k,n+lo);title.setText(name+"   "+(n+lo)+"%");}}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
    }
    void speedSettings(){
        String[] names={t("跟随仪表主题","Theme default"),t("经典指针","Classic needle"),t("分段竞速","Segmented"),t("横向游标","Linear")};
        int[] ranges={60,120,180};
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        int pad=dp(14);body.setPadding(pad,0,pad,0);
        View sample=new View(this){
            final Stage.Instrument face=stage.new Instrument();
            protected void onDraw(Canvas c){
                int w=getWidth(),h=getHeight(),which=p.getInt("speedDial",0);
                int ink=p.getInt(key(8)+"ink",Cluster.accent[theme]);
                face.c=c;
                if(which>0)SpeedDial.draw(face,which,p.getInt("dialRange",120),label(8),"36.8","km/h",w,h,ink,dialText());
                else if(theme==SkyLayout.ID)stage.sky.draw(c,0,8,label(8),"36.8","km/h",w,h,ink);
                else face.draw(theme,0,8,label(8),"36.8","km/h",w,h,ink);
            }
        };
        sample.setBackgroundColor(Frost.option(p,8,"color",Cluster.base[theme]));
        body.addView(sample,-1,dp(168));
        TextView tip=new TextView(this);tip.setText(t("示例速度 36.8 km/h · 仅更换表内读数和刻度","Sample 36.8 km/h · Changes dial content only"));body.addView(tip);
        TextView rangeLabel=new TextView(this);
        Runnable display=()->rangeLabel.setText(names[p.getInt("speedDial",0)]+t(" · 量程 0–"," · Range 0–")+p.getInt("dialRange",120)+" km/h");
        display.run();
        for(int j=0;j<4;j+=2){
            LinearLayout row=new LinearLayout(this);body.addView(row);
            for(int k=j;k<j+2;k++){
                int choice=k;
                bar(row,button(names[k],v->{put("speedDial",choice);display.run();sample.invalidate();Motion.swap(sample);}));
            }
        }
        body.addView(rangeLabel);
        LinearLayout scale=new LinearLayout(this);body.addView(scale);
        for(int limit:ranges)bar(scale,button(Integer.toString(limit),v->{put("dialRange",limit);sample.invalidate();display.run();}));
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        new AlertDialog.Builder(this).setTitle(t("速度表","Speed dial")).setView(scroll).setPositiveButton(t("完成","Done"),null).show();
    }
    int dialText(){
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
                layer.panel(c,r,layer.height*.11f,p,id);c.restore();
                paint.setTextAlign(Paint.Align.CENTER);
                FloatSkin.type(c,paint,id<0?t("背景预览","Preview"):label(id),w*.5f,h*.5f,w*.62f,h*.26f,theme==2?0xff102641:Color.WHITE,FloatSkin.bold);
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
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        new AlertDialog.Builder(this).setTitle(id<0?t("默认卡片背景","Default card surface"):label(id))
            .setView(scroll).setPositiveButton(t("完成","Done"),null)
            .setNeutralButton(id<0?t("恢复主题","Theme defaults"):t("跟随默认","Use defaults"),(dialog,n)->{
                p.edit().remove(prefix+"opacity").remove(prefix+"glass").remove(prefix+"blur").remove(prefix+"color").apply();stage.invalidate();
            }).show();
    }
    void custom(int id){
        String k=key(id);LinearLayout box=new LinearLayout(this);
        String sizeKey=stage.scaleKey(id);
        slider(box,t("大小","Size"),sizeKey,40,220,100);
        slider(box,id==PET?t("不透明度","Opacity"):t("组件整体不透明度","Entire field opacity"),k+"alpha",5,100,100);
        if(id==PET){
            TextView tip=new TextView(this);tip.setText(t("实况和编辑页都能拖动形象，拉右下角 ┘ 调整大小。支持透明 PNG、WebP 和 GIF，GIF 最长边 1024 像素。","Drag to move or pull the lower-right corner to resize in live and edit modes. PNG, WebP and GIF supported. GIF up to 1024 px."));box.addView(tip);
            box.addView(button(t("选择内置形象","Choose character"),v->new AlertDialog.Builder(this)
                .setItems(Arrays.copyOf(pets,4),(d,i)->{put("pet",i);show(id,true);}).show()));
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
            .setNegativeButton(t("复位","Reset"),(d,w)->{for(String field:new String[]{"x","y","alpha","ink"})p.edit().remove(k+field).apply();p.edit().remove(sizeKey).remove(stage.position(id)+"x").remove(stage.position(id)+"y").apply();stage.invalidate();})
            .setPositiveButton(android.R.string.ok,null).show();
    }
    // Access only on the UI thread. Older loads or imports may finish after a new selection.
    private final int[] mediaGeneration=new int[2];
    File file(boolean pet){return new File(getFilesDir(),pet?"dash-pet":"dash-bg");}
    void pick(boolean pet){
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),pet?501:502);}
        catch(Exception e){say(t("没有文件选择器","No picker available"));}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==507){
            int mode=permissionMode;permissionMode=-1;
            if(mode>=0&&android.provider.Settings.canDrawOverlays(this)){
                permissionMode=mode;stage.post(this::afterPermission);
            }
            else say(t("仍在使用仪表，尚未允许悬浮窗","Overlay permission missing. Dashboard kept open."));
            return;
        }
        if(lockPanel||!editor||(code!=501&&code!=502)||result!=RESULT_OK||data==null||data.getData()==null)return;
        boolean pet=code==501;int index=pet?1:0,request=++mediaGeneration[index];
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
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing()||request!=mediaGeneration[index]){ready.delete();return;}
                    if(!ready.renameTo(file(pet))){ready.delete();importError();return;}
                    if(pet){stage.avatar=img;put("pet",4);show(PET,true);}
                    else {stage.bg=img.bitmap;p.edit().putBoolean("skyCustom",theme==SkyLayout.ID).apply();}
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
    Image decode(File f,boolean pet)throws IOException{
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
    void load(boolean pet){
        if(lockPanel||!file(pet).exists())return;
        int index=pet?1:0,request=++mediaGeneration[index];
        new Thread(()->{try{
            Image img=decode(file(pet),pet);
            runOnUiThread(()->{if(isDestroyed()||isFinishing()||request!=mediaGeneration[index])return;if(pet)stage.avatar=img;else stage.bg=img.bitmap;stage.invalidate();});
        }catch(Exception|OutOfMemoryError ignored){}}).start();
    }
    void city(){Weather.show(this);}
    public void onRequestPermissionsResult(int code,String[] p,int[] results){
        super.onRequestPermissionsResult(code,p,results);if(code==Weather.REQUEST)Weather.permission(this);
    }
    @Override public void onSaveInstanceState(Bundle bundle){
        bundle.putInt("permissionMode",permissionMode);
        if(editor)bundle.putInt(PREVIEW_AXIS,previewAxis);
        super.onSaveInstanceState(bundle);
    }
    int permissionMode=-1,startingMode=-1;
    void chooseDisplay(){
        if(lockPanel||editor||startingMode>=0)return;
        String[] choices=new String[4];
        for(int i=0;i<3;i++)choices[i]=t("悬浮窗  ·  ","Overlay  ·  ")+OverlayPreview.name(i);
        choices[3]=t("返回应用","Back to app");
        new AlertDialog.Builder(this).setTitle(t("切换显示方式","Switch display"))
            .setItems(choices,(d,i)->{if(i==3)Modes.back(this,false);else switchToOverlay(i);})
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
        OverlayPreview.choose(pref,"group."+pref.getInt("activeGroup",0)+".",startingMode);
        pref.edit().putBoolean("float",true).apply();startingMode=-1;
        Modes.requestFloat=false;
        moveTaskToBack(true);finish();
    }
    final class Stage extends View {
        final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        final RectF[] boxes=new RectF[16];
        final Typeface heavy=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        final Typeface normal=Typeface.create("sans-serif",Typeface.NORMAL);
        Bitmap bg;Image avatar;
        float w,h,top;
        int selected=-1;
        float downX,downY,startX,startY;
        boolean moved;
        Stage(){super(Dashboard.this);}
        final Frost frost=new Frost();
        final SkyFace sky=new SkyFace();
        float left;
        final Instrument face=new Instrument();
        final class Instrument extends Cluster.Face {
            Canvas c;
            void type(String s,float x,float y,float size,float max,int color,int weight){
                brush.setStyle(Paint.Style.FILL);brush.setColor(color);
                brush.setTypeface(weight==2?Typeface.create("sans-serif-condensed",Typeface.BOLD_ITALIC):weight==1?heavy:normal);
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
        int activeMask,chosenMask;
        long resizedAt;
        String scaleKey(int id){return DashLayout.sizeKey(key(id),id,theme,activeMask,chosenMask);}
        boolean temporaryClock;
        String dragKey;
        String position(int i){return positionKey(key(i),i,theme,activeMask);}
        RectF bounds(int id,float cx,float cy,float rw,float rh){
            float scale=p.getInt(scaleKey(id),100)*.01f;
            float a=Math.min(w,rw*scale),b=Math.min(h,rh*scale);
            float x=clamp(p.getFloat(position(id)+"x",cx/w)*w,a/2,w-a/2);
            float y=clamp(p.getFloat(position(id)+"y",cy/h)*h,b/2,h-b/2);
            return new RectF(x-a/2,y-b/2,x+a/2,y+b/2);
        }
        final String[] sample={"52.76","-8.63","79","12","31.60","-455","56.4","1.78","36.8","18.42","42"};
        protected void onDraw(Canvas c){
            if(lockPanel&&!permitted())return;
            int ww=getWidth()-getPaddingLeft()-getPaddingRight(),hh=getHeight()-getPaddingTop()-getPaddingBottom();
            if(ww<20||hh<20)return;
            if(editor){
                android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();
                Dashboard.this.getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
                float ratio=(float)metrics.widthPixels/Math.max(1,metrics.heightPixels);
                if(ww>hh*ratio)ww=Math.round(hh*ratio);else hh=Math.round(ww/ratio);
            }
            w=ww;h=hh;left=getPaddingLeft()+(getWidth()-getPaddingLeft()-getPaddingRight()-w)/2;
            top=getPaddingTop()+(getHeight()-getPaddingTop()-getPaddingBottom()-h)/2;
            c.save();c.translate(left,top);c.clipRect(0,0,w,h);
            boolean dora=theme==SkyLayout.ID;
            Bitmap art=dora&&(bg==null||!p.getBoolean("skyCustom",false))?sky.picture(Dashboard.this):bg;
            Arrays.fill(boxes,null);
            long now=System.currentTimeMillis();
            String[] live=editor&&previewMode!=LIVE?null:gps.fields(Monitor.active==null?null:Monitor.active.current());
            String[] fields=DashLayout.readings(editor,previewMode,live,sample),data=new String[15];
            boolean keep=!lockPanel&&(!editor||previewMode==LIVE)&&getSharedPreferences("ui",0).getBoolean(DisplayPolicy.KEEP,false);
            int selectedMask=0,extras=0;
            for(int i=0;i<15;i++){
                if(!shown(i))continue;
                selectedMask|=1<<i;
                String v=i<11?fields[i]:i==DATE?android.text.format.DateFormat.format("HH:mm",now).toString():Weather.value(p,i);
                if(i<DATE)data[i]=DisplayPolicy.text(v);
                else if(Cluster.valid(v)){extras|=1<<i;data[i]=v;}
            }
            int mask=DashLayout.visible(selectedMask,fields,extras,keep,lockPanel,p.contains(key(DATE)+"on"));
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
            frost.skyOnly=dora&&(mask&DATA_FIELDS)==0;
            frost.begin(c,ww,hh,theme,art,dora?p.getInt("skyOpacity",100):p.getInt("opacity",65));face.c=c;
            if(selected>=0&&!position(selected).equals(dragKey))selected=-1;
            float edge=Math.min(w,h)*.019f,gap=edge*.55f;
            SharedPreferences uiPrefs=getSharedPreferences("ui",0);
            for(Cluster.Cell cell:Cluster.arrange(theme,w-2*edge,h-2*edge,mask)){
                int id=cell.id;
                float x=edge+(cell.x+cell.w/2)*(w-2*edge),y=edge+(cell.y+cell.h/2)*(h-2*edge);
                RectF r=boxes[id]=bounds(id,x,y,Math.max(1,cell.w*(w-2*edge)-2*gap),Math.max(1,cell.h*(h-2*edge)-2*gap));
                String title=label(id),unit="";
                if(id<11){
                    if(lockPanel)unit=Protocol.units[id];
                    else{title=Caption.name(uiPrefs,id);unit=Caption.unit(uiPrefs,id);}
                }
                if(id==DATE)title=new java.text.SimpleDateFormat("MM/dd EEE",Lang.en?Locale.US:Locale.CHINA).format(new Date());
                if(id==WEATHER)title=p.getString("place","");
                if(id==TEMP)unit="°C";
                if(id==HUM)unit="%";
                int ink=p.getInt(key(id)+"ink",Cluster.accent[theme]);
                int alpha=p.getInt(key(id)+"alpha",100)*255/100;
                c.save();
                if(reveal<1)c.scale(reveal,reveal,r.centerX(),r.centerY());
                c.clipRect(r);if(alpha!=255)c.saveLayerAlpha(r,alpha);
                float radius=Math.min(Math.min(r.width(),r.height())*.19f,Math.min(w,h)*(theme==1||theme==5?.014f:.048f));
                frost.panel(c,r,radius,p,id);
                c.translate(r.left,r.top);
                int dial=id==8?p.getInt("speedDial",0):0;
                if(dial>0)SpeedDial.draw(face,dial,p.getInt("dialRange",120),title,data[id],unit,r.width(),r.height(),ink,dialText());
                else if(dora)sky.draw(c,cell.rank,id,title,data[id],unit,r.width(),r.height(),ink);
                else face.draw(theme,cell.rank,id,title,data[id],unit,r.width(),r.height(),ink);
                if(alpha!=255)c.restore();c.restore();
            }
            if(shown(PET)&&(p.getInt("pet",0)!=4||avatar!=null)){
                float size=Math.min(w,h)*.15f;
                RectF r=boxes[PET]=petPointer>=0?petRect:bounds(PET,w*.91f,h*.87f,size,size);
                c.saveLayerAlpha(r,p.getInt(key(PET)+"alpha",100)*255/100);
                companion(c,r);c.restore();if(!lockPanel)drawCorner(c,r);
            }
            if(editor&&mask==0&&!shown(PET)){
                face.type(t("暂无读数 · 点上方切换预览或选择组件","No readings · Switch preview or choose fields"),w/2,h/2,dp(15),w*.88f,0xff9ac8de,1);
            }
            c.restore();
        }
        void companion(Canvas c,RectF r){
            int which=p.getInt("pet",0);
            if(which!=4){Stickers.draw(c,r,which);return;}
            if(avatar==null)return;
            Bitmap image=avatar.frameAt(SystemClock.uptimeMillis());
            float iw=image.getWidth(),ih=image.getHeight();
            float z=Math.min(r.width()/iw,r.height()/ih);
            c.save();c.translate(r.centerX()-iw*z/2,r.centerY()-ih*z/2);c.scale(z,z);
            c.drawBitmap(image,0,0,null);
            if(visible&&avatar.animated())postInvalidateDelayed(66);
            c.restore();
        }
        final RectF petRect=new RectF(),origin=new RectF();
        final Paint corner=new Paint(Paint.ANTI_ALIAS_FLAG);
        int petPointer=-1,petScale;
        boolean resizing,petMoved;
        float petX,petY;
        String petKey;
        void drawCorner(Canvas c,RectF r){
            float len=Math.min(dp(12),r.width()*.27f);
            float x=r.right-dp(2),y=r.bottom-dp(2);
            corner.setStrokeCap(Paint.Cap.ROUND);
            for(int pass=0;pass<2;pass++){
                corner.setColor(pass==0?0x55000000:petPointer>=0?mint:0x99ffffff);
                corner.setStrokeWidth(getResources().getDisplayMetrics().density*(pass==0?3:1.5f));
                c.drawLine(x-len,y,x,y,corner);c.drawLine(x,y-len,x,y,corner);
            }
        }
        boolean petTouch(MotionEvent event){
            if(lockPanel)return false;
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                petPointer=-1;
                RectF r=boxes[PET];if(r==null)return false;
                petX=event.getX()-left;petY=event.getY()-top;
                float hit=Math.min(dp(22),r.width()*.42f);
                resizing=petX>=r.right-hit&&petY>=r.bottom-hit&&petX<=r.right+dp(15)&&petY<=r.bottom+dp(15);
                if(!resizing&&!r.contains(petX,petY))return false;
                selected=-1;petKey=position(PET);petPointer=event.getPointerId(0);
                petScale=p.getInt(scaleKey(PET),100);petMoved=false;
                origin.set(r);petRect.set(r);invalidate();return true;
            }
            if(petPointer<0)return false;
            int i=event.findPointerIndex(petPointer);
            if(i<0||action==MotionEvent.ACTION_CANCEL||!petKey.equals(position(PET))){
                petPointer=-1;invalidate();return true;
            }
            float dx=event.getX(i)-left-petX,dy=event.getY(i)-top-petY;
            if(Math.hypot(dx,dy)>ViewConfiguration.get(getContext()).getScaledTouchSlop())petMoved=true;
            if(petMoved){
                float size=origin.width(),x=origin.left,y=origin.top;
                if(resizing){
                    float base=Math.min(w,h)*.15f;
                    petScale=Math.round(clamp(100*(size+(dx+dy)*.5f)/base,40,220));
                    size=base*petScale/100;
                }else{x+=dx;y+=dy;}
                x=clamp(x,0,w-size);y=clamp(y,0,h-size);
                petRect.set(x,y,x+size,y+size);
            }
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP&&event.getActionIndex()==i){
                petPointer=-1;
                if(petMoved){
                    SharedPreferences.Editor e=p.edit().putFloat(petKey+"x",petRect.centerX()/w).putFloat(petKey+"y",petRect.centerY()/h);
                    if(resizing)e.putInt(scaleKey(PET),petScale);
                    e.apply();
                }else if(editor&&!resizing)custom(PET);
            }
            invalidate();return true;
        }
        public boolean onTouchEvent(MotionEvent ev){
            if(petTouch(ev))return true;
            if(!editor)return super.onTouchEvent(ev);
            float x=ev.getX()-left,y=ev.getY()-top;
            if(ev.getActionMasked()==MotionEvent.ACTION_DOWN){
                selected=-1;
                for(int i=15;i>=0;i--)if(boxes[i]!=null&&boxes[i].contains(x,y)){
                    selected=i;dragKey=position(i);downX=x;downY=y;startX=boxes[i].centerX();startY=boxes[i].centerY();moved=false;break;
                }return true;
            }
            if(selected<0)return true;
            if(ev.getActionMasked()==MotionEvent.ACTION_MOVE&&(edit||selected==PET)){
                if(Math.hypot(x-downX,y-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())moved=true;
                if(moved){
                    if(!position(selected).equals(dragKey)){selected=-1;return true;}
                    String k=dragKey;
                    p.edit().putFloat(k+"x",clamp((startX+x-downX)/w,0,1)).putFloat(k+"y",clamp((startY+y-downY)/h,0,1)).apply();
                    invalidate();
                }
            }
            if(ev.getActionMasked()==MotionEvent.ACTION_UP){
                if(!moved){custom(selected);}selected=-1;
            }
            if(ev.getActionMasked()==MotionEvent.ACTION_CANCEL)selected=-1;
            return true;
        }
    }
}

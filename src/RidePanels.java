package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

/** The instrument view always occupies the full window. Only this layer owns edge settings. */
final class RidePanels extends FrameLayout {
    private static final int[] DEFAULT_POS={280,685,615,355};
    private static final int PHOTO_PICK=6440;
    private final String[] names={t("高德地图","Amap"),t("百度地图","Baidu Maps"),t("腾讯地图","Tencent Maps")};
    private final String[] labels={t("整屏侧滑仪表","Slide dashboard"),t("音乐播放器","Music player"),t("导航摘要","Directions"),t("本地音频","Local audio"),
        t("山水风景","Landscape"),t("每日名句","Daily quote"),t("我的一句话","My words"),t("风景与文字","Photo & text"),
        t("天气","Weather"),t("骑行速览","Ride"),t("电池速览","Battery"),t("秒表","Stopwatch"),t("大字时钟","Clock"),t("系统媒体控制","System media"),t("实时功率","Live power"),
        t("自定义图片","Custom photo"),t("指针时钟","Analog clock"),t("月历","Calendar"),t("手机电量","Phone battery"),
        t("本段净能耗","Ride efficiency"),t("电池探头温度","Battery temperature"),t("今日已归档","Completed today"),t("大字速度","GPS speed")};
    final View[] headers=new View[4],handles=new View[4];
    View returnGrip;
    private final Dashboard host;
    int accent,ink,panel,base;
    static int alpha(int color,int a){return (color&0xffffff)|(a<<24);}
    private final SharedPreferences prefs;
    private final View[] grips=new View[4];
    private final LinearLayout[] sheets=new LinearLayout[4],lists=new LinearLayout[4];
    private final TextView[] titles=new TextView[4],status=new TextView[4];
    private final boolean[] readingRoute=new boolean[4];
    private final ScrollView[] scrolls=new ScrollView[4];
    private final int[] type=new int[4],gripPos=new int[4],sheetPos=new int[4],generation=new int[4];
    private final long[] elapsed=new long[4],started=new long[4];
    private final Rect safe=new Rect();
    private final int[] liveW=new int[4],liveH=new int[4];
    private final ArrayList<Integer> stack=new ArrayList<>(4);
    private int front(){return stack.isEmpty()?-1:stack.get(stack.size()-1);}
    private void focusEdge(int i){
        stack.remove(Integer.valueOf(i));stack.add(i);
        for(int k=0;k<stack.size();k++)sheets[stack.get(k)].setElevation(dp(3+k));
    }
    private boolean landscape;
    private int dp(int n){return host.dp(n);}
    private String key(int i,String field){return i+"."+field;}
    private String axis(int i,String field){return (landscape?"wide.":"tall.")+key(i,field);}
    final DashEffects effects;
    final LiveStyle customize;
    final RideGo go;
    NowPlaying nowPlaying;
    final TextView[] menuDots=new TextView[4];
    final View[] corners=new View[4];
    private void palette(Dashboard a){
        boolean sky=a.theme==SkyLayout.ID,day=a.theme==2;
        accent=a.accent();ink=day?0xff102641:0xfff6f4ff;
        if(Cabin.mode(a.p)!=0){
            base=CabinArt.dark[Cabin.mode(a.p)];panel=CabinArt.mix(base,accent,.14f);ink=Color.WHITE;return;
        }
        int tint=sky?SkyFace.shades[SkyFace.scene(a.p)]:Cluster.glow[a.theme];
        if(a.p.getInt("photoTheme",-1)==a.theme)tint=a.p.getInt("photoCard",tint);
        panel=day?0xffe5eff7:tint;base=day?Color.WHITE:sky?0xff071422:Cluster.base[a.theme];
    }
    private GradientDrawable sheetBackground(){
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{alpha(panel,251),alpha(base,254)});
        bg.setCornerRadius(dp(host.theme==1||host.theme==5?9:19));bg.setStroke(dp(1),alpha(accent,90));
        return bg;
    }
    void restyle(){
        palette(host);
        int layer=indexOfChild(nowPlaying);
        removeView(nowPlaying);
        nowPlaying=new NowPlaying(host,this);
        addView(nowPlaying,layer,new LayoutParams(-1,-1));
        go.invalidate();customize.invalidate();
        for(int i=0;i<4;i++){
            sheets[i].setBackground(sheetBackground());
            titles[i].setTextColor(accent);menuDots[i].setTextColor(alpha(ink,120));
            grips[i].invalidate();corners[i].invalidate();populate(i);
        }
        requestLayout();
    }
    RidePanels(Dashboard a,View stage){
        super(a);host=a;
        palette(a);
        prefs=a.getSharedPreferences("ridePanels",0);addView(new RideFX(a.stage),-1,-1);addView(stage,-1,-1);
        addView(effects=new DashEffects(a,false),-1,-1);
        addView(nowPlaying=new NowPlaying(a,this),-1,-1);
        go=new RideGo(a);addView(go,dp(76),dp(76));
        customize=new LiveStyle(a,this);addView(customize,dp(48),dp(48));
        for(int i=0;i<4;i++){
            final int edge=i;
            int legacy=prefs.getInt(key(i,"type"),i==2?5:i);
            type[i]=prefs.getInt(key(i,"content73"),legacy==13?0:legacy==14?13:legacy);
            if(i==2){
                type[i]=RideGeometry.topContent(type[i],prefs.contains(key(i,"type"))||prefs.contains(key(i,"content73")),prefs.contains("top98"));
                prefs.edit().putBoolean("top98",true).putInt(key(i,"content73"),type[i]).apply();
            }
            LinearLayout sheet=sheets[i]=new LinearLayout(a);
            sheet.setOrientation(LinearLayout.VERTICAL);sheet.setVisibility(INVISIBLE);
            sheet.setBackground(sheetBackground());sheet.setClipToOutline(true);sheet.setElevation(dp(6));
            addView(sheet,new LayoutParams(1,1,Gravity.LEFT|Gravity.TOP));
            LinearLayout head=new LinearLayout(a);headers[i]=head;
            head.setPadding(dp(38),0,0,0);
            TextView title=titles[i]=label(labels[type[i]],15,accent);
            title.setTypeface(Typeface.create("sans-serif-medium",0));title.setMinHeight(dp(46));title.setGravity(Gravity.CENTER);
            title.setSingleLine();title.setHorizontallyScrolling(false);
            title.setAutoSizeTextTypeUniformWithConfiguration(9,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            head.addView(title,new LinearLayout.LayoutParams(0,-1,1));
            gesture(title,i,true);
            TextView settings=menuDots[i]=label("⋯",15,alpha(ink,120));
            settings.setContentDescription(t("面板设置","Panel settings"));
            settings.setOnClickListener(v->configure(edge));
            head.addView(settings,dp(38),dp(46));
            sheet.addView(head,-1,dp(46));
            ScrollView scroll=scrolls[i]=new ScrollView(a);
            LinearLayout list=lists[i]=new LinearLayout(a);
            list.setOrientation(LinearLayout.VERTICAL);list.setPadding(dp(10),0,dp(10),dp(10));
            scroll.addView(list,-1,-2);
            FrameLayout body=new FrameLayout(a);
            body.addView(scroll,-1,-1);
            FrameLayout handle=new FrameLayout(a);handles[i]=handle;
            View drag=new View(a);gesture(drag,i,true);
            LayoutParams dragArea=new LayoutParams(-1,-1);dragArea.rightMargin=dp(40);handle.addView(drag,dragArea);
            TextView dots=label("⋯",16,0xe6ffffff);
            dots.setShadowLayer(dp(3),0,1,Color.BLACK);
            dots.setContentDescription(t("面板设置","Panel settings"));
            dots.setOnClickListener(v->configure(edge));
            handle.addView(dots,new LayoutParams(dp(40),-1,Gravity.RIGHT));
            body.addView(handle,new LayoutParams(-1,dp(36),Gravity.TOP));
            installCorner(body,i);
            sheet.addView(body,new LinearLayout.LayoutParams(-1,0,1));
            View grip=grips[i]=new View(a){
                final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
                protected void onDraw(Canvas c){
                    float w=getWidth(),h=getHeight();
                    float x=w/2;
                    float y=h/2;
                    float dx=edge<2?dp(2):dp(18),dy=edge<2?dp(18):dp(2);
                    paint.setColor(0x42081925);
                    c.drawRoundRect(x-dx-1,y-dy-1,x+dx+1,y+dy+1,dp(3),dp(3),paint);
                    paint.setColor(alpha(accent,170));
                    c.drawRoundRect(x-dx,y-dy,x+dx,y+dy,dp(3),dp(3),paint);
                }
            };
            grip.setTranslationZ(dp(8));
            grip.setContentDescription(labels[type[i]]);
            addView(grip,new LayoutParams(dp(i<2?46:94),dp(i<2?94:46),Gravity.TOP|Gravity.LEFT));
            gesture(grip,i,false);
            post(()->{if(isAttachedToWindow()&&lists[edge].getChildCount()==0)populate(edge);});
            if(i<2&&android.os.Build.VERSION.SDK_INT>=29){
                grip.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0,0,dp(46),dp(94))));
            }
        }
        restore();
        setOnApplyWindowInsetsListener((v,in)->{
            if(android.os.Build.VERSION.SDK_INT>=28){
                DisplayCutout cut=in.getDisplayCutout();
                safe.setEmpty();
                if(cut!=null)safe.set(cut.getSafeInsetLeft(),cut.getSafeInsetTop(),cut.getSafeInsetRight(),cut.getSafeInsetBottom());
                requestLayout();
            }
            return in;
        });
    }
    void restore(){
        for(int i=0;i<4;i++){
            gripPos[i]=prefs.getInt(axis(i,"grip"),DEFAULT_POS[i]);
            sheetPos[i]=prefs.getInt(axis(i,"sheet"),DEFAULT_POS[i]);
        }
    }
    void populate(int edge){
        LinearLayout list=lists[edge];list.removeAllViews();scrolls[edge].scrollTo(0,0);
        boolean full=RideGeometry.immersive(type[edge]);
        headers[edge].setVisibility(full?GONE:VISIBLE);
        handles[edge].setVisibility(full?VISIBLE:GONE);
        int pad=full?0:dp(10);list.setPadding(pad,0,pad,pad);
        scrolls[edge].setFillViewport(full||type[edge]==1);
        status[edge]=null;
        String name=labels[type[edge]];
        titles[edge].setText(name);grips[edge].setContentDescription(name);
        switch(type[edge]){
        case 0:
            action(edge,t("导航实验室","Navigation lab"),()->NavLab.open(host));
            action(edge,t("地图仪表设置","Map overlay settings"),()->MapReadings.settings(host));
            for(int i=0;i<3;i++){
                final int map=i;
                action(edge,names[i],()->host.openMap(RouteNotice.PACKAGES[map]));
            }
            note(edge,t("选地图并允许悬浮窗。点侧条隐藏或恢复读数，右滑展开完整仪表，抓双线左滑回地图。","Allow overlays. Swipe right from the left tab for the dashboard. Swipe left from the double bar to return."));
            break;
        case 1:
            list.addView(new MusicPanel(this,host),new LinearLayout.LayoutParams(-1,-2,1));break;
        case 9:case 10:
            scrolls[edge].setFillViewport(true);
            list.addView(new GlanceView(host,this,type[edge]==9),new LinearLayout.LayoutParams(-1,dp(125),1));
            break;
        case 14:
            list.addView(new RideReport.Power(host),-1,dp(132));
            action(edge,t("骑行与能耗","Ride energy"),()->RideReport.show(host));break;
        case 13:
            LinearLayout transport=new LinearLayout(host);
            list.addView(transport,-1,dp(64));
            int[] commands={KeyEvent.KEYCODE_MEDIA_PREVIOUS,KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,KeyEvent.KEYCODE_MEDIA_NEXT};
            String[] captions={t("上一首","Previous"),t("播放或暂停","Play or pause"),t("下一首","Next")};
            for(int k=0;k<3;k++){
                int cmd=commands[k];
                TextView v=label(new String[]{"Ⅰ◀","▶ Ⅱ","▶Ⅰ"}[k],k==1?18:14,k==1?(FloatSkin.light(accent)?0xff0b2030:Color.WHITE):ink);
                v.setContentDescription(captions[k]);v.setBackground(surface(k==1?accent:alpha(accent,18),24));
                v.setOnClickListener(x->media(cmd));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(46),1);
                lp.setMargins(dp(3),dp(3),dp(3),0);transport.addView(v,lp);
            }
            action(edge,t("打开外部播放器","Open external player"),()->MusicLibrary.platforms(host));
            action(edge,t("打开音乐应用","Open music app"),()->launch(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_MUSIC)));
            note(edge,t("控制系统当前媒体会话","Controls the current media session"));
            break;
        case 2:
            status[edge]=note(edge,t("等待导航通知","Waiting for guidance"));
            feature(status[edge],16);
            action(edge,t("选择导航来源","Guidance source"),()->new AlertDialog.Builder(host)
                .setSingleChoiceItems(names,selected(),(dialog,index)->{
                    host.p.edit().putString("lastMap",RouteNotice.PACKAGES[index]).apply();
                    status[edge].setText(names[index]);dialog.dismiss();refresh();
                }).show());
            action(edge,t("管理通知读取权限","Notification access"),()->new AlertDialog.Builder(host)
                .setTitle(t("导航摘要","Directions"))
                .setMessage(t("系统权限允许读取所有通知。展开时读取所选地图的导航或常驻通知。可选的地图仪表检测也会检查该地图的导航通知，不保存、不上传。可随时在系统设置中关闭。","System access covers all notifications. The selected map’s guidance is checked while open or during optional navigation detection. Nothing is stored or sent. Revoke in Settings."))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(android.R.string.ok,(d,i)->launch(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))).show());
            break;
        case 3:
            status[edge]=note(edge,"");
            feature(status[edge],17);
            action(edge,t("播放 / 停止","Play / Stop"),()->{
                if(AudioDeck.has(host,slot()))AudioDeck.toggle(host,slot());else pick();
            });
            action(edge,t("选择音频槽位","Choose audio slot"),()->{
                String[] slots=new String[AudioDeck.METRICS];
                for(int i=0;i<slots.length;i++)slots[i]=host.label(i)+(AudioDeck.has(host,i)?"  ♪":"");
                new AlertDialog.Builder(host).setSingleChoiceItems(slots,slot(),(d,i)->{
                    host.p.edit().putInt("rideSlot",i).apply();d.dismiss();refresh();
                }).show();
            });
            action(edge,t("导入到此槽位","Import into slot"),this::pick);
            note(edge,t("与悬浮卡片共用音频，收起后继续播放","Audio is shared with floating cards and keeps playing when closed."));
            break;
        case 12:case 16:case 17:case 18:case 19:case 20:case 21:case 22:
            list.addView(new PanelWidget(host,this,type[edge]),new LinearLayout.LayoutParams(-1,0,1));break;
        case 4:case 7:case 15:
            FrameLayout art=new FrameLayout(host){
                protected void onMeasure(int width,int height){
                    int fit=sheets[edge].getLayoutParams().height;
                    super.onMeasure(width,MeasureSpec.makeMeasureSpec(Math.max(1,fit),MeasureSpec.EXACTLY));
                }
            };
            ImageView image=new ImageView(host);
            boolean custom=type[edge]==15;
            image.setScaleType(custom&&prefs.getBoolean(key(edge,"fit"),false)?ImageView.ScaleType.FIT_CENTER:ImageView.ScaleType.CENTER_CROP);
            if(!custom)image.setImageResource(R.drawable.moon_hills);
            art.addView(image,-1,-1);
            if(type[edge]==7){
                TextView line=label(words(edge),18,Color.WHITE);
                line.setShadowLayer(dp(4),0,1,Color.BLACK);line.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00041425,0xcb041425}));
                line.setGravity(Gravity.START|Gravity.BOTTOM);line.setLineSpacing(dp(4),1);
                line.setPadding(dp(14),dp(20),dp(34),dp(16));
                art.addView(line,new LayoutParams(-1,-2,Gravity.BOTTOM));
            }
            list.addView(art,new LinearLayout.LayoutParams(-1,0,1));
            File file=photo(edge);
            if(file.isFile())loadPicture(edge,file,image);
            else if(custom){
                TextView choose=label(t("＋  选择图片","＋  Choose image"),16,accent);
                choose.setOnClickListener(v->pickPhoto(edge));art.addView(choose,new LayoutParams(-1,dp(48),Gravity.CENTER));
            }
            break;
        case 5:
            String[] quotes={"行到水穷处，坐看云起时。\n\n王维","长风破浪会有时，直挂云帆济沧海。\n\n李白","山重水复疑无路，柳暗花明又一村。\n\n陆游","采菊东篱下，悠然见南山。\n\n陶渊明","会当凌绝顶，一览众山小。\n\n杜甫","千里之行，始于足下。\n\n《老子》","一蓑烟雨任平生。\n\n苏轼"};
            verse(edge,quotes[Calendar.getInstance().get(Calendar.DAY_OF_YEAR)%quotes.length]);break;
        case 6:verse(edge,words(edge));break;
        case 8:
            scrolls[edge].setFillViewport(true);
            list.addView(new ForecastView(host),new LinearLayout.LayoutParams(-1,0,1));
            break;
        default:
            status[edge]=note(edge,"");
            feature(status[edge],34);
            status[edge].setTypeface(Typeface.create("sans-serif-light",0));
            status[edge].setSingleLine();
            status[edge].setAutoSizeTextTypeUniformWithConfiguration(14,44,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            status[edge].getLayoutParams().height=dp(80);
            if(type[edge]==11){
                action(edge,t("开始 / 暂停","Start / Pause"),()->{
                    long now=SystemClock.elapsedRealtime();
                    if(started[edge]==0)started[edge]=now;
                    else{elapsed[edge]+=now-started[edge];started[edge]=0;}
                    refresh();
                });
                action(edge,t("归零","Reset"),()->{elapsed[edge]=started[edge]=0;refresh();});
            }
        }
        refresh();
    }
    String words(int i){return prefs.getString(key(i,"words"),t("一路有风，慢慢看。","Take in the view."));}
    File photo(int i){return new File(host.getFilesDir(),(type[i]==15?"custom-photo-":"panel-photo-")+i);}
    void loadPicture(int i,File file,ImageView image){
        new Thread(()->{
            try{
                Bitmap bmp=host.decode(file,false).bitmap;
                host.runOnUiThread(()->{if(!host.isDestroyed())image.setImageBitmap(bmp);});
            }catch(Exception|OutOfMemoryError ignored){}
        }).start();
    }
    boolean result(int code,int result,Intent data){
        if(MusicPanel.result(host,code,result,data))return true;
        int i=code-PHOTO_PICK;
        if(i<0||i>=4)return false;
        if(result!=Dashboard.RESULT_OK||data==null||data.getData()==null)return true;
        File target=photo(i);
        int id=++generation[i];
        new Thread(()->{
            File temp=null;
            try{
                temp=File.createTempFile("panel",".tmp",host.getFilesDir());
                try(InputStream in=host.getContentResolver().openInputStream(data.getData());OutputStream out=new FileOutputStream(temp)){
                    byte[] buf=new byte[8192];int total=0,n;
                    while((n=in.read(buf))!=-1){if((total+=n)>16*1024*1024)throw new IOException();out.write(buf,0,n);}
                }
                host.decode(temp,false);
                File ready=temp;
                host.runOnUiThread(()->{
                    if(host.isDestroyed()||generation[i]!=id){ready.delete();return;}
                    if(!ready.renameTo(target)){ready.delete();host.say(t("无法保存图片","Could not save image"));return;}
                    populate(i);
                });
            }catch(Exception|OutOfMemoryError failed){
                if(temp!=null)temp.delete();
                host.runOnUiThread(()->host.say(t("图片导入失败，已保留原图","Import failed. Previous image kept.")));
            }
        }).start();
        return true;
    }
    void pickPhoto(int i){
        try{host.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),PHOTO_PICK+i);}
        catch(RuntimeException ex){host.say(t("没有文件选择器","No picker"));}
    }
    void chooseContent(int edge){
        android.app.Dialog d=new android.app.Dialog(host,android.R.style.Theme_Material_Dialog_NoActionBar);
        ScrollView scroll=new ScrollView(host);LinearLayout box=new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(13),dp(8),dp(13),dp(18));
        scroll.addView(box);scroll.setBackground(sheetBackground());scroll.setClipToOutline(true);
        String[] groups={t("骑行与电池","Ride & battery"),t("图片与文字","Art & text"),t("时间与天气","Time & weather"),t("地图与音频","Maps & audio")};
        for(int g=0;g<groups.length;g++){
            TextView heading=label(groups[g],13,accent);heading.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            heading.setPadding(dp(6),0,0,0);box.addView(heading,-1,dp(38));
            int[] options=RideGeometry.groups[g];
            LinearLayout row=null;
            for(int j=0;j<options.length;j++){
                if(j%2==0){row=new LinearLayout(host);box.addView(row,-1,-2);}
                int k=options[j];boolean active=k==type[edge];
                TextView v=label((active?"✓  ":"")+labels[k],14,active?accent:ink);
                v.setBackground(surface(alpha(accent,active?42:12),14));v.setSelected(active);v.setMinHeight(dp(45));
                v.setPadding(dp(4),dp(6),dp(4),dp(6));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
                lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(v,lp);
                v.setOnClickListener(view->{
                    type[edge]=k;prefs.edit().putInt(key(edge,"content73"),k).apply();populate(edge);d.dismiss();
                    if(k==15&&!photo(edge).isFile())pickPhoto(edge);
                    if((k==6||k==7)&&!prefs.contains(key(edge,"words")))edit(edge);
                });
            }
        }
        d.setContentView(scroll);d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        d.show();d.getWindow().setLayout(Math.min(dp(420),getWidth()-dp(24)),-2);
    }
    void configure(int i){
        ArrayList<String> menu=new ArrayList<>();
        menu.add(t("选择内容","Content"));
        menu.add(t("恢复此边的位置与大小","Reset position and size"));
        if(type[i]==6||type[i]==7)menu.add(t("编辑一句话","Edit text"));
        if(type[i]==4||type[i]==7)menu.add(t("选择风景图片","Choose image"));
        if(type[i]==15){
            menu.add(t("更换图片","Change photo"));
            menu.add(prefs.getBoolean(key(i,"fit"),false)?t("裁剪铺满","Crop to fill"):t("完整显示","Fit image"));
        }
        new AlertDialog.Builder(host).setTitle(labels[type[i]]).setItems(menu.toArray(new String[0]),(d,n)->{
            if(n==0)chooseContent(i);
            else if(n==1){
                prefs.edit().remove(axis(i,"grip")).remove(axis(i,"sheet")).remove(axis(i,"w")).remove(axis(i,"h")).apply();
                restore();requestLayout();
            }else if(type[i]==15&&n==3){
                prefs.edit().putBoolean(key(i,"fit"),!prefs.getBoolean(key(i,"fit"),false)).apply();populate(i);
            }else if(n==2&&(type[i]==6||type[i]==7))edit(i);
            else pickPhoto(i);
        }).show();
    }
    void edit(int i){
        EditText text=new EditText(host);text.setText(words(i));text.selectAll();
        text.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});
        new AlertDialog.Builder(host).setTitle(t("我的一句话","My words")).setView(text)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,n)->{
                prefs.edit().putString(key(i,"words"),text.getText().toString()).apply();populate(i);
            }).show();
    }
    int dimension(int i,boolean width){
        int[] w={270,236,354,326},h={284,330,202,254};
        return prefs.getInt(axis(i,width?"w":"h"),width?w[i]:h[i]);
    }
    void installCorner(FrameLayout body,int i){
        View corner=corners[i]=new View(host){
            final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas c){
                stroke.setColor(accent);stroke.setStrokeWidth(dp(2));stroke.setStrokeCap(Paint.Cap.ROUND);
                float x=getWidth()-dp(12),y=getHeight()-dp(12);
                for(int length=8;length<=17;length+=7)c.drawLine(x-dp(length),y,x,y-dp(length),stroke);
            }
        };
        corner.setContentDescription(t("拖动缩放","Drag to resize"));
        body.addView(corner,new LayoutParams(dp(42),dp(42),Gravity.RIGHT|Gravity.BOTTOM));
        corner.setOnTouchListener(new OnTouchListener(){
            float x,y;
            int w,h;
            public boolean onTouch(View v,MotionEvent e){
                switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    x=e.getRawX();y=e.getRawY();w=sheets[i].getWidth();h=sheets[i].getHeight();
                    v.getParent().requestDisallowInterceptTouchEvent(true);break;
                case MotionEvent.ACTION_MOVE:
                case MotionEvent.ACTION_UP:
                    int width=getWidth()-safe.left-safe.right,height=getHeight()-safe.top-safe.bottom;
                    liveW[i]=RideGeometry.resize(w,e.getRawX()-x,i==1,dp(165),width);
                    liveH[i]=RideGeometry.resize(h,e.getRawY()-y,i==3,dp(135),height);
                    if(e.getActionMasked()==MotionEvent.ACTION_UP){
                        float density=getResources().getDisplayMetrics().density;
                        prefs.edit().putInt(axis(i,"w"),Math.round(liveW[i]/density))
                            .putInt(axis(i,"h"),Math.round(liveH[i]/density)).apply();
                        liveW[i]=liveH[i]=0;
                    }
                    requestLayout();break;
                case MotionEvent.ACTION_CANCEL:liveW[i]=liveH[i]=0;requestLayout();break;
                }
                return true;
            }
        });
    }
    int slot(){return host.p.getInt("rideSlot",0);}
    void pick(){
        try{AudioDeck.choose(host,slot());}catch(RuntimeException ex){host.say(t("没有文件选择器","No file picker"));}
    }
    int selected(){
        String pkg=host.p.getString("lastMap","");
        for(int i=0;i<3;i++)if(RouteNotice.PACKAGES[i].equals(pkg))return i;
        return 0;
    }
    void launch(Intent intent){
        try{host.startActivity(intent);}catch(RuntimeException e){host.say(t("系统没有可用入口","No compatible app"));}
    }
    void media(int key){
        AudioManager manager=host.getSystemService(AudioManager.class);
        manager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));
        manager.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));
    }
    GradientDrawable surface(int color,int r){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);bg.setStroke(dp(1),alpha(accent,64));bg.setCornerRadius(dp(r));return bg;
    }
    TextView label(String title,int size,int color){
        TextView text=new TextView(host);text.setText(title);text.setGravity(Gravity.CENTER);
        text.setIncludeFontPadding(false);text.setTextSize(size);text.setTextColor(color);return text;
    }
    TextView note(int edge,String title){
        TextView v=label(title,13,alpha(ink,198));v.setPadding(dp(8),dp(12),dp(8),dp(12));
        lists[edge].addView(v,-1,-2);return v;
    }
    void feature(TextView v,int size){
        v.setTextColor(ink);
        v.setTextSize(size);v.setLineSpacing(dp(3),1);
        v.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{alpha(accent,35),alpha(accent,9)}));
        ((GradientDrawable)v.getBackground()).setCornerRadius(dp(16));
        ((LinearLayout.LayoutParams)v.getLayoutParams()).bottomMargin=dp(8);
    }
    void verse(int edge,String message){
        scrolls[edge].setFillViewport(true);
        LinearLayout block=new LinearLayout(host);block.setOrientation(1);block.setGravity(Gravity.CENTER);
        block.setPadding(dp(14),dp(8),dp(14),dp(18));
        lists[edge].addView(block,new LinearLayout.LayoutParams(-1,-2,1));
        String[] parts=message.split("\n\n",2);
        TextView mark=label("“",36,accent);mark.setTypeface(Typeface.SERIF,1);block.addView(mark,-1,dp(29));
        TextView words=label(parts[0],18,ink);words.setLineSpacing(dp(5),1);words.setTypeface(Typeface.SERIF);
        block.addView(words,-1,-2);
        if(parts.length>1){
            TextView author=label(parts[1],13,accent);author.setPadding(0,dp(12),0,0);block.addView(author,-1,-2);
        }
    }
    TextView action(int edge,String title,Runnable job){
        LinearLayout row=new LinearLayout(host);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14),dp(5),dp(14),dp(5));row.setMinimumHeight(dp(45));
        row.setBackground(surface(alpha(accent,17),13));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);lists[edge].addView(row,lp);
        TextView v=label(title,14,ink);v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        row.addView(v,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(label("›",21,accent),dp(20),-2);
        row.setOnClickListener(x->job.run());Motion.press(row);return v;
    }
    void updateNavigation(int i){
        if(readingRoute[i]||!host.visible)return;
        if(!RouteNotice.connected()){
            status[i].setText(t("开启通知访问可显示转向提示","Enable notification access for guidance"));
            return;
        }
        readingRoute[i]=true;
        int map=selected();
        TextView target=status[i];
        new Thread(()->{
            String guidance=RouteNotice.summary(RouteNotice.PACKAGES[map]);
            host.runOnUiThread(()->{
                readingRoute[i]=false;
                if(!stack.contains(i)||target!=status[i]||map!=selected()||!host.visible)return;
                String line=guidance==null?t("请开启通知访问权限","Enable notification access"):
                    guidance.isEmpty()?t("等待导航通知","Waiting for guidance"):guidance;
                String text=names[map]+"  ·  "+line;
                if(!text.contentEquals(target.getText()))target.setText(text);
            });
        },"map-guidance").start();
    }
    void refresh(){
        for(int edge:stack)refreshEdge(edge);
    }
    void refreshEdge(int i){
        if(lists[i].getChildAt(0) instanceof PanelWidget){
            ((PanelWidget)lists[i].getChildAt(0)).update();return;
        }
        if(lists[i].getChildAt(0) instanceof GlanceView){
            ((GlanceView)lists[i].getChildAt(0)).update();return;
        }
        if(type[i]==14){lists[i].getChildAt(0).invalidate();return;}
        if(type[i]==8&&lists[i].getChildAt(0) instanceof ForecastView){
            ((ForecastView)lists[i].getChildAt(0)).update();return;
        }
        if(status[i]==null)return;
        String text;
        switch(type[i]){
        case 2:
            updateNavigation(i);return;
        case 3:text=host.label(slot())+(AudioDeck.has(host,slot())?t(" · 已绑定"," · Ready"):t(" · 未绑定"," · Empty"));break;
        case 11:
            long secs=(elapsed[i]+(started[i]==0?0:SystemClock.elapsedRealtime()-started[i]))/1000;
            text=String.format(Locale.ROOT,"%02d:%02d:%02d",secs/3600,secs/60%60,secs%60);break;
        default:return;
        }
        if(!text.contentEquals(status[i].getText()))status[i].setText(text);
    }
    @Override protected void onMeasure(int ws,int hs){
        int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);
        if(landscape!=(w>h)){landscape=w>h;restore();}
        int freeW=w-safe.left-safe.right,freeH=h-safe.top-safe.bottom;
        for(int i=0;i<4;i++){
            LayoutParams lp=(LayoutParams)sheets[i].getLayoutParams();
            lp.width=liveW[i]>0?liveW[i]:RideGeometry.size(freeW,dp(dimension(i,true)),94);
            lp.height=liveH[i]>0?liveH[i]:RideGeometry.size(freeH,dp(dimension(i,false)),94);
            position(i,lp,sheetPos[i],freeW,freeH);
            position(i,(LayoutParams)grips[i].getLayoutParams(),gripPos[i],freeW,freeH);
        }
        if(returnGrip!=null){
            LayoutParams tab=(LayoutParams)returnGrip.getLayoutParams();
            LayoutParams music=(LayoutParams)grips[1].getLayoutParams();
            tab.rightMargin=safe.right;
            tab.topMargin=safe.top+RideGeometry.returnTop(freeH,tab.height,music.topMargin-safe.top,music.height);
        }
        int goSize=Cabin.mode(host.p)==0?dp(76):Math.max(dp(40),Math.min(dp(66),Math.round(Math.min(MeasureSpec.getSize(ws),MeasureSpec.getSize(hs))*.145f)));
        go.getLayoutParams().width=go.getLayoutParams().height=goSize;
        super.onMeasure(ws,hs);
    }
    void position(int i,LayoutParams lp,int pos,int w,int h){
        int dx=Math.max(0,w-lp.width),dy=Math.max(0,h-lp.height);
        lp.leftMargin=safe.left+(i<2?(i==0?0:dx):RideGeometry.anchor(dx,pos));
        lp.topMargin=safe.top+(i>=2?(i==2?0:dy):RideGeometry.anchor(dy,pos));
    }
    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        super.onLayout(changed,left,top,right,bottom);
        go.arrange(right-left,bottom-top,safe);
        customize.arrange(right-left,bottom-top,safe,grips);
        for(int i=0;i<4;i++)syncGrip(i);
    }
    void syncGrip(int i){
        View grip=grips[i],sheet=sheets[i];
        LayoutParams lp=(LayoutParams)sheet.getLayoutParams();
        int span=i<2?lp.width:lp.height;
        float travel=RideGeometry.gripTravel(i,span,sheet.getVisibility()==VISIBLE?hidden(i):span);
        float half=(i<2?grip.getWidth():grip.getHeight())*.5f;
        float shift=travel+RideGeometry.inward(i,dp(5)-half);
        if(i<2)grip.setTranslationX(shift);else grip.setTranslationY(shift);
    }
    boolean back(){
        int open=front();
        if(open>=0&&lists[open].getChildAt(0) instanceof MusicPanel
            &&((MusicPanel)lists[open].getChildAt(0)).back())return true;
        return collapse();
    }
    boolean collapse(){
        if(stack.isEmpty())return false;
        int i=stack.remove(stack.size()-1);
        settle(i,false,0);return true;
    }
    int extent(int i){
        LayoutParams lp=(LayoutParams)sheets[i].getLayoutParams();
        return (i<2?lp.width:lp.height)+(i==0?safe.left:i==1?safe.right:i==2?safe.top:safe.bottom);
    }
    float hidden(int i){
        return Math.abs(i<2?sheets[i].getTranslationX():sheets[i].getTranslationY());
    }
    void place(int i,float distance){
        float offset=(i%2==0?-1:1)*Math.max(0,Math.min(extent(i),distance));
        if(i<2)sheets[i].setTranslationX(offset);else sheets[i].setTranslationY(offset);
        syncGrip(i);
    }
    void settle(int i,boolean show,float velocity){
        View sheet=sheets[i];sheet.animate().cancel();
        float target=show?0:extent(i);
        float remaining=Math.abs(target-hidden(i));
        int ms=RideGeometry.duration(remaining,extent(i),velocity);
        float offset=i%2==0?-target:target;
        sheet.animate().translationX(i<2?offset:0).translationY(i>=2?offset:0)
            .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f))
            .setUpdateListener(frame->syncGrip(i))
            .setDuration(ms).withEndAction(()->{
                if(!stack.contains(i)){
                    sheet.setVisibility(INVISIBLE);
                    if(type[i]==2&&status[i]!=null)status[i].setText("");
                }
                syncGrip(i);
            }).start();
    }
    void begin(int i){
        if(!stack.contains(i)){
            focusEdge(i);
            if(lists[i].getChildCount()==0)populate(i);
            if(!sheets[i].isShown())place(i,extent(i));
            sheets[i].setVisibility(VISIBLE);
            post(()->{if(stack.contains(i))refresh();});
        }
        sheets[i].animate().cancel();
    }
    // A short pull may settle farther than the finger travelled. Permit an
    // outward stroke from the same narrow lane, without stealing taps.
    private int lane=-1,returning=-1;
    private float laneX,laneY;
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            lane=returning=-1;
            int i=-1;
            for(int k=stack.size()-1;k>=0;k--){
                int edge=stack.get(k);
                View v=sheets[edge];
                if(e.getX()>=v.getX()&&e.getX()<v.getX()+v.getWidth()&&
                   e.getY()>=v.getY()&&e.getY()<v.getY()+v.getHeight()){i=edge;break;}
            }
            if(i<0)return false;
            focusEdge(i);
            View grip=grips[i],sheet=sheets[i];
            laneX=e.getX();laneY=e.getY();
            float x=laneX-grip.getX()-grip.getWidth()/2f;
            float y=laneY-grip.getY()-grip.getHeight()/2f;
            float back=-RideGeometry.inward(i,i<2?x:y);
            float cross=i<2?y:x;
            float reach=i<2?sheet.getWidth():sheet.getHeight();
            float right=sheet.getX()+sheet.getWidth()-laneX;
            float bottom=sheet.getY()+sheet.getHeight()-laneY;
            if(right>=0&&bottom>=0&&right<dp(44)&&bottom<dp(44))return false;
            if(type[i]==1&&right>=0&&right<sheet.getWidth()&&bottom>=0&&bottom<sheet.getHeight()-dp(46))return false;
            if(back>dp(23)&&back<reach&&Math.abs(cross)<dp(23))lane=i;
        }else if(action==MotionEvent.ACTION_MOVE&&lane>=0&&stack.contains(lane)&&e.getPointerCount()==1){
            float x=e.getX()-laneX,y=e.getY()-laneY;
            float outward=-RideGeometry.inward(lane,lane<2?x:y);
            float cross=lane<2?y:x;
            if(RideGeometry.returnStroke(outward,cross,dp(7))){
                returning=lane;lane=-1;
                MotionEvent down=MotionEvent.obtain(e.getDownTime(),e.getDownTime(),MotionEvent.ACTION_DOWN,
                    e.getRawX()-x,e.getRawY()-y,0);
                grips[returning].dispatchTouchEvent(down);down.recycle();
                grips[returning].dispatchTouchEvent(e);
                return true;
            }
            if(Math.abs(cross)>dp(9)||outward<-dp(7))lane=-1;
        }else lane=-1;
        return false;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(returning<0)return super.onTouchEvent(e);
        grips[returning].dispatchTouchEvent(e);
        if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL)returning=-1;
        return true;
    }
    void gesture(View v,int i,boolean title){
        v.setOnTouchListener(new OnTouchListener(){
            float start,along,initial,farthest;
            boolean wasOpen,paused;
            int mode,origin,travel;
            VelocityTracker tracker;
            public boolean onTouch(View view,MotionEvent e){
                float pos=i<2?e.getRawX():e.getRawY(),parallel=i<2?e.getRawY():e.getRawX();
                float delta=RideGeometry.inward(i,pos-start),slide=parallel-along;
                int[] slots=title?sheetPos:gripPos;
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){
                    if(tracker!=null)tracker.recycle();
                    tracker=VelocityTracker.obtain();
                    wasOpen=stack.contains(i);
                    if(wasOpen)focusEdge(i);
                    farthest=0;
                    paused=sheets[i].getVisibility()==VISIBLE&&hidden(i)>0&&hidden(i)<extent(i);
                    if(paused)sheets[i].animate().cancel();
                    mode=0;start=pos;along=parallel;origin=slots[i];
                    View moving=title?sheets[i]:grips[i];
                    travel=i<2?getHeight()-safe.top-safe.bottom-moving.getHeight():getWidth()-safe.left-safe.right-moving.getWidth();
                    view.getParent().requestDisallowInterceptTouchEvent(true);
                }
                if(tracker==null)return true;
                float ox=e.getX(),oy=e.getY();
                e.setLocation(e.getRawX(),e.getRawY());tracker.addMovement(e);e.setLocation(ox,oy);
                if(action==MotionEvent.ACTION_DOWN)return true;
                if(mode==0&&(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP)){
                    int direction=RideGeometry.motion(delta,slide,dp(3),wasOpen);
                    if(direction==1){
                        mode=1;begin(i);initial=hidden(i);
                        if(!wasOpen)initial=Math.min(initial,i<2?sheets[i].getWidth():sheets[i].getHeight());
                    }else if(direction==2&&Math.abs(slide)>dp(8))mode=2;
                }
                if(mode==1){
                    farthest=Math.max(farthest,wasOpen?-delta:delta);
                    place(i,initial-delta);
                }
                if(mode==2){
                    slots[i]=RideGeometry.move(origin,slide,travel);
                    View moving=title?sheets[i]:grips[i];
                    float shift=RideGeometry.anchor(travel,slots[i])-RideGeometry.anchor(travel,origin);
                    if(i<2)moving.setTranslationY(shift);else moving.setTranslationX(shift);
                }
                if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                    boolean cancel=action==MotionEvent.ACTION_CANCEL;
                    if(mode==2){
                        View moving=title?sheets[i]:grips[i];
                        if(i<2)moving.setTranslationY(0);else moving.setTranslationX(0);
                        if(cancel)slots[i]=origin;
                        else prefs.edit().putInt(axis(i,title?"sheet":"grip"),slots[i]).apply();
                        requestLayout();
                    }else if(mode==1){
                        tracker.computeCurrentVelocity(1000);
                        float speed=RideGeometry.inward(i,i<2?tracker.getXVelocity():tracker.getYVelocity());
                        float density=getResources().getDisplayMetrics().density;
                        boolean show=cancel?wasOpen:RideGeometry.release(wasOpen,delta/density,farthest/density,speed/density);
                        if(!show)stack.remove(Integer.valueOf(i));
                        settle(i,show,speed);
                    }
                    if(paused&&mode!=1)settle(i,wasOpen,0);
                    tracker.recycle();tracker=null;
                }
                return true;
            }
        });
    }
}

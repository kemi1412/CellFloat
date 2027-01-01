package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.hardware.input.InputManager;
import android.os.Build;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** A single non-interactive window. The map owns the original gesture stream. */
final class MapReadings extends View {
    private final SharedPreferences ui,dash;
    private final WindowManager wm;
    private final WindowManager.LayoutParams lp;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String[] labels=new String[15],values=new String[15];
    private final float density;
    private int count,mode,accent,base;
    private boolean dot;
    private MapLayout layout;

    MapReadings(Context ctx,FloatBar bar){
        super(ctx);
        ui=ctx.getSharedPreferences("ui",0);dash=ctx.getSharedPreferences("dashboard",0);
        wm=ctx.getSystemService(WindowManager.class);
        density=getResources().getDisplayMetrics().density;
        lp=bar.params(1);
        lp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        float limit=.8f;
        if(Build.VERSION.SDK_INT>=31)limit=ctx.getSystemService(InputManager.class).getMaximumObscuringOpacityForTouch();
        lp.alpha=MapLayout.opacity(ui.getInt("mapOpacity",70),limit);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        pen.setTextAlign(Paint.Align.CENTER);
    }
    void update(Rect safe,int tabWidth,String[] fields,int behavior){
        mode=behavior;
        boolean wide=safe.width()>safe.height();
        int style=DashFields.style(dash,wide),theme=Dashboard.sharedTheme(dash);
        String prefix=DashFields.base(wide,style);
        boolean sky=theme==SkyLayout.ID;
        accent=sky?SkyFace.accents[SkyFace.scene(dash)]:Cluster.accent[theme];
        base=sky?SkyFace.shades[SkyFace.scene(dash)]:Cluster.base[theme];
        if(dash.getInt("photoTheme",-1)==theme){
            accent=dash.getInt("photoAccent",accent);base=dash.getInt("photoCard",base);
        }
        int selected=0,extras=0;
        String[] data=new String[15];
        for(int id=0;id<15;id++){
            if(!DashFields.shown(dash,prefix,style,id))continue;
            selected|=1<<id;
            if(id<11)data[id]=DisplayPolicy.text(fields[id]);
            else if(id>11){
                data[id]=Weather.value(dash,id);
                if(Cluster.valid(data[id]))extras|=1<<id;
            }else extras|=1<<id;
        }
        int mask=DashLayout.visible(selected,fields,extras,ui.getBoolean("keepDashboard",true),false,dash.contains(prefix+"11.on"));
        count=0;
        for(int id:Cluster.order){
            if((mask&1<<id)==0)continue;
            if(id<11){
                labels[count]=Caption.name(ui,id);
                values[count]=data[id]+" "+Caption.unit(ui,id);
            }else if(id==11){
                long now=System.currentTimeMillis();
                labels[count]=android.text.format.DateFormat.format("MM/dd EEE",now).toString();
                values[count]=android.text.format.DateFormat.format("HH:mm",now).toString();
            }else{
                labels[count]=id==12?t("天气","Weather"):id==13?t("室外温度","Outdoor"):t("相对湿度","Humidity");
                values[count]=data[id]+(id==13?" °C":id==14?" %":"");
            }
            count++;
        }
        if(count==0||lp.alpha<=0){detach();return;}
        int margin=tabWidth+Math.round(3*density);
        int free=safe.width()-2*margin;
        if(free<=0){detach();return;}
        MapLayout next=new MapLayout(free,safe.height(),wide,count,density);
        int x=safe.left+margin+(wide?0:(free-next.width)/2),y=safe.top+next.top;
        boolean moved=lp.x!=x||lp.y!=y||lp.width!=next.width||lp.height!=next.height;
        lp.x=x;lp.y=y;lp.width=next.width;lp.height=next.height;layout=next;
        if(getParent()==null){setAlpha(1);wm.addView(this,lp);}
        else if(moved)wm.updateViewLayout(this,lp);
        invalidate();
    }
    private final Runnable restore=()->{
        dot=false;invalidate();
        animate().cancel();animate().alpha(1).setDuration(260).start();
    };
    void mapPressed(){
        if(mode==MapLayout.FIXED||getParent()==null)return;
        removeCallbacks(restore);animate().cancel();
        dot=mode==MapLayout.DOT;
        setAlpha(MapLayout.touched(mode));invalidate();
        postDelayed(restore,1000L*ui.getInt("mapDelay",5));
    }
    void detach(){
        removeCallbacks(restore);animate().cancel();dot=false;
        if(getParent()!=null)try{wm.removeViewImmediate(this);}catch(RuntimeException ignored){}
    }
    private void text(Canvas c,String value,float x,float y,float width,float size,int color,boolean bold){
        if(value.isEmpty())return;
        pen.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        pen.setTextSize(size);pen.setColor(color);
        float length=pen.measureText(value);
        if(length>width)pen.setTextSize(size*width/length);
        c.drawText(value,x,y-(pen.ascent()+pen.descent())*.5f,pen);
    }
    protected void onDraw(Canvas c){
        if(dot){
            pen.setColor(base);c.drawCircle(6*density,6*density,5*density,pen);
            pen.setColor(accent);c.drawCircle(6*density,6*density,3*density,pen);return;
        }
        float cw=getWidth()/(float)layout.columns,ch=getHeight()/(float)layout.rows;
        float pad=Math.min(2*density,ch*.05f),radius=Math.min(ch*.21f,11*density);
        int ink=FloatSkin.light(base)?0xff07182c:Color.WHITE;
        for(int i=0;i<count;i++){
            float left=i%layout.columns*cw,top=i/layout.columns*ch,x=left+cw/2;
            pen.setColor(base);pen.setAlpha(249);
            c.drawRoundRect(left+pad,top+pad,left+cw-pad,top+ch-pad,radius,radius,pen);
            text(c,labels[i],x,top+ch*.29f,cw*.88f,Math.min(12*density,ch*.25f),ink,false);
            text(c,values[i],x,top+(labels[i].isEmpty()?.5f:.685f)*ch,cw*.9f,
                Math.min(18*density,ch*.35f),FloatSkin.light(base)==FloatSkin.light(accent)?ink:accent,true);
        }
    }
    static void settings(Dashboard host){
        SharedPreferences ui=host.getSharedPreferences("ui",0);
        ScrollView scroll=new ScrollView(host);
        LinearLayout box=new LinearLayout(host);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(host.dp(18),0,host.dp(18),host.dp(10));scroll.addView(box);
        RadioGroup format=new RadioGroup(host);
        format.setOrientation(LinearLayout.HORIZONTAL);
        for(String title:new String[]{t("完整横屏仪表","Full landscape"),t("紧凑卡片","Compact")}){
            RadioButton b=new RadioButton(host);b.setId(View.generateViewId());b.setText(title);
            format.addView(b,new RadioGroup.LayoutParams(0,-2,1));
        }
        format.check(format.getChildAt(ui.getBoolean("mapLandscape",true)?0:1).getId());
        box.addView(format);
        CheckBox pass=new CheckBox(host);
        pass.setText(t("完整仪表默认穿透 · 点顶条恢复操作","Start with pass-through · tap grip for controls"));
        pass.setChecked(ui.getBoolean("mapStartPass",false));box.addView(pass);
        TextView note=new TextView(host);
        note.setText(t("完整仪表触摸地图时缩小淡化。紧凑卡片始终穿透，可选择以下避让方式。","Full panel shrinks on map touch. Compact cards pass touches through and use the behavior below."));
        box.addView(note);
        RadioGroup group=new RadioGroup(host);
        String[] titles={t("触摸隐藏","Hide on touch"),t("触摸淡化","Fade on touch"),t("触摸缩成点","Dot on touch"),
            t("固定半透明","Fixed opacity"),t("仅保留侧边入口","Side tab only")};
        for(String title:titles){
            RadioButton b=new RadioButton(host);b.setId(View.generateViewId());b.setText(title);group.addView(b);
        }
        box.addView(group);group.check(group.getChildAt(ui.getInt("mapMode",0)).getId());
        LinearLayout sizes=new LinearLayout(host);
        sizes.setOrientation(LinearLayout.VERTICAL);box.addView(sizes);
        String[] keys={"mapFull.land.","mapFull.tall."};
        SeekBar[] normal=new SeekBar[2],small=new SeekBar[2];
        int[] original=new int[2];
        for(int i=0;i<2;i++){
            String orientation=i==0?t("横屏","Landscape"):t("竖屏","Portrait");
            int width=ui.getInt(keys[i]+"w",-1);
            original[i]=width<0?0:Math.round(width/100f);
            normal[i]=slider(host,sizes,orientation+t(" · 展开宽度"," · Expanded"),0,100,original[i],"%");
            small[i]=slider(host,sizes,orientation+t(" · 缩小后占展开宽度"," · Shrunk relative to expanded"),20,90,ui.getInt(keys[i]+"fold",48),"%");
        }
        Runnable explain=()->{
            boolean full=format.getChildAt(0).getId()==format.getCheckedRadioButtonId();
            sizes.setVisibility(full?View.VISIBLE:View.GONE);
            group.setVisibility(full?View.GONE:View.VISIBLE);
            note.setText(full?t("轻点顶条切换触摸穿透，拖顶条移动，拉右下角缩放。展开宽度按可用空间计算，0% 自动。展开最小 185 dp，缩小最小 76 dp。","Tap top bar for pass-through, drag to move. Drag corner to resize. 0% = automatic. Minimum widths 185 / 76 dp."):
                t("紧凑卡片使用当前屏幕方向的数据组合，可选择触摸避让方式。","Compact cards use the current orientation. Choose a touch response."));
        };
        format.setOnCheckedChangeListener((g,id)->explain.run());explain.run();
        SeekBar opacity=slider(host,box,t("读数不透明度","Opacity"),25,78,ui.getInt("mapOpacity",70),"%");
        SeekBar delay=slider(host,box,t("恢复等待","Restore after"),2,15,ui.getInt("mapDelay",5),t(" 秒"," s"));
        CheckBox auto=new CheckBox(host);auto.setText(t("仅检测到所选地图导航通知时显示","Only during detected guidance"));
        auto.setChecked(ui.getBoolean("mapGuidanceOnly",false));box.addView(auto);
        TextView hint=new TextView(host);
        hint.setText(t("勾选需先在导航摘要中开启通知访问。未收到导航通知时只留侧条。未勾选时，切出地图后仍可能显示，可点侧条隐藏。","Requires notification access in Directions. Without detection, cards may remain over other apps. Tap the side tab to hide."));
        box.addView(hint);
        new AlertDialog.Builder(host).setTitle(t("地图上的仪表","Map overlay")).setView(scroll)
            .setPositiveButton(t("保存","Save"),(d,i)->{
                SharedPreferences.Editor edit=ui.edit();
                for(int j=0;j<2;j++){
                    int width=normal[j].getProgress();
                    if(width!=original[j])edit.putInt(keys[j]+"w",width==0?-1:width*100);
                    edit.putInt(keys[j]+"fold",20+small[j].getProgress());
                }
                edit.putBoolean("mapStartPass",pass.isChecked()).putBoolean("mapLandscape",format.getChildAt(0).getId()==format.getCheckedRadioButtonId()).putInt("mapMode",group.indexOfChild(group.findViewById(group.getCheckedRadioButtonId())))
                    .putInt("mapOpacity",25+opacity.getProgress()).putInt("mapDelay",2+delay.getProgress())
                    .putBoolean("mapGuidanceOnly",auto.isChecked()).apply();
                if(auto.isChecked()&&!RouteNotice.connected())host.say(t("请在导航摘要中开启通知访问","Enable notification access in Directions"));
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private static SeekBar slider(Dashboard a,LinearLayout box,String name,int min,int max,int value,String unit){
        TextView label=new TextView(a);box.addView(label);
        SeekBar bar=new SeekBar(a);bar.setMax(max-min);bar.setProgress(value-min);
        label.setText(name+"  "+value+unit);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int pos,boolean user){label.setText(name+"  "+(min+pos)+unit);}
        });
        box.addView(bar,-1,a.dp(42));return bar;
    }
}

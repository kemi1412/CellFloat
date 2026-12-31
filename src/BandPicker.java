package cn.cellfloat.monitor;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

final class BandPicker {
    final Dashboard a;
    final String[] names=Lang.en?MotionArt.en:MotionArt.zh;
    final LinearLayout[] tiles=new LinearLayout[names.length];
    final View[] swatches=new View[LightBand.colors.length];
    final TextView title;
    final View preview;
    final int accent;
    int group;
    int preset(){return group==2?27:group==1?17:2;}
    long demoStart;
    final TextView rideTab,artTab,rimTab;
    final LinearLayout[] rows=new LinearLayout[MotionArt.LAST/2];
    final String[] keys={"rim.width","rim.level","rim.flow","rim.beat"};
    final int[] defaults={LightBand.WIDTH,LightBand.LEVEL,LightBand.FLOW,LightBand.BEAT};
    final SeekBar[] sliders=new SeekBar[4];

    static void open(Dashboard a){new BandPicker(a);}
    BandPicker(Dashboard host){
        a=host;accent=FloatSkin.light(a.accent())?a.accent():0xff86e9ff;
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        android.util.DisplayMetrics dm=a.getResources().getDisplayMetrics();
        boolean wide=dm.widthPixels>=a.dp(530)&&dm.widthPixels>dm.heightPixels;
        int pad=a.dp(12);
        LinearLayout root=column();root.setPadding(pad,pad,pad,pad);root.setBackground(bg(0xff091628,22));
        title=label("",16);root.addView(title,-1,a.dp(34));
        LinearLayout layout=new LinearLayout(a);layout.setOrientation(wide?0:1);
        root.addView(layout,new LinearLayout.LayoutParams(-1,0,1));
        int current=BandPainter.mode(a.p);
        group=current==0||current>=27?2:current>16?1:0;
        demoStart=android.os.SystemClock.uptimeMillis();
        preview=new View(a){
            final BandPainter renderer=new BandPainter();
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas c){
                int w=getWidth(),h=getHeight();
                renderer.demo=BandPainter.mode(a.p)>MotionArt.WASH;
                float speed=renderer.demo?renderer.sequence.demo(android.os.SystemClock.uptimeMillis()-demoStart):36.8f;
                renderer.draw(c,w,h,a.p,a.accent(),speed);
                if(renderer.demo){
                    int phase=renderer.sequence.stage;
                    String tag=phase==RideSequence.START?t("启动","START"):phase==RideSequence.END?t("结束","END"):
                        phase==RideSequence.PARKED?t("待机","IDLE"):t("骑行","RIDE");
                    p.setColor(0xce061422);c.drawRoundRect(4,h*.78f,w*.48f,h-3,9,9,p);
                    p.setTextSize(Math.min(a.dp(13),h*.12f));p.setTextAlign(Paint.Align.CENTER);p.setColor(Color.WHITE);
                    c.drawText(tag+"   "+Math.round(speed)+" km/h",w*.24f,h*.925f,p);
                    if(renderer.moving&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(32);
                    return;
                }
                p.setColor(0x60020e21);c.drawRoundRect(w*.08f,h*.12f,w*.92f,h*.88f,14,14,p);
                p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setFakeBoldText(true);
                p.setTextSize(Math.min(w*.23f,h*.38f));c.drawText("36.8",w*.5f,h*.56f,p);
                p.setFakeBoldText(false);p.setTextSize(Math.min(a.dp(13),h*.13f));
                c.drawText(t("模拟车速  ·  km/h","Sample  ·  km/h"),w*.5f,h*.76f,p);
                if(renderer.moving&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(32);
            }
        };
        preview.setContentDescription(t("点按预览切换下一款","Tap for next animation"));
        preview.setOnClickListener(v->{
            int id=BandPainter.mode(a.p);
            select(group==2?(id<27||id>=36?27:id+1):group==1?(id<=16||id>=26?17:id+1):(id>=16?1:id+1));
        });
        LinearLayout tabs=new LinearLayout(a);
        rimTab=label(t("环屏光带","Ribbons"),13);
        rimTab.setOnClickListener(v->{group=2;refresh();});
        tabs.addView(rimTab,cell());
        rideTab=label(t("骑行灯组","Ride lights"),13);artTab=label(t("全屏动画","Motion"),13);
        rideTab.setOnClickListener(v->{group=1;refresh();});
        artTab.setOnClickListener(v->{group=0;refresh();});
        tabs.addView(rideTab,cell());tabs.addView(artTab,cell());
        preview.setBackground(bg(0xff10162c,14));preview.setClipToOutline(true);
        layout.addView(preview,wide?new LinearLayout.LayoutParams(0,-1,.86f):
            new LinearLayout.LayoutParams(-1,Math.min(a.dp(162),dm.heightPixels/5)));
        ScrollView scroll=new ScrollView(a);
        layout.addView(scroll,wide?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=column();scroll.addView(body);body.setPadding(wide?pad:0,a.dp(6),0,0);
        body.addView(tabs,-1,a.dp(46));
        HorizontalScrollView strip=new HorizontalScrollView(a);
        LinearLayout swatchRow=new LinearLayout(a);strip.addView(swatchRow);
        swatchRow.addView(label(t("配色  ","Palette  "),13),-2,-1);
        for(int i=1;i<swatches.length;i++){
            int id=i;
            View chip=swatches[i]=new View(a);
            chip.setContentDescription((Lang.en?LightBand.EN:LightBand.ZH)[i]);
            chip.setOnClickListener(v->{
                int old=BandPainter.mode(a.p);
                if(Cabin.mode(a.p)!=0)a.p.edit().putInt("cabin.follow",id==12?1:0).apply();
                a.p.edit().putInt("rim.palette",id).putInt("rim.style",id).apply();
                select(old==0?(preset()):old);
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(a.dp(42),a.dp(32));
            lp.setMargins(a.dp(3),a.dp(5),a.dp(3),a.dp(5));swatchRow.addView(chip,lp);
        }
        body.addView(strip,-1,a.dp(46));
        String[] labels={t("图形大小","Size"),t("动画亮度","Brightness"),t("流动速度","Flow"),t("呼吸频率","Pulse")};
        LinearLayout controls=column();
        for(int i=0;i<4;i++){
            LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);controls.addView(row,-1,a.dp(42));
            TextView name=label(labels[i],13),num=label("",13);num.setTextColor(accent);
            row.addView(name,a.dp(70),-1);
            SeekBar bar=sliders[i]=new SeekBar(a);bar.setContentDescription(name.getText());
            String key=keys[i];int[] bounds=ThemeFile.range(key);
            bar.setMin(bounds[0]);bar.setMax(bounds[1]);bar.setProgress(a.p.getInt(key,defaults[i]));
            num.setText(bar.getProgress()+"%");
            bar.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar b,int n,boolean user){
                    num.setText(n+"%");
                    if(user){
                        a.p.edit().putInt(key,n).apply();
                        if(a.p.getInt("rim.style",0)==0)select(preset());
                        else refresh();
                    }
                }
                public void onStartTrackingTouch(SeekBar b){}
                public void onStopTrackingTouch(SeekBar b){}
            });
            row.addView(bar,new LinearLayout.LayoutParams(0,-2,1));row.addView(num,a.dp(46),-1);
        }
        TextView note=label(t("点预览切换下一款 · 下滑选动画 · 自动保存","Tap preview for next · Scroll for styles · Auto-save"),12);
        note.setTextColor(0xffa8c4d8);note.setPadding(0,0,0,a.dp(6));body.addView(note);
        LinearLayout row=null;
        for(int i=1;i<names.length;i++){
            if(i%2!=0){row=rows[i/2]=new LinearLayout(a);body.addView(row,-1,a.dp(106));}
            int id=i;
            LinearLayout tile=tiles[i]=column();tile.setOnClickListener(v->select(id));
            tile.setPadding(a.dp(4),a.dp(4),a.dp(4),0);
            View image=new View(a){
                final BandPainter sample=new BandPainter();
                protected void onDraw(Canvas c){
                    sample.sample(c,getWidth(),getHeight(),a.p,a.accent(),id);
                }
            };
            image.setBackground(bg(0xff0a1220,10));image.setClipToOutline(true);
            tile.addView(image,new LinearLayout.LayoutParams(-1,0,1));
            tile.addView(label(names[i],13),-1,a.dp(27));
            row.addView(tile,cell());
        }
        body.addView(controls);
        LinearLayout footer=new LinearLayout(a);root.addView(footer,-1,a.dp(52));
        TextView off=label(t("关闭动画","Off"),14),reset=label(t("推荐效果","Preset"),14),done=label(t("完成","Done"),15);
        off.setOnClickListener(v->select(0));done.setBackground(bg(accent,13));done.setTextColor(0xff0a1823);
        reset.setOnClickListener(v->{
            android.content.SharedPreferences.Editor edit=a.p.edit();
            for(int i=0;i<4;i++){sliders[i].setProgress(defaults[i]);edit.putInt(keys[i],defaults[i]);}
            edit.apply();select(preset());
        });
        done.setOnClickListener(v->dialog.dismiss());
        for(TextView v:new TextView[]{off,reset,done})footer.addView(v,cell());
        refresh();dialog.setContentView(root);dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.show();dialog.getWindow().setLayout(Math.min(dm.widthPixels*96/100,a.dp(wide?860:490)),Math.min(dm.heightPixels*9/10,a.dp(790)));
    }
    void select(int id){
        int palette=a.p.getInt("rim.style",0);
        if(palette==0)palette=a.p.getInt("rim.palette",8);
        android.content.SharedPreferences.Editor e=a.p.edit().putInt("rim.palette",palette);
        if(id!=BandPainter.mode(a.p))demoStart=android.os.SystemClock.uptimeMillis();
        if(id==0)e.putInt("rim.style",0);
        else e.putInt("rim.motion",id).putInt("rim.style",palette);
        e.apply();refresh();
    }
    void refresh(){
        int mode=BandPainter.mode(a.p),style=a.p.getInt("rim.style",0);
        if(style==0)style=a.p.getInt("rim.palette",8);
        if(Cabin.mode(a.p)!=0&&a.p.getInt("cabin.follow",1)==1)style=12;
        for(int i=0;i<rows.length;i++)rows[i].setVisibility((i>=13?2:i>=8?1:0)==group?View.VISIBLE:View.GONE);
        rimTab.setBackground(bg(group==2?0xff186459:0xff19283e,10));
        rideTab.setBackground(bg(group==1?0xff186459:0xff19283e,10));
        artTab.setBackground(bg(group==0?0xff186459:0xff19283e,10));
        title.setText(t("仪表动画  ·  ","Motion  ·  ")+names[mode]);
        for(int i=1;i<swatches.length;i++){
            int[] palette=LightBand.colors[i],colors=new int[palette.length];
            for(int k=0;k<colors.length;k++)colors[k]=i==12?a.accent():0xff000000|palette[k];
            GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);
            d.setCornerRadius(a.dp(12));if(i==style)d.setStroke(a.dp(3),Color.WHITE);
            swatches[i].setBackground(d);
        }
        for(int i=1;i<names.length;i++){
            GradientDrawable d=bg(i==mode?0xff18405a:0xff17293d,12);
            if(i==mode)d.setStroke(a.dp(2),accent);
            tiles[i].setBackground(d);tiles[i].getChildAt(0).invalidate();
            ((TextView)tiles[i].getChildAt(1)).setText((i==mode?"✓  ":"")+names[i]);
        }
        preview.invalidate();a.stage.invalidate();
    }
    TextView label(String text,int size){
        TextView v=new TextView(a);v.setText(text);v.setTextSize(size);v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER);return v;
    }
    LinearLayout column(){LinearLayout v=new LinearLayout(a);v.setOrientation(1);return v;}
    LinearLayout.LayoutParams cell(){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);int m=a.dp(3);
        lp.setMargins(m,m,m,m);return lp;
    }
    GradientDrawable bg(int color,int r){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(a.dp(r));return d;
    }
}

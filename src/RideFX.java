package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

final class RideFX extends View {
    final Dashboard.Surface s;
    final RideAudio audio=new RideAudio(false);
    final BandPainter band=new BandPainter();
    boolean lit;
    float speed;
    RideFX(Dashboard.Surface surface){
        super(surface.getContext());s=surface;s.fx=this;
    }
    void update(float kmh){
        boolean was=lit;
        lit=s.p.getInt("rim.style",0)>0&&s.p.getInt("rim.level",LightBand.LEVEL)>0;
        speed=Float.isFinite(kmh)?max(0,kmh):0;
        boolean live=s.owner==null||s.owner.visible&&!s.owner.editor;
        if(live&&lit&&BandPainter.mode(s.p)>MotionArt.WASH){
            RideMeter meter=RideBook.get(getContext()).ride;
            long now=android.os.SystemClock.elapsedRealtime();
            band.sequence.observe(meter,meter.manual||(meter.ms>0&&!meter.expired(now)),now);
        }
        if(!audition&&live&&isShown())audio.update(s.p.getInt("motor.type",0),s.p.getInt("motor.volume",25),kmh);
        else audio.stop();
        if(lit||was)postInvalidateOnAnimation();
    }
    protected void onDetachedFromWindow(){audio.stop();super.onDetachedFromWindow();}
    protected void onWindowVisibilityChanged(int v){
        super.onWindowVisibilityChanged(v);if(v!=VISIBLE&&audio!=null)audio.stop();
    }
    protected void onDraw(Canvas c){
        Frost f=s.frost;
        if(!lit||f.gradient==null||f.width<1||f.height<1)return;
        c.save();
        if(s.owner!=null&&s.owner.editor)c.translate(s.left,s.top);
        c.clipRect(0,0,f.width,f.height);
        c.save();
        if(s.owner!=null&&s.owner.lab!=null)s.owner.lab.cut(c);
        f.backdrop(c,f.width,f.height,f.source,f.opacity,f.style);
        c.restore();
        if(s.owner!=null&&s.owner.lab!=null&&s.p.getBoolean("navFocus",false))s.owner.lab.cut(c);
        band.draw(c,f.width,f.height,s.p,s.accent(),speed);
        c.restore();
        if(band.moving&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(30);
    }
    static void options(Dashboard a,boolean sound){
        if(!sound){BandPicker.open(a);return;}
        String[] names=Lang.en?RideSynth.en:RideSynth.zh;
        String key="motor.type",amount="motor.volume";
        LinearLayout root=new LinearLayout(a);root.setOrientation(1);
        int pad=a.dp(12);root.setPadding(pad,pad,pad,pad);root.setBackgroundColor(0xff0c1a2a);
        RideAudio sample=new RideAudio(true);
        ThemeControls.range(a,root,amount,t("音效音量 %","Volume %"),0,100,a.p.getInt(amount,25),()->{});
        ((TextView)root.getChildAt(0)).setTextColor(Color.WHITE);
        TextView note=new TextView(a);note.setTextColor(0xffb4cddd);
        note.setText(t("点选即试听并保存 · 停车或失去速度信号后静音","Tap to audition and save. Silent at rest or without GPS."));
        root.addView(note);
        ScrollView scroll=new ScrollView(a);
        LinearLayout body=new LinearLayout(a);body.setOrientation(1);scroll.addView(body);
        root.addView(scroll,-1,Math.min(a.dp(375),a.getResources().getDisplayMetrics().heightPixels*40/100));
        TextView[] tiles=new TextView[names.length];
        Runnable mark=()->{
            for(int i=0;i<tiles.length;i++){
                boolean on=a.p.getInt(key,0)==i;
                tiles[i].setText((on?"✓  ":"")+names[i]);
                tiles[i].setTextColor(on?0xff071626:Color.WHITE);
                android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
                bg.setCornerRadius(a.dp(12));bg.setColor(on?0xff81ecde:0xff1a3046);
                tiles[i].setBackground(bg);
            }
        };
        LinearLayout row=null;
        for(int i=0;i<names.length;i++){
            if(i==0||i%2==1){
                if(i%6==1){
                    TextView cap=new TextView(a);cap.setTextColor(0xff94cbd8);cap.setGravity(Gravity.CENTER_VERTICAL);
                    cap.setText((Lang.en?new String[]{"Combustion","Electric","Sci-fi","Road & wind"}:new String[]{"燃油引擎","电驱马达","科幻推进","风噪与路感"})[i/6]);
                    body.addView(cap,-1,a.dp(34));
                }
                row=new LinearLayout(a);body.addView(row,-1,a.dp(54));
            }
            int id=i;TextView v=tiles[i]=new TextView(a);v.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);int g=a.dp(3);lp.setMargins(g,g,g,g);
            row.addView(v,lp);
            v.setOnClickListener(view->{a.put(key,id);mark.run();sample.update(id,a.p.getInt(amount,25),18);});
        }
        mark.run();
        if(a.stage.fx!=null){a.stage.fx.audition=true;a.stage.fx.audio.stop();}
        AlertDialog dialog=new AlertDialog.Builder(a).setView(root).setPositiveButton(t("完成","Done"),null).create();
        dialog.setOnDismissListener(d->{sample.stop();if(a.stage.fx!=null){a.stage.fx.audition=false;a.stage.invalidate();}});
        dialog.show();
    }
    boolean audition;
}

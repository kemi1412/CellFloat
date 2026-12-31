package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

final class RideLook {
    final RideLight state=new RideLight();
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    int strength;
    void update(SharedPreferences p,int accent,String[] fields,int sign){
        strength=p.getInt("light.level",60);
        state.update(p.getInt("light.mode",0),p.getInt("dialRange",120),100*p.getInt("light.watts",30),
            p.getInt("light.low",0),p.getInt("light.fast",0),sign,accent,fields);
    }
    void edges(Canvas c,float w,float h){
        if(state.level<=0||strength<=0)return;
        float d=Math.min(w,h),bottom=h*.88f,top=bottom-h*.76f*state.level;
        int color=state.color;
        pen.setStyle(Paint.Style.FILL);
        for(int i=0;i<2;i++){
            c.save();
            if(i==1)c.scale(-1,1,w*.5f,0);
            pen.setShader(new LinearGradient(0,0,d*.065f,0,FloatSkin.alpha(color,strength),color&0xffffff,Shader.TileMode.CLAMP));
            c.drawRect(0,top,d*.065f,bottom,pen);pen.setShader(null);
            pen.setColor(FloatSkin.alpha(color,strength*235/100));
            c.drawRoundRect(d*.004f,top,d*.011f,bottom,d*.004f,d*.004f,pen);
            c.restore();
        }
    }
    void outline(Canvas c,RectF r,float radius,int id){
        if(!(id==2&&state.low||id==8&&state.fast))return;
        pen.setColor(id==2?RideLight.LOW:RideLight.FAST);pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeWidth(Math.max(3,Math.min(r.width(),r.height())*.056f));
        c.drawRoundRect(r,radius,radius,pen);
    }
    static void options(Dashboard a){
        LinearLayout box=new LinearLayout(a);box.setOrientation(1);box.setPadding(a.dp(18),a.dp(10),a.dp(18),a.dp(8));
        RadioGroup group=new RadioGroup(a);group.setOrientation(0);
        String[] modes={t("关闭","Off"),t("跟随速度","Speed"),t("跟随功率","Power")};
        for(int i=0;i<3;i++){
            RadioButton b=new RadioButton(a);b.setText(modes[i]);b.setId(View.generateViewId());
            group.addView(b,new RadioGroup.LayoutParams(0,a.dp(48),1));
            b.setChecked(i==a.p.getInt("light.mode",0));
        }
        group.setOnCheckedChangeListener((g,id)->a.put("light.mode",g.indexOfChild(g.findViewById(id))));
        box.addView(group);
        TextView note=new TextView(a);
        note.setText(t("灯带高度跟随读数。功率方向未确认时使用主题色，确认后橙色输出、青色回充。提醒设为 0 时关闭，始终显示真实车速。","Height follows readings. After polarity setup, orange is output and teal is input. Set alerts to zero to disable."));
        box.addView(note);
        String[] labels={t("灯带亮度 %","Intensity %"),t("功率满格 × 100 W","Power scale × 100 W"),t("低电量提醒 %","Low battery %"),t("速度提醒 km/h","Speed alert km/h")};
        String[] keys={"light.level","light.watts","light.low","light.fast"};
        int[] defaults={60,30,0,0};
        for(int i=0;i<keys.length;i++){
            int[] range=ThemeFile.range(keys[i]);
            ThemeControls.range(a,box,keys[i],labels[i],range[0],range[1],a.p.getInt(keys[i],defaults[i]),()->{});
        }
        ScrollView scroll=new ScrollView(a);scroll.addView(box);
        new AlertDialog.Builder(a).setTitle(t("骑行联动","Ride indicators")).setView(scroll)
            .setPositiveButton(t("完成","Done"),null)
            .setNeutralButton(t("关闭联动","Disable"),(d,i)->{a.put(keys[2],0);a.put(keys[3],0);a.put("light.mode",0);}).show();
    }
    static void brightness(Dashboard a){
        float value=a.p.getInt("live.brightness",0);
        WindowManager.LayoutParams lp=a.getWindow().getAttributes();
        lp.screenBrightness=value==0?-1f:Math.max(.08f,value/100f);
        a.getWindow().setAttributes(lp);
    }
    static void lightDialog(Dashboard a){
        LinearLayout box=new LinearLayout(a);box.setOrientation(1);int d=a.dp(16);box.setPadding(d,d,d,d);
        ThemeControls.range(a,box,"live.brightness",t("亮度 % · 0 跟随系统","Brightness % · 0 auto"),0,100,
            a.p.getInt("live.brightness",0),()->brightness(a));
        new AlertDialog.Builder(a).setView(box).setTitle(t("仅调整实况仪表亮度","Live dashboard only"))
            .setNeutralButton(t("跟随系统","Auto"),(d0,i)->{a.put("live.brightness",0);brightness(a);})
            .setPositiveButton(android.R.string.ok,null).show();
    }
}

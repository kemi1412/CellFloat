package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Group style settings. The four optional private photo slots are device-local. */
final class OrbitEditor {
    final Main a;
    final RideSheet sheet;
    final String key;
    final PlacementPreview preview;
    final LinearLayout detail;
    final LinearLayout slots;
    final TextView[] labels=new TextView[4];
    final View[] icons=new View[4];
    final AlertDialog dialog;
    OrbitEditor(Main host){
        a=host;key=a.groupPrefix();sheet=new RideSheet(a,a.dark);
        preview=new PlacementPreview(a);
        sheet.body.addView(preview,-1,a.dp(188));
        Switch enabled=a.toggle(t("星轨玻璃布局","Orbit glass layout"));enabled.setChecked(OrbitArt.modern(a.prefs));
        sheet.add(sheet.body,enabled);
        detail=a.box(false);sheet.body.addView(detail,-1,-2);
        detail.setVisibility(enabled.isChecked()?View.VISIBLE:View.GONE);
        enabled.setOnClickListener(v->{
            a.prefs.edit().putBoolean(key+"orbitGlass",enabled.isChecked()).apply();
            detail.setVisibility(enabled.isChecked()?View.VISIBLE:View.GONE);refresh();
        });
        slots=a.box(false);
        Switch night=a.toggle(t("夜航配色","Night palette"));night.setChecked(a.prefs.getBoolean(key+"orbitNight",true));
        night.setOnClickListener(v->{a.prefs.edit().putBoolean(key+"orbitNight",night.isChecked()).apply();refresh();});sheet.add(detail,night);
        slots.setPadding(0,a.dp(4),0,a.dp(4));detail.addView(slots,-1,-2);
        range(t("装饰球数量","Orb count"),"orbitCount",0,4,OrbitArt.count(a.prefs),"");
        range(t("球体大小","Orb size"),"orbitSize",25,95,OrbitArt.diameter(a.prefs),"%");
        range(t("装饰不透明度","Orb opacity"),"orbitAlpha",12,85,OrbitArt.opacity(a.prefs),"%");
        range(t("环绕角度","Orbit angle"),"orbitPhase",0,359,OrbitArt.phase(a.prefs),"°");
        range(t("主读数放大 · 环形与弧形","Lead size · radial layouts"),"orbitLead",100,170,OrbitArt.emphasis(a.prefs),"%");
        for(int j=0;j<4;j++){
            final int i=j;LinearLayout row=a.box(true);row.setMinimumHeight(a.dp(58));
            row.setBackground(sheet.background(sheet.divider));row.setFocusable(true);row.setPadding(a.dp(8),0,a.dp(10),0);
            icons[i]=new View(a){final Paint pen=new Paint(3);protected void onDraw(Canvas c){
                float z=getWidth()/100f;c.save();c.scale(z,z);OrbitArt.draw(this,c,pen,a.prefs,i,OrbitArt.kind(a.prefs,i),OrbitArt.hue(a.prefs,i));c.restore();
            }};
            row.addView(icons[i],a.dp(44),a.dp(44));labels[i]=sheet.text("",sheet.ink,14,true);a.split(row,labels[i],10);
            row.addView(sheet.text("›",sheet.accent,22,false));row.setOnClickListener(v->choose(i));sheet.add(slots,row);
        }
        sheet.note(detail,t("点每颗球换图或配色。空心环会优先把第 1 颗放在中心。照片仅存本机，同编号照片跨组共用。空间不足时减少装饰，锁屏隐藏。","Tap to edit. Ring centres orb 1 when space allows. Photo slots are local and shared across groups. Orbs yield to readings and hide on lock."));
        sheet.add(detail,sheet.action(t("恢复星轨参数","Reset orbit style"),false,v->{
            android.content.SharedPreferences.Editor e=a.prefs.edit().remove(key+"orbitNight");
            for(String k:new String[]{"orbitCount","orbitSize","orbitAlpha","orbitPhase","orbitLead"})e.remove(key+k);
            for(int j=0;j<4;j++)e.remove(key+"orbitArt"+j).remove(key+"orbitHue"+j);
            e.apply();a.preview();reopen();
        }));
        sheet.note(sheet.body,t("关闭星轨可用原来的主题、形状和手动位置。","Turn off Orbit to use the original style and positions."));
        dialog=sheet.dialog(t("星轨与装饰球","Orbit & decorations"));
        dialog.setButton(AlertDialog.BUTTON_POSITIVE,t("完成","Done"),(d,i)->{});
        a.orbitEditor=this;
        dialog.setOnDismissListener(d->{if(a.orbitEditor==this)a.orbitEditor=null;});
        dialog.show();a.bringForward(dialog);redraw();
    }
    private void reopen(){dialog.dismiss();new OrbitEditor(a);}
    void redraw(){
        preview.invalidate();int count=OrbitArt.count(a.prefs);
        for(int i=0;i<4;i++){
            slots.getChildAt(i).setVisibility(i<count?View.VISIBLE:View.GONE);
            labels[i].setText((i+1)+"   "+OrbitArt.names()[OrbitArt.kind(a.prefs,i)]);icons[i].invalidate();
        }
    }
    private void refresh(){a.preview();}
    private void range(String title,String name,int lo,int hi,int initial,String suffix){
        TextView caption=sheet.text(title+"   "+initial+suffix,sheet.ink,14,false);sheet.add(detail,caption);
        SeekBar seek=new SeekBar(a);seek.setContentDescription(title);seek.setMax(hi-lo);seek.setProgress(initial-lo);
        detail.addView(seek,-1,a.dp(48));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int n,boolean user){if(user){
                caption.setText(title+"   "+(n+lo)+suffix);a.prefs.edit().putInt(key+name,n+lo).apply();redraw();
                a.overlaySample.invalidate();a.placement.invalidate();
            }}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){refresh();}
        });
    }
    void choose(int i){
        RideSheet picker=new RideSheet(a,a.dark);String[] names=OrbitArt.names();
        AlertDialog d=picker.dialog(t("装饰球 ","Orb ")+(i+1));
        boolean has=a.prefs.contains("image"+(11+i));
        for(int j=0;j<names.length;j++){
            int kind=j;boolean selected=OrbitArt.kind(a.prefs,i)==j;
            LinearLayout row=a.box(true);row.setMinimumHeight(a.dp(50));row.setFocusable(true);row.setSelected(selected);
            row.setBackground(picker.background(selected?picker.divider:0));
            row.addView(new View(a){final Paint p=new Paint(3);protected void onDraw(Canvas c){
                c.save();c.scale(getWidth()/100f,getHeight()/100f);OrbitArt.draw(this,c,p,a.prefs,i,kind,OrbitArt.hue(a.prefs,i));c.restore();
            }},a.dp(44),a.dp(44));
            a.split(row,picker.text(names[j]+(selected?"   ✓":""),selected?picker.accent:picker.ink,15,selected),12);
            row.setOnClickListener(v->{
                d.dismiss();if(kind==OrbitArt.PHOTO&&!has){a.appearance.pickOrbit(i);return;}
                a.prefs.edit().putInt(key+"orbitArt"+i,kind).apply();refresh();
            });picker.body.addView(row,-1,-2);
        }
        if(has){picker.add(picker.body,picker.action(t("更换本机照片","Replace local photo"),false,v->{d.dismiss();a.appearance.pickOrbit(i);}));
            picker.add(picker.body,picker.action(t("移除本机照片","Remove local photo"),false,v->new AlertDialog.Builder(a).setMessage(t("移除所有组共用的这张照片？原图不受影响。","Remove this shared copy? The original stays untouched."))
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(m,n)->{d.dismiss();a.prefs.edit().putInt(key+"orbitArt"+i,0).apply();a.appearance.clearOrbit(i);}).show()));}
        picker.section(i==0?t("球色与主读数点缀","Orb & dial accent"):t("球色","Orb colour"));
        LinearLayout colors=a.box(true);picker.body.addView(colors,-1,-2);
        String[] colorNames={t("薄荷","Mint"),t("冰蓝","Ice"),t("紫罗兰","Violet"),t("樱粉","Pink"),t("琥珀","Amber")};
        for(int j=0;j<OrbitArt.hues.length;j++){
            int hue=j;boolean on=OrbitArt.hue(a.prefs,i)==OrbitArt.hues[j];
            TextView v=picker.text(on?"◉":"●",OrbitArt.hues[j],25,false);v.setGravity(Gravity.CENTER);v.setContentDescription(colorNames[j]);v.setSelected(on);v.setFocusable(true);
            v.setBackground(picker.background(0xff162c43));v.setOnClickListener(view->{a.prefs.edit().putInt(key+"orbitHue"+i,hue).apply();refresh();d.dismiss();});
            colors.addView(v,new LinearLayout.LayoutParams(0,a.dp(48),1));
        }
        d.setButton(AlertDialog.BUTTON_NEGATIVE,t("返回","Back"),(m,n)->{});d.show();
    }
}

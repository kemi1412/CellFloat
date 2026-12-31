package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.graphics.Color;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

final class ThemeControls {
    static void range(Dashboard a,LinearLayout root,String key,String label,int min,int max,int value,Runnable redraw){
        TextView caption=new TextView(a);caption.setText(label+"   "+value);root.addView(caption);
        SeekBar slider=new SeekBar(a);slider.setMax(max-min);slider.setProgress(value-min);
        root.addView(slider,-1,a.dp(42));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int n,boolean user){
                if(!user)return;
                a.put(key,n+min);caption.setText(label+"   "+(n+min));redraw.run();
            }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
    }
    static void spacing(Dashboard a){
        LinearLayout box=new LinearLayout(a);box.setOrientation(1);box.setPadding(a.dp(18),a.dp(12),a.dp(18),0);
        range(a,box,"diy.margin",t("外边距 %","Outer margin %"),0,200,a.p.getInt("diy.margin",100),()->{});
        range(a,box,"diy.gap",t("卡片间隔 %","Card gap %"),0,200,a.p.getInt("diy.gap",100),()->{});
        new AlertDialog.Builder(a).setTitle(t("仪表留白","Spacing")).setView(box)
            .setNeutralButton(t("恢复默认","Reset"),(d,i)->{a.put("diy.margin",100);a.put("diy.gap",100);})
            .setPositiveButton(t("完成","Done"),null).show();
    }
    static void card(Dashboard a,LinearLayout body,int id,Runnable redraw){
        String prefix=Frost.prefix(id);
        for(String k:new String[]{"end","line"}){
            LinearLayout row=new LinearLayout(a);body.addView(row);
            EditText color=new EditText(a);color.setSingleLine();color.setHint("#RRGGBB");
            int saved=Frost.option(a.p,id,k,0);
            if(saved!=0)color.setText(String.format(java.util.Locale.US,"#%06X",saved&0xffffff));
            row.addView(color,new LinearLayout.LayoutParams(0,a.dp(48),1));
            a.bar(row,a.button(k.equals("end")?t("渐变终色","End color"):t("描边颜色","Edge color"),v->{
                String hex=color.getText().toString().trim();
                if(!hex.matches("#[0-9A-Fa-f]{6}")){color.setError("#RRGGBB");return;}
                a.put(prefix+k,Color.parseColor(hex));redraw.run();
            }));
        }
        String[] labels=Lang.en?new String[]{"Corner radius %","Stroke %","Stroke opacity %","Highlight %","Gradient angle °","Gradient strength %","Content scale %","Horizontal shift %","Vertical shift %","Content tilt °","Show title","Show unit"}:
            new String[]{"圆角 %","描边粗细 %","描边不透明度 %","玻璃高光 %","渐变方向 °","渐变强度 %","表内内容缩放 %","内容水平偏移 %","内容垂直偏移 %","内容倾角 °","显示标题","显示单位"};
        for(int i=0;i<ThemeFile.tuning.length;i++){
            String k=ThemeFile.tuning[i];int n=Frost.option(a.p,id,k,ThemeFile.defaults[i]);
            if(ThemeFile.max[i]==1){
                Switch toggle=new Switch(a);toggle.setText(labels[i]);toggle.setChecked(n!=0);
                toggle.setOnClickListener(v->{a.put(prefix+k,toggle.isChecked()?1:0);redraw.run();});
                body.addView(toggle,-1,a.dp(46));
            }else range(a,body,prefix+k,labels[i],ThemeFile.min[i],ThemeFile.max[i],n,redraw);
        }
    }
}

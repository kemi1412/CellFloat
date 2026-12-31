package cn.cellfloat.monitor;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** A local draft. Only Apply commits the style and scale together. */
final class DialPicker {
    final Dashboard a;
    final int accent,background,ink;
    final String[] names=Lang.en?SpeedDial.EN:SpeedDial.ZH;
    final LinearLayout[] cards=new LinearLayout[names.length];
    final TextView[] labels=new TextView[names.length],limits=new TextView[3];
    final int[] scales={60,120,180};
    final TextView title;
    final Sample preview;
    int mode,range;
    String reading="36.8";

    DialPicker(Dashboard host){
        a=host;
        mode=Math.max(0,Math.min(SpeedDial.LAST,a.p.getInt(Cabin.dialKey(a.p),0)));
        range=a.p.getInt("dialRange",120);
        accent=FloatSkin.light(a.accent())?a.accent():0xff85e4ff;
        ink=a.p.getInt(a.key(8)+"ink",a.accent());
        background=Cabin.mode(a.p)!=0?CabinArt.dark[Cabin.mode(a.p)]:Frost.option(a.p,8,"color",Cluster.base[a.theme]);
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        LinearLayout root=column();
        root.setBackground(surface(0xff091624,22,false));
        int p=a.dp(12),gap=a.dp(4);
        root.setPadding(p,p,p,p);
        android.util.DisplayMetrics dm=a.getResources().getDisplayMetrics();
        boolean wide=dm.widthPixels>dm.heightPixels&&dm.widthPixels>=a.dp(520);
        int height=Math.min(dm.heightPixels*88/100,a.dp(wide?510:800));
        LinearLayout body=new LinearLayout(a);
        body.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=column();
        ScrollView left=new ScrollView(a);
        left.addView(controls);
        left.setFillViewport(true);
        body.addView(left,wide?new LinearLayout.LayoutParams(0,-1,.88f):
            new LinearLayout.LayoutParams(-1,Math.min(height*48/100,a.dp(294))));
        title=text(16);
        controls.addView(title,-1,a.dp(34));
        preview=new Sample(-1);
        controls.addView(preview,new LinearLayout.LayoutParams(-1,0,1));
        preview.setMinimumHeight(a.dp(86));
        LinearLayout speed=new LinearLayout(a);
        controls.addView(speed,-1,a.dp(42));
        TextView example=text(12);
        example.setText(t("示例速度","Sample"));
        speed.addView(example,-2,-1);
        SeekBar seek=new SeekBar(a);
        seek.setMax(1800);seek.setProgress(368);
        seek.setContentDescription(example.getText());
        seek.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
        seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        speed.addView(seek,new LinearLayout.LayoutParams(0,-1,1));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int n,boolean user){
                reading=(n/10)+"."+(n%10);
                preview.invalidate();
            }
        });
        LinearLayout row=new LinearLayout(a);
        controls.addView(row,-1,a.dp(42));
        TextView scale=text(12);scale.setText(t("量程","Scale")+"  km/h ");
        row.addView(scale,-2,-1);
        for(int i=0;i<3;i++){
            int value=scales[i];
            TextView item=limits[i]=text(14);
            item.setText(""+value);
            item.setOnClickListener(v->{range=value;refresh();});
            row.addView(item,cell());
        }
        ScrollView scroll=new ScrollView(a);
        body.addView(scroll,wide?new LinearLayout.LayoutParams(0,-1,1):
            new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout list=column();
        scroll.addView(list);
        list.setPadding(wide?gap:0,gap,0,gap);
        for(int i=0;i<names.length;i++){
            if(i%2==0){
                row=new LinearLayout(a);
                list.addView(row,-1,a.dp(116));
            }
            int id=i;
            LinearLayout tile=cards[i]=column();
            tile.setPadding(gap,gap,gap,0);
            tile.addView(new Sample(id),new LinearLayout.LayoutParams(-1,0,1));
            tile.addView(labels[id]=text(13),-1,a.dp(29));
            tile.setOnClickListener(v->{mode=id;refresh();});
            row.addView(tile,cell());
        }
        if(names.length%2==1)row.addView(new Space(a),cell());
        LinearLayout actions=new LinearLayout(a);
        root.addView(actions,-1,a.dp(52));
        TextView cancel=text(15),apply=text(15);
        cancel.setText(t("取消","Cancel"));
        cancel.setOnClickListener(v->dialog.dismiss());
        apply.setText(t("应用","Apply"));
        apply.setBackground(surface(accent,14,false));apply.setTextColor(0xff081628);
        apply.setOnClickListener(v->{
            a.p.edit().putInt(Cabin.dialKey(a.p),mode).putInt("dialRange",range).apply();
            a.stage.invalidate();dialog.dismiss();
        });
        TextView settings=text(13);settings.setText(t("布局优先级","Priorities"));
        settings.setOnClickListener(v->DialFlow.settings(a));
        actions.addView(cancel,cell());actions.addView(settings,cell());actions.addView(apply,cell());
        refresh();
        dialog.setContentView(root);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.show();
        dialog.getWindow().setLayout(Math.min(dm.widthPixels*96/100,a.dp(wide?860:480)),height);
        scroll.post(()->scroll.scrollTo(0,Math.max(0,mode/2*a.dp(116)-scroll.getHeight()/2+a.dp(58))));
    }

    void refresh(){
        title.setText(t("速度表","Speed dial")+"   ·   "+names[mode]);
        preview.invalidate();
        for(int i=0;i<cards.length;i++){
            boolean on=i==mode;
            cards[i].setSelected(on);
            cards[i].setBackground(surface(on?0xff1b3747:0xff102236,14,on));
            cards[i].getChildAt(0).invalidate();
            labels[i].setText((on?"✓  ":"")+names[i]);
            labels[i].setTextColor(on?accent:0xffc3d5e5);
        }
        for(int i=0;i<3;i++){
            boolean on=scales[i]==range;
            limits[i].setSelected(on);
            limits[i].setBackground(surface(on?accent:0xff182e42,11,false));
            limits[i].setTextColor(on?0xff091624:Color.WHITE);
        }
    }
    final class Sample extends View {
        final int id;
        final Dashboard.Stage.Instrument face=a.stage.new Instrument();
        Sample(int which){
            super(DialPicker.this.a);id=which;
            setBackground(surface(background,10,false));setClipToOutline(true);
        }
        protected void onDraw(Canvas c){
            int style=id<0?mode:id,w=getWidth(),h=getHeight();
            String s=id<0?reading:""+(range*3/5)+".0";
            face.c=c;
            if(style>0)SpeedDial.draw(face,style,range,a.label(8),s,"km/h",w,h,ink,a.dialText());
            else if(Cabin.mode(a.p)!=0)CabinArt.dial(face,Cabin.mode(a.p),a.label(8),s,"km/h",w,h,accent,CabinArt.WHITE,range,CabinArt.ratio(s,range));
            else if(a.theme==SkyLayout.ID)a.stage.sky.draw(c,0,8,a.label(8),s,"km/h",w,h,ink);
            else face.draw(a.theme,0,8,a.label(8),s,"km/h",w,h,ink);
            face.c=null;
        }
    }
    LinearLayout.LayoutParams cell(){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
        int m=a.dp(3);lp.setMargins(m,m,m,m);return lp;
    }
    LinearLayout column(){
        LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    TextView text(int size){
        TextView v=new TextView(a);v.setTextSize(size);v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER);v.setSingleLine();return v;
    }
    GradientDrawable surface(int color,int radius,boolean border){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(a.dp(radius));
        if(border)d.setStroke(a.dp(2),accent);return d;
    }
}

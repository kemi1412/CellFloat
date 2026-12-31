package cn.cellfloat.monitor;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Only the main preview animates. The tiles use still illustrations. */
final class EffectPicker {
    final Dashboard host;
    final DashEffects sample;
    final int tint;
    final Tile[] tiles=new Tile[16];
    final String[] names=Lang.en?DashEffects.en:DashEffects.zh;
    final TextView title;
    EffectPicker(Dashboard a){
        host=a;sample=new DashEffects(a,true);
        tint=FloatSkin.light(a.accent())?a.accent():0xff86dbff;
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        LinearLayout root=column();int pad=a.dp(12);root.setPadding(pad,pad,pad,pad);
        root.setBackground(surface(0xff0b192a,22));
        int width=a.getResources().getDisplayMetrics().widthPixels,height=a.getResources().getDisplayMetrics().heightPixels;
        boolean wide=width>=a.dp(570)&&width>height;
        LinearLayout content=new LinearLayout(a);content.setOrientation(wide?0:1);
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout preview=column();
        content.addView(preview,wide?new LinearLayout.LayoutParams(0,-1,.8f):new LinearLayout.LayoutParams(-1,-2));
        title=text("",16,Color.WHITE);preview.addView(title,-1,a.dp(36));
        FrameLayout scene=new FrameLayout(a);
        scene.setBackground(surface(0xff18334b,15));scene.setClipToOutline(true);scene.addView(sample,-1,-1);
        preview.addView(scene,wide?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(-1,Math.min(a.dp(118),height/6)));
        ScrollView scroll=new ScrollView(a);
        content.addView(scroll,wide?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=column();scroll.addView(body);body.setPadding(wide?a.dp(8):0,a.dp(6),0,0);
        for(int row=0;row<4;row++){
            LinearLayout strip=new LinearLayout(a);body.addView(strip,-1,a.dp(69));
            for(int j=0;j<4;j++){
                int mode=4*row+j;
                Tile tile=tiles[mode]=new Tile(mode);
                tile.setContentDescription(names[mode]);tile.setOnClickListener(v->choose(mode));
                strip.addView(tile,new LinearLayout.LayoutParams(0,-1,1));
            }
        }
        choose(sample.mode);
        sample.slider(body,t("密度","Density"),25,160,sample.density,0);
        sample.slider(body,t("速度","Speed"),30,180,sample.speed,1);
        sample.slider(body,t("不透明度","Opacity"),15,100,sample.opacity,2);
        CheckBox avoid=new CheckBox(a);avoid.setText(t("避开仪表数据卡片","Keep cards clear"));avoid.setTextColor(Color.WHITE);
        avoid.setChecked(sample.clear);body.addView(avoid,-1,a.dp(46));
        LinearLayout footer=new LinearLayout(a);root.addView(footer,-1,a.dp(46));
        TextView cancel=text(t("取消","Cancel"),15,0xffaec3d6),apply=text(t("应用","Apply"),15,0xff081927);
        apply.setBackground(surface(tint,16));
        cancel.setOnClickListener(v->dialog.dismiss());
        apply.setOnClickListener(v->{sample.clear=avoid.isChecked();sample.save();dialog.dismiss();});
        footer.addView(cancel,new LinearLayout.LayoutParams(0,-1,1));footer.addView(apply,new LinearLayout.LayoutParams(0,-1,1));
        dialog.setContentView(root);Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));dialog.show();
        window.setLayout(Math.min(width-a.dp(16),a.dp(wide?780:440)),Math.min(height-a.dp(32),a.dp(730)));
    }
    LinearLayout column(){LinearLayout v=new LinearLayout(host);v.setOrientation(1);return v;}
    GradientDrawable surface(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(host.dp(radius));return d;
    }
    TextView text(String s,int size,int color){
        TextView t=new TextView(host);t.setGravity(Gravity.CENTER);t.setTextSize(size);t.setTextColor(color);t.setText(s);return t;
    }
    void choose(int mode){
        sample.mode=mode;sample.seconds=0;sample.previous=0;sample.invalidate();
        title.setText(t("全屏特效","Effects")+"   ·   "+names[mode]);
        for(Tile tile:tiles){tile.setSelected(tile.id==mode);tile.invalidate();}
    }
    final class Tile extends View {
        final int id;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Tile(int mode){super(EffectPicker.this.host);id=mode;p.setStrokeCap(Paint.Cap.ROUND);}
        void line(Canvas c,float x,float y,float xx,float yy){c.drawLine(x,y,xx,yy,p);}
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),u=Math.min(w/68,h/69);
            p.setStyle(Paint.Style.FILL);p.setColor(isSelected()?0xff203d50:0xff12283d);
            c.drawRoundRect(3*u,3*u,w-3*u,h-3*u,12*u,12*u,p);
            if(isSelected()){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f*u);p.setColor(tint);
                c.drawRoundRect(3*u,3*u,w-3*u,h-3*u,12*u,12*u,p);
                line(c,w-17*u,13*u,w-14*u,16*u);line(c,w-14*u,16*u,w-9*u,10*u);
            }
            p.setStyle(Paint.Style.FILL);p.setColor(isSelected()?tint:0xffe1edf9);p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(12*u);float length=p.measureText(names[id]);
            if(length>w-10*u)p.setTextSize(p.getTextSize()*(w-10*u)/length);
            c.drawText(names[id],w/2,h-11*u,p);
            c.save();c.translate(w/2,h*.36f);c.scale(u,u);p.setColor(0xffa4eaff);p.setStrokeWidth(1.6f);
            switch(id){
            case 0:p.setStyle(Paint.Style.STROKE);c.drawCircle(0,0,11,p);line(c,-8,8,8,-8);break;
            case 1:for(int i=-2;i<=2;i++)line(c,i*6+2,-12+4*(i&1),i*6-3,7+5*(i&1));break;
            case 2:for(int i=0;i<6;i++){line(c,0,0,0,-13);line(c,-4,-10,0,-6);line(c,4,-10,0,-6);c.rotate(60);}break;
            case 3:p.setColor(0xffff7347);c.rotate(21);c.scale(14,14);c.drawPath(sample.maple,p);p.setStrokeWidth(.11f);line(c,0,0,0,1);break;
            case 4:p.setColor(0xffffa8cc);for(int i=0;i<5;i++){c.save();c.translate(0,-7);c.scale(7,8);c.drawPath(sample.petal,p);c.restore();c.rotate(72);}p.setColor(0xffffe598);c.drawCircle(0,0,3,p);break;
            case 5:p.setColor(0xfffff3cd);line(c,0,-3,-6,13);p.setStrokeWidth(.85f);
                for(int i=-6;i<=6;i++){float x=12*DashEffects.sin(i*.22f),y=-2-11*DashEffects.cos(i*.22f);line(c,0,-2,x,y);c.drawCircle(x,y,1.15f,p);}break;
            case 6:p.setStyle(Paint.Style.STROKE);c.drawCircle(-5,3,10,p);c.drawCircle(9,-7,5,p);p.setStyle(Paint.Style.FILL);c.drawCircle(-9,-1,2,p);break;
            case 7:p.setColor(0xffff9355);c.scale(13,13);c.drawPath(sample.tail,p);c.drawOval(-.9f,-.54f,1,.54f,p);p.setColor(Color.WHITE);c.drawOval(-.3f,-.51f,.12f,.51f,p);p.setColor(0xff0c2335);c.drawCircle(.65f,-.1f,.1f,p);break;
            case 8:c.rotate(-42);p.setColor(0xffa8dd65);c.scale(16,16);c.drawPath(sample.leaf,p);p.setColor(0xff567434);p.setStrokeWidth(.07f);line(c,-1,0,.7f,0);break;
            case 9:for(int i=0;i<14;i++){p.setColor(DashEffects.fireworks[i%7]);line(c,0,-4,0,-10);c.drawCircle(0,-14,1,p);c.rotate(360f/14);}break;
            case 10:for(int i=-1;i<=1;i++){int y=i==0?-5:5;p.setColor(0x44dfff6a);c.drawCircle(i*11,y,7,p);p.setColor(0xffe8ff95);c.drawCircle(i*11,y,2.5f,p);}break;
            case 11:for(int i=-1;i<=1;i++){line(c,i*10-9,-10,i*10+6,7);c.drawCircle(i*10+6,7,2,p);}break;
            case 12:for(int i=0;i<2;i++){p.setColor(0xff9e9aff);c.drawOval(0,-12,13,3,p);p.setColor(0xffff95c3);c.drawOval(0,0,10,11,p);c.scale(-1,1);}break;
            case 13:p.setStyle(Paint.Style.STROKE);for(int i=1;i<=3;i++)c.drawOval(-6*i,-3*i,6*i,3*i,p);break;
            case 14:p.setColor(0xffffe6ac);for(int i=0;i<4;i++){line(c,0,0,0,-14);c.drawOval(-2.5f,-9,2.5f,2,p);c.rotate(90);}break;
            case 15:p.setColor(0xffff7543);c.drawRoundRect(-9,-12,9,10,5,5,p);p.setColor(0xffffde78);c.drawOval(-5,-5,5,11,p);line(c,-6,13,6,13);break;
            }
            c.restore();
        }
    }
}

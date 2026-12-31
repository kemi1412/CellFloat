package cn.cellfloat.monitor;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

final class Cabin {
    static int mode(SharedPreferences p){return p.getInt("cockpit",0);}
    static int tone(SharedPreferences p){
        return p.getInt("photoTheme",-1)>=0?p.getInt("photoAccent",CabinArt.tones[mode(p)]):CabinArt.tones[mode(p)];
    }
    static String dialKey(SharedPreferences p){return mode(p)==0?"speedDial":"cabinDial."+mode(p);}
    static String[] names(){
        return Lang.en?new String[]{"Classic","Cherry dusk","Night sprint","Aurora wings"}:
            new String[]{"经典仪表","樱落暮光","霓虹竞速","极光双翼"};
    }
    static void choose(Dashboard a){
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        ScrollView scroll=new ScrollView(a);LinearLayout body=new LinearLayout(a);
        body.setOrientation(1);body.setPadding(a.dp(15),a.dp(12),a.dp(15),a.dp(16));
        scroll.addView(body);scroll.setBackgroundColor(0xff0a1221);
        TextView heading=new TextView(a);heading.setText(t("座舱样式  ·  点选应用","Cockpit  ·  Tap to apply"));
        heading.setTextSize(19);heading.setTextColor(Color.WHITE);body.addView(heading,-1,a.dp(44));
        for(int i=1;i<=4;i++){
            int id=i%4,accent=id==0?0xff82ebd6:CabinArt.tones[id];
            boolean on=mode(a.p)==id;
            LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{CabinArt.mix(0xff0d1525,accent,.22f),0xff101828});
            bg.setCornerRadius(a.dp(16));if(on)bg.setStroke(a.dp(2),accent);row.setBackground(bg);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,a.dp(id==0?64:112));lp.bottomMargin=a.dp(9);
            body.addView(row,lp);
            if(id>0)row.addView(new View(a){
                final Dashboard.Stage.Instrument face=a.stage.new Instrument();
                protected void onDraw(Canvas c){
                    face.c=c;CabinArt.dial(face,id,"GPS","36.8","km/h",getWidth(),getHeight(),accent,Color.WHITE,120,.307f);face.c=null;
                }
            },new LinearLayout.LayoutParams(0,a.dp(98),1));
            TextView text=new TextView(a);text.setText((on?"✓  ":"")+names()[id]);text.setTextColor(accent);
            text.setGravity(Gravity.CENTER);text.setTextSize(17);row.addView(text,new LinearLayout.LayoutParams(0,-1,1));
            row.setOnClickListener(v->{
                a.stage.flow.cancel();a.p.edit().putInt("cockpit",id).apply();
                a.stage.invalidate();Motion.swap(a.stage);
                if(a.panels!=null)a.panels.restyle();
                dialog.dismiss();
            });
        }
        dialog.setContentView(scroll);dialog.show();
        dialog.getWindow().setLayout(min(a.dp(450),a.getResources().getDisplayMetrics().widthPixels*94/100),-2);
    }

    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF bounds=new RectF();
    private float trail=-1;
    private int lastTheme;
    private long last;
    float trace(Dashboard.Surface s,String value,int scale){
        float target=CabinArt.ratio(value,scale);
        long now=SystemClock.uptimeMillis();
        int theme=mode(s.p);
        if(target<0||trail<0||now-last>1400||lastTheme!=theme||!Motion.enabled())trail=target;
        else{
            float dt=min(120,now-last);
            float tau=theme==1?112:theme==2?64:156;
            trail+=(target-trail)*(1-(float)exp(-dt/tau));
            if(abs(trail-target)>.0015f)s.postInvalidateDelayed(30);else trail=target;
        }
        lastTheme=theme;last=now;return trail;
    }
    private int entering;
    private long began;
    // A brief reflection outside the scale. It never supplies a speed or simulates a reading.
    void welcome(Dashboard.Surface s,Cluster.Face f,int mode,float w,float h,int accent,long now){
        if(entering!=mode){began=now;entering=mode;}
        if(!Motion.enabled()||now-began>=920||!s.isShown())return;
        float t=(now-began)/920f;
        float phase=t*t*(3-2*t);
        int color=f.tint(accent,round(145*(float)sin(PI*t)));
        if(mode==1){
            float radius=min(w*.465f,h*.54f);
            f.arc(w*.5f,h*.55f,radius*.989f,142+phase*222,34,radius*.06f,color);
        }else if(mode==2){
            float x=w*(.08f+.84f*phase);
            f.stroke(x-.05f*w,.902f*h,x+.05f*w,.902f*h,.015f*h,color);
        }else{
            float y=h*(.84f-.64f*phase);
            for(int sign=-1;sign<=1;sign+=2){
                float x=w*(.5f+sign*.36f);
                f.stroke(x,y,x-sign*w*.045f,y-h*.036f,.017f*min(w,h),color);
            }
        }
        s.postInvalidateDelayed(30);
    }
    void reset(){entering=0;trail=-1;}
    private Shader glass;
    private float oldHeight;
    private int oldTone;
    void panel(Canvas c,CabinGrid grid,int color,float edge,float gap,float w,float h){
        Cluster.Cell group=grid.panel;
        if(group==null)return;
        float x=edge+group.x*w,y=edge+group.y*h;
        bounds.set(x,y,x+group.w*w,y+group.h*h);
        float d=min(w,h),r=min(d*.046f,bounds.height()*.21f);
        if(glass==null||oldHeight!=bounds.height()||oldTone!=color){
            oldHeight=bounds.height();oldTone=color;
            glass=new LinearGradient(0,0,0,oldHeight,color&0xffffff|0x38000000,0x67102135,Shader.TileMode.CLAMP);
        }
        c.save();c.translate(x,y);
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);paint.setShader(glass);
        float a=bounds.width(),b=bounds.height();
        c.drawRoundRect(0,0,a,b,r,r,paint);paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(max(.8f,d*.0015f));paint.setColor(0x57ffffff);
        c.drawRoundRect(0,0,a,b,r,r,paint);
        paint.setColor(color&0xffffff|0x7a000000);
        paint.setStrokeWidth(max(.9f,d*.0022f));
        c.drawLine(a*.35f,0,a*.65f,0,paint);
        paint.setStrokeWidth(max(.65f,d*.0013f));
        paint.setColor(0x34ffffff);
        for(Cluster.Cell cell:grid.cells)if(cell.rank==1&&cell.x==group.x&&cell.y>group.y){
            float yy=(cell.y-group.y)*h;
            c.drawLine(a*.04f,yy,a*.96f,yy,paint);
        }
        c.restore();
    }
}

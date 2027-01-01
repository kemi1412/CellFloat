package cn.cellfloat.monitor;

import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.EffectMotion.*;
import static cn.cellfloat.monitor.Lang.t;

final class DashEffects extends View {
    static final int[] fireworks={0xffff5467,0xffffb044,0xfff9ef79,0xff65f6ac,0xff61ceff,0xffb599ff,0xffff86cf};
    static final int[] water={0xffffa342,0xffff7857,0xffffd684,0xff67dafb};
    static final String[] zh={"关闭","斜风细雨","六角飞雪","秋日红枫","樱花吹雪","蒲公英","弹跳泡泡","锦鲤漫游","林间落叶","七彩礼花","萤火微光","流星雨","蝴蝶飞舞","水面涟漪","星光闪烁","孔明灯"};
    static final String[] en={"Off","Rain","Snow","Maple","Sakura","Dandelion","Bubbles","Koi","Leaves","Fireworks","Fireflies","Meteors","Butterflies","Ripples","Starlight","Lanterns"};
    final Dashboard host;
    final boolean preview;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path maple=new Path(),petal=new Path(),leaf=new Path(),tail=new Path();
    final float[] seeds=new float[640];
    final float unit;
    float seconds;
    long previous;
    int mode,density,speed,opacity;
    boolean clear;
    DashEffects(Dashboard a,boolean sample){
        super(a);host=a;preview=sample;unit=getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        java.util.Random random=new java.util.Random(529);
        for(int i=0;i<seeds.length;i++)seeds[i]=random.nextFloat();
        p.setStrokeCap(Paint.Cap.ROUND);
        float[] points={0,-1,.16f,-.55f,.38f,-.72f,.31f,-.12f,.72f,-.47f,.7f,-.22f,1,-.21f,.82f,.07f,.93f,.18f,.32f,.5f,.43f,.7f,0,.61f};
        maple.moveTo(0,-1);
        for(int i=2;i<points.length;i+=2)maple.lineTo(points[i],points[i+1]);
        for(int i=points.length-4;i>=0;i-=2)maple.lineTo(-points[i],points[i+1]);
        maple.close();
        petal.moveTo(0,1);petal.cubicTo(-1,.3f,-.66f,-1.5f,0,-.66f);petal.cubicTo(.66f,-1.5f,1,.3f,0,1);petal.close();
        leaf.moveTo(-1,0);leaf.quadTo(.1f,-1.05f,1,0);leaf.quadTo(-.1f,1.05f,-1,0);leaf.close();
        tail.moveTo(-.62f,0);tail.lineTo(-1.44f,-.52f);tail.quadTo(-1.18f,0,-1.44f,.52f);tail.close();
        SharedPreferences s=a.p;
        mode=Math.max(0,Math.min(15,s.getInt("fx.mode",0)));density=s.getInt("fx.count",85);
        speed=s.getInt("fx.speed",100);opacity=s.getInt("fx.alpha",63);clear=s.getBoolean("fx.clear",false);
        setAlpha(opacity*.01f);
    }
    void applyTo(DashEffects target){
        if(target==null)return;
        target.mode=mode;target.density=density;target.speed=speed;target.opacity=opacity;target.clear=clear;
        target.seconds=0;target.previous=0;target.setAlpha(opacity*.01f);target.invalidate();
    }
    static void options(Dashboard a){new EffectPicker(a);}
    void save(){
        host.p.edit().putInt("fx.mode",mode).putInt("fx.count",density).putInt("fx.speed",speed)
            .putInt("fx.alpha",opacity).putBoolean("fx.clear",clear).apply();
        if(host.panels!=null)applyTo(host.panels.effects);
    }
    void slider(LinearLayout box,String title,int low,int high,int initial,int kind){
        TextView label=new TextView(host);label.setTextColor(0xffd3e6f8);box.addView(label);
        SeekBar bar=new SeekBar(host);bar.setMax(high-low);bar.setProgress(initial-low);box.addView(bar,-1,host.dp(36));
        label.setText(title+"   "+initial+"%");
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar v){}
            public void onStopTrackingTouch(SeekBar v){}
            public void onProgressChanged(SeekBar v,int n,boolean user){
                int value=low+n;label.setText(title+"   "+value+"%");
                if(kind==0)density=value;else if(kind==1)speed=value;else{opacity=value;setAlpha(value*.01f);}
            }
        });
    }
    static float sin(float a){return (float)Math.sin(a);}
    static float cos(float a){return (float)Math.cos(a);}
    int cabinTint;
    void ink(int rgb,float alpha){
        if(cabinTint!=0)rgb=CabinArt.mix(rgb,cabinTint,.35f);
        p.setStyle(Paint.Style.FILL);p.setColor(rgb);p.setAlpha(Math.max(0,Math.min(255,(int)(255*alpha))));
    }
    void ring(Canvas c,float x,float y,float r,float width){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);
    }
    void line(Canvas c,float x,float y,float a,float b,float width){
        p.setStrokeWidth(width);c.drawLine(x,y,a,b,p);
    }
    protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);previous=0;if(v==VISIBLE)invalidate();}
    protected void onDraw(Canvas c){
        if(mode==0||!isShown()||getWindowVisibility()!=VISIBLE)return;
        long now=SystemClock.uptimeMillis();
        if(previous>0)seconds+=Math.min(80,now-previous)*speed*.00001f;
        previous=now;
        float w=getWidth(),h=getHeight(),u=Math.min(unit,Math.min(w,h)/(preview?210:300));
        if(w<1||h<1)return;
        c.save();
        if(!preview&&host.lab!=null&&host.p.getBoolean("navFocus",false))host.lab.cut(c);
        cabinTint=!preview&&Cabin.mode(host.p)!=0?host.accent():0;
        if(cabinTint!=0){
            Dashboard.Stage s=host.stage;
            for(int i=0;i<s.boxes.length;i++){
                RectF r=s.boxes[i];if(r==null)continue;
                float hw=r.width()*(i==8?.31f:.43f),hh=r.height()*.36f;
                c.clipOutRect(s.left+r.centerX()-hw,s.top+r.centerY()-hh,s.left+r.centerX()+hw,s.top+r.centerY()+hh);
            }
            RectF m=s.flow.song;
            if(!m.isEmpty())c.clipOutRect(m.left+s.left,m.top+s.top,m.right+s.left,m.bottom+s.top);
        }
        if(clear&&!preview){
            for(RectF r:host.stage.boxes)if(r!=null)c.clipOutRect(r.left+host.stage.left,r.top+host.stage.top,r.right+host.stage.left,r.bottom+host.stage.top);
        }
        if(mode==9)salute(c,w,h,u);
        else for(int i=0;i<count(mode,density);i++)particle(c,i,w,h,u);
        c.restore();
        postInvalidateDelayed(30);
    }
    void particle(Canvas c,int i,float w,float h,float u){
        float a=seeds[i*4],b=seeds[i*4+1],d=seeds[i*4+2],e=seeds[i*4+3];
        float s=seconds,k=.55f+.65f*d,phase=6.283f*e;
        float drift=sin(s*(.6f+d)+phase),pulse=sin(s*2+phase);
        float fall=wrap(b+s*(mode==1?.75f:mode==2?.105f:.078f)*k);
        float x=a*w+drift*16*u,y=fall*(h+50*u)-25*u;
        int color=water[i%4];
        c.save();
        switch(mode){
        case 1:
            x=wrap(a-fall*.18f*h/w)*w;
            ink(0xffabdfff,.36f+.5f*d);line(c,x,y,x-3*u*k,y+17*u*k,1.2f*u*k);break;
        case 2:
            c.translate(x,y);c.rotate(s*30+360*a);ink(0xffe6faff,.9f);
            for(int j=0;j<6;j++){
                float r=5*u*k;line(c,0,0,0,-r,u);line(c,0,-r*.52f,r*.25f,-r*.79f,.7f*u);
                line(c,0,-r*.52f,-r*.25f,-r*.79f,.7f*u);c.rotate(60);
            }break;
        case 3:case 4:case 8:
            c.translate(x+drift*19*u,y);c.rotate(360*b+s*(23+31*e)+28*drift);
            float r=(mode==4?8:12)*u*k;c.scale(r*(.66f+.32f*pulse),r);
            ink(mode==3?(i%2==0?0xffff583b:0xffff9726):mode==4?(i%2==0?0xffff9ac6:0xffffdceb):(i%2==0?0xff9bcb4a:0xffdeb441),.95f);
            c.drawPath(mode==3?maple:mode==4?petal:leaf,p);
            ink(0xff853a21,.55f);
            if(mode==3)line(c,0,-.68f,0,1,.065f);else if(mode==8)line(c,-1.3f,0,.82f,0,.06f);
            break;
        case 5:
            c.translate(wrap(a+s*.066f*k)*(w+40*u)-20*u,h*(1-fall)+drift*17*u);
            c.rotate(35+drift*25);c.scale(u*k,u*k);ink(0xfffffacd,.95f);
            line(c,0,0,0,14,1);c.drawOval(-1,12,1,17,p);
            for(int j=-6;j<=6;j++){
                float angle=j*.21f;line(c,0,0,9*sin(angle),-9*cos(angle),.65f);
                c.drawCircle(9*sin(angle),-9*cos(angle),.85f,p);
            }break;
        case 6:
            r=(9+13*d)*u;
            x=r+(w-2*r)*bounce(2*a+s*(.09f+.1f*e));y=r+(h-2*r)*bounce(2*b+s*.14f*k);
            ink(0xff85eaff,.12f);c.drawCircle(x,y,r,p);ink(0xffb6ebff,.82f);ring(c,x,y,r,1.1f*u);
            ink(Color.WHITE,.9f);c.drawCircle(x-.36f*r,y-.5f*r,r*.15f,p);
            ink(0xffffa5ef,.68f);c.drawCircle(x+.48f*r,y+.59f*r,r*.08f,p);break;
        case 7:
            int dir=i%2==0?1:-1;
            x=wrap(a+s*.078f*k)*(w+120*u)-60*u;
            c.translate(dir==1?x:w-x,h*(.1f+.8f*b)+drift*19*u);
            c.scale(dir*17*u*k,17*u*k);c.rotate(8*cos(s+phase));
            ink(color,.91f);c.save();c.rotate(24*sin(s*6+phase),-.6f,0);c.drawPath(tail,p);c.restore();
            c.drawOval(-.9f,-.42f,1,.42f,p);ink(0xfffff5cf,.93f);c.drawOval(-.35f,-.39f,.13f,.39f,p);
            ink(0xff123245,1);c.drawCircle(.65f,-.13f,.085f,p);break;
        case 10:
            x+=22*u*cos(s*.8f+phase);y=b*h+25*u*sin(s*.9f+phase);
            for(int j=4;j>0;j--){ink(0xffdbff77,(1+.9f*pulse)*(j==1?.48f:.065f));c.drawCircle(x,y,j*2.2f*k*u,p);}break;
        case 11:
            float t=wrap(s*.34f*k+b);
            if(t<.56f){
                x=(a*1.4f-.4f+t)*w;y=t*1.45f*h;
                for(int j=0;j<12;j++){
                    ink(0xffb2eaff,(1-j/12f)*sin(t*5.61f));line(c,x,y,x-5*u,y-4*u,2*u);x-=5*u;y-=4*u;
                }
            }break;
        case 12:
            c.translate(wrap(a+s*.055f*k)*w,h*b+drift*24*u);c.rotate(30*drift);
            c.scale(10*u*k*(.22f+.78f*Math.abs(sin(7*s+phase))),10*u*k);
            for(int j=0;j<2;j++){
                ink(i%2==0?0xffb89aff:0xff5be6fa,.92f);c.drawOval(0,-1,1.2f,.17f,p);
                ink(0xffff95c3,.94f);c.drawOval(0,-.1f,.86f,.72f,p);c.scale(-1,1);
            }
            ink(0xff34224c,1);line(c,0,-.55f,0,.6f,.16f);break;
        case 13:
            t=wrap(s*.39f*k+e);c.translate(a*w,b*h);c.scale(1,.53f);
            for(int j=0;j<3;j++){
                float age=t-j*.13f;if(age<0)continue;
                ink(0xff85e4ff,(1-age)*.92f);ring(c,0,0,age*59*u,1.5f*u);
            }break;
        case 14:
            r=(.55f+.45f*pulse)*8*u*k;c.translate(a*w,b*h);
            ink(0xfffff0bc,.7f+.3f*pulse);line(c,0,-r,0,r,1.2f*u);line(c,-r*.67f,0,r*.67f,0,1.2f*u);
            c.drawCircle(0,0,r*.23f,p);break;
        case 15:
            c.translate(x,h-y);c.rotate(9*drift);c.scale(u*k,u*k);
            ink(0xffff8a3f,.16f);c.drawCircle(0,0,15,p);ink(0xffff6639,.94f);c.drawRoundRect(-8,-11,8,9,4,4,p);
            ink(0xffffba43,1);c.drawOval(-6,-5,6,10,p);ink(0xfffff6a0,1);c.drawOval(-3,2,3,9,p);
            ink(0xff753944,1);line(c,-5,10,5,10,1.8f);break;
        }
        c.restore();
    }
    void salute(Canvas c,float w,float h,float u){
        int current=(int)(seconds/.86f);
        for(int n=Math.max(0,current-2);n<=current;n++){
            float t=seconds-n*.86f,x=w*launch(n),y=h*(.22f+.19f*seeds[n%100]);
            int color=fireworks[n%7];
            if(t<.58f){
                float left=1-t/.58f,rocket=y+(h-y)*left*left;
                ink(color,1);line(c,x,rocket,x,rocket+24*u,2*u);ink(Color.WHITE,1);c.drawCircle(x,rocket,2.2f*u,p);
                continue;
            }
            float age=(t-.58f)/1.42f;if(age>=1)continue;
            int sparks=12+density/3;
            float size=Math.min(w*.22f,h*.28f);
            for(int j=0;j<sparks;j++){
                float theta=j*6.283185f/sparks,reach=size*(.42f+.58f*seeds[j]);
                float vx=cos(theta)*reach,vy=sin(theta)*reach;
                float f=age*(2-age),last=Math.max(0,age-.045f),q=last*(2-last);
                float sx=x+vx*f,sy=y+vy*f+age*age*size*.68f;
                ink(color,(1-age)*.95f);line(c,x+vx*q,y+vy*q+last*last*size*.68f,sx,sy,1.5f*u);
                ink(j%3==0?Color.WHITE:color,1-age);c.drawCircle(sx,sy,u*(1.8f-age),p);
            }
        }
    }
}

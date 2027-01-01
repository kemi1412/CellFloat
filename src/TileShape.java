package cn.cellfloat.monitor;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.View;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** 100-unit outlines. Use a separate key so historical numeric shape ids are never reinterpreted. */
final class TileShape {
    static final Path[] paths=Ink.paths(new String[]{
        "M0 0",
        "M0 0",
        "M50 2 C90 2 98 10 98 50 C98 90 90 98 50 98 C10 98 2 90 2 50 C2 10 10 2 50 2 Z",
        "M41 5 Q50 1 59 5 L89 20 Q97 24 97 34 L97 66 Q97 76 89 80 L59 95 Q50 99 41 95 L11 80 Q3 76 3 66 L3 34 Q3 24 11 20 Z",
        "M50 2 L84 2 Q98 2 98 16 L98 50 Q98 98 50 98 L16 98 Q2 98 2 84 L2 50 Q2 2 50 2 Z",
        "M22 3 L78 3 L97 22 L97 78 L78 97 L22 97 L3 78 L3 22 Z",
        "M50 2 Q68 12 95 13 L95 47 Q95 81 50 98 Q5 81 5 47 L5 13 Q32 12 50 2 Z",
        "M50 2 C60 13 96 28 96 57 C96 84 74 98 50 98 C26 98 4 84 4 57 C4 28 40 13 50 2 Z",
        "M50 16 C29 -8 1 8 2 36 C2 60 18 77 50 97 C82 77 98 60 98 36 C99 8 71 -8 50 16 Z",
        "M23 88 C-2 88 -5 47 13 39 C8 20 26 9 39 15 C54 -4 85 11 84 34 C105 40 102 86 80 88 Z",
        "M0 0",
        "M6 38 Q5 15 12 3 Q24 5 35 16 Q50 12 65 16 Q76 5 88 3 Q95 15 94 38 C109 73 87 96 50 96 C13 96 -9 73 6 38 Z",
        "M14 7 L86 7 Q97 7 97 18 L97 40 C85 41 85 59 97 60 L97 82 Q97 93 86 93 L14 93 Q3 93 3 82 L3 60 C15 59 15 41 3 40 L3 18 Q3 7 14 7 Z",
        "M41 6 Q50 -1 59 6 L93 39 Q102 50 93 61 L59 94 Q50 101 41 94 L7 61 Q-2 50 7 39 Z",
        "M4 50 C4 -13 96 -13 96 50 L96 83 Q96 95 84 95 L16 95 Q4 95 4 83 Z",
        "M0 0"
    });
    static {
        paths[0].reset();paths[0].addCircle(50,50,48,Path.Direction.CW);
        paths[1].reset();paths[1].addCircle(50,50,48,Path.Direction.CW);
        for(int i:new int[]{10,15}){
            Path p=paths[i];p.reset();
            for(int j=0;j<240;j++){
                double a=j*Math.PI/120, wave=Math.cos(a*(i==10?8:4));
                double r=i==10?44+4*wave:39+9*Math.pow((1+wave)/2,4);
                float x=50+(float)(Math.cos(a)*r),y=50+(float)(Math.sin(a)*r);
                if(j==0)p.moveTo(x,y);else p.lineTo(x,y);
            }
            p.close();
        }
    }
    static int labelY(int shape){return shape==7||shape==13||shape==8||shape==9?27:24;}
    static int captionWidth(int shape){return shape==7||shape==13?38:shape==11||shape==15?49:62;}
    static int unitY(int shape){return shape==8||shape==13||shape==6?73:76;}
    static int unitWidth(int shape){return shape==8||shape==13?37:shape==15?45:56;}
    static int get(SharedPreferences p,int id){
        int v=p.getInt(id<0?"outline":"outline"+id,p.getInt("outline",1));
        return v>=0&&v<paths.length?v:1;
    }
    static String[] labels(){return new String[]{t("随主题","Auto"),t("纯圆形","Circle"),t("柔方","Squircle"),t("六角","Hex"),t("叶片","Leaf"),t("切角","Cut"),
        t("盾徽","Shield"),t("水滴","Drop"),t("心形","Heart"),t("云朵","Cloud"),t("花瓣","Bloom"),
        t("猫耳","Kitty"),t("票根","Ticket"),t("菱晶","Gem"),t("拱门","Arch"),t("星芒","Star")};}
    static void allRound(SharedPreferences p){
        SharedPreferences.Editor e=p.edit().putInt("outline",1);
        for(int i=0;i<11;i++)e.remove("outline"+i);
        e.apply();
    }
    static int columns(Main a){
        android.content.res.Configuration c=a.getResources().getConfiguration();
        return c.screenWidthDp<350||c.fontScale>1.2f?3:4;
    }
    static Runnable controls(Main a,LinearLayout root,int id,Ink.Sample sample){
        String[] labels=labels();
        LinearLayout[] tiles=new LinearLayout[paths.length];
        Runnable sync=()->{
            int active=get(a.prefs,id);
            for(int j=0;j<tiles.length;j++){
                boolean on=j==active;
                tiles[j].setSelected(on);
                tiles[j].setBackground(a.rect(on?(a.dark?0xff205262:0xffb9ede4):(a.dark?0x181c9db9:0x0d126674),14));
                tiles[j].getChildAt(0).invalidate();
            }
        };
        LinearLayout head=a.box(true);a.add(root,head,12);a.split(head,a.txt(t("单窗形状","Tile shape"),15,Main.INK,true),0);
        if(id<0)head.addView(a.btn(t("全部改圆","All circles"),false,v->new android.app.AlertDialog.Builder(a)
            .setMessage(t("将 11 个读数改为圆形？仅清除单项形状，保留配色和照片。","Use circles for all 11 readings? Colours and photos stay unchanged."))
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,i)->{allRound(a.prefs);sync.run();sample.invalidate();a.preview();}).show()));
        int cols=columns(a);
        for(int k=0;k<tiles.length;k+=cols){
            LinearLayout row=a.box(true);a.add(root,row,6);
            for(int j=k;j<k+cols;j++){
                if(j>=tiles.length){a.split(row,new Space(a),6);continue;}
                int index=j;LinearLayout item=tiles[j]=a.box(false);
                item.setGravity(android.view.Gravity.CENTER);item.setPadding(0,a.dp(6),0,a.dp(6));item.setFocusable(true);
                item.addView(new View(a){
                    final Paint paint=new Paint(3);
                    protected void onDraw(Canvas c){
                        float z=Math.min(getWidth(),getHeight())/104f;
                        c.translate(getWidth()*.5f-50*z,getHeight()*.5f-50*z);c.scale(z,z);
                        int ink=a.dark?Main.MINT:Main.TEAL;
                        paint.setStyle(Paint.Style.FILL);paint.setColor(FloatSkin.alpha(ink,42));c.drawPath(paths[index],paint);
                        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);paint.setColor(ink);c.drawPath(paths[index],paint);
                        if(index==0){paint.setStyle(Paint.Style.FILL);c.drawCircle(50,50,9,paint);}
                    }
                },-1,a.dp(30));
                TextView label=a.txt(labels[j],12,Main.INK,true);label.setGravity(android.view.Gravity.CENTER);item.addView(label,-1,-2);
                item.setContentDescription(labels[j]);
                Motion.press(item);item.setOnClickListener(v->{
                    a.prefs.edit().putInt(id<0?"outline":"outline"+id,index).apply();
                    sync.run();sample.invalidate();a.preview();Motion.swap(sample);
                });
                a.split(row,item,j==k?0:6);
            }
        }
        return sync;
    }
}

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
        "M22 3 L78 3 L97 22 L97 78 L78 97 L22 97 L3 78 L3 22 Z"
    });
    static {
        paths[0].reset();paths[0].addRoundRect(2,2,98,98,24,24,Path.Direction.CW);
        paths[1].reset();paths[1].addCircle(50,50,48,Path.Direction.CW);
    }
    static int get(SharedPreferences p,int id){
        int v=p.getInt(id<0?"outline":"outline"+id,p.getInt("outline",0));
        return v>=0&&v<paths.length?v:0;
    }
    static Runnable controls(Main a,LinearLayout root,int id,Ink.Sample sample){
        String[] labels={t("随主题","Auto"),t("纯圆形","Circle"),t("柔方","Squircle"),t("六角","Hex"),t("叶片","Leaf"),t("切角","Cut")};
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
        a.add(root,a.txt(t("单窗形状","Tile shape"),15,Main.INK,true),14);
        for(int k=0;k<tiles.length;k+=3){
            LinearLayout row=a.box(true);a.add(root,row,6);
            for(int j=k;j<k+3;j++){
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
                item.addView(a.txt(labels[j],12,Main.INK,true));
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

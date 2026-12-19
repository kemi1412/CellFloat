package cn.cellfloat.monitor;
import android.graphics.*;

/** Small static vector badges. */
final class Stickers {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Canvas c;
    final int ink=0xff182638,white=0xfffffdf8,red=0xffeb4249;
    Stickers(Canvas canvas){c=canvas;}
    static void draw(Canvas c,RectF r,int type){
        c.save();c.translate(r.left,r.top);c.scale(r.width()/100,r.height()/100);
        Stickers s=new Stickers(c);
        if(type==0)s.cat();else s.friend(type);
        c.restore();
    }
    void oval(float x,float y,float a,float b,int color){
        p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawOval(x-a,y-b,x+a,y+b,p);
    }
    void line(float a,float b,float x,float y,float stroke,int color){
        p.setColor(color);p.setStrokeWidth(stroke);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(a,b,x,y,p);
    }
    void cat(){
        // Rounded silhouette, white keyline and small waving paw.
        int cyan=0xff089ce5,navy=0xff133a64;
        oval(50,48,48,46,white);oval(50,48,46,44,navy);
        oval(50,48,44.4f,42.4f,cyan);
        oval(50,55,39,34,navy);oval(50,55,38,33,white);
        for(int s:new int[]{-1,1}){
            float x=50+s*9;
            oval(x,26,10,12.6f,navy);oval(x,26,8.8f,11.4f,white);
            oval(50+s*5,29,2.6f,4.7f,ink);oval(49+s*5,27.8f,1,1.5f,white);
            line(50+s*16,42,50+s*33,36,1.4f,navy);
            line(50+s*17,47,50+s*36,46,1.4f,navy);
            line(50+s*19,52,50+s*35,56,1.4f,navy);
            oval(50+s*30,60,4.6f,2.1f,0xffffc4ba);
        }
        line(50,40,50,55,1.3f,ink);oval(50,38,6.6f,6.2f,navy);
        oval(50,38,5.6f,5.2f,red);oval(48,36,1.9f,1.7f,white);
        Path mouth=new Path();mouth.moveTo(26,53);mouth.quadTo(50,57,74,53);
        mouth.cubicTo(69,84,31,84,26,53);mouth.close();
        p.setColor(0xff842737);c.drawPath(mouth,p);c.save();c.clipPath(mouth);
        oval(50,78,20,14,0xffff6960);c.restore();p.setStyle(Paint.Style.STROKE);
        p.setColor(navy);p.setStrokeWidth(1.5f);c.drawPath(mouth,p);
        line(24,83,76,83,7,navy);line(24,83,76,83,4.5f,red);
        oval(50,89,9,9,navy);oval(50,89,7.7f,7.7f,0xffffd344);
        line(43,87,57,87,1.4f,ink);oval(50,91,2,2,ink);line(50,92,50,96,1.5f,ink);
        oval(84,77,12,12,navy);oval(84,77,10.5f,10.5f,white);
    }
    void friend(int n){
        int fur=n==1?0xffffd440:white;
        for(int s:new int[]{-1,1}){
            c.save();c.rotate(s*(n==1?38:16),50+s*24,38);
            if(n==2)oval(50+s*24,36,16,16,ink);
            else{
                oval(50+s*24,25,10,25,n==1?ink:fur);
                oval(50+s*24,n==1?32:25,n==1?10:5,17,n==1?fur:0xffffa2af);
            }
            c.restore();
        }
        oval(50,62,42,33,ink);oval(50,62,40,31,fur);
        for(int s:new int[]{-1,1}){
            oval(50+s*28,71,8,7,n==1?red:0xffffabb4);oval(50+s*17,57,n==2?10:5,n==2?11:6,ink);
            oval(48+s*17,55,2,2,white);
            p.setColor(ink);p.setStrokeWidth(2);p.setStyle(Paint.Style.STROKE);
            c.drawArc(44+s*6,62,56+s*6,73,10,160,false,p);
        }
        oval(50,64,3,2,ink);
    }
}

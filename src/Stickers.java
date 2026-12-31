package cn.cellfloat.monitor;
import android.graphics.*;

final class Stickers {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final int[] ids={R.drawable.kitten,R.drawable.bear,0,R.drawable.bun,0,
        R.drawable.pal0,R.drawable.pal1,R.drawable.pal2,R.drawable.pal3,R.drawable.pal4,R.drawable.pal5,R.drawable.pal6,R.drawable.pal7,R.drawable.pal8,R.drawable.pal9,R.drawable.pal10,R.drawable.pal11,R.drawable.pal12,R.drawable.pal13,R.drawable.pal14,R.drawable.pal15,R.drawable.pal16,R.drawable.pal17,R.drawable.pal18,R.drawable.pal19};
    private Bitmap picture;
    private InkCanvas ink;
    private int last=-1;
    void draw(android.content.res.Resources res,Canvas c,RectF r,int type){
        if(type>=25&&type<=64){
            if(ink==null)ink=new InkCanvas();
            ink.render(c,r,type,android.os.SystemClock.uptimeMillis());
            return;
        }
        if(type<0||type==4||type>=ids.length)return;
        if(type!=2){
            if(type!=last){picture=BitmapFactory.decodeResource(res,ids[type]);last=type;}
            if(picture!=null)c.drawBitmap(picture,null,r,paint);
            return;
        }
        c.save();c.translate(r.left,r.top);c.scale(r.width()/100,r.height()/100);
        int dark=0xff34334b;
        paint.setColor(dark);
        c.drawCircle(22,30,16,paint);c.drawCircle(78,30,16,paint);
        c.drawOval(5,19,95,95,paint);
        paint.setColor(0xfffff8ed);c.drawOval(8,22,92,92,paint);
        for(int x=33;x<=67;x+=34){
            paint.setColor(dark);c.drawCircle(x,54,11,paint);
            paint.setColor(Color.WHITE);c.drawCircle(x-2,51,3,paint);
            paint.setColor(0xffffacaa);c.drawOval(x-6,67,x+6,71,paint);
        }
        paint.setColor(dark);c.drawOval(46,64,54,70,paint);
        c.restore();
    }
}

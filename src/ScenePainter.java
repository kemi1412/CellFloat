package cn.cellfloat.monitor;

import android.graphics.*;

final class ScenePainter extends MotionArt {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path shape=new Path();
    Canvas canvas;
    ScenePainter(){
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));
        paint.setStrokeJoin(Paint.Join.ROUND);
    }
    void brush(float width,int color){
        paint.setStyle(width>0?Paint.Style.STROKE:Paint.Style.FILL);
        paint.setStrokeWidth(width);paint.setColor(color);
    }
    void line(float x,float y,float u,float v,float width,int color){
        brush(width,color);canvas.drawLine(x,y,u,v,paint);
    }
    void circle(float x,float y,float radius,float width,int color){
        brush(width,color);canvas.drawCircle(x,y,radius,paint);
    }
    void path(float[] pts,int count,boolean closed,float width,int color){
        brush(width,color);shape.rewind();shape.moveTo(pts[0],pts[1]);
        for(int i=1;i<count;i++)shape.lineTo(pts[2*i],pts[2*i+1]);
        if(closed)shape.close();canvas.drawPath(shape,paint);
    }
    void text(String label,float x,float y,float size,float angle,float outline,int color){
        brush(outline,color);paint.setTextSize(size);
        if(angle!=0){canvas.save();canvas.rotate(angle,x,y);}
        canvas.drawText(label,x,y+size*.355f,paint);
        if(angle!=0)canvas.restore();
    }
}

package cn.cellfloat.monitor;
import android.graphics.*;
import java.util.HashMap;

final class InkCanvas extends InkPal {
    private final HashMap<String,Path> cache=new HashMap<>();
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private Canvas c;
    int current;
    void render(Canvas canvas,RectF box,int id,long ms){
        if(current!=id){cache.clear();current=id;}
        c=canvas;c.save();c.translate(box.left,box.top);c.scale(box.width()/100,box.height()/100);
        pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
        draw(id,ms);
        c.restore();c=null;
    }
    void push(float x,float y,float angle){c.save();c.translate(x,y);c.rotate(angle);}
    void pop(){c.restore();}
    void paint(int color,float w){
        pen.setColor(0xff000000|color);pen.setStrokeWidth(w);
        pen.setStyle(w==0?Paint.Style.FILL:Paint.Style.STROKE);
    }
    void oval(float x,float y,float a,float b,int fill,int line,float width){
        paint(fill,0);c.drawOval(x-a,y-b,x+a,y+b,pen);
        if(line!=N){paint(line,width);c.drawOval(x-a,y-b,x+a,y+b,pen);}
    }
    void path(String data,int fill,int line,float width){
        Path shape=cache.get(data);
        if(shape==null){
            shape=new Path();
            String[] words=data.replaceAll("([MLQCZ])"," $1 ").trim().split(" +");
            for(int i=0;i<words.length;){
                String op=words[i++];
                if(op.equals("Z")){shape.close();continue;}
                float x=Float.parseFloat(words[i++]),y=Float.parseFloat(words[i++]);
                if(op.equals("M"))shape.moveTo(x,y);
                else if(op.equals("L"))shape.lineTo(x,y);
                else if(op.equals("Q"))shape.quadTo(x,y,Float.parseFloat(words[i++]),Float.parseFloat(words[i++]));
                else shape.cubicTo(x,y,Float.parseFloat(words[i++]),Float.parseFloat(words[i++]),Float.parseFloat(words[i++]),Float.parseFloat(words[i++]));
            }
            cache.put(data,shape);
        }
        if(fill!=N){paint(fill,0);c.drawPath(shape,pen);}
        paint(line,width);c.drawPath(shape,pen);
    }
}

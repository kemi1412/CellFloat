package cn.cellfloat.monitor;
import android.graphics.*;

final class WeatherCanvas extends SkyTile {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip=new Path();
    private Shader sky;
    private int top,bottom;
    private float height;
    Canvas c;
    WeatherCanvas(){p.setStrokeCap(Paint.Cap.ROUND);p.setTextAlign(Paint.Align.CENTER);}
    final Path lunar=new Path();
    void moon(float x,float y,float r){
        lunar.reset();lunar.moveTo(x+.15f*r,y-1.14f*r);
        lunar.cubicTo(x-1.65f*r,y-1.21f*r,x-1.42f*r,y+1.35f*r,x+.13f*r,y+1.14f*r);
        lunar.cubicTo(x+.62f*r,y+1.09f*r,x+.92f*r,y+.82f*r,x+1.02f*r,y+.52f*r);
        lunar.cubicTo(x-.02f*r,y+.81f*r,x-.65f*r,y-.61f*r,x+.15f*r,y-1.14f*r);
        p.setColor(0xffffe9af);c.drawPath(lunar,p);
    }
    void oval(float x,float y,float a,float b,int color){
        p.setColor(color);c.drawOval(x-a,y-b,x+a,y+b,p);
    }
    void line(float x,float y,float a,float b,float width,int color){
        p.setColor(color);p.setStrokeWidth(width);c.drawLine(x,y,a,b,p);
    }
    void label(String text,float x,float y,float size,float limit,int color,boolean bold){
        p.setColor(color);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        p.setTextSize(size);
        float width=p.measureText(text);
        if(width>limit)p.setTextSize(size*limit/width);
        p.setShadowLayer(size*.12f,0,size*.05f,0xa0001222);
        c.drawText(text,x,y-(p.ascent()+p.descent())*.5f,p);p.clearShadowLayer();
    }
    void gradient(float w,float h,int start,int end){
        if(sky==null||height!=h||top!=start||bottom!=end){
            height=h;top=start;bottom=end;
            sky=new LinearGradient(0,0,0,h,start,end,Shader.TileMode.CLAMP);
        }
        p.setColor(Color.WHITE);p.setShader(sky);c.drawRect(0,0,w,h,p);p.setShader(null);
    }
    void background(Canvas canvas,RectF r,float radius,int code,boolean day,int opacity){
        c=canvas;c.save();clip.reset();clip.addRoundRect(r,radius,radius,Path.Direction.CW);c.clipPath(clip);
        if(opacity<100)c.saveLayerAlpha(r,opacity*255/100);
        c.translate(r.left,r.top);scene(r.width(),r.height(),code,day);
        if(opacity<100)c.restore();c.restore();c=null;
    }
}

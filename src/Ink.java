package cn.cellfloat.monitor;
import android.content.*;
import android.graphics.*;
import android.view.*;
import java.util.StringTokenizer;
final class Ink{
    static float f(StringTokenizer tk){return Float.parseFloat(tk.nextToken());}
    static Path[] paths(String[] defs){
        Path[] result=new Path[defs.length];
        for(int i=0;i<defs.length;i++){
            Path p=result[i]=new Path();
            StringTokenizer t=new StringTokenizer(defs[i].replaceAll("([MLQC])","$1 "));
            while(t.hasMoreTokens())switch(t.nextToken()){
                case "M":p.moveTo(f(t),f(t));break;
                case "L":p.lineTo(f(t),f(t));break;
                case "C":p.cubicTo(f(t),f(t),f(t),f(t),f(t),f(t));break;
                case "Q":p.quadTo(f(t),f(t),f(t),f(t));break;
                case "Z":p.close();break;
                default:throw new IllegalArgumentException(defs[i]);
            }
        }
        return result;
    }
    static final Path[] icons=paths(Marks.icons),ridge=paths(Marks.ridge);
    static void icon(Canvas c,Paint p,int id,float x,float y,float d,int color){
        c.save();c.translate(x-d/2,y-d/2);c.scale(d/24,d/24);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.85f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);c.drawPath(icons[id],p);p.setStyle(Paint.Style.FILL);c.restore();
    }
    static class Glyph extends View{
        final Paint paint=new Paint(1);int id,color;
        Glyph(Context c,int n,int ink){super(c);id=n;color=ink;}
        protected void onDraw(Canvas c){icon(c,paint,id,getWidth()/2f,getHeight()/2f,Math.min(getWidth(),getHeight())*.9f,color);}
    }
    static boolean flag(SharedPreferences p,String k,int n){return p.getBoolean(k+n,p.getBoolean(k,true));}
    static class Sample extends View{
        final Paint paint=new Paint(1);final int id,shape;final Main a;
        Sample(Main a,int id,int shape){super(a);this.a=a;this.id=id;this.shape=shape;}
        protected void onDraw(Canvas c){
            float d=Math.min(getWidth(),getHeight())*.96f;c.save();c.translate((getWidth()-d)/2,(getHeight()-d)/2);c.scale(d/100,d/100);
            int m=id<0?8:id;
            FloatSkin.tile(c,paint,a.prefs,id,m,Protocol.EXAMPLE.withRide(32.6,12.4,.64,51,1800).value(m),this,a.prefs.getInt("font"+m,16)/16f,shape);
            c.restore();
        }
    }
}

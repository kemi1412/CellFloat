package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.File;
import javax.imageio.ImageIO;

public class SkySheet extends SkyTile {
    Graphics2D g;
    final Path2D.Float lunar=new Path2D.Float();
    void moon(float x,float y,float r){
        lunar.reset();lunar.moveTo(x+.15f*r,y-1.14f*r);
        lunar.curveTo(x-1.65f*r,y-1.21f*r,x-1.42f*r,y+1.35f*r,x+.13f*r,y+1.14f*r);
        lunar.curveTo(x+.62f*r,y+1.09f*r,x+.92f*r,y+.82f*r,x+1.02f*r,y+.52f*r);
        lunar.curveTo(x-.02f*r,y+.81f*r,x-.65f*r,y-.61f*r,x+.15f*r,y-1.14f*r);
        g.setColor(new Color(0xffe9af));g.fill(lunar);
    }
    void oval(float x,float y,float a,float b,int col){
        g.setColor(new Color(col,true));g.fill(new Ellipse2D.Float(x-a,y-b,a*2,b*2));
    }
    void line(float x,float y,float a,float b,float w,int col){
        g.setColor(new Color(col,true));g.setStroke(new BasicStroke(w,1,1));g.draw(new Line2D.Float(x,y,a,b));
    }
    void label(String text,float x,float y,float size,float limit,int col,boolean bold){
        Font font=new Font("Noto Sans CJK SC",bold?1:0,12).deriveFont(size);
        float width=(float)font.getStringBounds(text,g.getFontRenderContext()).getWidth();
        if(width>limit)font=font.deriveFont(size*limit/width);
        g.setFont(font);FontMetrics fm=g.getFontMetrics();
        g.setColor(new Color(col,true));g.drawString(text,x-fm.stringWidth(text)/2f,y+(fm.getAscent()-fm.getDescent())*.5f);
    }
    void gradient(float w,float h,int a,int b){
        g.setPaint(new GradientPaint(0,0,new Color(a,true),0,h,new Color(b,true)));g.fillRect(0,0,(int)w,(int)h);
    }
    void card(int x,int y,int w,int h,int id,String title,String data,String unit,int code,boolean day){
        g.translate(x,y);g.setClip(new RoundRectangle2D.Float(0,0,w,h,40,40));
        g.setColor(new Color(0x1e324a));g.fillRect(0,0,w,h);
        if(id==12)scene(w,h,code,day);
        content(w,h,id,title,data,unit,code,day,0xffe6ffff);
        g.setClip(null);g.translate(-x,-y);
    }
    public static void main(String[] args)throws Exception{
        SkySheet art=new SkySheet();
        BufferedImage out=new BufferedImage(960,670,BufferedImage.TYPE_INT_RGB);
        art.g=out.createGraphics();
        art.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        art.g.setColor(new Color(0x0e1a2c));art.g.fillRect(0,0,960,670);
        int[] codes={2,0,0,3,45,61,71,95};
        String[] names={"多云","晴","晴","阴","雾","雨","雪","雷雨"};
        for(int i=0;i<8;i++)art.card(22+232*(i%4),20+230*(i/4),218,216,12,"本地天气",names[i],"",codes[i],i!=2&&i!=7);
        art.card(22,480,450,166,13,"室外气温","13.4","°C",2,true);
        art.card(486,480,450,166,14,"相对湿度","38","%",2,true);
        art.g.dispose();ImageIO.write(out,"png",new File(args[0]));
    }
}

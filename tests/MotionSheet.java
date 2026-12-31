package cn.cellfloat.monitor;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import javax.imageio.ImageIO;

/** Desktop render of the actual vector paths, one fixed palette for comparison. */
public final class MotionSheet extends MotionArt {
    Graphics2D g;
    final Path2D.Float p=new Path2D.Float();
    final Font bold=new Font("DejaVu Sans",Font.BOLD,12);
    final Font cn=new Font("Noto Sans CJK SC",Font.BOLD,20);
    final LightBand wash=new LightBand(320,180);
    final BufferedImage edge=new BufferedImage(320,180,BufferedImage.TYPE_INT_ARGB);
    void path(float[] xy,int n,boolean closed,float width,int color){
        p.reset();p.moveTo(xy[0],xy[1]);for(int i=1;i<n;i++)p.lineTo(xy[i*2],xy[i*2+1]);
        if(closed)p.closePath();paint(p,width,color);
    }
    void paint(Shape shape,float width,int color){
        g.setColor(new Color(color,true));
        if(width==0)g.fill(shape);else{
            g.setStroke(new BasicStroke(width,BasicStroke.CAP_BUTT,BasicStroke.JOIN_ROUND));g.draw(shape);
        }
    }
    void line(float x,float y,float a,float b,float width,int color){paint(new Line2D.Float(x,y,a,b),width,color);}
    void circle(float x,float y,float radius,float width,int color){paint(new Ellipse2D.Float(x-radius,y-radius,2*radius,2*radius),width,color);}
    void text(String s,float x,float y,float size,float angle,float outline,int color){
        Font f=bold.deriveFont(size);g.setFont(f);
        AffineTransform at=g.getTransform();g.translate(x,y);g.rotate(Math.toRadians(angle));
        float offset=-g.getFontMetrics().stringWidth(s)*.5f;
        if(outline==0){g.setColor(new Color(color,true));g.drawString(s,offset,size*.355f);}
        else paint(f.createGlyphVector(g.getFontRenderContext(),s).getOutline(offset,size*.355f),outline,color);
        g.setTransform(at);
    }
    void scene(int id,int x,int y,int w,int h,float t,boolean demo){
        g.translate(x,y);g.setClip(new RoundRectangle2D.Float(0,0,w,h,24,24));
        g.setPaint(new GradientPaint(0,0,new Color(0x13263d),w,h,new Color(0x060b1d)));g.fillRect(0,0,w,h);
        if(id==16){
            wash.render(8,0xff85fffa,92,72,100,100,36.8f,120,demo?1/24f:.08f);
            edge.setRGB(0,0,320,180,wash.pixels,0,320);g.drawImage(edge,0,0,w,h,null);
        }else draw(id,8,0xff85fffa,72,92,t*1.19f,t*.5f,.47f,w,h);
        if(demo){
            paint(new RoundRectangle2D.Float(w*.33f,h*.31f,w*.34f,h*.38f,26,26),0,0x87081021);
            text("36.8",w*.5f,h*.461f,h*.14f,0,0,0xfff6ffff);
            text("km/h",w*.5f,h*.602f,h*.052f,0,0,0xff8cfcff);
        }
        g.setClip(null);g.setColor(new Color(0xc5e6fa));g.setFont(cn);
        g.drawString((id<10?"0":"")+id+"    "+zh[id],3,h+30);
        g.translate(-x,-y);
    }
    void frame(BufferedImage image,int index,boolean demo){
        g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(new Color(0x070d18));g.fillRect(0,0,image.getWidth(),image.getHeight());
        g.setColor(Color.WHITE);g.setFont(cn.deriveFont(30f));g.drawString("CellFloat    /    仪表动画",34,50);
        g.setFont(cn);g.setColor(new Color(0x79ecdb));
        g.drawString("S108    ·    同一配色    /    霓虹舞池",image.getWidth()-347,49);
        int n=demo?2:4,w=demo?584:354,h=demo?314:194;
        for(int i=0;i<n*n;i++)scene(i+1+(demo?index/96*4:0),34+(w+20)*(i%n),80+(h+54)*(i/n),w,h,1.65f+index/24f,demo);
        g.dispose();
    }
    public static void main(String[] args)throws Exception{
        boolean demo=args.length==0;
        MotionSheet sheet=new MotionSheet();
        BufferedImage output=new BufferedImage(demo?1256:1544,demo?816:1072,BufferedImage.TYPE_3BYTE_BGR);
        if(!demo){
            sheet.frame(output,0,false);ImageIO.write(output,"png",new File(args[0]));return;
        }
        BufferedOutputStream out=new BufferedOutputStream(System.out);
        for(int i=0;i<384;i++){sheet.frame(output,i,true);out.write(((DataBufferByte)output.getRaster().getDataBuffer()).getData());}
        out.flush();
    }
}

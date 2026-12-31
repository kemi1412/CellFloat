package cn.cellfloat.monitor;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import javax.imageio.*;
import java.io.*;
import static java.lang.Math.*;

public final class ThemeSheet extends Cluster.Face {
    Graphics2D g;
    static String[] styles={"极光环轨","赤焰竞速","冰川日光","紫电脉冲","深海双翼","赛道横尺","落日弧光","静夜数字"};
    static String[] values={"52.76","-8.63","79","12","31.60","-455","56.4","1.78","36.8","18.42","42","16:08","晴","24","58"};
    static String[] info={"12/17 周四","天气","室外温度","相对湿度"};
    float length(String text,float size,int weight){
        Font f=new Font(text.matches(".*[一-龥].*")?"Noto Sans CJK SC":"DejaVu Sans",weight,1).deriveFont(size);
        return (float)f.getStringBounds(text,g.getFontRenderContext()).getWidth();
    }
    void type(String s,float x,float y,float size,float max,int color,int weight){
        if(s.isEmpty())return;
        boolean cn=s.matches(".*[一-龥].*");
        Font f=new Font(cn?"Noto Sans CJK SC":"DejaVu Sans",weight==2?3:weight,1).deriveFont(size);
        double width=f.getStringBounds(s,g.getFontRenderContext()).getWidth();
        if(width>max)f=f.deriveFont((float)(size*max/width));
        g.setColor(new Color(color,true));g.setFont(f);
        Shape path=f.createGlyphVector(g.getFontRenderContext(),s).getOutline();
        Rectangle2D r=path.getBounds2D();g.fill(AffineTransform.getTranslateInstance(x-r.getCenterX(),y-r.getCenterY()).createTransformedShape(path));
    }
    void pen(int color,float width){g.setColor(new Color(color,true));g.setStroke(new BasicStroke(width,1,1));}
    void stroke(float x,float y,float a,float b,float width,int color){pen(color,width);g.draw(new Line2D.Float(x,y,a,b));}
    void arc(float x,float y,float r,float start,float sweep,float width,int color){
        pen(color,width);g.draw(new Arc2D.Float(x-r,y-r,r*2,r*2,-start,-sweep,0));
    }
    void block(float x,float y,float w,float h,float radius,int color){
        g.setColor(new Color(color,true));g.fill(new RoundRectangle2D.Float(x,y,w,h,radius*2,radius*2));
    }
    void panel(int t,float w,float h){
        g.setPaint(new RadialGradientPaint(w*.22f,h*.13f,w*.74f,new float[]{0,1},new Color[]{new Color(Cluster.glow[t]),new Color(Cluster.base[t])}));g.fillRect(0,0,(int)w,(int)h);
        g.setPaint(new RadialGradientPaint(w*.93f,h*.86f,w*.55f,new float[]{0,1},new Color[]{new Color(tint(Cluster.accent[t],79),true),new Color(tint(Cluster.accent[t],0),true)}));g.fillRect(0,0,(int)w,(int)h);
        float edge=h*.019f,gap=edge*.55f;
        int mask=0;for(int i:DashLayout.presets[0])mask|=1<<i;
        for(Cluster.Cell v:Cluster.arrange(t,true,mask)){
            int id=v.id;
            float x=edge+v.x*(w-2*edge)+gap,y=edge+v.y*(h-2*edge)+gap,a=v.w*(w-2*edge)-2*gap,b=v.h*(h-2*edge)-2*gap;
            float rad=min(min(a,b)*.19f,h*(t==1||t==5?.014f:.048f));
            g.setPaint(new GradientPaint(x,y,new Color(t==2?0xcaffffff:t==7?0xd4050b13:0x8c112435,true),x+a,y+b,new Color(t==2?0x99eaf6ff:0xb9050c17,true)));
            Shape box=new RoundRectangle2D.Float(x,y,a,b,rad*2,rad*2);
            g.fill(box);pen(t==2?0xcdffffff:0x35ffffff,1);g.draw(box);
            g.translate(x,y);
            draw(t,v.rank,id,id<11?Protocol.labels[id]:info[id-11],values[id],id<11?Protocol.units[id]:id==13?"°C":id==14?"%":"",a,b,Cluster.accent[t]);
            g.translate(-x,-y);
        }
    }
    public static void main(String[] args)throws Exception{
        BufferedImage image=new BufferedImage(2160,2472,BufferedImage.TYPE_INT_RGB);
        ThemeSheet sh=new ThemeSheet();Graphics2D g=sh.g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x09111c));g.fillRect(0,0,2160,2472);
        sh.type("BMS  FLOAT   /   0.6",300,61,40,510,0xfff9fcff,1);
        sh.type("横屏主题预览    ·    示例数据",1780,61,34,630,0xff87e2d1,0);
        for(int i=0;i<8;i++){
            int x=48+i%2*1056,y=202+i/2*574;
            sh.type("0"+(i+1),x+36,y-38,33,70,0xff89bcc8,1);sh.type(styles[i],x+187,y-39,36,196,0xfff3f7ff,1);
            g.translate(x,y);sh.panel(i,1008,476);g.translate(-x,-y);
        }
        ImageIO.write(image,"png",new File(args[0]));
    }
}

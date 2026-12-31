package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
import javax.imageio.*;
public final class SpeedSheet {
    public static void main(String[] args)throws Exception{
        ThemeSheet face=new ThemeSheet();
        BufferedImage bmp=new BufferedImage(1480,1220,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=face.g=bmp.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x081320));g.fillRect(0,0,1480,1220);
        face.type("CellFloat   /   速度表图鉴",240,56,34,425,0xffedffff,1);
        face.type("示例  68.4 km/h     ·     量程  0–120 km/h",1200,56,22,490,0xff99c7d6,0);
        for(int i=0;i<SpeedDial.LAST;i++){
            int x=30+i%4*360,y=108+i/4*276;
            g.translate(x,y);
            g.setPaint(new GradientPaint(0,0,new Color(0x173348),340,210,new Color(0x0e1e32)));
            g.fillRoundRect(0,0,340,210,40,40);
            SpeedDial.draw(face,i+1,120,"GPS 速度","68.4","km/h",340,210,0xff62ecda,0xfff4f8ff);
            face.type(SpeedDial.ZH[i+1],170,236,22,310,0xffdaefff,0);
            g.translate(-x,-y);
        }
        g.dispose();ImageIO.write(bmp,"png",new File(args[0]));
    }
}

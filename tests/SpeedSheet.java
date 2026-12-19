package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.image.*;
import java.io.*;
import javax.imageio.*;
public final class SpeedSheet {
    public static void main(String[] args)throws Exception{
        ThemeSheet face=new ThemeSheet();
        BufferedImage bmp=new BufferedImage(1472,456,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=face.g=bmp.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x081320));g.fillRect(0,0,1472,456);
        String[] label={"经典指针","分段竞速","横向游标"};
        for(int i=0;i<3;i++){
            g.translate(32+i*480,0);
            face.type(label[i],222,42,27,420,0xffecf8ff,1);
            g.translate(0,80);
            g.setPaint(new GradientPaint(0,0,new Color(0x165581),444,304,new Color(0x052242)));
            g.fillRoundRect(0,0,444,304,58,58);
            SpeedDial.draw(face,i+1,120,"GPS速度","36.8","km/h",444,304,0xffffdb65,0xfff8fdff);
            g.translate(-32-i*480,-80);
        }
        face.type("示例读数  ·  同一底色  /  量程 0–120 km/h",736,422,21,1280,0xffb2cbe0,0);
        g.dispose();ImageIO.write(bmp,"png",new File(args[0]));
    }
}

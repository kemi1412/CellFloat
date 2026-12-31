package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import javax.imageio.*;
import java.io.*;
public class ClassicWeatherSheet {
    public static void main(String[] args)throws Exception{
        ThemeSheet f=new ThemeSheet();
        BufferedImage out=new BufferedImage(904,430,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=f.g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(ImageIO.read(new File("res/drawable-nodpi/sakura.png")),0,0,904,508,null);
        g.setColor(new Color(0x27251344,true));g.fillRect(0,0,904,430);
        int ice=0xffc4eeff,pink=0xffffc3df;
        for(int i=0;i<4;i++){
            int x=24+438*(i%2),y=21+i/2*204;
            g.translate(x,y);
            Shape r=new RoundRectangle2D.Float(0,0,418,184,46,46);
            g.setColor(new Color(0x98151830,true));g.fill(r);f.pen(0x50ffffff,1.7f);g.draw(r);
            if(i==0){
                f.type("12/31 周四",209,45,31,360,ice,0);
                f.type("19:39",209,118,59,360,ice,1);
            }else SkyTile.classic(f,418,184,11+i,new String[]{"","本地天气","室外气温","相对湿度"}[i],
                new String[]{"","晴","8.4","53"}[i],new String[]{"","","°C","%"}[i],0,false,pink,ice);
            g.translate(-x,-y);
        }
        g.dispose();ImageIO.write(out,"png",new File(args[0]));
        for(int code:new int[]{0,1,2,3,45,61,71,95})for(boolean day:new boolean[]{true,false})
            for(int id=12;id<=14;id++)for(int w:new int[]{70,160,350})for(boolean hide:new boolean[]{true,false}){
                f.g=out.createGraphics();
                SkyTile.classic(f,w,100,id,hide?"":"本地天气",id==12?"多云":"-13.4",hide?"":"°C",code,day,pink,ice);
                f.g.dispose();
            }
    }
}

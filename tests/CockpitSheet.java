package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import javax.imageio.ImageIO;

/** Render the shared cockpit layer alone, using simulated ride data. */
public final class CockpitSheet {
    final MotionSheet a=new MotionSheet();
    final CockpitLights lights=new CockpitLights(a);
    final RideSequence seq=new RideSequence();
    final int[] palettes={1,4,10,3,7,6,8,5,9,2};
    void card(Graphics2D g,int x,int y,int index,int ms){
        g.translate(x,y);
        int id=17+index;
        float speed=seq.demo(ms),drive=speed/120;
        g.setFont(a.cn.deriveFont(25f));g.setColor(new Color(0xe5f1ff));
        g.drawString(String.format("%02d    %s",index+1,MotionArt.zh[id]),0,37);
        g.setFont(a.cn.deriveFont(19f));g.setColor(new Color(0x7beadd));
        String phase=seq.stage==1?"启动":seq.stage==3?"结束":seq.stage==0?"待机":"骑行";
        String label=phase+"   /   "+Math.round(speed)+" km/h";
        g.drawString(label,700-g.getFontMetrics().stringWidth(label),36);
        g.translate(0,57);
        g.setClip(new RoundRectangle2D.Float(0,0,700,318,30,30));
        g.setPaint(new GradientPaint(0,0,new Color(0x142439),0,310,new Color(0x03070f)));
        g.fillRect(0,0,700,318);
        lights.draw(id,palettes[index],0xff85f3ff,72,100,ms*.001f,ms*.0003f,drive,drive,700,318,seq);
        g.setClip(null);g.translate(-x,-y-57);
    }
    public static void main(String[] args)throws Exception{
        CockpitSheet sheet=new CockpitSheet();
        boolean poster=args.length!=0;
        BufferedImage img=new BufferedImage(poster?1480:760,poster?2050:840,BufferedImage.TYPE_3BYTE_BGR);
        for(int frame=0;frame<(poster?1:960);frame++){
            Graphics2D g=img.createGraphics();sheet.a.g=g;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0x09111e));g.fillRect(0,0,img.getWidth(),img.getHeight());
            for(int j=0;j<(poster?10:2);j++)
                sheet.card(g,30+(poster?j%2*720:0),15+(poster?j/2:j)*405,poster?j:frame/192*2+j,poster?4600:frame%192*50);
            g.dispose();
            if(poster)ImageIO.write(img,"png",new File(args[0]));
            else System.out.write(((DataBufferByte)img.getRaster().getDataBuffer()).getData());
        }
    }
}

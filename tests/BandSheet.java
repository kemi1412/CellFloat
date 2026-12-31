package cn.cellfloat.monitor;

import java.awt.*;
import java.awt.image.*;
import java.io.*;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Same pixels as BandPainter. Desktop glass and typography are illustrative. */
public class BandSheet {
    static final int W=400,H=800;
    static final int[] widths={25,72,100};
    final ThemeSheet face=new ThemeSheet();
    final LightBand[] lights={new LightBand(192,384),new LightBand(192,384),new LightBand(192,384)};
    final BufferedImage out=new BufferedImage(1320,960,BufferedImage.TYPE_3BYTE_BGR);
    final BufferedImage buffer=new BufferedImage(192,384,BufferedImage.TYPE_INT_ARGB);
    final Graphics2D g=face.g=out.createGraphics();
    final Color glass=new Color(0x8a081429,true);
    void box(int x,int y,int w,int h){
        g.setColor(glass);g.fillRoundRect(x,y,w,h,28,28);
        g.setColor(new Color(0x58c7edff,true));g.setStroke(new BasicStroke(1));g.drawRoundRect(x,y,w,h,28,28);
    }
    void sample(int i,int style,float speed){
        int x=40+i*420;
        g.translate(x,117);
        face.type(LightBand.ZH[style]+"    /    宽度 "+widths[i]+"%",200,-26,21,396,0xffd6e8fc,0);
        g.setColor(new Color(0x0a172e));g.fillRect(0,0,W,H);
        LightBand b=lights[i];
        b.render(style,0xff6ef3ff,92,widths[i],100,100,speed,120,1f/30);
        buffer.setRGB(0,0,192,384,b.pixels,0,192);
        g.drawImage(buffer,0,0,W,H,null);
        box(12,100,376,273);
        g.translate(12,100);
        SpeedDial.draw(face,5,120,"GPS 速度",String.format(Locale.US,"%.1f",speed),"km/h",376,273,0xff70fff5,0xfff8fdff);
        g.translate(-12,-100);
        int[] ids={2,6,9,10,5,0,1,4,3,7,11,12,13,14};
        int n=0;
        for(int row=0;row<5;row++){
            int count=row==4?4:row>=2?2:3;
            for(int col=0;col<count;col++){
                int id=ids[n++],w=384/count,l=12+col*w,y=382+row*82;
                box(l,y,w-8,74);
                face.type(id<11?Protocol.labels[id]:ThemeSheet.info[id-11],l+w/2-4,y+20,14,w-20,0xffcee5fc,0);
                String unit=id<11?Protocol.units[id]:id==13?"°C":id==14?"%":"";
                face.type(ThemeSheet.values[id]+" "+unit,l+w/2-4,y+49,22,w-23,0xfffafcff,1);
            }
        }
        g.translate(-x,-117);
    }
    void draw(int frame){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(new Color(0x060c19));g.fillRect(0,0,1320,960);
        float speed=(float)(34-34*Math.cos(frame*Math.PI/150));
        face.type("CellFloat   /   四周氛围灯",231,40,29,380,0xffeafcff,1);
        face.type("S107    ·    模拟车速    "+String.format(Locale.US,"%04.1f",speed)+" km/h",1080,40,21,400,0xff88f6e3,0);
        int[] styles=frame<150?new int[]{8,8,8}:new int[]{1,4,2};
        for(int i=0;i<3;i++)sample(i,styles[i],speed);
    }
    public static void main(String[] args)throws Exception{
        BandSheet s=new BandSheet();
        if(args.length>0){
            for(int i=0;i<=82;i++)s.draw(i);
            ImageIO.write(s.out,"png",new File(args[0]));
        }else{
            BufferedOutputStream o=new BufferedOutputStream(System.out);
            for(int i=0;i<300;i++){
                s.draw(i);
                o.write(((DataBufferByte)s.out.getRaster().getDataBuffer()).getData());
            }
            o.flush();
        }
    }
}

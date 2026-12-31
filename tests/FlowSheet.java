package cn.cellfloat.monitor;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Desktop illustration of real layout rectangles. No measurements from a device. */
public final class FlowSheet {
    public static void main(String[] args)throws Exception{
        BufferedImage art=ImageIO.read(new File("res/drawable-nodpi/metro.png"));
        BufferedImage out=new BufferedImage(1300,974,BufferedImage.TYPE_INT_RGB);
        ThemeSheet face=new ThemeSheet();
        Graphics2D g=face.g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(new Color(0x081322));g.fillRect(0,0,1300,974);
        int ink=0xff85edff,white=0xfff8fdff;
        face.type("CellFloat    /    竖屏布局模拟",238,40,28,425,white,1);
        face.type("S103     ·     示例数据",1110,40,21,350,ink,0);
        for(int i=0;i<3;i++){
            g.translate(24+422*i,78);
            face.type(new String[]{"未开启中屏歌词","显示中屏歌词","手动缩放与移动"}[i],203,19,20,390,white,0);
            g.translate(0,48);
            g.setClip(0,0,406,824);
            g.setColor(new Color(0x141933));g.fillRect(0,0,406,824);
            int aw=art.getWidth()*360/art.getHeight();
            g.drawImage(art,(406-aw)*2/5,0,aw,360,null);
            g.setPaint(new GradientPaint(0,197,new Color(0x00141933,true),0,360,new Color(0x141933)));
            g.fillRect(0,197,406,164);
            g.translate(8,8);
            AdaptiveGrid grid=new AdaptiveGrid(390f/808,32767,i==1,true,AdaptiveGrid.defaults,
                i==2?new float[]{0,.12f,.70f,.38f}:null,.18f);
            if(grid.music!=null){
                float cy=grid.music.h*404;
                face.type("中屏歌词预留区",195,cy-32,23,365,white,1);
                face.type("歌名  /  歌手  /  同步歌词  /  播放控制",195,cy+8,16,365,white,0);
                for(int j=0;j<46;j++){
                    float a=3+(float)Math.abs(14*Math.sin(j*.45)*Math.cos(j*.18));
                    face.stroke(37+j*7,cy+60-a,37+j*7,cy+60+a,3,ink);
                }
            }
            for(Cluster.Cell cell:grid.cells){
                int id=cell.id,x=Math.round(cell.x*390)+4,y=Math.round(cell.y*808)+4;
                int w=Math.round(cell.w*390)-8,h=Math.round(cell.h*808)-8;
                g.translate(x,y);
                g.setPaint(new GradientPaint(0,0,new Color(0xdf292848,true),w,h,new Color(0xf0081026,true)));
                g.fillRoundRect(0,0,w,h,24,24);
                g.setColor(new Color(0x52668e));g.drawRoundRect(0,0,w,h,24,24);
                if(id==8){
                    SpeedDial.draw(face,4,120,"GPS 速度","36.8","km/h",w,h,ink,white);
                    if(i==2){
                        face.stroke(w/2-20,7,w/2+20,7,3,ink);
                        for(int k:new int[]{14,21})face.stroke(w-k,h-6,w-6,h-k,3,ink);
                    }
                }else{
                    String label=id<11?Protocol.labels[id]:ThemeSheet.info[id-11];
                    String unit=id<11?Protocol.units[id]:id==13?"°C":id==14?"%":"";
                    face.type(label,w*.5f,h*.27f,14,w*.88f,0xffc7e6fa,0);
                    face.type(ThemeSheet.values[id]+" "+unit,w*.5f,h*.65f,Math.min(26,h*.35f),w*.89f,white,1);
                }
                g.translate(-x,-y);
            }
            g.setClip(null);g.translate(-32-422*i,-134);
        }
        g.dispose();ImageIO.write(out,"png",new File(args[0]));
    }
}

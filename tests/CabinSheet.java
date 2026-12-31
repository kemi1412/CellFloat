package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.image.*;
import java.awt.geom.*;
import javax.imageio.ImageIO;
import java.io.*;
import static java.lang.Math.*;

/** Shared layout, dial and field drawing, with desktop approximation of Android glass and controls. */
public class CabinSheet {
    static final String[] data={"83.34","8.63","92","4","68.94","455","99.6","1.44","36.8","18.42","42","19:07","多云","8.8","54"};
    static final String[] labels={"总电压","运行电流","剩余电量","最大压差","剩余容量","运行功率","预计剩余续航里程","每安时里程","GPS速度","已骑行里程","已骑行时间","12/31 周四","本地天气","室外气温","相对湿度"};
    static final String[] units={"V","A","%","mV","Ah","W","km","km/Ah","km/h","km","min","","","°C","%"};
    static BufferedImage render(int m,int w,int h,boolean music)throws Exception{
        ThemeSheet f=new ThemeSheet();SkySheet sky=new SkySheet();
        BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=f.g=sky.g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        String name=new String[]{"","sakura","metro","aurora"}[m];
        BufferedImage pic=ImageIO.read(new File("res/drawable-nodpi/"+name+".png"));
        int tone=CabinArt.tones[m],base=CabinArt.dark[m];
        float dh=h*(w>=h?.52f:.365f),scale=max(w/(float)pic.getWidth(),dh/pic.getHeight());
        int iw=round(pic.getWidth()*scale),ih=round(pic.getHeight()*scale);
        g.drawImage(pic,(w-iw)/2,round((dh-ih)*.53f),iw,ih,null);
        g.setPaint(new LinearGradientPaint(0,0,0,dh,new float[]{0,.4f,1},new Color[]{new Color(f.tint(base,142),true),new Color(f.tint(base,99),true),new Color(base)}));
        g.fillRect(0,0,w,h);
        int rw=w/3,rh=h/3;
        RimRibbon ribbon=new RimRibbon(rw,rh);
        RideSequence state=new RideSequence();state.stage=RideSequence.RUN;
        ribbon.render(m==1?33:m==2?29:28,12,tone,44,46,2.7,.7,36.8f/120,state);
        BufferedImage strip=new BufferedImage(rw,rh,BufferedImage.TYPE_INT_ARGB);
        strip.setRGB(0,0,rw,rh,ribbon.pixels,0,rw);
        g.drawImage(strip,0,0,w,h,null);
        float d=min(w,h),edge=d*.019f,gap=edge*.55f,W=w-2*edge,H=h-2*edge;
        CabinGrid layout=new CabinGrid(m,W/H,32767,music,AdaptiveGrid.defaults,null);
        Cluster.Cell panel=layout.panel;
        if(panel!=null){
            float x=edge+panel.x*W,y=edge+panel.y*H;
            g.setPaint(new GradientPaint(0,y,new Color(f.tint(tone,56),true),0,y+panel.h*H,new Color(0x67102135,true)));
            Shape clip=new RoundRectangle2D.Float(x,y,panel.w*W,panel.h*H,d*.092f,d*.092f);
            g.fill(clip);f.pen(0x57ffffff,1);g.draw(clip);
            for(Cluster.Cell r:layout.cells)if(r.rank==1&&r.x==panel.x&&r.y>panel.y)
                f.stroke(x+.04f*panel.w*W,edge+r.y*H,x+.96f*panel.w*W,edge+r.y*H,1,0x34ffffff);
        }
        for(Cluster.Cell r:layout.cells){
            int id=r.id;
            float x=edge+gap+r.x*W,y=edge+gap+r.y*H;
            g.translate(x,y);
            CabinArt.field(f,sky,m,id,labels[id],data[id],units[id],r.w*W-2*gap,r.h*H-2*gap,tone,0xfffafaff,2,false,120,36.8f/120);
            g.translate(-x,-y);
        }
        if(music){
            Cluster.Cell b=layout.song;
            float cx=edge+(b.x+b.w/2)*W,cy=edge+(b.y+b.h/2)*H;
            float sw=b.w*W,sh=b.h*H,em=min(sw/14,sh/10);
            f.type("暮色骑行",cx,cy-sh*.386f,em,sw*.9f,tone,1);
            f.type("演示歌手",cx,cy-sh*.283f,em*.66f,sw*.9f,0xcceeeeee,0);
            f.type("晚风把云吹向远山",cx,cy-sh*.14f,em*.83f,sw*.92f,0xaaffffff,0);
            f.type("沿着湖岸慢慢向前",cx,cy-sh*.012f,em*1.13f,sw*.95f,0xffffffff,1);
            f.type("灯火落进水面",cx,cy+sh*.102f,em*.83f,sw*.92f,0xaaffffff,0);
            for(int j=-28;j<=28;j++){
                float xx=cx+j*sw*.014f,len=em*(.05f+.42f*abs((float)(cos(j*1.72)*sin(j*.22))));
                f.stroke(xx,cy+sh*.24f-len,xx,cy+sh*.24f+len,em*.13f,tone);
            }
            f.type("◀      Ⅱ      ▶",cx,cy+sh*.396f,em,sw*.95f,tone,1);
        }
        float x=w>h?w-d*.106f:d*.106f,y=w>h?d*.106f:h-d*.106f;
        f.block(x-d*.065f,y-d*.065f,d*.13f,d*.13f,d*.065f,tone);
        f.type("GO",x,y,d*.056f,d*.11f,base,2);
        float sx=w>h?x:w/2,sy=w>h?h/2:y;
        for(int i=-1;i<=1;i++){float yy=sy+d*i*.016f;f.stroke(sx-.03f*d,yy,sx+.03f*d,yy,3,tone);f.block(sx+i*.012f*d-4,yy-4,8,8,4,tone);}
        InkSheet pet=new InkSheet();pet.g=g;g.translate(w-d*.173f,h-d*.173f);g.scale(d*.00137,d*.00137);pet.draw(m==1?39:m==2?44:40,240);
        g.dispose();return out;
    }
    public static void main(String[] args)throws Exception{
        for(int m=1;m<=3;m++)for(int i=0;i<4;i++)
            ImageIO.write(render(m,i%2==0?640:1280,i%2==0?1360:640,i>=2),"png",new File(args[0]+m+"-"+i+".png"));
    }
}

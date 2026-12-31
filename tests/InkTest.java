package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.image.*;
import java.util.*;

public class InkTest {
    public static void main(String[] args){
        InkSheet art=new InkSheet();
        BufferedImage img=new BufferedImage(140,140,BufferedImage.TYPE_INT_ARGB);
        int[] pixels=((DataBufferInt)img.getRaster().getDataBuffer()).getData();
        Set<Integer> unique=new HashSet<>();
        for(int id=25;id<=64;id++){
            int minX=100,minY=100,maxX=0,maxY=0;
            Set<Integer> frames=new HashSet<>();
            for(int f=0;f<72;f++){
                Arrays.fill(pixels,0);
                art.g=img.createGraphics();art.g.translate(20,20);
                art.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                art.draw(id,f*4800/72);art.g.dispose();
                int hash=Arrays.hashCode(pixels);
                if(f==0&&!unique.add(hash))throw new AssertionError();
                frames.add(hash);
                for(int i=0;i<pixels.length;i++)if(pixels[i]!=0){
                    int x=i%140-20,y=i/140-20;
                    minX=Math.min(minX,x);minY=Math.min(minY,y);
                    maxX=Math.max(maxX,x);maxY=Math.max(maxY,y);
                }
            }
            if(id<35?frames.size()!=1:frames.size()<12)throw new AssertionError(id);
            if(minX<0||minY<0||maxX>99||maxY>99)throw new AssertionError(id+" "+minX+","+minY+" "+maxX+","+maxY);
        }
    }
}

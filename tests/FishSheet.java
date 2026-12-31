package cn.cellfloat.monitor;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.util.*;
import javax.imageio.ImageIO;
import java.io.File;

public class FishSheet extends InkPal {
    Graphics2D g;
    final ArrayDeque<AffineTransform> stack=new ArrayDeque<>();
    void push(float x,float y,float angle){stack.push(g.getTransform());g.translate(x,y);g.rotate(Math.toRadians(angle));}
    void pop(){g.setTransform(stack.pop());}
    void paint(Shape s,int fill,int line,float w){
        if(fill!=N){g.setColor(new Color(fill));g.fill(s);}
        if(line!=N){g.setColor(new Color(line));g.setStroke(new BasicStroke(w,1,1));g.draw(s);}
    }
    void oval(float x,float y,float a,float b,int fill,int line,float width){
        paint(new Ellipse2D.Float(x-a,y-b,a*2,b*2),fill,line,width);
    }
    final HashMap<String,Path2D.Float> cache=new HashMap<>();
    void path(String data,int fill,int line,float width){
        Path2D.Float shape=cache.get(data);
        if(shape==null){
            shape=new Path2D.Float();
            String[] words=data.replaceAll("([MLQCZ])"," $1 ").trim().split(" +");
            for(int i=0;i<words.length;){
                String op=words[i++];
                if(op.equals("Z")){shape.closePath();continue;}
                float x=Float.parseFloat(words[i++]),y=Float.parseFloat(words[i++]);
                if(op.equals("M"))shape.moveTo(x,y);
                else if(op.equals("L"))shape.lineTo(x,y);
                else if(op.equals("Q"))shape.quadTo(x,y,Float.parseFloat(words[i++]),Float.parseFloat(words[i++]));
                else if(op.equals("C"))shape.curveTo(x,y,Float.parseFloat(words[i++]),Float.parseFloat(words[i++]),Float.parseFloat(words[i++]),Float.parseFloat(words[i++]));
                else throw new AssertionError(data);
            }
            cache.put(data,shape);
        }
        paint(shape,fill,line,width);
    }
    final String[] names={"泡泡鱼", "困困鱼", "充气河豚", "蝴蝶结鱼", "翻滚鱼", "太空鱼", "大厨鱼", "拳击鱼", "小灯笼", "耳机鱼", "国王鱼", "竹蜻蜓", "发芽鱼", "摇摆绅士", "奶茶鱼", "墨镜鱼", "斗笠鱼", "泳圈鱼", "魔法鱼", "比心鱼"};
    final String[] previous={"歪冠鹅","早八吐司","虾到呆","刺头花","躺平橘","委屈蛋","对眼蛙","红帽菇","鱼有点懵","酷太阳","蹦跶兔","招财喵","小雨团","滑板肠","摇摆星","软糖水母","呼噜包","飞碟豆","鼓手鸡","火箭企鹅"};
    void frame(BufferedImage out,boolean poster,long ms){
        g=out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x10182a));g.fillRect(0,0,1100,1200);
        Font font=new Font("Noto Sans CJK SC",Font.BOLD,22);
        for(int i=0;i<20;i++){
            int x=18+214*(i%5),y=88+232*(i/5%2)+((i>=10)?566:0);
            if(i%10==0){
                g.setColor(new Color(0x94ebdb));g.setFont(font.deriveFont(29f));
                g.drawString(i==0?"大肥鱼    /    PUFFERS   01—10":"大肥鱼    /    PUFFERS   11—20",25,y-28);
            }
            g.setColor(new Color(0x1d2a41));g.fillRoundRect(x,y,204,222,34,34);
            push(x+12,y+1,0);g.scale(1.8,1.8);draw(45+i,ms);pop();
            g.setColor(new Color(0xfff2dc));g.setFont(font);
            g.drawString(names[i],x+102-g.getFontMetrics().stringWidth(names[i])/2,y+202);
        }
        g.dispose();
    }
    public static void main(String[] args)throws Exception{
        FishSheet art=new FishSheet();
        boolean poster=args.length>0;
        BufferedImage out=new BufferedImage(1100,1132,BufferedImage.TYPE_3BYTE_BGR);
        for(int i=0;i<(poster?1:144);i++){
            art.frame(out,poster,poster?280:i*1000/30);
            if(poster)ImageIO.write(out,"png",new File(args[0]));
            else System.out.write(((DataBufferByte)out.getRaster().getDataBuffer()).getData());
        }
    }
}

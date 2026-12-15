package cn.cellfloat.monitor;
import java.util.*;
public final class GeometryTest{
 static int checks;
 static void ok(boolean x){if(!x)throw new AssertionError("geometry check "+checks);checks++;}
 static int[] req(int value){int[] a=new int[11];Arrays.fill(a,value);return a;}
 static int[] order(){int[] a=new int[11];for(int i=0;i<a.length;i++)a[i]=i;return a;}
 static void verify(int l,int t,int r,int b,int[] desired,int layout,int mask){
  BubbleGeometry.Layout g=BubbleGeometry.arrange(l,t,r,b,desired,8,layout,order());
  BubbleGeometry.fit(g.x,g.y,g.size,mask,l,t,r,b);
  for(int i=0;i<g.size.length;i++){ok(g.size[i]>=1);ok(g.x[i]>=l);ok(g.y[i]>=t);ok(g.x[i]+g.size[i]<=r);ok(g.y[i]+g.size[i]<=b);}
 }
 public static void main(String[] args){
  int[] varied={44,130,44,130,44,130,72,80,60,90,55};
  for(int layout=0;layout<4;layout++){
   verify(0,24,360,640,req(72),layout,2047);
   verify(16,40,624,340,req(130),layout,2047);
   verify(4,30,216,170,varied,layout,2047);
   verify(0,0,1,1,req(130),layout,2047);
   for(int mask=0;mask<2048;mask+=37)verify(2,12,390,820,varied,layout,mask);
  }
  Random random=new Random(67291);
  for(int k=0;k<500;k++){
   int left=random.nextInt(50),top=random.nextInt(80),right=left+1+random.nextInt(1000),bottom=top+1+random.nextInt(1600),layout=random.nextInt(4);
   int[] sizes=new int[11];for(int i=0;i<sizes.length;i++)sizes[i]=44+random.nextInt(87);
   verify(left,top,right,bottom,sizes,layout,random.nextInt(2048));
  }
  int[] x=new int[11],y=new int[11],s=req(20);for(int i=0;i<11;i++){x[i]=10+i*13;y[i]=20+i*9;}
  BubbleGeometry.fit(x,y,s,2047,0,0,500,500);int[] ax=x.clone(),ay=y.clone();for(int i=0;i<11;i++){ax[i]+=12;ay[i]-=9;}
  BubbleGeometry.fit(ax,ay,s,2047,0,0,500,500);for(int i=1;i<11;i++){ok(ax[i]-ax[0]==x[i]-x[0]);ok(ay[i]-ay[0]==y[i]-y[0]);}
  System.out.println(checks+" geometry checks passed");
 }
}

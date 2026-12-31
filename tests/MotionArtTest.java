package cn.cellfloat.monitor;
import java.util.*;
final class MotionArtTest extends MotionArt {
    int count,hash;
    void vertex(float x,float y,float width,int color){
        if(!Float.isFinite(x+y+width)||width<0||(color>>>24)>212)throw new AssertionError();
        count++;
        hash=31*hash+Float.floatToIntBits(x)+Float.floatToIntBits(y)*13+Float.floatToIntBits(width);
    }
    void line(float x,float y,float a,float b,float width,int c){vertex(x,y,width,c);vertex(a,b,width,c);}
    void circle(float x,float y,float r,float width,int c){vertex(x+r,y,width,c);}
    void text(String s,float x,float y,float size,float rotation,float width,int c){vertex(x,y,size,c);}
    void path(float[] xy,int n,boolean closed,float width,int c){
        for(int j=0;j<n;j++)vertex(xy[2*j],xy[2*j+1],width,c);
    }
    public static void main(String[] args){
        MotionArtTest art=new MotionArtTest();
        int runs=0;
        for(int[] dim:new int[][]{{360,800},{800,360},{120,72},{300,300}}){
            for(int size:new int[]{10,72,100}){
                Set<Integer> forms=new HashSet<>();
                for(int id=1;id<WASH;id++){
                    int prev=0;
                    for(int frame=0;frame<16;frame++){
                        art.count=art.hash=0;
                        art.draw(id,8,0xff93a2e7,size,100,1.65f+.14f*frame,.2f,.7f,dim[0],dim[1]);
                        if(art.count==0||art.hash==prev||frame==0&&!forms.add(art.hash))throw new AssertionError("motion "+id+" frame "+frame);
                        prev=art.hash;runs++;
                    }
                }
            }
        }
        System.out.println(runs+" animation geometry changes, opacity limits and distinct shapes passed");
    }
}

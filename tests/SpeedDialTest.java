package cn.cellfloat.monitor;
final class SpeedDialTest extends Cluster.Face {
    float w,h;
    int marks;
    void point(float x,float y){
        if(!Float.isFinite(x+y)||x<0||x>w||y<0||y>h)throw new AssertionError(x+","+y);
    }
    void stroke(float x,float y,float a,float b,float width,int color){point(x,y);point(a,b);marks++;}
    void arc(float x,float y,float r,float start,float sweep,float width,int color){point(x-r,y);point(x+r,y);point(x,y-r);}
    void block(float x,float y,float a,float b,float radius,int color){point(x,y);point(x+a,y+b);}
    void type(String s,float x,float y,float size,float max,int color,int weight){point(x,y);}
    public static void main(String[] args){
        SpeedDialTest f=new SpeedDialTest();
        for(String v:new String[]{null,"—","NaN","Infinity","","-1"})if(SpeedDial.fraction(v,120)!=-1)throw new AssertionError();
        int n=0;
        for(int mode=1;mode<=SpeedDial.LAST;mode++)for(int range:new int[]{60,120,180})for(int width:new int[]{96,220,440,740}){
            f.w=width;f.h=220;f.marks=0;
            SpeedDial.draw(f,mode,range,"GPS","—","km/h",f.w,f.h,-1,-1);
            int missing=f.marks;
            for(int v=0;v<=180;v++){
                f.marks=0;
                if(SpeedDial.fraction(""+v,range)!=Math.min(1,v/(float)range))throw new AssertionError();
                SpeedDial.draw(f,mode,range,"GPS",v+".8","km/h",f.w,f.h,-1,-1);
                if(f.marks<=missing)throw new AssertionError();n++;
            }
        }
        System.out.println(n+" dial geometry and speed mapping checks passed");
    }
}

package cn.cellfloat.monitor;
public class NavViewportTest {
    public static void main(String[] args){
        NavViewport v=new NavViewport();
        v.zoom(2,100,70,500,300);
        if(v.x!=-100||v.y!=-70)throw new AssertionError();
        for(int i=0;i<5000;i++){
            float w=i%2==0?320:800,h=i%2==0?800:320;
            v.zoom(i%5==0?.46f:1.4f,i%310,i%300,w,h);
            v.move(i%400-180,i%500-270,w,h);
            if(v.x>0||v.y>0||v.x<w*(1-v.scale)||v.y<h*(1-v.scale)||v.scale<1||v.scale>3)
                throw new AssertionError();
        }
        for(int api=26;api<=36;api++)for(int f=0;f<4;f++)
            if(NavViewport.mayLaunch(api,(f&1)!=0,(f&2)!=0)!=(api>=29&&f==3))throw new AssertionError();
        System.out.println("5000 navigation viewport and 44 launch policy cases passed");
    }
}

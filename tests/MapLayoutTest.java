package cn.cellfloat.monitor;

public final class MapLayoutTest {
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        int cases=0;
        java.util.Random rng=new java.util.Random(84);
        for(int i=0;i<12000;i++){
            int width=260+rng.nextInt(3000),height=220+rng.nextInt(2700);
            float d=1+rng.nextInt(4);
            MapFrame frame=new MapFrame(width,height,width>height,d,-1,-1,-1);
            check(frame.w>frame.h&&frame.x>=0&&frame.y>=0);
            check(frame.draggedWidth(frame.w,40,10)>frame.w);
            check(frame.draggedWidth(frame.w,-40,-10)<frame.w);
            frame.move(rng.nextInt(2*width)-width/2,rng.nextInt(2*height)-height/2);
            frame.resize(rng.nextInt(2*width)-width/3);
            check(frame.w>frame.h&&Math.abs(frame.w-frame.h*MapFrame.ASPECT)<1.1f);
            check(frame.x>=0&&frame.y>=0&&frame.x+frame.w<=width&&frame.y+frame.h<=height);
            int prev=0;
            for(int percent:new int[]{20,35,48,60,90}){
                int small=frame.displayed(1,percent,d);
                check(frame.displayed(0,percent,d)==frame.w);
                check(small>=prev&&small<=frame.w&&small>=Math.min(frame.w,Math.round(76*d)));
                check(small<=frame.displayed(.5f,percent,d)&&frame.displayed(.5f,percent,d)<=frame.w);
                prev=small;
            }
            MapFrame restored=new MapFrame(width,height,width>height,d,frame.size(),frame.left(),frame.top());
            check(restored.x==frame.x&&restored.y==frame.y&&restored.w==frame.w);
        }
        MapFrame tall=new MapFrame(543,1160,false,1.47f,-1,-1,-1);
        check(60+tall.y>=318&&60+tall.y+tall.h<655);
        MapFrame wide=new MapFrame(1130,533,true,1.47f,-1,-1,-1);
        check(46+wide.y>203&&46+wide.y+wide.h<435&&50+wide.w<750);
        System.out.println("12000 full landscape overlay position, resize and persistence simulations passed");
        for(int[] screen:new int[][]{{589,1280},{1280,589},{360,640},{640,360},{1080,2400},{2400,1080},{2220,2200},{768,1024}}){
            int w=screen[0],h=screen[1];
            for(int count=1;count<=15;count++)for(int den=1;den<=4;den++){
                MapLayout g=new MapLayout(w,h,w>h,count,den);
                check(g.width>0&&g.height>0&&g.width<=w);
                check(g.rows*g.columns>=count&&(g.rows-1)*g.columns<count);
                if(w>h)check(g.top>=h*.33&&g.top+g.height<=h*.69&&g.width<=w*.55);
                else check(g.top>=h*.23&&g.top+g.height<=h*.53);
                cases++;
            }
        }
        MapLayout portrait=new MapLayout(510,1160,false,15,1.5f);
        check(60+portrait.top>=318&&60+portrait.top+portrait.height<655);
        MapLayout landscape=new MapLayout(1130,533,true,15,1.5f);
        check(46+landscape.top>203&&46+landscape.top+landscape.height<435&&50+landscape.width<750);
        check(MapLayout.touched(MapLayout.HIDE)==0&&MapLayout.touched(MapLayout.FADE)<.2f);
        for(int percent=0;percent<105;percent++)for(int limit=0;limit<=100;limit++){
            float a=MapLayout.opacity(percent,limit*.01f);
            check(a>=0&&a<=.78f&&a<=limit*.01f);
        }
        System.out.println(cases+" navigation layouts, two reference viewports and opacity bounds passed");
    }
}

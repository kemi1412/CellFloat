package cn.cellfloat.monitor;

public class RideGeometryTest {
    public static void main(String[] args){
        if(RideGeometry.topContent(5,false,false)!=9||RideGeometry.topContent(2,true,false)!=9||
            RideGeometry.topContent(2,true,true)!=2||RideGeometry.topContent(6,true,false)!=6)throw new AssertionError();
        for(int i=0;i<=300;i++){
            float free=RideGeometry.avoidGrip(i,300,100,194,48);
            if(free<0||free>300||free+48>100&&free<194)throw new AssertionError();
        }
        if(RideGeometry.nearestEdge(0,30,200,100)!=0||RideGeometry.nearestEdge(190,50,200,100)!=1||
            RideGeometry.nearestEdge(100,0,200,100)!=2||RideGeometry.nearestEdge(100,99,200,100)!=3)throw new AssertionError();
        boolean[] menu=new boolean[23];
        for(int[] group:RideGeometry.groups)for(int id:group){if(menu[id])throw new AssertionError();menu[id]=true;}
        for(int i=0;i<=22;i++){
            if(!menu[i])throw new AssertionError();
            boolean controls=i<4||i==11||i==13||i==14;
            if(RideGeometry.immersive(i)==controls)throw new AssertionError();
        }
        String[] missing=new String[11];
        for(int mask=1;mask<=2047;mask++){
            int selected=mask|1<<DashLayout.DATE;
            boolean keep=DashLayout.keepSlots(false,0,false,true);
            int visible=DashLayout.visible(selected,missing,1<<DashLayout.DATE,keep,false,false);
            if(visible!=selected||SkyLayout.arrange(2.17f,visible).size()!=Integer.bitCount(selected))throw new AssertionError();
        }
        if(DashLayout.keepSlots(false,0,true,true)||DashLayout.keepSlots(true,4,false,true)
                ||DashLayout.keepSlots(false,0,false,false))throw new AssertionError();
        System.out.println("2047 offline dashboard selections retained");
        for(boolean title:new boolean[]{true,false}){
            if(RideGeometry.motion(0,0,6,title)!=0||RideGeometry.motion(4,-5,6,title)!=0
                    ||RideGeometry.motion(11,20,6,title)!=2||RideGeometry.motion(title?-28:28,1,6,title)!=1
                    ||RideGeometry.motion(title?28:-28,0,6,title)!=-1)throw new AssertionError();
        }
        for(int travel=0;travel<=2500;travel+=5)for(int delta=-2600;delta<=2600;delta+=13){
            int x=RideGeometry.anchor(travel,RideGeometry.move(500,delta,travel));
            if(x<0||x>travel||Math.abs(x-Math.max(0,Math.min(travel,travel*.5f+delta)))>2)throw new AssertionError();
        }
        System.out.println("Gesture classification and 200901 edge positions passed");
        if(RideGeometry.commit(0,0)||!RideGeometry.commit(6,560)||RideGeometry.commit(50,-600)
                ||!RideGeometry.commit(20,0)||RideGeometry.resize(230,40,true,165,500)!=190
                ||RideGeometry.resize(230,40,false,165,500)!=270||RideGeometry.resize(230,-200,false,165,500)!=165
                ||RideGeometry.duration(100,200,3000)>=RideGeometry.duration(100,200,0))throw new AssertionError();
        if(!RideGeometry.release(false,55,55,0)||RideGeometry.release(true,-55,55,0)
                ||RideGeometry.release(false,25,80,0)||!RideGeometry.release(true,-25,80,0)
                ||RideGeometry.release(false,0,80,0)||RideGeometry.release(true,-6,6,-520))
            throw new AssertionError("release or reversal");
        if(!RideGeometry.returnStroke(20,3,7)||RideGeometry.returnStroke(-20,0,7)
            ||RideGeometry.returnStroke(10,10,7)||RideGeometry.returnStroke(2,0,7))throw new AssertionError("return lane");
        for(int h=100;h<=1800;h+=5)for(int y=0;y<=h-94;y++){
            int top=RideGeometry.returnTop(h,88,y,94);
            if(top<0||top+88>h)throw new AssertionError("return control outside screen");
            if((y>=88||h-y-94>=88)&&top<y+94&&top+88>y)throw new AssertionError("overlapping controls");
        }
        System.out.println("Whole-dashboard handle placement passed");
        int cases=0;
        for(int edge=0;edge<4;edge++){
            int sign=edge%2==0?1:-1;
            for(int span:new int[]{160,240,320,411,600,960,1440,2560}){
                int size=RideGeometry.size(span,edge<2?300:310,84);
                if(size<=0||size>span||size>310)throw new AssertionError();
                for(int x=0;x<=size+30;x++){
                    float dx=RideGeometry.inward(edge,sign*x);
                    float a=RideGeometry.offset(edge,size,dx,false);
                    float b=RideGeometry.offset(edge,size,-dx,true);
                    if(a!=-sign*Math.max(0,size-x)||b!=-sign*Math.min(size,x))throw new AssertionError();
                    float pull=RideGeometry.gripTravel(edge,size,Math.abs(a));
                    float push=RideGeometry.gripTravel(edge,size,Math.abs(b));
                    if(pull!=sign*Math.min(size,x)||push!=sign*Math.max(0,size-x)
                            ||pull+push!=sign*size)throw new AssertionError("grip out of sync");
                    cases++;
                }
            }
        }
        System.out.println(cases+" edge panel movement checks passed");
    }
}

package cn.cellfloat.monitor;

final class RideGeometry {
    static int nearestEdge(float x,float y,float width,float height){
        float dx=Math.min(x,width-x),dy=Math.min(y,height-y);
        return dx<=dy?(x<=width/2?0:1):(y<=height/2?2:3);
    }
    static float avoidGrip(float at,float max,float start,float end,float size){
        if(at+size<=start||at>=end)return at;
        float before=start-size,after=end;
        if(before>=0&&(after>max||at-before<after-at))return before;
        return Math.min(max,Math.max(0,after));
    }
    static final int[][] groups={{9,10,22,14,19,20,21,18},{15,4,7,6,5},{8,12,16,17,11},{0,2,1,13,3}};
    static boolean immersive(int type){
        return type>=4&&type<=10||type==12||type>=15&&type<=22;
    }
    static int topContent(int previous,boolean saved,boolean migrated){
        if(!saved||!migrated&&previous==2)return 9;
        return previous;
    }
    static int returnTop(int available,int height,int otherTop,int otherHeight){
        int end=Math.max(0,available-height);
        int gap=Math.min(height/5,end/6);
        return otherTop>=available-otherTop-otherHeight?Math.min(gap,Math.max(0,otherTop-height)):
            Math.max(end-gap,Math.min(end,otherTop+otherHeight));
    }
    static int anchor(int travel,int position){
        return Math.round(travel*position/1000f);
    }
    static int move(int origin,float distance,int travel){
        if(travel<=0)return origin;
        return Math.max(0,Math.min(1000,origin+Math.round(distance*1000f/travel)));
    }
    // 0 undecided, 1 pull, 2 slide along edge, -1 wrong direction.
    static int motion(float inward,float along,int slop,boolean title){
        if(Math.max(Math.abs(inward),Math.abs(along))<=slop)return 0;
        if(Math.abs(along)>Math.abs(inward))return 2;
        return (title?-inward:inward)>0?1:-1;
    }
    static boolean commit(float dp,float velocity){
        if(velocity < -450)return false;
        return dp>=15||dp>=4&&velocity>280;
    }
    // The grip moves in safe-area coordinates, independently of the cutout inset.
    static float gripTravel(int edge,int span,float hidden){
        return inward(edge,Math.max(0,Math.min(span,span-hidden)));
    }
    static boolean returnStroke(float outward,float cross,int threshold){
        return outward>threshold&&outward>Math.abs(cross)*1.4f;
    }
    static boolean release(boolean wasOpen,float delta,float farthest,float speed){
        float forward=wasOpen?-delta:delta;
        float velocity=wasOpen?-speed:speed;
        boolean reversed=farthest-forward>=15&&velocity<280;
        return wasOpen!=(!reversed&&commit(forward,velocity));
    }
    static int duration(float remaining,int size,float velocity){
        float rate=Math.max(size*5f,Math.abs(velocity));
        return Math.min(220,Math.max(75,Math.round(1000*remaining/rate)));
    }
    static int resize(int start,float delta,boolean reverse,int minimum,int span){
        return Math.max(1,Math.min(span*94/100,Math.max(minimum,start+Math.round(reverse?-delta:delta))));
    }
    static int size(int available,int cap,int percent){
        return Math.max(1,Math.min(cap,available*percent/100));
    }
    // Edge order is left, right, top, bottom. Positive input always moves inward.
    static float inward(int edge,float movement){return edge%2==0?movement:-movement;}
    static float offset(int edge,int size,float inward,boolean closing){
        float hidden=Math.max(0,Math.min(size,(closing?0:size)-inward));
        return edge%2==0?-hidden:hidden;
    }
}

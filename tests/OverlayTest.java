package cn.cellfloat.monitor;
import java.util.*;
final class OverlayTest {
    static long checks;
    static void ok(boolean x){checks++;if(!x)throw new AssertionError("check "+checks);}
    static final String reversed="10,9,8,7,6,5,4,3,2,1,0,9,-1,20,no";
    static void layouts(int mask,int width,int height,int[] sizes){
        int[] ids=BubbleGrid.order(mask,reversed);int n=11;
        ok(ids.length==Integer.bitCount(mask));
        for(int i:ids){ok((mask&(1<<i))!=0&&i<n);n=i;}
        for(int mode=0;mode<=BubbleGrid.ORBIT;mode++){
            BubbleGeometry.Layout a=BubbleGrid.arrange(3,21,width-5,height-18,sizes,10,mode,ids);
            for(int i:ids){
                int x=a.x[i],y=a.y[i],s=a.size[i];
                ok(s>0&&x>=3&&y>=21&&x+s<=width-5&&y+s<=height-18);
                for(int j:ids)if(i<j){
                    if(!(x+s<=a.x[j]||x>=a.x[j]+a.size[j]||y+s<=a.y[j]||y>=a.y[j]+a.size[j]))
                        throw new AssertionError("overlap "+mask+" "+width+"x"+height+" mode "+mode+" indices "+i+" "+j);
                    checks++;
                }
            }
        }
    }
    public static void main(String[] args){
        ok(BubbleGrid.gap(-1)==0&&BubbleGrid.gap(6)==6&&BubbleGrid.gap(9999)==32);
        for(int index=0;index<BubbleGrid.MENU.length;index++)ok(BubbleGrid.index(BubbleGrid.MENU[index])==index);
        ok(BubbleGrid.ordered(4,2047,"")[0]==8);
        ok(BubbleGrid.ordered(4,63,"")[0]==2);
        ok(BubbleGrid.ordered(4,2047,"3,6,2")[0]==3);
        ok(BubbleGrid.ordered(4,23,"3,6,2")[0]==2);
        for(int w:new int[]{241,377,843})for(int h:new int[]{227,460,874})
            for(int mask=1;mask<=2047;mask++){
                int[] order=BubbleGrid.ordered(4,mask,"");
                int[] sizes={44,130,72,72,99,70,77,45,66,51,73};
                BubbleGeometry.Layout dense=BubbleGrid.arrange(0,0,w,h,sizes,mask%33,BubbleGrid.DISC,order);
                if(order.length>=5){
                    int first=order[0];
                    ok(Math.abs(2*dense.x[first]+dense.size[first]-w)<=1);
                    ok(Math.abs(2*dense.y[first]+dense.size[first]-h)<=1);
                }
                for(int a:order){
                    int x=dense.x[a],y=dense.y[a],size=dense.size[a];
                    ok(x>=0&&y>=0&&x+size<=w&&y+size<=h&&size>0);
                    for(int b:order)if(a!=b)
                        ok(x+size<=dense.x[b]||dense.x[b]+dense.size[b]<=x||y+size<=dense.y[b]||dense.y[b]+dense.size[b]<=y);
                }
            }
        int[] equal=new int[11];Arrays.fill(equal,72);
        for(int space=0;space<=32;space++){
            for(int n=1;n<=11;n++){
                int[] ids=BubbleGrid.order((1<<n)-1,"");
                for(int mode=0;mode<=BubbleGrid.ORBIT;mode++){
                    BubbleGeometry.Layout grid=BubbleGrid.arrange(0,0,1500,1500,equal,space,mode,ids);
                    if(n>1&&mode==1)ok(grid.x[1]-grid.x[0]-grid.size[0]==space);
                    if(n>1&&mode==2)ok(grid.y[1]-grid.y[0]-grid.size[0]==space);
                    for(int i:ids)for(int j:ids)if(i<j){
                        int x=Math.abs(grid.x[i]-grid.x[j]),y=Math.abs(grid.y[i]-grid.y[j]);
                        ok(Math.max(x,y)>=72+space);
                    }
                }
            }
        }
        for(int selected=0;selected<2048;selected++){
            for(int avail=0;avail<2048;avail++)ok(DisplayPolicy.mask(selected,avail)==(selected&avail));
            int[] sizes={45,63,55,98,111,123,56,61,50,44,67};
            layouts(selected,320,640,sizes);layouts(selected,880,375,sizes);
            Arrays.fill(sizes,208);layouts(selected,280,380,sizes);
        }
        for(int n=1;n<=11;n++)for(int w:new int[]{232,360,600,940})
            for(int h:new int[]{260,700})for(int scale:new int[]{50,75,100,130,160}){
                Rail a=new Rail(n,w,h,1,scale);
                ok(a.width>0&&a.height>0&&a.width<=w&&a.height<=h);
                ok(a.at(-1,-1)==0&&a.at(1,1)==n-1);
                for(int i=0;i<n;i++)ok(a.at((i%a.cols+.5f)/a.columns(i/a.cols),(i/a.cols+.5f)/a.rows)==i);
                for(int s:new int[]{0,w-a.width,h-a.height})
                    for(int x:new int[]{0,499,1000}){
                        int at=Rail.anchor(s,x);ok(at>=0&&at<=s);
                        ok(Rail.anchor(s,Rail.encode(s,at,x))==at);
                    }
            }
        String[] blank=DisplayPolicy.readings(null,null,false);
        ok(DisplayPolicy.available(blank)==0);ok(DisplayPolicy.summary(blank,2047,",").isEmpty());
        String[] valid=DisplayPolicy.readings(null,new String[]{"0.0","0.00","0"},true);
        ok(DisplayPolicy.available(valid)==1792);
        ok(DisplayPolicy.available(DisplayPolicy.readings(null,new String[]{"—","0.0",null},true))==512);
        Protocol.Data d=new Protocol.Data(52760,0,0,-1,16,"test",Double.NaN);
        ok(DisplayPolicy.available(DisplayPolicy.readings(d,null,false))==39);
        String[] live=DisplayPolicy.readings(Protocol.EXAMPLE.withRide(22,4,.56,52,360),new String[]{"22","4","6"},true);
        ok(DisplayPolicy.available(live)==2047);
        ok(DisplayPolicy.available(DisplayPolicy.readings(Protocol.EXAMPLE.withRide(22,4,.56,52,360),new String[]{"22","4","6"},false))==63);
        for(int panels=0;panels<3;panels++)for(int state=0;state<4;state++)
            ok(DisplayPolicy.canFloat((state&1)!=0,(state&2)!=0,panels)==(state==3&&panels==0));
        ok(!DisplayPolicy.showLock(-1,Long.MAX_VALUE));ok(!DisplayPolicy.showLock(100,99));
        ok(DisplayPolicy.showLock(100,100));ok(DisplayPolicy.showLock(0,123));
        ok(!DisplayPolicy.weather(false,10,20));ok(!DisplayPolicy.weather(true,0,20));
        ok(!DisplayPolicy.weather(true,10,5400010));ok(DisplayPolicy.weather(true,10,5400009));ok(!DisplayPolicy.weather(true,11,10));
        for(String group:new String[]{"group.0.","group.0.wide.","group.2."}){
            String full=BubbleGrid.slot(group,2047,2047,false);
            String partial=BubbleGrid.slot(group,2047,1792,false);
            String carousel=BubbleGrid.slot(group,2047,1792,true);
            Map<String,Integer> memory=new HashMap<>();
            memory.put(full+"x8",90);memory.put(partial+"x8",18);memory.put(carousel+"x8",12);
            ok(memory.get(BubbleGrid.slot(group,2047,2047,false)+"x8")==90);
            ok(memory.get(partial+"x8")==18);ok(memory.get(carousel+"x8")==12);
            ok(BubbleGrid.signature(2047,1792,false)!=BubbleGrid.signature(2047,1536,false));
        }
        for(String[] paths:new String[][]{Marks.icons,Marks.ridge})for(String data:paths){
            StringTokenizer tokens=new StringTokenizer(data.replaceAll("([MLQC])","$1 "));
            while(tokens.hasMoreTokens()){
                int k="ZMLQC".indexOf(tokens.nextToken());ok(k>=0);
                for(int i=0;i<(k==0?0:k<=2?2:k==3?4:6);i++)ok(Float.isFinite(Float.parseFloat(tokens.nextToken())));
            }
        }
        ok(Marks.colors.length==Marks.ridge.length);ok(Marks.icons.length>=20);
        System.out.println(checks+" mask, layout, mode, timer, weather and artwork checks passed");
    }
}

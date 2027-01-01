package cn.cellfloat.monitor;
class NavFusionTest {
    public static void main(String[] args){
        int checks=0;
        for(int mask=0;mask<32768;mask++)for(int mode=0;mode<=4;mode++){
            int result=NavFusion.profile(mask,mode);
            if((result&~mask)!=0||((result^mask)&256)!=0||mask!=0&&result==0||
                (mode==0||mode==4)&&result!=mask)throw new AssertionError("profile visibility");
        }
        if(NavFusion.profile(32767,1)!=2884||NavFusion.profile(32767,2)!=6116||NavFusion.profile(32767,3)!=319)throw new AssertionError("profile fields");
        NavFusion phone=new NavFusion(1178,2560);
        float[] drag={.045f,.1f,.5f,.22f};
        java.util.List<Cluster.Cell> cachedFields=phone.layout(4095,false,drag);
        for(int i=0;i<10000;i++)if(cachedFields!=phone.layout(4095,false,drag))throw new AssertionError("cache miss");
        drag[2]=.85f;
        if(cachedFields==phone.layout(4095,false,drag)||phone.layout(4095,false,drag)==phone.layout(4095,true,drag)
            ||phone.layout(4095,true,drag)==phone.layout(256,true,drag)||phone.layout(256,true,drag)==phone.layout(256,true,null))throw new AssertionError("stale layout");
        java.util.List<Cluster.Cell> sample=phone.cells(4095,true,new float[]{.045f,.10f,.46f,.24f});
        if(sample.stream().noneMatch(c->c.id!=8&&c.id!=11&&c.y<.35f))throw new AssertionError("no data beside reduced dial");
        for(int[] size:new int[][]{{1178,2560},{2560,1178},{1080,1080},{800,600},{360,640},{640,360},{1178,2420},{2420,1178}}){
            int w=size[0],h=size[1];NavFusion f=new NavFusion(w,h);
            Cluster.Cell m=f.music();
            for(boolean play:new boolean[]{true,false})for(int k=0;k<500;k++){
                NavFusion original=new NavFusion(w,h);
                f=new NavFusion(w,h,k%23/16f,k%19/18f);m=f.music();
                if(f.x!=original.x||f.width!=original.width||k%23==0&&f.height>=original.height||k%23==22&&f.height<=original.height)throw new AssertionError("height only");
                if(f.cells(256,false,null).get(0).y>.03f)throw new AssertionError("reserved header");
                if(m.h<(w>h?.38f:.16f)||m.y>.02f)throw new AssertionError("player too small or below dial");
                if(f.x<0||f.y<0||f.x+f.width>w||f.y+f.height>h)throw new AssertionError("drag bounds");
                float[] box={k%17/17f,k%13/26f,k%23/24f,k%7/15f};
                java.util.List<Cluster.Cell> all=f.cells(32767,play,box);
                if(all.size()!=15)throw new AssertionError("missing field");
                if(w>h){
                    float first=1;
                    for(Cluster.Cell a:all)if(a.x*w>=f.x-1)first=Math.min(first,a.y);
                    if(Math.abs(first-f.lower)>.0001f)throw new AssertionError("gap below map");
                }
                for(Cluster.Cell a:all)if(a.id>=11&&a.y*h<f.y+f.height)throw new AssertionError("weather above map");
                for(int n:new int[]{1,2,3,4,15})for(int i=0;i<all.size();){
                    int j=NavFusion.groupEnd(all,i,n);
                    if(j<=i||j-i>n||j>all.size())throw new AssertionError("group size");
                    for(int z=i+1;z<j;z++)if(all.get(z).y!=all.get(i).y||all.get(z).id==8)throw new AssertionError("group boundary");
                    i=j;
                }
                if(play)all.add(m);
                for(Cluster.Cell a:all){
                    if(a.x*w<f.x+f.width&&(a.x+a.w)*w>f.x&&a.y*h<f.y+f.height&&(a.y+a.h)*h>f.y)throw new AssertionError("map");
                    for(Cluster.Cell b:all)if(a!=b&&a.x<b.x+b.w-.0001f&&b.x<a.x+a.w-.0001f&&a.y<b.y+b.h-.0001f&&b.y<a.y+a.h-.0001f)throw new AssertionError("overlap");
                }
            }
            f=new NavFusion(w,h);m=f.music();
            if((m.x+m.w)*w>f.x&&(m.y+m.h)*h>f.y)throw new AssertionError("music covers map");
            for(float v:new float[]{0,.1f,.5f,1}){
                Cluster.Cell dial=f.cells(256,true,new float[]{v,v,v,v}).get(0);
                if(dial.y<m.y+m.h||dial.h<=0||dial.x+dial.w>m.x+m.w+.001f)throw new AssertionError("dial overlaps");
            }
            if(f.x<0||f.y<0||f.x+f.width>w||f.y+f.height>h||f.width*9!=f.height*16)throw new AssertionError();
            for(int mask=0;mask<32768;mask++){
                int seen=0;
                for(Cluster.Cell c:f.cells(mask)){
                    if(c.x*w<f.x+f.width&&(c.x+c.w)*w>f.x&&c.y*h<f.y+f.height&&(c.y+c.h)*h>f.y)throw new AssertionError(c.id);
                    seen|=1<<c.id;
                }
                if(seen!=mask)throw new AssertionError(mask);checks++;
            }
        }
        System.out.println(checks+" fusion map clearance and field checks passed");
    }
}

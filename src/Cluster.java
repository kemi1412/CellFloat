package cn.cellfloat.monitor;
import java.util.*;
import static java.lang.Math.*;

/** Data-driven panel grid. All coordinates are relative to the usable viewport. */
final class Cluster {
    static final int[] order={8,2,6,9,10,5,0,1,4,3,7,11,12,13,14};
    static final int[] accent={0xff70f6d2,0xffffb35f,0xff005bc1,0xffb2a3ff,0xff8fd9ff,0xffdaf970,0xffff987b,0xff51e6fe,0xffffdb65};
    static final int[] base={0xff071525,0xff140f12,0xffe5eff7,0xff120e29,0xff001322,0xff0a100d,0xff251628,0xff040b11,0xff061e3c};
    static final int[] glow={0xff166c77,0xff683022,0xff8fc9ed,0xff524493,0xff145989,0xff344928,0xff963c41,0xff153848,0xff167cb4};
    static final class Cell {
        int id,rank;
        float x,y,w,h;
        Cell(int id,int rank,float x,float y,float w,float h){
            this.id=id;this.rank=rank;this.x=x;this.y=y;this.w=w;this.h=h;
        }
    }
    static boolean valid(String v){
        return v!=null&&!v.trim().isEmpty()&&!v.equals("—")&&!v.equals("--")&&!v.equals("NaN")&&!v.contains("Infinity");
    }
    static List<Cell> arrange(int theme,boolean landscape,int mask){
        return arrange(theme,landscape?2:1,landscape?1:2,mask);
    }
    static float limit(float value,float lo,float hi){return max(lo,min(hi,value));}
    static List<Cell> arrange(int theme,float vw,float vh,int mask){
        boolean landscape=vw>=vh;
        float aspect=vw/max(1f,vh);
        if(theme==SkyLayout.ID)return SkyLayout.arrange(aspect,mask);
        List<Cell> out=new ArrayList<>();
        List<Integer> ride=new ArrayList<>(),info=new ArrayList<>();
        for(int id:order)if((mask&(1<<id))!=0)(id<11?ride:info).add(id);
        boolean only=ride.isEmpty();
        float y=0,h=1;
        if(!info.isEmpty()){
            float bh=only?1:landscape?.118f+.008f*info.size():.069f+.007f*info.size();
            boolean above=theme==0||theme==2||theme==5||theme==7;
            grid(out,info,0,above?0:1-bh,1,bh,only?2:info.size(),2);
            h-=bh;if(above)y=bh;
        }
        if(only)return out;
        int hero=ride.remove(0),n=ride.size();
        if(n==0)out.add(new Cell(hero,0,0,y,1,h));
        else if(!landscape||theme==5||theme==7){
            // Redistribute the entire lower band on every count change. Wide
            // phones accommodate a longer row; near-square displays use fewer columns.
            int cols=landscape?(aspect>=1.72f?5:aspect>=1.35f?4:3):(n>6?3:2);
            int rows=(n+cols-1)/cols;
            float lead=landscape?limit(.68f-.019f*n-.045f*(rows-1),.345f,.64f):
                limit(.565f-.019f*n+(aspect-.5f)*.16f,.34f,.60f);
            float height=h*lead;
            out.add(new Cell(hero,0,0,y,1,height));
            grid(out,ride,0,y+height,1,h-height,cols,1);
        }else if((theme==0||theme==3||theme==6)&&n>=2){
            float side=limit(.211f+.009f*n+.042f*(2f-aspect),.219f,.318f);
            out.add(new Cell(hero,0,side,y,1-2*side,h));
            List<Integer> l=new ArrayList<>(),r=new ArrayList<>();
            for(int i=0;i<n;i++)(i%2==0?l:r).add(ride.get(i));
            grid(out,l,0,y,side,h,1,1);grid(out,r,1-side,y,side,h,1,1);
        }else{
            boolean right=theme==2||theme==6;
            float heroW=limit(.585f-.017f*n+.041f*(1.9f-aspect),.385f,.6f);
            out.add(new Cell(hero,0,right?1-heroW:0,y,heroW,h));
            grid(out,ride,right?0:heroW,y,1-heroW,h,n>3?2:1,1);
        }
        return out;
    }
    static void grid(List<Cell> out,List<Integer> ids,float x,float y,float w,float h,int cols,int rank){
        int rows=(ids.size()+cols-1)/cols,pos=0;
        for(int row=0;row<rows;row++){
            int count=(ids.size()-pos+rows-row-1)/(rows-row);
            for(int col=0;col<count;col++)out.add(new Cell(ids.get(pos++),rank,x+w*col/count,y+h*row/rows,w/count,h/rows));
        }
    }

    /** Android and desktop theme sheet share the same instrument geometry. */
    abstract static class Face {
        float length(String text,float size,int weight){return text.length()*size*.65f;}
        abstract void type(String s,float x,float y,float size,float maxWidth,int color,int weight);
        abstract void stroke(float x,float y,float u,float v,float width,int color);
        abstract void arc(float x,float y,float radius,float start,float sweep,float width,int color);
        abstract void block(float x,float y,float w,float h,float corner,int color);
        int tint(int c,int a){return c&0xffffff|a<<24;}
        void draw(int theme,int rank,int id,String title,String value,String unit,float w,float h,int ink){
            int white=theme==2?0xff122642:0xfff3f8ff,sub=theme==2?0xff395373:0xffc2d1e1;
            float x=w*.5f,y=h*.5f,d=min(w,h);
            float progress=-1;
            if(id==2||id==8)try{progress=min(1,max(0,Float.parseFloat(value)/100f));}catch(Exception ignored){}
            if(rank==2){
                if(h>w*.9f){
                    type(title,x,h*.32f,min(h*.125f,w*.1f),w*.85f,sub,0);
                    type(value+unit,x,h*.58f,min(h*.22f,w*.18f),w*.88f,ink,1);
                }else if(w>h*2.35f){
                    type(title,w*.26f,y,h*.315f,w*.43f,sub,0);
                    type(value+unit,w*.73f,y,h*.41f,w*.47f,ink,1);
                }else{
                    type(title,x,h*.27f,h*.24f,w*.9f,sub,0);
                    type(value+unit,x,h*.68f,h*.35f,w*.93f,ink,1);
                }
                return;
            }
            if(rank==1){
                float fs=min(h*.36f,w*.264f);
                if(theme==7){
                    type(title,x,h*.25f,min(w*.092f,h*.17f),w*.87f,sub,0);
                    type(value+" "+unit,x,h*.61f,min(w*.178f,h*.32f),w*.91f,ink,0);return;
                }
                boolean compact=w>h*2.35f;
                if(h>w*1.45f){
                    type(title,x,h*.234f,min(w*.12f,h*.136f),w*.89f,sub,0);
                    type(value,x,y,min(w*.42f,h*.33f),w*.92f,white,theme==2?0:1);
                    type(unit,x,h*.765f,min(w*.139f,h*.113f),w*.86f,ink,1);
                }else if(compact){
                    type(title,w*.22f,y,h*.23f,w*.36f,sub,0);
                    type(value,w*.60f,y,h*.45f,w*.39f,white,1);
                    type(unit,w*.88f,y,h*.225f,w*.19f,ink,0);
                }else{
                    type(title,x,h*.19f,min(w*.097f,h*.17f),w*.85f,sub,0);
                    type(value,x,y,fs,w*.88f,white,theme==2?0:1);
                    type(unit,x,h*.81f,min(w*.1f,h*.165f),w*.85f,ink,1);
                }
                if(id==2&&progress>=0)for(int j=0;j<20;j++)
                    block(w*(.12f+.038f*j),h*.94f,w*.029f,h*.022f,h*.007f,j<progress*20?ink:tint(ink,48));
                return;
            }
            float size=d*.34f,limit=w*.84f,dy=0,label=-.28f,uy=.28f;
            switch(theme){
                case 0:case 2:case 3:{
                    float rad=d*.444f,span=theme==3?300:256,start=270-span/2;
                    if(theme!=3){
                        arc(x,y,rad,start,span,.029f*d,tint(ink,53));
                        if(progress>0)arc(x,y,rad,start,span*progress,.029f*d,ink);
                    }
                    int count=theme==2?50:theme==3?84:64;
                    for(int j=0;j<=count;j++){
                        double angle=toRadians(start+span*j/count);float a=(float)cos(angle),b=(float)sin(angle);
                        float end=theme==3?.457f:.405f,begin=theme==3?.381f:j%5==0?.354f:.383f;
                        stroke(x+a*begin*d,y+b*begin*d,x+a*end*d,y+b*end*d,d*(theme==3?.012f:.004f),
                            j<=progress*count?ink:tint(ink,theme==3?65:110));
                    }
                    if(theme==2&&progress>=0){
                        double angle=toRadians(start+span*progress);
                        stroke(x+(float)cos(angle)*d*.30f,y+(float)sin(angle)*d*.30f,x+(float)cos(angle)*d*.45f,y+(float)sin(angle)*d*.45f,d*.012f,white);
                    }
                    if(theme==3)arc(x,y,d*.36f,0,360,d*.003f,tint(ink,94));
                    size=.28f*d;limit=.67f*d;label=-.215f;uy=.21f;
                    break;
                }
                case 1:{
                    for(int i=0;i<32;i++){
                        float a=w*(.07f+i*.0265f),b=h*(.135f-.066f*i/31);
                        stroke(a,b+h*.059f,a+w*.012f,b,w*.015f,i<progress*32?ink:tint(ink,55));
                    }
                    size=.415f*d;label=-.23f;dy=h*.048f;uy=.36f;
                    break;
                }
                case 4:{
                    for(int i=0;i<22;i++){
                        float yy=h*(.88f-i*.036f),len=w*(.035f+i*.002f);
                        for(int sign:new int[]{-1,1})stroke(x+sign*w*.45f,yy,x+sign*(w*.45f-len),yy,d*.013f,i<progress*22?ink:tint(ink,70));
                    }
                    size=.39f*d;limit=w*.68f;break;
                }
                case 5:case 7:{
                    if(w>h*1.55f){
                        type(title,w*.16f,y,h*.14f,w*.25f,sub,1);
                        type(value,x,y-h*.03f,h*.71f,w*.44f,theme==5?white:ink,theme==5?2:0);
                        type(unit,w*.83f,y,h*.15f,w*.23f,ink,1);
                    }else{
                        type(title,x,h*.15f,d*.093f,w*.7f,sub,0);
                        type(value,x,y-h*.03f,d*.44f,w*.89f,theme==5?white:ink,theme==5?2:0);
                        type(unit,x,h*.775f,d*.1f,w*.75f,ink,1);
                    }
                    if(progress>=0){
                        if(theme==5)for(int i=0;i<48;i++)block(w*(.055f+.0186f*i),h*.88f,w*.014f,h*.06f,w*.002f,i<progress*48?ink:tint(ink,55));
                        else {
                            stroke(w*.07f,h*.91f,w*.93f,h*.91f,d*.015f,tint(ink,64));
                            stroke(w*.07f,h*.91f,w*(.07f+.86f*progress),h*.91f,d*.016f,ink);
                        }
                    }return;
                }
                case 6:{
                    for(int j=0;j<4;j++){
                        float r=d*(.35f+j*.037f);
                        arc(x,y+d*.07f,r,195,150,d*.014f,tint(ink,55));
                        if(progress>0)arc(x,y+d*.07f,r,195,150*progress,d*.014f,tint(ink,255-j*49));
                    }
                    size=.298f*d;dy=d*.095f;uy=.35f;label=-.12f;break;
                }
            }
            type(title,x,y+d*label,.069f*d,d*.55f,sub,0);
            type(value,x,y+dy,size,limit,white,theme==1?2:theme==2?0:1);
            type(unit,x,y+d*uy,.077f*d,d*.62f,ink,1);
        }
    }
}

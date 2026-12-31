package cn.cellfloat.monitor;
import static java.lang.Math.*;

/** Foreground only. The caller owns the complete card surface and clipping. */
final class SpeedDial {
    // Stable IDs are persisted in dashboard settings and portable themes.
    static final String[] ZH={"跟随主题","经典指针","分段竞速","横向游标","双弧数字",
        "星轨光环","航空仪表","珠链刻度","拱桥表盘","阶梯加速","双翼能量","战机视窗","滑动标尺",
        "复古液晶","像素点阵","侧轴巨字","赛道折线"};
    static final String[] EN={"Theme","Classic","Racing","Cursor","Twin arc","Orbit","Aviator","Beads","Bridge",
        "Staircase","Twin bars","Flight HUD","Moving tape","LCD","Dot matrix","Side rail","Redline"};
    static final int LAST=16;
    private static final int[] seven={63,6,91,79,102,109,125,7,127,111};
    private static final String[] matrix={
        "01110100011001110101110011000101110","00100011000010000100001000010001110",
        "01110100010000100010001000100011111","11110000010000101110000010000111110",
        "00010001100101010010111110001000010","11111100001000011110000010000111110",
        "01110100001000011110100011000101110","11111000010001000100010000100001000",
        "01110100011000101110100011000101110","01110100011000101111000010000101110"};
    static void digits(Cluster.Face f,String s,float x,float y,float w,float h,int ink,boolean dots){
        float cells=0;
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch!='.'&&(ch<'0'||ch>'9')){f.type(s,x,y,h,w,ink,1);return;}
            cells+=ch=='.'?.34f:1;
        }
        float step=min(w/cells,h*(dots?.88f:.76f)),scale=step/(dots?6.5f:6f);
        float l=x-step*cells/2;
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch=='.'){
                f.block(l+.05f*step,y+step*(dots?.40f:.44f),scale,scale,scale*.3f,ink);
                l+=step*.34f;continue;
            }
            float mid=l+step/2;
            if(dots){
                String shape=matrix[ch-'0'];
                for(int j=0;j<35;j++){
                    float a=mid+(j%5-2)*scale,b=y+(j/5-3)*scale,r=scale*.40f;
                    f.block(a-r,b-r,2*r,2*r,r,shape.charAt(j)=='1'?ink:f.tint(ink,24));
                }
            }else{
                int mask=seven[ch-'0'];
                for(int j=0;j<7;j++){
                    int color=(mask&(1<<j))==0?f.tint(ink,20):ink;
                    if(j==0||j==3||j==6){
                        float yy=y+scale*(j==0?-3.5f:j==3?3.5f:0);
                        f.stroke(mid-1.38f*scale,yy,mid+1.38f*scale,yy,.63f*scale,color);
                    }else{
                        float xx=mid+scale*(j<3?1.86f:-1.86f),dy=(j==1||j==5?-1:1)*scale;
                        f.stroke(xx,y+.52f*dy,xx,y+3*dy,.63f*scale,color);
                    }
                }
            }
            l+=step;
        }
    }
    private static void extra(Cluster.Face f,int mode,int range,String title,String s,String unit,float w,float h,int ink,int text,float v){
        float x=w/2,y=h/2,d=min(w,h);
        int quiet=f.tint(text,52),sub=f.tint(text,190);
        if(mode==5||mode==7){
            float r=d*.426f;
            if(mode==5){
                f.arc(x,y,r,130,280,d*.044f,quiet);
                if(v>0)f.arc(x,y,r,130,280*v,d*.044f,ink);
                f.arc(x,y,r-d*.045f,130,280,d*.004f,f.tint(ink,107));
            }else{
                for(int i=0;i<=32;i++){
                    double a=toRadians(130+280*i/32.);
                    float xx=x+r*(float)cos(a),yy=y+r*(float)sin(a),k=d*(i%4==0?.026f:.014f);
                    f.block(xx-k,yy-k,k*2,k*2,k,v>=i/32f?ink:quiet);
                }
            }
            if(v>=0){
                double a=toRadians(130+280*v);
                float xx=x+r*(float)cos(a),yy=y+r*(float)sin(a);
                f.stroke(xx,yy,xx,yy+.001f,d*.065f,ink);
                f.stroke(xx,yy,xx,yy+.001f,d*.033f,text);
            }
            f.type(title,x,y-.19f*d,.084f*d,.52f*d,sub,0);
            f.type(s,x,y,.276f*d,.69f*d,text,1);
            f.type(unit,x,y+.212f*d,.092f*d,.48f*d,ink,1);
            f.type("0",x-.136f*d,y+.368f*d,d*.074f,d*.16f,sub,0);
            f.type(""+range,x+.136f*d,y+.368f*d,d*.074f,d*.16f,sub,0);
            return;
        }
        if(mode==6){
            boolean wide=w>h*1.48f;
            float cx=wide?w*.273f:x,cy=wide?y:h*.402f,r=min(w*.401f,h*(wide?.432f:.35f));
            f.arc(cx,cy,r,135,270,r*.022f,quiet);
            for(int i=0;i<=48;i++){
                double angle=toRadians(135+270*i/48.);
                float dx=(float)cos(angle)*r,dy=(float)sin(angle)*r;
                boolean major=i%8==0;
                float m=major?.8f:.9f;
                f.stroke(cx+dx,cy+dy,cx+m*dx,cy+m*dy,r*(major?.044f:.018f),i>=40?0xffff735e:major?ink:sub);
                if(major)f.type(""+(range*i/48),cx+.64f*dx,cy+.64f*dy,r*.163f,r*.31f,text,1);
            }
            if(v>=0){
                double a=toRadians(135+270*v);
                float dx=r*(float)cos(a),dy=r*(float)sin(a);
                f.stroke(cx-.18f*dx,cy-.18f*dy,cx+.83f*dx,cy+.83f*dy,.042f*r,ink);
                f.stroke(cx,cy,cx,cy+.001f,.16f*r,ink);
                f.stroke(cx,cy,cx,cy+.001f,.075f*r,text);
            }
            f.type(unit,cx,cy+.48f*r,r*.15f,r*.67f,ink,1);
            f.type(title,wide?w*.758f:x,wide?h*.30f:h*.734f,d*.089f,w*.42f,sub,0);
            f.type(s,wide?w*.758f:x,wide?h*.58f:h*.876f,d*(wide?.34f:.21f),wide?w*.36f:w*.78f,text,2);
            return;
        }
        if(mode==8){
            float r=min(.42f*w,.60f*h),cy=h*.70f;
            for(int i=0;i<12;i++){
                float at=180+15*i;
                f.arc(x,cy,r,at+2,11,r*.078f,v>i/12f?ink:quiet);
            }
            if(v>=0){
                double a=toRadians(180+180*v);
                float dx=r*(float)cos(a),dy=r*(float)sin(a);
                f.stroke(x+.86f*dx,cy+.86f*dy,x+1.09f*dx,cy+1.09f*dy,r*.035f,text);
            }
            f.type(title,x,cy-.55f*r,r*.15f,r*1.14f,sub,0);
            f.type(s,x,cy-.18f*r,r*.54f,r*1.39f,text,1);
            f.type(unit,x,.851f*h,d*.105f,w*.52f,ink,1);
            return;
        }
        if(mode==9||mode==16){
            float start=.085f*w,len=.83f*w;
            for(int j=0;j<32;j++){
                float k=j/31f,xx=start+k*len;
                float yy=h*(mode==9?.86f-.28f*k:.37f-.216f*min(1,k*2.3f));
                float base=h*(mode==9?.91f:.42f-.216f*min(1,k*2.3f));
                int col=k<=v?(k>.84f?0xffff895d:ink):quiet;
                if(mode==9)f.stroke(xx,base,xx,yy,.016f*w,col);
                else f.stroke(xx-.009f*w,base,xx+.009f*w,yy,.012f*w,col);
            }
            if(v>=0){
                float xx=start+len*v,yy=h*(mode==9?.81f-.28f*v:.322f-.216f*min(1,v*2.3f));
                f.stroke(xx-.009f*w,yy,xx+.009f*w,yy,.019f*d,text);
            }
            float tx=mode==9?.31f*w:.62f*w,ty=mode==9?.40f*h:.57f*h;
            f.type(title,mode==9?tx:.24f*w,mode==9?.138f*h:.62f*h,d*.10f,w*.32f,sub,0);
            f.type(s,tx,ty,d*.387f,w*.445f,text,2);
            f.type(unit,mode==9?tx:.76f*w,mode==9?.607f*h:.861f*h,d*.098f,w*.29f,ink,1);
            return;
        }
        if(mode==10||mode==11){
            for(int side=-1;side<=1;side+=2){
                if(mode==10){
                    for(int i=0;i<14;i++){
                        float k=i/13f,yy=h*(.84f-k*.68f),a=x+side*w*.414f;
                        f.stroke(a,yy,a-side*w*(.034f+.101f*k),yy,.025f*d,v>=k?ink:quiet);
                    }
                }else{
                    for(int i=0;i<5;i++){
                        float a=x+side*w*(.301f+.035f*i);
                        int col=v>i/5f?ink:quiet;
                        f.stroke(a,y-h*.194f,a+side*.056f*w,y,.014f*d,col);
                        f.stroke(a,y+h*.194f,a+side*.056f*w,y,.014f*d,col);
                    }
                    float a=x+side*.23f*w;
                    f.stroke(a,h*.10f,x+side*w*.39f,h*.10f,.01f*d,quiet);
                    f.stroke(a,h*.90f,x+side*w*.39f,h*.90f,.01f*d,quiet);
                }
                if(v>=0){
                    float xx=x+side*w*(mode==10?.455f:.28f),yy=h*(.84f-v*.68f);
                    f.stroke(xx,yy,xx-side*w*.019f,yy,.018f*d,text);
                }
            }
            f.type(title,x,.16f*h,.101f*d,w*.49f,sub,0);
            f.type(s,x,y,.39f*d,w*.46f,text,mode==11?2:1);
            f.type(unit,x,.84f*h,.104f*d,w*.40f,ink,1);
            return;
        }
        if(mode==12){
            f.type(title,x,h*.147f,d*.103f,w*.64f,sub,0);
            f.type(s,x,h*.39f,d*.34f,w*.72f,text,1);
            f.type(unit,x,h*.615f,d*.093f,w*.54f,ink,1);
            float center=max(0,v)*60;
            for(int i=max(0,(int)center-12);i<=min(60,(int)center+12);i++){
                float xx=x+(i-center)*w*.037f;
                boolean major=i%5==0;
                f.stroke(xx,h*.78f,xx,h*(major?.70f:.75f),d*.01f,major?text:quiet);
                if(major)f.type(""+(i*range/60),xx,h*.881f,.081f*d,.122f*w,sub,1);
            }
            if(v>=0)f.stroke(x,h*.69f,x,h*.82f,.025f*d,ink);
            return;
        }
        if(mode==13||mode==14){
            f.type(title,x,.144f*h,d*.095f,w*.75f,sub,0);
            digits(f,s,x,h*.48f,w*.81f,h*.396f,mode==13?ink:text,mode==14);
            f.type(unit,x,h*.831f,d*.106f,w*.30f,ink,1);
            for(int i=0;i<10;i++){
                float a=w*(.09f+i*.024f);
                int col=v>i/10f?ink:quiet;
                f.block(a,h*.815f,w*.015f,h*.029f,d*.004f,col);
                f.block(w-a-w*.015f,h*.815f,w*.015f,h*.029f,d*.004f,col);
            }
            if(v>=0)f.stroke(x-.32f*w,.934f*h,x-.32f*w+v*.64f*w,.934f*h,d*.009f,ink);
            return;
        }
        // Graduated vertical rail keeps the central digits clear even in a tall cell.
        float a=.22f*w;
        f.stroke(a,h*.14f,a,h*.86f,.018f*d,quiet);
        for(int i=0;i<=12;i++){
            float yy=h*(.86f-.72f*i/12);
            f.stroke(a+.025f*w,yy,a+w*(i%3==0?.082f:.045f),yy,.009f*d,sub);
            if(i%3==0)f.type(""+(range*i/12),w*.122f,yy,d*.078f,w*.126f,sub,1);
        }
        if(v>=0){
            float yy=h*(.86f-.72f*v);
            f.stroke(a,h*.86f,a,yy,.019f*d,ink);
            f.stroke(a-.022f*w,yy,a+.08f*w,yy,.025f*d,ink);
        }
        f.type(title,w*.628f,h*.183f,d*.105f,w*.52f,sub,0);
        f.type(s,w*.628f,y,d*.452f,w*.561f,text,1);
        f.type(unit,w*.628f,h*.822f,d*.118f,w*.48f,ink,1);
    }
    static float fraction(String value,int range){
        if(value==null||range<=0)return -1;
        try{
            float v=Float.parseFloat(value);
            return Float.isFinite(v)&&v>=0?min(1,v/range):-1;
        }catch(NumberFormatException ignored){return -1;}
    }
    static void draw(Cluster.Face f,int mode,int range,String title,String reading,String unit,
                     float w,float h,int ink,int text){
        float v=fraction(reading,range);
        int sub=f.tint(text,196),quiet=f.tint(text,65);
        float d=min(w,h),cx=w*.5f;
        if(mode>=5&&mode<=LAST){
            extra(f,mode,range,title,v<0?"—":reading,unit,w,h,ink,text,v);return;
        }
        if(mode==4){
            // Short mirrored arcs leave the title, digits and units unobstructed.
            float y=.5f*h,r=.43f*d;
            for(int side:new int[]{-1,1}){
                float origin=cx+side*(w*.433f-r);
                for(int i=0;i<=20;i++){
                    double a=toRadians(55-5.5*i);
                    float cos=(float)Math.cos(a),sin=(float)Math.sin(a);
                    float len=d*(i%5==0?.052f:.026f);
                    float x=origin+side*r*cos,yy=y+r*sin;
                    f.stroke(x,yy,x-side*len*cos,yy-len*sin,d*.012f,v>=i/20f?ink:quiet);
                }
                if(v>=0){
                    double a=toRadians(55-110*v);
                    float x=origin+side*(r+d*.03f)*(float)Math.cos(a);
                    float yy=y+(r+d*.03f)*(float)Math.sin(a);
                    f.stroke(x,yy,x-side*d*.065f,yy,d*.018f,ink);
                }
            }
            f.type(title,cx,h*.17f,d*.088f,w*.52f,sub,0);
            f.type(reading,cx,h*.5f,d*.40f,w*.59f,text,2);
            f.type(unit,cx,h*.83f,d*.093f,w*.49f,ink,1);
            return;
        }
        if(mode==3){
            float x0=.10f*w,len=.80f*w,y=.69f*h;
            f.type(title,cx,.133f*h,d*.10f,w*.8f,sub,0);
            f.type(reading,cx,.365f*h,d*.33f,w*.80f,text,1);
            f.type(unit,cx,.562f*h,d*.091f,w*.66f,ink,1);
            f.stroke(x0,y,x0+len,y,d*.018f,quiet);
            if(v>=0)f.stroke(x0,y,x0+len*v,y,d*.018f,ink);
            for(int j=0;j<=24;j++){
                float x=x0+len*j/24;boolean major=j%6==0;
                f.stroke(x,y+.03f*h,x,y+(major?.09f:.052f)*h,d*.009f,major?text:quiet);
                if(major)f.type(Integer.toString(range*j/24),x,.865f*h,.078f*d,w*.15f,sub,1);
            }
            if(v>=0){
                float x=x0+len*v;
                f.stroke(x-d*.027f,y-d*.056f,x,y,d*.02f,ink);
                f.stroke(x+d*.027f,y-d*.056f,x,y,d*.02f,ink);
            }
            return;
        }
        boolean split=w>h*1.78f,seg=mode==2;
        float x=split?w*.26f:cx,y=split?h*.68f:h*.51f;
        float r=min(w*(split?.214f:.435f),h*(split?.564f:.415f));
        float start=seg?166:180,sweep=seg?208:180;
        if(!seg){
            f.arc(x,y,r,start,sweep,r*.045f,quiet);
            if(v>0)f.arc(x,y,r,start,sweep*v,r*.045f,ink);
        }
        for(int i=0;i<=36;i++){
            float k=i/36f;
            double angle=toRadians(start+sweep*k);
            float dx=(float)cos(angle)*r,dy=(float)sin(angle)*r;
            boolean major=i%6==0;
            float inner=major?.82f:seg?.882f:.915f;
            float outer=seg?1:.965f;
            f.stroke(x+inner*dx,y+inner*dy,x+outer*dx,y+outer*dy,
                    r*(seg?.042f:major?.023f:.012f),v>=k?ink:major?text:quiet);
            if(major)f.type(Integer.toString(range*i/36),x+.665f*dx,y+.665f*dy,r*.115f,r*.25f,sub,1);
        }
        if(v>=0){
            double theta=toRadians(start+sweep*v);
            float dx=(float)cos(theta)*r,dy=(float)sin(theta)*r;
            f.stroke(x-.105f*dx,y-.105f*dy,x+.53f*dx,y+.53f*dy,.042f*r,ink);
            f.stroke(x+.79f*dx,y+.79f*dy,x+.96f*dx,y+.96f*dy,.016f*r,ink);
            f.block(x-.066f*r,y-.066f*r,r*.132f,r*.132f,r*.066f,ink);
            f.block(x-.025f*r,y-.025f*r,r*.05f,r*.05f,r*.025f,text);
        }
        if(split){
            f.type(title,w*.735f,h*.22f,h*.132f,w*.4f,sub,0);
            f.type(reading,w*.735f,h*.51f,h*.39f,w*.4f,text,seg?2:1);
            f.type(unit,w*.735f,h*.797f,h*.126f,w*.4f,ink,1);
        }else{
            f.type(title,cx,h*.62f,d*.088f,w*.5f,sub,0);
            f.type(reading,cx,h*.774f,d*.245f,w*.79f,text,seg?2:1);
            f.type(unit,cx,h*.928f,d*.082f,w*.64f,ink,1);
        }
    }
}

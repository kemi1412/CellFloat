package cn.cellfloat.monitor;
import static java.lang.Math.*;
final class BubbleGrid{
    // Persisted values 0..3 are the original ring, row, column and free layout.
    static final int DISC=4,FAN=5,HALF=6,ORBIT=7;
    static final int[] MENU={DISC,FAN,HALF,0,ORBIT,1,2,3};
    static int index(int layout){
        for(int i=0;i<MENU.length;i++)if(MENU[i]==layout)return i;
        return 0;
    }
    static int[] ordered(int layout,int mask,String raw){
        return order(mask&2047,(layout==DISC||layout==FAN||layout==ORBIT)&&raw.trim().isEmpty()?"8,2,0":raw);
    }
    static final int DEFAULT_GAP=6,MAX_GAP=32;
    static int gap(int value){return max(0,min(MAX_GAP,value));}
    static String slot(String base,int selected,int mask,boolean carousel){
        return base+(carousel?"cycle.":selected==mask?"":"partial.");
    }
    static int signature(int selected,int mask,boolean carousel){return carousel?1:selected<<11|mask;}
    static int[] order(int mask,String raw){
        int[] ids=new int[Integer.bitCount(mask)];int n=0;
        for(String s:raw.split(","))try{
            int i=Integer.parseInt(s);if(i>=0&&i<11&&(mask&1<<i)!=0){ids[n++]=i;mask&=~(1<<i);}
        }catch(NumberFormatException ignored){}
        for(int i=0;i<11;i++)if((mask&1<<i)!=0)ids[n++]=i;
        return ids;
    }
    static BubbleGeometry.Layout arrange(int l,int t,int r,int b,int[] desired,int gap,int layout,int[] ids){
        int[] x=new int[11],y=new int[11],size=desired.clone();int n=ids.length;
        if(n==0)return new BubbleGeometry.Layout(x,y,size);
        if(layout>=FAN&&layout<=ORBIT)return radial(l,t,r,b,desired,max(0,gap),ids,layout);
        if(layout==DISC)return disc(l,t,r,b,desired,max(0,gap),ids);
        int w=max(1,r-l),h=max(1,b-t),big=1;
        for(int id:ids)big=max(big,desired[id]);
        gap=max(0,gap);
        double spacing=big+(double)gap,radius=0;
        boolean ring=layout==0&&n>2,vertical=layout==2;
        int cols,rows;
        if(vertical){
            rows=min(n,max(1,(int)((h+gap)/spacing)));cols=(n+rows-1)/rows;
            if(cols*spacing-gap>w){rows=min(n,max(rows,(int)ceil(sqrt(n*h/(double)w))));cols=(n+rows-1)/rows;}
        }else{
            cols=min(n,max(1,(int)((w+gap)/spacing)));if(layout==3)cols=min(cols,(int)ceil(sqrt(n)));
            rows=(n+cols-1)/cols;
            if(rows*spacing-gap>h){cols=min(n,max(cols,(int)ceil(sqrt(n*w/(double)h))));rows=(n+cols-1)/cols;}
        }
        if(ring)for(int i=0;i<n;i++){
            double a=-PI/2+i*2*PI/n,q=a+2*PI/n;
            radius=max(radius,(spacing+1)/max(abs(cos(a)-cos(q)),abs(sin(a)-sin(q))));
        }
        double scale=ring?min(1,min(w,h)/(2*radius+big+2)):min(1,min(w/(cols*spacing-gap),h/(rows*spacing-gap)));
        double pitch=spacing*scale;
        for(int i=0;i<n;i++){
            int id=ids[i];size[id]=max(1,(int)floor(desired[id]*scale));
            double px=(l+r)*.5,py=(t+b)*.5;
            if(ring){double a=-PI/2+i*2*PI/n;px+=cos(a)*radius*scale;py+=sin(a)*radius*scale;}
            else if(vertical){px+=(i/rows-(cols-1)*.5)*pitch;py+=(i%rows-(min(rows,n-i/rows*rows)-1)*.5)*pitch;}
            else {py+=(i/cols-(rows-1)*.5)*pitch;px+=(i%cols-(min(cols,n-i/cols*cols)-1)*.5)*pitch;}
            x[id]=max(l,min(r-size[id],(int)round(px-size[id]*.5)));
            y[id]=max(t,min(b-size[id],(int)round(py-size[id]*.5)));
        }
        return new BubbleGeometry.Layout(x,y,size);
    }

    // Centres clockwise from twelve. Each step is in units of one card pitch.
    // Rectangular Android hit targets require separation along at least one axis.
    // Small sets form compact pairs, triangles and squares. From five up the
    // first reading fills the centre, growing with the available interior.
    private static final double[][] CENTRES={
        {},
        {0,0},
        {-.5,0, .5,0},
        {0,-.5, .5,.5, -.5,.5},
        {-.5,-.5, .5,-.5, .5,.5, -.5,.5},
        {0,0, 0,-1, 1,0, 0,1, -1,0},
        {0,0, 0,-1.18, 1.1,-.18, .5,1.04, -.5,1.04, -1.1,-.18},
        {0,0, 0,-1.20, 1.08,-.5, 1.08,.5, 0,1.20, -1.08,.5, -1.08,-.5},
        {0,0, 0,-1.39, 1.12,-.70, 1.34,.30, .5,1.30, -.5,1.30, -1.34,.30, -1.12,-.70},
        {0,0, 0,-1.48, 1.1,-1.1, 1.48,0, 1.1,1.1, 0,1.48, -1.1,1.1, -1.48,0, -1.1,-1.1},
        {0,0, 0,-1.64, 1,-1.3, 1.64,-.30, 1.44,.70, .5,1.70, -.5,1.70, -1.44,.70, -1.64,-.30, -1,-1.3},
        {0,0, 0,-1.803, 1,-1.5, 1.732,-.5, 1.732,.5, 1,1.5, 0,1.803, -1,1.5, -1.732,.5, -1.732,-.5, -1,-1.5}
    };
    private static BubbleGeometry.Layout disc(int l,int t,int r,int b,int[] desired,int gap,int[] ids){
        int n=ids.length;
        double[] points=CENTRES[n];
        int[] s=desired.clone();
        if(n>=5){
            double nearest=Double.MAX_VALUE;
            int outer=0;
            for(int j=1;j<n;j++){
                nearest=min(nearest,max(abs(points[2*j]),abs(points[2*j+1])));
                outer=max(outer,s[ids[j]]);
            }
            int first=ids[0];
            s[first]=max(s[first],(int)round(min(s[first],outer)*(2*nearest-1)));
        }
        return fitPoints(l,t,r,b,ids,s,points,gap);
    }

    private static void arc(double[] points,int start,int count,double radius,double span,double offset){
        for(int k=0;k<count;k++){
            double angle=offset+(count==1?0:span*(k/(double)(count-1)-.5));
            points[2*(start+k)]=radius*sin(angle);
            points[2*(start+k)+1]=-radius*cos(angle);
        }
    }
    private static BubbleGeometry.Layout radial(int l,int t,int r,int b,int[] desired,int gap,int[] ids,int mode){
        int n=ids.length;
        if(n<=2)return disc(l,t,r,b,desired,gap,ids);
        double[] points=new double[2*n];
        int[] s=desired.clone();
        if(mode==HALF){
            arc(points,0,n,1,PI,0);
            for(int j=0;j<n;j++){
                points[j*2+1]+=.5*sin(PI*((n-1)/2)/(n-1));
                s[ids[j]]=max(1,(int)round(s[ids[j]]*(1+.22*sin(PI*j/(n-1)))));
            }
        }else if(mode==FAN){
            int inside=n<=5?0:n<=8?2:3;
            int out=n-1-inside;
            arc(points,1,inside,1.22,inside==2?1.22:1.96,0);
            arc(points,1+inside,out,inside==0?1.4:2.62,min(2.62,.86*(out-1)),0);
            double top=0;
            for(int j=1;j<n;j++)top=min(top,points[2*j+1]);
            for(int j=0;j<n;j++)points[2*j+1]-=top/2;
            s[ids[0]]=(int)round(1.30*s[ids[0]]);
        }else{
            int inside=n<6?0:n<=8?2:n==9?3:4,out=n-inside-1;
            if(inside>0)arc(points,1,inside,1.24,2*PI*(inside-1)/inside,PI*(inside-1)/inside+(inside==2?PI/2:0));
            arc(points,1+inside,out,inside==0?1.4:2.45,2*PI*(out-1)/out,PI);
            s[ids[0]]=(int)round(1.36*s[ids[0]]);
        }
        return fitPoints(l,t,r,b,ids,s,points,gap);
    }
    // Use the same collision bounds for thumbnails, the live preview and Android touch targets.
    private static BubbleGeometry.Layout fitPoints(int l,int t,int r,int b,int[] ids,int[] s,double[] points,int gap){
        int n=ids.length;
        int[] x=new int[11],y=new int[11];
        double pitch=0;
        for(int i=1;i<n;i++)for(int j=0;j<i;j++){
            double distance=max(abs(points[2*i]-points[2*j]),abs(points[2*i+1]-points[2*j+1]));
            pitch=max(pitch,((s[ids[i]]+s[ids[j]])*.5+gap+.001)/distance);
        }
        double fit=1;
        for(int i=0;i<n;i++){
            fit=min(fit,(r-l)/(2*abs(points[2*i])*pitch+s[ids[i]]));
            fit=min(fit,(b-t)/(2*abs(points[2*i+1])*pitch+s[ids[i]]));
        }
        for(int i=0;i<n;i++){
            int id=ids[i];
            s[id]=max(1,(int)floor(s[id]*fit));
            x[id]=(int)round((l+r-s[id])*.5+points[2*i]*pitch*fit);
            y[id]=(int)round((t+b-s[id])*.5+points[2*i+1]*pitch*fit);
        }
        return new BubbleGeometry.Layout(x,y,s);
    }
}

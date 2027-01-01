package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** A single plan for preview and system windows. Decorations never get a metric id. */
final class OrbitLayout {
    private static final int[] ANGLES={-39,140,34,219};
    static BubbleGeometry.Layout plan(int l,int t,int r,int b,int[] desired,int gap,int mode,int[] ids,int emphasis){
        int n=ids.length;
        if(n<2)return BubbleGrid.arrange(l,t,r,b,desired,gap,mode,ids);
        int[] s=desired.clone();double[] xy=new double[n*2];
        int hero=ids[0];
        s[hero]=max(1,round(s[hero]*max(100,min(170,emphasis))/100f));
        if(mode==BubbleGrid.DISC){
            if(n<5)return BubbleGrid.arrange(l,t,r,b,s,gap,mode,ids);
            // Two wings and a central dial. Larger sets give the hero the full inner cavity.
            int sides=n-1;
            for(int i=0;i<sides;i++){
                double a=2*PI*i/sides;
                xy[2*i+2]=sin(a)*1.16;xy[2*i+3]=-cos(a);
            }
        }else if(mode==BubbleGrid.FAN){
            int inner=n<6?0:n<=8?2:3;
            xy[1]=1.26;
            bow(xy,1,inner,1.35,1.26,inner==2?1.1:1.94);
            bow(xy,1+inner,n-inner-1,inner==0?1.65:2.67,1.26,min(2.53,(n-inner-2)*.76));
        }else if(mode==BubbleGrid.HALF){
            // Low bridge over the main dial rather than one very long row of tiny numbers.
            xy[1]=.58;bow(xy,1,n-1,max(1.6,(n-2)*.46),.80, min(PI,(n-2)*.82));
        }else if(mode==0){
            for(int i=0;i<n;i++){
                double a=2*PI*i/n;xy[2*i]=sin(a)*1.20;xy[2*i+1]=-cos(a);
            }
        }else if(mode==BubbleGrid.ORBIT){
            // Symmetric stepped wings around the lead instrument.
            for(int i=1;i<n;i++){
                int side=(i%2==1?-1:1),j=(i-1)/2,total=side<0?n/2:(n-1)/2;
                int first=min(3,total);boolean outer=j>=first;
                xy[2*i]=side*(outer?2.34:1.32);
                xy[2*i+1]=outer?j-first-(total-first-1)*.5:j-(first-1)*.5;
            }
        }else{
            boolean vertical=mode==2;
            int cap=mode==3?min(4,(int)ceil(sqrt(n))):min(n,6);
            int rows=(n+cap-1)/cap;
            for(int i=0,pos=0;i<rows;i++){
                int count=(n-pos+rows-i-1)/(rows-i);
                for(int j=0;j<count;j++,pos++){
                    xy[2*pos+(vertical?1:0)]=(j-(count-1)*.5)+(mode==3&&i%2==1?.39:0);
                    xy[2*pos+(vertical?0:1)]=i-(rows-1)*.5;
                }
            }
            // Keep the compact rows at uniform pitch; highlight by colour rather than wider gutters.
            s[hero]=desired[hero];
        }
        return pack(l,t,r,b,s,xy,ids,max(0,gap));
    }
    private static void bow(double[] xy,int start,int count,double radius,double bottom,double span){
        for(int i=0;i<count;i++){
            double a=count==1?0:span*(i/(count-1.)-.5);
            xy[2*(start+i)]=radius*sin(a);xy[2*(start+i)+1]=bottom-radius*cos(a);
        }
    }
    private static BubbleGeometry.Layout pack(int l,int t,int r,int b,int[] s,double[] p,int[] ids,int gap){
        double pitch=0;
        for(int i=1;i<ids.length;i++)for(int j=0;j<i;j++){
            double dist=max(abs(p[i*2]-p[j*2]),abs(p[i*2+1]-p[j*2+1]));
            pitch=max(pitch,((s[ids[i]]+s[ids[j]])*.5+gap+.01)/dist);
        }
        double left=Double.MAX_VALUE,right=-left,top=left,bottom=-left;
        for(int i=0;i<ids.length;i++){
            double x=p[i*2]*pitch,y=p[i*2+1]*pitch,h=s[ids[i]]*.5;
            left=min(left,x-h);right=max(right,x+h);top=min(top,y-h);bottom=max(bottom,y+h);
        }
        double scale=min(1,min((r-l)/(right-left),(b-t)/(bottom-top)));
        int[] x=new int[11],y=new int[11];
        for(int i=0;i<ids.length;i++){
            int id=ids[i];s[id]=max(1,(int)floor(s[id]*scale));
            x[id]=(int)round((l+r-s[id])*.5+scale*(p[i*2]*pitch-(left+right)*.5));
            y[id]=(int)round((t+b-s[id])*.5+scale*(p[i*2+1]*pitch-(top+bottom)*.5));
        }
        return new BubbleGeometry.Layout(x,y,s);
    }

    /** Search around the constellation, not over its data. Each result is left, top, diameter. */
    static int[] accents(int l,int t,int r,int b,int[] x,int[] y,int[] size,int[] ids,int count,int percent,int phase){
        return accents(l,t,r,b,x,y,size,ids,count,percent,phase,false);
    }
    static int[] accents(int l,int t,int r,int b,int[] x,int[] y,int[] size,int[] ids,int count,int percent,int phase,boolean center){
        int[] result=new int[12];if(ids.length==0)return result;
        int minX=r,minY=b,maxX=l,maxY=t,sum=0;
        for(int i:ids){minX=min(minX,x[i]);minY=min(minY,y[i]);maxX=max(maxX,x[i]+size[i]);maxY=max(maxY,y[i]+size[i]);sum+=size[i];}
        int d=max(3,round(sum/(float)ids.length*max(25,min(percent,95))*.01f));
        double cx=(minX+maxX)*.5,cy=(minY+maxY)*.5;
        for(int j=0;j<min(4,count);j++){
            int side=max(3,round(d*(j==0?1:j==1?.79f:.59f)));
            if(j==0&&center&&ids.length>=4){
                int maxD=min(maxX-minX,maxY-minY);
                for(int i:ids){
                    double distance=max(abs(cx-x[i]-size[i]*.5),abs(cy-y[i]-size[i]*.5));
                    maxD=min(maxD,(int)(2*distance-size[i]-4));
                }
                int medallion=min(maxD,(int)(d*2.2));
                if(medallion>=side){
                    result[0]=(int)round(cx-medallion*.5);result[1]=(int)round(cy-medallion*.5);result[2]=medallion;continue;
                }
            }
            double theta=toRadians(phase+ANGLES[j]);
            double best=Double.MAX_VALUE;
            for(int i=0;i<48;i++)for(int band=0;band<=5;band++){
                double a=theta+PI*i/24,rad=.52+band*.13;
                int px=(int)round(cx+cos(a)*((maxX-minX)*.5+side*.63)*rad-side*.5);
                int py=(int)round(cy+sin(a)*((maxY-minY)*.5+side*.63)*rad-side*.5);
                if(px<l||py<t||px+side>r||py+side>b)continue;
                int margin=max(1,side/9);boolean ok=true;
                for(int id:ids)if(near(px,py,side,x[id],y[id],size[id],margin)){ok=false;break;}
                for(int k=0;ok&&k<3*j;k+=3)if(result[k+2]>0&&near(px,py,side,result[k],result[k+1],result[k+2],margin))ok=false;
                if(!ok)continue;
                double score=(1-cos(a-theta))*3+abs(rad-.84);
                if(score<best){best=score;result[3*j]=px;result[3*j+1]=py;result[3*j+2]=side;}
            }
        }
        return result;
    }
    static boolean near(int x,int y,int d,int u,int v,int s,int g){return x+d+g>u&&y+d+g>v&&x<u+s+g&&y<v+s+g;}
}

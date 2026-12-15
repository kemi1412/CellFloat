package cn.cellfloat.monitor;

/** Android-free layout functions. Coordinates use an exclusive safe rectangle. */
final class BubbleGeometry {
    private BubbleGeometry() {}
    static final class Layout {final int[] x,y,size;Layout(int[] x,int[] y,int[] size){this.x=x;this.y=y;this.size=size;}}
    static Layout arrange(int left,int top,int right,int bottom,int[] requested,int gap,int layout,int[] order){
        int count=requested.length,width=Math.max(1,right-left),height=Math.max(1,bottom-top);
        int max=1;for(int v:requested)max=Math.max(max,v);
        double spacing=max+Math.max(0,gap),cx=left+width/2.0,cy=top+height/2.0;
        double scale=1.0;int cols,rows;
        if(layout==1){cols=Math.min(4,count);rows=(count+cols-1)/cols;scale=Math.min(1.0,Math.min(width/(cols*(double)spacing),height/(rows*(double)spacing)));}
        else if(layout==2){rows=Math.min(4,count);cols=(count+rows-1)/rows;scale=Math.min(1.0,Math.min(width/(cols*(double)spacing),height/(rows*(double)spacing)));}
        else if(layout==0){cols=rows=0;double radius=spacing*Math.max(1,count/(2*Math.PI));double extent=radius+max/2.0;scale=Math.min(1.0,Math.min(width/(2*extent),height/(2*extent)));}
        else {cols=rows=0;}
        int[] x=new int[count],y=new int[count],size=new int[count];
        for(int pos=0;pos<count;pos++){
            int i=order==null?pos:order[pos];if(i<0||i>=count)i=pos;
            size[i]=Math.max(1,(int)Math.floor(requested[i]*scale));double px,py;
            if(layout==1){int col=pos%cols,row=pos/cols;px=left+(col+.5)*(width/(double)cols);py=top+(row+.5)*(height/(double)rows);}
            else if(layout==2){int row=pos%rows,col=pos/rows;px=left+(col+.5)*(width/(double)cols);py=top+(row+.5)*(height/(double)rows);}
            else if(layout==0){double angle=-Math.PI/2+pos*2*Math.PI/count;double radius=spacing*Math.max(1,count/(2*Math.PI))*scale;px=cx+radius*Math.cos(angle);py=cy+radius*Math.sin(angle);}
            else {px=left+(pos%4+.5)*width/4.0;py=top+(pos/4+.5)*height/Math.ceil(count/4.0);}
            x[i]=(int)Math.round(px-size[i]/2.0);y[i]=(int)Math.round(py-size[i]/2.0);
        }
        fit(x,y,size,(1<<Math.min(count,30))-1,left,top,right,bottom);return new Layout(x,y,size);
    }
    static Layout ring(int left,int top,int right,int bottom,int[] requested,int gap){return arrange(left,top,right,bottom,requested,gap,0,null);}
    static void fit(int[] x,int[] y,int[] size,int mask,int left,int top,int right,int bottom){
        int count=size.length,width=Math.max(1,right-left),height=Math.max(1,bottom-top);mask&=(1<<Math.min(count,30))-1;
        double minX=Double.POSITIVE_INFINITY,minY=Double.POSITIVE_INFINITY,maxX=Double.NEGATIVE_INFINITY,maxY=Double.NEGATIVE_INFINITY;
        for(int i=0;i<count;i++){size[i]=Math.max(1,Math.min(Math.min(width,height),size[i]));if((mask&(1<<i))==0)continue;minX=Math.min(minX,x[i]);minY=Math.min(minY,y[i]);maxX=Math.max(maxX,(double)x[i]+size[i]);maxY=Math.max(maxY,(double)y[i]+size[i]);}
        if(mask!=0){double spanX=Math.max(1,maxX-minX),spanY=Math.max(1,maxY-minY),scale=Math.min(1,Math.min(width/spanX,height/spanY));
            if(scale<1){for(int i=0;i<count;i++)if((mask&(1<<i))!=0){x[i]=left+(int)Math.round((x[i]-minX)*scale);y[i]=top+(int)Math.round((y[i]-minY)*scale);size[i]=Math.max(1,(int)Math.floor(size[i]*scale));}minX=left;minY=top;maxX=left+spanX*scale;maxY=top+spanY*scale;}
            int sx=minX<left?(int)Math.ceil(left-minX):maxX>right?(int)Math.floor(right-maxX):0,sy=minY<top?(int)Math.ceil(top-minY):maxY>bottom?(int)Math.floor(bottom-maxY):0;
            for(int i=0;i<count;i++)if((mask&(1<<i))!=0){x[i]+=sx;y[i]+=sy;}
        }
        for(int i=0;i<count;i++){x[i]=clamp(x[i],left,Math.max(left,right-size[i]));y[i]=clamp(y[i],top,Math.max(top,bottom-size[i]));}
    }
    private static int clamp(int n,int min,int max){return Math.max(min,Math.min(max,n));}
}

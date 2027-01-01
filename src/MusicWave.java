package cn.cellfloat.monitor;

import android.graphics.*;
import java.util.Arrays;

final class MusicWave {
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    final float[] data=new float[AudioBands.BANDS],display=new float[AudioBands.BANDS];
    void reset(){Arrays.fill(display,0);}
    void draw(Canvas c,float x,float y,float w,float h,int color,int style){
        pen.setColor(color);pen.setStrokeCap(Paint.Cap.ROUND);
        int n=display.length;
        float dx=w/(2*n),r=dx*.28f;
        pen.setStrokeWidth(dx*.56f);
        for(int i=0;i<n;i++){
            float value=(float)Math.sqrt(Math.max(0,Math.min(1,data[i]*(1+i*.036f))));
            display[i]+=(value-display[i])*(value>display[i]?.78f:.32f);
        }
        if(style==1){
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(dx*.41f);
            for(int side=-1;side<=1;side+=2){
                path.rewind();path.moveTo(x-w/2,y);
                float last=y;
                for(int j=-n;j<n;j++){
                    float px=x+(j+.5f)*dx;
                    float py=y+side*display[j<0?-j-1:j]*h*.48f;
                    path.cubicTo(px-dx/2,last,px-dx/2,py,px,py);last=py;
                }
                path.lineTo(x+w/2,y);c.drawPath(path,pen);
            }
            return;
        }
        pen.setStyle(Paint.Style.FILL);
        for(int j=-n;j<n;j++){
            float px=x+(j+.5f)*dx;
            int k=j<0?-j-1:j;
            float a=display[k];
            pen.setAlpha((int)(132+123*a));
            if(style==2){
                float interval=Math.max(2*r+1,h/10);
                for(float offset=0;offset<=a*(h/2-r);offset+=interval){
                    c.drawCircle(px,y-offset,r,pen);
                    if(offset!=0)c.drawCircle(px,y+offset,r,pen);
                }
            }else if(style==3){
                float bottom=y+h/2-r;
                c.drawLine(px,bottom,px,bottom-a*(h-2*r),pen);
            }else{
                float half=a*(h/2-r);
                c.drawLine(px,y-half,px,y+half,pen);
            }
        }
    }
}

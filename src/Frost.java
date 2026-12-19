package cn.cellfloat.monitor;
import android.graphics.*;

/** Blur the backdrop once per image/theme/size. Never blur the text layer. */
final class Frost {
    Bitmap source,gradient,small;
    final Bitmap[] levels=new Bitmap[11];
    boolean skyOnly,cachedOnly;
    final RectF extent=new RectF();
    int style=-1,opacity=-1,width,height;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final Path clip=new Path();
    void drawGradient(Canvas c,int w,int h,int t){
        c.drawColor(Cluster.base[t]);
        paint.setShader(new RadialGradient(w*.22f,h*.13f,Math.max(w,h)*.74f,Cluster.glow[t],Cluster.base[t],Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,paint);
        paint.setShader(new RadialGradient(w*.93f,h*.86f,Math.max(w,h)*.55f,0x4f000000|(Cluster.accent[t]&0xffffff),Cluster.accent[t]&0xffffff,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,paint);paint.setShader(null);
    }
    void backdrop(Canvas c,int w,int h,Bitmap image,int amount,int theme){
        paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        extent.set(0,0,w,h);
        c.drawBitmap(gradient,null,extent,paint);
        if(image!=null){
            if(theme==SkyLayout.ID&&h>w&&!skyOnly){
                float target=h*.435f;
                float f=Math.max(w/(float)image.getWidth(),target/image.getHeight());
                float x=(w-image.getWidth()*f)*.405f;
                paint.setAlpha(amount*255/100);
                c.save();c.clipRect(0,0,w,target);
                c.drawBitmap(image,null,new RectF(x,0,x+image.getWidth()*f,image.getHeight()*f),paint);
                paint.setAlpha(255);
                paint.setShader(new LinearGradient(0,h*.255f,0,target,0x00062751,0xff062751,Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,target,paint);paint.setShader(null);c.restore();
                paint.setShader(new LinearGradient(0,target,0,h,0xff062751,0xff04182f,Shader.TileMode.CLAMP));
                c.drawRect(0,target-1,w,h,paint);paint.setShader(null);return;
            }
            float f=Math.max(w/(float)image.getWidth(),h/(float)image.getHeight());
            float x=image.getWidth()*f/2,y=image.getHeight()*f/2;
            paint.setAlpha(amount*255/100);
            float offset=w*.5f-x;
            if(theme==SkyLayout.ID&&h>w&&skyOnly)
                offset=Math.min(0,Math.max(w-2*x,w*.5f-.77f*x));
            c.drawBitmap(image,null,new RectF(offset,h*.5f-y,offset+2*x,h*.5f+y),paint);paint.setAlpha(255);
        }
    }
    void begin(Canvas c,int w,int h,int theme,Bitmap image,int alpha){
        paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        // Only the smooth colour field is downsampled. The user's photo stays sharp.
        if(style!=theme||w!=width||h!=height||gradient==null){
            float scale=Math.min(1f,384f/Math.max(1,Math.max(w,h)));
            int gw=Math.max(1,Math.round(w*scale)),gh=Math.max(1,Math.round(h*scale));
            gradient=Bitmap.createBitmap(gw,gh,Bitmap.Config.ARGB_8888);
            drawGradient(new Canvas(gradient),gw,gh,theme);
        }
        backdrop(c,w,h,image,alpha,theme);
        if(style==theme&&source==image&&opacity==alpha&&w==width&&h==height&&cachedOnly==skyOnly)return;
        cachedOnly=skyOnly;
        style=theme;source=image;opacity=alpha;width=w;height=h;
        java.util.Arrays.fill(levels,null);
        float scale=Math.min(.125f,320f/Math.max(w,h));
        int a=Math.max(1,Math.round(w*scale)),b=Math.max(1,Math.round(h*scale));
        small=Bitmap.createBitmap(a,b,Bitmap.Config.ARGB_8888);
        backdrop(new Canvas(small),a,b,image,alpha,theme);
    }
    Bitmap layer(int level){
        if(levels[level]!=null)return levels[level];
        int a=small.getWidth(),b=small.getHeight();
        int[] pix=new int[a*b],tmp=new int[a*b];small.getPixels(pix,0,a,0,0,a,b);
        for(int i=0;i<3;i++){blur(pix,tmp,a,b,level);blur(tmp,pix,b,a,level);}
        return levels[level]=Bitmap.createBitmap(pix,a,b,Bitmap.Config.ARGB_8888);
    }
    static void blur(int[] in,int[] out,int w,int h){blur(in,out,w,h,3);}
    static void blur(int[] in,int[] out,int w,int h,int radius){
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int r=0,g=0,b=0;
            for(int j=-radius;j<=radius;j++){
                int v=in[y*w+Math.max(0,Math.min(w-1,x+j))];
                r+=v>>16&255;g+=v>>8&255;b+=v&255;
            }
            int count=radius*2+1;out[x*h+y]=0xff000000|(r/count<<16)|(g/count<<8)|b/count;
        }
    }
    static String prefix(int id){return id<0?"cards.":"card."+id+".";}
    static int option(android.content.SharedPreferences p,int id,String name,int def){
        return p.getInt(prefix(id)+name,p.getInt(prefix(-1)+name,def));
    }
    void panel(Canvas c,RectF r,float radius,android.content.SharedPreferences prefs,int id){
        int amount=option(prefs,id,"opacity",100);
        if(amount<=0)return;
        int strength=Math.max(0,Math.min(10,option(prefs,id,"blur",3)));
        boolean glass=option(prefs,id,"glass",1)!=0;
        int color=option(prefs,id,"color",0);
        if(amount<100)c.saveLayerAlpha(r,amount*255/100);
        c.save();clip.reset();clip.addRoundRect(r,radius,radius,Path.Direction.CW);c.clipPath(clip);
        paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        if(strength>0)c.drawBitmap(layer(strength),null,new RectF(0,0,width,height),paint);
        int a=style==2?0xcaffffff:style==7?0xd4050b13:0x8c112435;
        int b=style==2?0x99eaf6ff:0xb9050c17;
        if(style==SkyLayout.ID){a=0xb5095490;b=0xed032344;}
        if(color!=0){
            a=FloatSkin.alpha(color,glass?135:strength==0?255:182);
            b=FloatSkin.alpha(color,glass?192:strength==0?255:182);
        }else if(!glass){a=b=FloatSkin.alpha(a,strength==0?255:192);}
        paint.setColor(Color.WHITE);
        paint.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,a,b,Shader.TileMode.CLAMP));
        c.drawRect(r,paint);paint.setShader(null);c.restore();
        if(glass){
            paint.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,
                new int[]{0x22ffffff,0x00ffffff,0x10000000},new float[]{0,.46f,1},Shader.TileMode.CLAMP));
            c.drawRoundRect(r,radius,radius,paint);paint.setShader(null);
        }
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,Math.min(width,height)*.00165f));
        if(glass)paint.setColor(style==2?0xcdffffff:style==SkyLayout.ID?0x92c5f5ff:0x35ffffff);
        if(glass)c.drawRoundRect(r,radius,radius,paint);
        if(amount<100)c.restore();
    }
}

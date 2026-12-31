package cn.cellfloat.monitor;
import android.graphics.*;

/** Blur the backdrop once per image/theme/size. Never blur the text layer. */
final class Frost {
    Bitmap source,gradient,small;
    final Bitmap[] levels=new Bitmap[11];
    int scene,cabin;
    private Shader veil;
    private int veilHeight,veilKind,cachedCabin;
    private boolean veilWide;
    boolean skyOnly,cachedOnly,wash;
    float insetX,insetY;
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
        if(cabin!=0){
            int dark=CabinArt.dark[cabin];
            c.drawColor(dark);
            boolean wide=w>=h;
            float skyHeight=(wide?.52f:.365f)*h;
            if(image!=null){
                float s=Math.max(w/(float)image.getWidth(),skyHeight/image.getHeight());
                float x=(w-image.getWidth()*s)/2,y=(skyHeight-image.getHeight()*s)*.53f;
                paint.setAlpha(amount*255/100);
                c.drawBitmap(image,null,new RectF(x,y,x+s*image.getWidth(),y+s*image.getHeight()),paint);
                paint.setAlpha(255);
            }
            if(veil==null||veilKind!=cabin||veilWide!=wide||veilHeight!=h){
                veilHeight=h;veilWide=wide;veilKind=cabin;
                veil=new LinearGradient(0,0,0,skyHeight,new int[]{FloatSkin.alpha(dark,142),FloatSkin.alpha(dark,99),dark},
                    new float[]{0,.4f,1},Shader.TileMode.CLAMP);
            }
            paint.setShader(veil);c.drawRect(0,0,w,h,paint);paint.setShader(null);
            return;
        }
        c.drawBitmap(gradient,null,extent,paint);
        if(image!=null){
            if(theme==SkyLayout.ID&&h>w&&!skyOnly){
                int shade=SkyFace.shades[scene];
                float target=h*.435f;
                float f=Math.max(w/(float)image.getWidth(),target/image.getHeight());
                float x=(w-image.getWidth()*f)*.405f;
                paint.setAlpha(amount*255/100);
                c.save();c.clipRect(0,0,w,target);
                c.drawBitmap(image,null,new RectF(x,0,x+image.getWidth()*f,image.getHeight()*f),paint);
                paint.setAlpha(255);
                paint.setShader(new LinearGradient(0,h*.255f,0,target,shade&0xffffff,shade,Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,target,paint);paint.setShader(null);c.restore();
                paint.setShader(new LinearGradient(0,target,0,h,shade,scene==0?0xff04182f:0xff080f1b,Shader.TileMode.CLAMP));
                c.drawRect(0,target-1,w,h,paint);paint.setShader(null);return;
            }
            float f=Math.max(w/(float)image.getWidth(),h/(float)image.getHeight());
            float x=image.getWidth()*f/2,y=image.getHeight()*f/2;
            paint.setAlpha(amount*255/100);
            float offset=w*.5f-x;
            if(theme==SkyLayout.ID&&h>w&&skyOnly&&scene==0)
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
        if(!wash)backdrop(c,w,h,image,alpha,theme);
        if(cachedCabin==cabin&&style==theme&&source==image&&opacity==alpha&&w==width&&h==height&&cachedOnly==skyOnly)return;
        cachedOnly=skyOnly;cachedCabin=cabin;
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
    void content(Canvas c,RectF r,android.content.SharedPreferences prefs,int id){
        float scale=option(prefs,id,"content",100)*.01f;
        c.translate(r.width()*option(prefs,id,"offsetX",0)*.01f,r.height()*option(prefs,id,"offsetY",0)*.01f);
        c.rotate(option(prefs,id,"tilt",0),r.centerX(),r.centerY());
        c.scale(scale,scale,r.centerX(),r.centerY());
    }
    void panel(Canvas c,RectF r,float radius,android.content.SharedPreferences prefs,int id){
        radius=Math.min(Math.min(r.width(),r.height())*.5f,radius*option(prefs,id,"radius",100)*.01f);
        int amount=option(prefs,id,"opacity",100);
        if(amount<=0)return;
        int strength=Math.max(0,Math.min(10,option(prefs,id,"blur",3)));
        boolean glass=option(prefs,id,"glass",1)!=0;
        int color=option(prefs,id,"color",prefs.getInt("photoTheme",-1)==style?prefs.getInt("photoCard",0):0);
        if(amount<100)c.saveLayerAlpha(r,amount*255/100);
        c.save();clip.reset();clip.addRoundRect(r,radius,radius,Path.Direction.CW);c.clipPath(clip);
        paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        // Keep a small amount of the frosted texture without covering the light below.
        if(strength>0){
            if(wash&&glass)paint.setAlpha(28);
            c.drawBitmap(layer(strength),null,new RectF(-insetX,-insetY,width-insetX,height-insetY),paint);
            paint.setAlpha(255);
        }
        int a=style==2?0xcaffffff:style==7?0xd4050b13:0x8c112435;
        int b=style==2?0x99eaf6ff:0xb9050c17;
        if(style==SkyLayout.ID){a=0xb5095490;b=0xed032344;}
        if(style==SkyLayout.ID&&scene!=0){a=FloatSkin.alpha(SkyFace.shades[scene],202);b=0xed071422;}
        if(color!=0){
            a=FloatSkin.alpha(color,glass?135:strength==0?255:182);
            b=FloatSkin.alpha(color,glass?192:strength==0?255:182);
        }else if(!glass){a=b=FloatSkin.alpha(a,strength==0?255:192);}
        paint.setColor(Color.WHITE);
        int end=option(prefs,id,"end",0);
        if(end!=0)b=FloatSkin.alpha(end,Color.alpha(b));
        int strengthPct=option(prefs,id,"gradient",100);
        if(strengthPct!=100)b=(Integer)new android.animation.ArgbEvaluator().evaluate(strengthPct*.01f,a,b);
        if(wash&&glass){
            float tone=style==2?.81f:.60f;
            a=FloatSkin.alpha(a,Math.round(Color.alpha(a)*tone));
            b=FloatSkin.alpha(b,Math.round(Color.alpha(b)*tone));
        }
        double theta=Math.toRadians(option(prefs,id,"angle",45));
        float dx=(float)Math.cos(theta)*r.width()*.707107f,dy=(float)Math.sin(theta)*r.height()*.707107f;
        paint.setShader(new LinearGradient(r.centerX()-dx,r.centerY()-dy,r.centerX()+dx,r.centerY()+dy,a,b,Shader.TileMode.CLAMP));
        c.drawRect(r,paint);paint.setShader(null);c.restore();
        if(glass){
            int glow=option(prefs,id,"highlight",100);
            paint.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,
                new int[]{FloatSkin.alpha(Color.WHITE,34*glow/100),0x00ffffff,FloatSkin.alpha(Color.BLACK,16*glow/100)},new float[]{0,.46f,1},Shader.TileMode.CLAMP));
            c.drawRoundRect(r,radius,radius,paint);paint.setShader(null);
        }
        paint.setStyle(Paint.Style.STROKE);int stroke=option(prefs,id,"border",100);
        paint.setStrokeWidth(Math.max(1,Math.min(width,height)*.00165f)*stroke*.01f);
        if(glass)paint.setColor(style==2?0xcdffffff:style==SkyLayout.ID?0x92c5f5ff:0x35ffffff);
        int line=option(prefs,id,"line",0);
        if(line!=0)paint.setColor(line);
        paint.setAlpha(paint.getAlpha()*option(prefs,id,"borderAlpha",100)/100);
        if(stroke>0&&(glass||line!=0))c.drawRoundRect(r,radius,radius,paint);
        paint.setAlpha(255);
        if(amount<100)c.restore();
    }
}

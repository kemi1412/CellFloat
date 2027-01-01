package cn.cellfloat.monitor;

import android.graphics.*;
import android.view.View;
import android.text.TextPaint;
import android.text.TextUtils;
import java.util.Objects;
import static cn.cellfloat.monitor.Lang.t;

/** Centered, time-synchronized lines shared by the drawer and instrument panel. */
class LyricView extends View {
    final Dashboard host;
    final int textInk;
    final TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final String[] rows=new String[13];
    static final int[] RAINBOW={0xffff6685,0xffffb652,0xffffee77,0xff73ffa8,0xff53dfff,0xffa397ff,0xffff80db};
    private Shader spectrum;
    private float shaderWidth,shaderX;
    private Lyrics source;
    private Integer key;
    private long changed;
    float lineStep,dragShift;
    boolean previewing;
    LyricView(Dashboard a,RidePanels owner){
        this(a,a,owner.ink);
    }
    LyricView(android.content.Context context,Dashboard a,int ink){
        super(context);host=a;textInk=ink;
        paint.setTextAlign(Paint.Align.CENTER);
        setMinimumHeight(dp(62));
    }
    int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    void bind(Lyrics lyrics,int ms){
        Integer next=lyrics==null?null:lyrics.key(ms);
        if(source==lyrics&&Objects.equals(key,next))return;
        changed=source==lyrics&&key!=null&&next!=null&&next>key&&next-key<12000
            &&Motion.enabled()?android.os.SystemClock.uptimeMillis():0;
        source=lyrics;key=next;
        if(source!=null)source.window(key,rows);
        setContentDescription(source==null?t("联网匹配歌词","Find lyrics"):rows[rows.length/2]);
        invalidate();
    }
    void text(Canvas c,String value,float x,float y,float size,float width,int color,int alpha,boolean bold){
        if(value==null||value.isEmpty()||width<1)return;
        paint.setTextSize(size);paint.setColor(color);paint.setAlpha(alpha);
        paint.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        float length=paint.measureText(value);
        if(length>width)paint.setTextSize(size*Math.max(.78f,width/length));
        if(paint.measureText(value)>width)value=TextUtils.ellipsize(value,paint,width,TextUtils.TruncateAt.END).toString();
        c.drawText(value,x,y-(paint.ascent()+paint.descent())*.5f,paint);
    }
    void lines(Canvas c,float x,float y,float width,float height,boolean dashboard){
        lines(c,x,y,width,height,dashboard,false);
    }
    void lines(Canvas c,float x,float y,float width,float height,boolean dashboard,boolean fusion){
        int mid=rows.length/2, radius=Math.min(mid,Math.max(1,((int)(height/dp(dashboard?29:20))-1)/2));
        boolean tall=dashboard&&host!=null&&host.stage.h>host.stage.w;
        if(tall||fusion)radius=1;
        float step=fusion?height/3:Math.min(dp(dashboard?36:29),height/(2*radius+1));
        lineStep=step;
        float size=fusion?Math.min(dp(29),step*.93f):Math.min(dp(dashboard?23:15),step*.76f);
        if(source==null){
            text(c,dashboard?"♪":t("点此匹配同步歌词","Tap for lyrics"),x,y,size,width,textInk,185,false);
            return;
        }
        android.content.SharedPreferences music=getContext().getSharedPreferences("music",0);
        int mode=music.getInt("lyricMode",0);
        int ink=mode==1?music.getInt("lyricRGB",textInk):textInk;
        if(mode==2){
            if(spectrum==null||width!=shaderWidth||x!=shaderX){
                shaderWidth=width;shaderX=x;
                spectrum=new LinearGradient(x-width*.37f,0,x+width*.37f,0,RAINBOW,null,Shader.TileMode.CLAMP);
            }
            paint.setShader(spectrum);
        }
        if(dashboard||mode!=0)paint.setShadowLayer(dp(3),0,dp(1),FloatSkin.light(ink)||mode==2?0xee06101f:0xdfffffff);
        float progress=Math.min(1,(android.os.SystemClock.uptimeMillis()-changed)/225f);
        float shift=(1-progress)*(1-progress);
        if(previewing){shift=dragShift;changed=0;}else if(shift>0)postInvalidateOnAnimation();
        c.save();c.clipRect(x-width/2,y-height/2,x+width/2,y+height/2);
        for(int i=Math.max(-mid,-radius-1);i<=Math.min(mid,radius+1);i++){
            float distance=Math.abs(i+shift);
            float fade=Math.max(0,1-distance/(radius+1f));
            float emphasis=Math.max(0,1-distance);
            if(tall&&key==null&&i==1)emphasis=1;
            int opacity=tall?(int)(fade*164+44+47*emphasis):(int)(204*fade+51*emphasis);
            if(tall)opacity=Math.round(opacity*Math.min(1,Math.max(0,radius+1-distance)));
            if(fusion)opacity=Math.round(255*Math.min(1,fade*1.34f));
            text(c,rows[mid+i],x,y+(i+shift)*step,size*(fusion?.72f+.28f*emphasis:.86f+.14f*emphasis),width,
                 ink,opacity,emphasis>.5f);
        }
        c.restore();paint.setShader(null);paint.clearShadowLayer();
    }
    protected void onDraw(Canvas c){lines(c,getWidth()/2f,getHeight()/2f,getWidth()-dp(4),getHeight(),false);}
}

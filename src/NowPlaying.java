package cn.cellfloat.monitor;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import static cn.cellfloat.monitor.Lang.t;

final class NowPlaying extends LyricView {
    final SharedPreferences prefs;
    final Dashboard.Surface stage;
    final int accent;
    final MusicSpace space=new MusicSpace();
    final RectF[] targets={new RectF(),new RectF(),new RectF()};
    final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path icon=new Path();
    final MusicWave wave=new MusicWave();
    MusicSpectrum decoder;
    String raw="";
    Lyrics lyrics;
    boolean interactiveMap;
    int pressed=-1;
    final RectF lyricArea=new RectF();
    Object scrubTrack;
    float startY;
    int origin,previewMs;
    NowPlaying(Dashboard a,RidePanels owner){
        super(a,owner);stage=a.stage;accent=owner.accent;
        prefs=a.getSharedPreferences("music",0);
        setContentDescription(t("上一首、播放或暂停、下一首","Previous, play or pause, next"));
    }
    NowPlaying(Dashboard.Surface surface){
        super(surface.getContext(),null,Cabin.mode(surface.p)==0&&surface.themeId()==2?0xff102641:0xfff6f4ff);
        stage=surface;accent=surface.accent();prefs=getContext().getSharedPreferences("music",0);
    }
    private void stopWave(){
        if(decoder!=null){decoder.close();decoder=null;wave.reset();}
    }
    protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);
        if(visibility!=VISIBLE){stopWave();cancelScrub();}else invalidate();
    }
    protected void onDetachedFromWindow(){stopWave();super.onDetachedFromWindow();}
    void layoutMusic(){
        if(MusicService.current==null||!MusicService.current.startedTrack||!prefs.getBoolean("centerLyrics",true)){
            stopWave();
            if(space.width>0){space.width=0;invalidate();}
            return;
        }

        RectF slot=stage.flow.song;
        if(stage.flow.fused()?slot.isEmpty():Cabin.mode(stage.p)!=0&&(stage.flow.slide<.74f||slot.isEmpty())){
            if(space.width>0){space.width=0;invalidate();}
            return;
        }
        if(!slot.isEmpty()){
            float u=getResources().getDisplayMetrics().density;
            space.width=stage.flow.fused()?slot.width():Math.min(396*u,slot.width());space.height=slot.height();
            space.x=slot.centerX();space.y=slot.centerY();
            invalidate();return;
        }
        space.count=0;
        for(RectF r:stage.boxes)if(r!=null)space.add(r.left,r.top,r.right,r.bottom);
        space.find(stage.w,stage.h,getResources().getDisplayMetrics().density);
        invalidate();
    }
    protected void onDraw(Canvas c){
        lyricArea.setEmpty();
        for(RectF r:targets)r.setEmpty();
        MusicService s=MusicService.current;
        if(space.width==0||s==null||!s.startedTrack||!prefs.getBoolean("centerLyrics",true)){
            stopWave();return;
        }
        float u=Math.min(getResources().getDisplayMetrics().density,Math.min(space.height/122f,space.width/142f));
        float x=space.x+stage.left,y=space.y+stage.top;
        float w=space.width,h=space.height,top=y-h/2,by=top+h-23*u;
        int ms=s.position();
        String song=prefs.getString("uri"+s.index,"");
        String data=prefs.getString("lyric:"+song,"");
        if(!raw.equals(data)){raw=data;lyrics=data.isEmpty()?null:new Lyrics(data);}
        if(scrubTrack!=null&&scrubTrack!=s.player)cancelScrub();
        bind(lyrics,previewing?previewMs:ms);
        boolean fusion=stage.flow.fused();
        if(fusion&&stage.flow.song.isEmpty())return;
        int style=prefs.getInt("waveStyle",0);
        boolean tall=stage.h>stage.w;
        float waveHeight=tall?MusicSpace.portraitWave(h,u):Math.min(63*u,Math.max(0,h-152*u)*.49f);
        if(fusion&&style!=4)waveHeight=Math.min(24*u,h*.09f);
        if((!fusion&&waveHeight<18*u)||style==4)waveHeight=0;
        if(!s.playing||waveHeight==0||getWindowVisibility()!=VISIBLE)stopWave();
        else{
            if(decoder!=null&&!decoder.uri.toString().equals(song))stopWave();
            if(decoder==null)decoder=new MusicSpectrum(getContext(),Uri.parse(song),ms);
            if(decoder.unavailable)waveHeight=0;
            else if(decoder.read(ms,wave.data)){
                // Expand behind the text and controls without shrinking the lyric band.
                float span=Math.max(waveHeight,h*.34f);
                wave.draw(c,x,Math.min(by-24*u-waveHeight/2,top+h-span/2),w*.94f,span,accent,style);
            }
        }
        float header=tall?MusicSpace.portraitHeader(h,u):Math.min(38*u,h*.17f);
        int shadow=FloatSkin.light(accent)?0xee091023:0xeaffffff;
        paint.setShadowLayer(3*u,0,u,shadow);
        boolean artist=s.artist!=null&&!s.artist.trim().isEmpty();
        if(fusion){
            header=h*(tall?.16f:.13f);
            String label=artist?s.title+"  ·  "+s.artist:s.title;
            text(c,label,x,top+header/2,Math.min(18*u,header*.70f),w*.95f,accent,255,true);
        }else text(c,s.title,x,top+header/2,Math.min(17*u,header*.64f),w-10*u,accent,255,true);
        if(!fusion&&artist){
            float extra=Math.min(15*u,(h-header-46*u-waveHeight)*.21f);
            text(c,s.artist,x,top+header+extra*.38f,Math.min(11*u,extra*.8f),w-18*u,textInk,198,false);
            header+=extra;
        }
        paint.clearShadowLayer();
        float lyricHeight=h-header-46*u-waveHeight;
        if(fusion&&!tall)lyricHeight=h-header-46*u-waveHeight*.5f;
        float lyricTop=top+header;
        if(tall&&!fusion){
            float gap=MusicSpace.portraitGap(lyricHeight,u);
            float band=MusicSpace.portraitLyrics(lyricHeight,u);
            lyricTop+=gap+(lyricHeight-gap-band)*.5f;
            lyricHeight=band;
        }
        if(lyrics!=null&&!lyrics.empty()&&s.duration>0)
            lyricArea.set(x-w/2,lyricTop,x+w/2,lyricTop+lyricHeight);
        lines(c,x,lyricTop+lyricHeight/2,w-8*u,lyricHeight,true,fusion);
        float gap=fusion?Math.min(w*.245f,110*u):Math.min(66*u,w/3);
        fill.setColor(accent);fill.setShadowLayer(3*u,0,u,shadow);
        for(int i=0;i<3;i++){
            float cx=x+(i-1)*gap,half=Math.min(25*u,gap/2);
            if(interactiveMap)half=gap/2;
            targets[i].set(cx-half,by-23*u,cx+half,by+23*u);
            transport(c,cx,by,u,i,s.playing);
        }
        if(s.playing)postInvalidateDelayed(decoder==null||decoder.unavailable?125:40);
    }
    private void transport(Canvas c,float cx,float by,float u,int i,boolean playing){
            c.save();c.translate(cx,by);c.scale(i==0?-u:u,u);
            if(i==1&&playing){
                c.drawRoundRect(-9,-12,-3,12,2,2,fill);
                c.drawRoundRect(3,-12,9,12,2,2,fill);
            }else{
                icon.rewind();
                if(i==1){icon.moveTo(-8,-13);icon.lineTo(12,0);icon.lineTo(-8,13);}
                else{
                    icon.moveTo(-10,-10);icon.lineTo(5,0);icon.lineTo(-10,10);
                    c.drawRoundRect(6,-10,10,10,1,1,fill);
                }
                icon.close();c.drawPath(icon,fill);
            }
            c.restore();
    }
    public boolean onTouchEvent(MotionEvent e){
        if(host==null&&!interactiveMap)return false;
        MusicService s=MusicService.current;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            cancelScrub();pressed=-1;
            if(lyricArea.contains(e.getX(),e.getY())&&s!=null&&s.ready&&s.duration>0){
                origin=previewMs=s.position();scrubTrack=s.player;startY=e.getY();
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
        }
        if(scrubTrack!=null){
            if(action==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1||s==null||
                    scrubTrack!=s.player||!s.ready||lyricArea.isEmpty()){
                cancelScrub();return true;
            }
            float dy=startY-e.getY();
            if(Math.abs(dy)>ViewConfiguration.get(getContext()).getScaledTouchSlop()||previewing){
                previewing=true;
                float offset=dy/Math.max(1,lineStep);
                int count=Math.round(offset);
                previewMs=lyrics.seekLine(origin,count,s.duration);
                dragShift=count-offset;
                invalidate();
            }
            if(action==MotionEvent.ACTION_UP){
                if(previewing&&previewMs!=origin)s.seek(previewMs);
                cancelScrub();postInvalidateDelayed(120);
            }
            return true;
        }
        int hit=-1;
        for(int i=0;i<3;i++)if(targets[i].contains(e.getX(),e.getY()))hit=i;
        switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:pressed=hit;return hit>=0;
        case MotionEvent.ACTION_MOVE:if(pressed!=hit)pressed=-1;break;
        case MotionEvent.ACTION_UP:if(pressed>=0&&pressed==hit)performClick();pressed=-1;break;
        case MotionEvent.ACTION_CANCEL:pressed=-1;break;
        }
        return true;
    }
    private void cancelScrub(){
        scrubTrack=null;dragShift=0;
        if(previewing){previewing=false;invalidate();}
    }
    public boolean performClick(){
        if(host==null&&!interactiveMap)return false;
        super.performClick();
        if(MusicService.current!=null){
            String cmd=pressed==0?MusicService.PREV:pressed==2?MusicService.NEXT:MusicService.TOGGLE;
            try{getContext().startForegroundService(new Intent(getContext(),MusicService.class).setAction(cmd));}
            catch(RuntimeException e){android.widget.Toast.makeText(getContext(),t("无法切换播放状态","Playback unavailable"),0).show();}
            postInvalidateDelayed(100);
        }
        return true;
    }
}

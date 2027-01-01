package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static java.lang.Math.*;
import static cn.cellfloat.monitor.Lang.t;

final class DialFlow {
    final Dashboard.Surface s;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF song=new RectF();
    final int[] weights=AdaptiveGrid.defaults.clone();
    final float[] saved=new float[4],start=new float[4],drag=new float[4];
    final String[] suffix={"x","y","width.x","height.y"};
    int action;
    float dx,dy,innerW,innerH;
    boolean bodyTap;
    boolean show,moved,automatic;
    String gesture;
    final Runnable hide=this::cancel;
    DialFlow(Dashboard.Surface view){s=view;}
    CabinGrid cabin,cache;
    int cacheMode,cacheMask;
    boolean cacheMusic;
    float cacheAspect,cacheBlend;
    long lastDraw;
    float slide=-1;
    float lyricsBlend(boolean music,boolean snap){
        long now=android.os.SystemClock.uptimeMillis();
        float goal=music?1:0;
        if(snap||slide<0||!Motion.enabled())slide=goal;
        else if(slide!=goal){
            float step=min(48,now-lastDraw)/310f;
            slide=music?min(1,slide+step):max(0,slide-step);
            if(slide!=goal)s.postInvalidateOnAnimation();
        }
        lastDraw=now;
        return slide*slide*(3-2*slide);
    }
    boolean fused(){return s.owner!=null&&s.owner.lab!=null&&s.owner.lab.active();}
    String prefix(){return s.key(8)+(fused()?(s.w>s.h?"navDial.W.":"navDial.T."):"flow.")+s.geometry()+".";}
    List<Cluster.Cell> navigation(NavFusion f,int mask){
        mask=NavFusion.profile(mask,s.p.getInt(s.w>s.h?"navProfileW":"navProfileT",0));
        innerW=s.w;innerH=s.h;automatic=true;song.setEmpty();
        boolean playing=MusicService.current!=null&&MusicService.current.startedTrack&&
            s.getContext().getSharedPreferences("music",0).getBoolean("centerLyrics",true);
        if(playing){
            Cluster.Cell m=f.music();song.set(m.x*s.w,m.y*s.h,(m.x+m.w)*s.w,(m.y+m.h)*s.h);
        }
        String key=prefix();
        if(action!=0&&(!key.equals(gesture)||(mask&256)==0))cancel();
        for(int i=0;i<4;i++)saved[i]=s.p.getFloat(key+suffix[i],-1);
        return f.layout(mask,playing,moved?drag:saved[2]>0?saved:null);
    }
    LayoutDraft draft(){return s.owner!=null&&s.owner.editor?s.owner.draft:null;}
    void reset(){
        SharedPreferences.Editor e=s.p.edit();
        for(String name:suffix){
            String k=prefix()+name;
            if(draft()!=null)draft().pendingDial(k,null);else e.remove(k);
        }
        e.apply();s.owner.layoutChanged();
    }
    List<Cluster.Cell> arrange(int mask,float edge,float gap){
        innerW=s.w-2*edge;innerH=s.h-2*edge;
        song.setEmpty();automatic=false;
        boolean scene=s.themeId()==SkyLayout.ID||s.p.getInt("photoTheme",-1)==s.themeId();
        boolean music=(s.mapMusic!=null||s.owner!=null&&s.owner.panels!=null)
            &&MusicService.current!=null&&MusicService.current.startedTrack
            &&s.getContext().getSharedPreferences("music",0).getBoolean("centerLyrics",true);
        String key=prefix();
        if(action!=0&&(!key.equals(gesture)||(mask&256)==0))cancel();
        for(int i=0;i<4;i++){
            String k=key+suffix[i];
            saved[i]=s.p.getFloat(k,-1);
            if(draft()!=null)saved[i]=draft().coordinate(k,saved[i],-1);
        }
        float[] box=moved?drag:saved[0]>=0&&saved[1]>=0&&saved[2]>0&&saved[3]>0?saved:null;
        cabin=null;
        int kind=Cabin.mode(s.p);
        if(kind!=0){
            float aspect=innerW/innerH;
            float blend=lyricsBlend(music,box!=null||cacheMode!=kind||cacheAspect!=aspect||cacheMask!=mask);
            boolean rebuild=cacheBlend!=blend||cache==null||cacheMode!=kind||cacheMask!=mask||cacheMusic!=music||cacheAspect!=aspect;
            for(int i=0;i<16;i++){
                int value=s.p.getInt("priority."+i,AdaptiveGrid.defaults[i]);
                if(weights[i]!=value)rebuild=true;
                weights[i]=value;
            }
            if(box!=null){cache=null;cabin=new CabinGrid(kind,aspect,mask,music,weights,box);}
            else{
                if(rebuild){
                    cacheMode=kind;cacheMask=mask;cacheMusic=music;cacheAspect=aspect;cacheBlend=blend;
                    cache=new CabinGrid(kind,aspect,mask,blend,weights,null);
                }
                cabin=cache;
            }
            Cluster.Cell m=cabin.song;
            if(m!=null)song.set(edge+m.x*innerW+gap,edge+m.y*innerH+gap,
                edge+(m.x+m.w)*innerW-gap,edge+(m.y+m.h)*innerH-gap);
            automatic=blend>0||box!=null;
            return cabin.cells;
        }
        cache=null;slide=-1;
        if((mask&256)==0&&scene&&!music){
            List<Cluster.Cell> items=Cluster.arrange(s.themeId(),innerW,innerH,mask);
            float top=innerW<innerH?.24f:.14f;
            for(Cluster.Cell item:items){item.y=top+item.y*(1-top);item.h*=1-top;}
            return items;
        }
        if((mask&256)==0||
            !scene&&!music&&box==null&&!s.p.contains("priority.8"))
            return Cluster.arrange(s.themeId(),innerW,innerH,mask);
        for(int i=0;i<16;i++)weights[i]=s.p.getInt("priority."+i,AdaptiveGrid.defaults[i]);
        AdaptiveGrid grid=new AdaptiveGrid(innerW/innerH,mask,music,scene,weights,box,s.dp(148)/innerH);
        if(grid.music!=null){
            Cluster.Cell m=grid.music;
            song.set(edge+m.x*innerW+gap,edge+m.y*innerH+max(gap,s.dp(9)),
                edge+(m.x+m.w)*innerW-gap,edge+(m.y+m.h)*innerH-gap);
        }
        automatic=box!=null||music;
        return grid.cells;
    }
    void cancel(){action=0;moved=show=false;s.removeCallbacks(hide);s.invalidate();}
    void draw(Canvas c){
        RectF r=s.boxes[8];if(!show||r==null)return;
        float u=s.getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<2;i++){
            paint.setColor(i==0?0xb0000914:s.accent());
            paint.setStrokeWidth((i==0?6:3)*u);
            float l=min(19*u,r.width()*.25f);
            c.drawLine(r.centerX()-l,r.top+7*u,r.centerX()+l,r.top+7*u,paint);
            for(int k=0;k<2;k++){
                float a=(k==0?19:12)*u;
                c.drawLine(r.right-a,r.bottom-6*u,r.right-6*u,r.bottom-a,paint);
            }
        }
    }
    boolean touch(MotionEvent e){
        int type=e.getActionMasked();
        float x=e.getX()-s.left,y=e.getY()-s.top;
        if(type==MotionEvent.ACTION_DOWN){
            if(innerW<=0||innerH<=0)return false;
            RectF r=s.boxes[8];if(r==null)return false;
            float hit=min(s.dp(28),r.height()*.42f);
            boolean resize=abs(r.right-x)<hit&&abs(r.bottom-y)<hit;
            boolean move=abs(r.centerX()-x)<s.dp(40)&&abs(r.top-y)<hit;
            if(!move&&!resize&&!r.contains(x,y)){
                if(show)cancel();
                return false;
            }
            bodyTap=!resize&&!move;
            action=resize?2:(move||draft()!=null?1:3);
            s.removeCallbacks(hide);show=true;gesture=prefix();
            dx=x;dy=y;
            float gap=min(s.w,s.h)*.019f*.55f*s.p.getInt("diy.gap",100)/100f;
            if(fused())gap=min(s.w,s.h)*.019f*.35f;
            start[0]=(r.left-gap-(s.w-innerW)/2)/innerW;
            start[1]=(r.top-gap-(s.h-innerH)/2)/innerH;
            start[2]=(r.width()+2*gap)/innerW;start[3]=(r.height()+2*gap)/innerH;
            s.invalidate();return true;
        }
        if(action==0)return false;
        if(type==MotionEvent.ACTION_CANCEL||e.getPointerCount()!=1||!prefix().equals(gesture)){
            cancel();return true;
        }
        if((type==MotionEvent.ACTION_MOVE||type==MotionEvent.ACTION_UP)&&action!=3&&
            (moved||hypot(x-dx,y-dy)>ViewConfiguration.get(s.getContext()).getScaledTouchSlop())){
            moved=true;System.arraycopy(start,0,drag,0,4);
            int i=action==1?0:2;
            drag[i]=AdaptiveGrid.clamp(start[i]+(x-dx)/innerW,0,1-(i==0?start[2]:start[0]));
            drag[i+1]=AdaptiveGrid.clamp(start[i+1]+(y-dy)/innerH,0,1-(i==0?start[3]:start[1]));
            s.postInvalidateOnAnimation();
        }
        if(type==MotionEvent.ACTION_UP){
            if(moved){
                SharedPreferences.Editor edit=s.p.edit();
                for(int i=0;i<4;i++){
                    float v=AdaptiveGrid.clamp(drag[i],i<2?0:.1f,1);
                    if(draft()!=null)draft().pendingDial(gesture+suffix[i],v);
                    else edit.putFloat(gesture+suffix[i],v);
                }
                edit.apply();s.owner.layoutChanged();
            }
            boolean open=draft()!=null&&!moved&&bodyTap;
            moved=false;action=0;s.postDelayed(hide,3200);s.invalidate();
            if(open)s.owner.custom(8);
        }
        return true;
    }
    static void settings(Dashboard a){
        LinearLayout list=new LinearLayout(a);list.setOrientation(1);list.setPadding(a.dp(16),0,a.dp(16),0);
        ScrollView scroll=new ScrollView(a);scroll.addView(list);
        TextView hint=new TextView(a);
        hint.setText(t("轻点速表显示手柄。拖顶部移动，拖右下角缩放。优先级 1–5，数值越大分配空间越多。","Tap the dial. Move at the top, resize at bottom right. Higher priorities get more space."));
        list.addView(hint);
        int[] values=new int[16];
        for(int id:new int[]{8,15,2,6,9,10,5,0,1,4,3,7,11,12,13,14}){
            LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);list.addView(row,-1,a.dp(48));
            TextView name=new TextView(a),num=new TextView(a);
            name.setText(id==15?t("中屏歌词","Lyrics"):a.label(id));name.setTextSize(13);
            row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            SeekBar bar=new SeekBar(a);bar.setMax(4);
            values[id]=a.p.getInt("priority."+id,AdaptiveGrid.defaults[id]);
            bar.setProgress(values[id]-1);num.setText(""+values[id]);
            bar.setContentDescription(name.getText());
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar b,int n,boolean user){values[id]=n+1;num.setText(""+(n+1));}
                public void onStartTrackingTouch(SeekBar b){}
                public void onStopTrackingTouch(SeekBar b){}
            });
            row.addView(bar,new LinearLayout.LayoutParams(0,-2,1));row.addView(num);
        }
        list.addView(a.button(t("恢复速表位置和大小","Reset dial bounds"),v->a.stage.flow.reset()));
        new AlertDialog.Builder(a).setTitle(t("布局优先级","Layout priorities")).setView(scroll)
            .setPositiveButton(t("应用","Apply"),(d,i)->{
                SharedPreferences.Editor e=a.p.edit();
                for(int j=0;j<16;j++)e.putInt("priority."+j,values[j]);e.apply();a.stage.invalidate();
            }).setNeutralButton(t("默认权重","Defaults"),(d,i)->{
                SharedPreferences.Editor e=a.p.edit();
                for(int j=0;j<16;j++)e.remove("priority."+j);e.apply();a.stage.invalidate();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
}

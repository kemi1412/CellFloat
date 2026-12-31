package cn.cellfloat.monitor;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

/** Unscaled controls, confined to the dashboard's existing map window. */
final class MapPlayer extends FrameLayout {
    final SharedPreferences prefs;
    final TextView badge,title,toggle,queue;
    final LinearLayout body,row;
    final ListView list;
    final SeekBar seek;
    final int accent;
    boolean dragging;
    int revision=-1;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    TextView text(String label,int size){
        TextView v=new TextView(getContext());v.setText(label);v.setTextSize(size);v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER);v.setSingleLine();v.setEllipsize(android.text.TextUtils.TruncateAt.END);return v;
    }
    TextView button(LinearLayout parent,String label,String desc,Runnable click){
        TextView v=text(label,19);v.setContentDescription(desc);v.setOnClickListener(b->click.run());
        parent.addView(v,new LinearLayout.LayoutParams(0,-1,1));return v;
    }
    MapPlayer(Context c,int tint){
        super(c);prefs=c.getSharedPreferences("music",0);
        accent=FloatSkin.light(tint)?tint:0xff82e6ff;
        badge=text("♫",19);badge.setTextColor(accent);badge.setContentDescription(t("音乐播放器","Music player"));
        GradientDrawable dot=new GradientDrawable();dot.setColor(0xdd102439);dot.setCornerRadius(dp(20));badge.setBackground(dot);
        addView(badge,new LayoutParams(dp(36),dp(36),Gravity.CENTER_VERTICAL|Gravity.RIGHT));
        body=new LinearLayout(c);body.setOrientation(LinearLayout.VERTICAL);body.setBackgroundColor(0xf30a1626);
        body.setClickable(true);body.setPadding(dp(4),dp(2),dp(4),dp(2));addView(body,-1,-1);
        LinearLayout header=new LinearLayout(c);body.addView(header,-1,dp(38));
        title=text("",14);title.setTextColor(accent);
        header.addView(title,new LinearLayout.LayoutParams(0,-1,1));
        TextView close=text("×",23);close.setContentDescription(t("收起播放器","Close player"));
        header.addView(close,dp(40),-1);close.setOnClickListener(v->collapse());
        list=new ListView(c);list.setVisibility(GONE);list.setDividerHeight(0);
        body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        list.setOnItemClickListener((p,v,i,id)->{
            if(MusicLibrary.state(prefs,i)!=0)return;
            prefs.edit().putInt("index",i).apply();command(MusicService.PLAY);playlist(false);
        });
        seek=new SeekBar(c);seek.setMax(1000);seek.setContentDescription(t("播放进度","Seek"));
        seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        body.addView(seek,new LinearLayout.LayoutParams(-1,0,1));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            Object track;
            public void onProgressChanged(SeekBar b,int n,boolean user){}
            public void onStartTrackingTouch(SeekBar b){dragging=true;track=MusicService.current==null?null:MusicService.current.player;}
            public void onStopTrackingTouch(SeekBar b){
                dragging=false;MusicService s=MusicService.current;
                if(s!=null&&s.ready&&s.player==track)s.seek((int)(s.duration*(long)b.getProgress()/1000));
            }
        });
        row=new LinearLayout(c);body.addView(row,-1,dp(46));
        button(row,"＋",t("添加本地歌曲","Add songs"),this::pick);
        button(row,"◀Ⅰ",t("上一首","Previous"),()->command(MusicService.PREV));
        toggle=button(row,"▶",t("播放或暂停","Play or pause"),()->command(MusicService.TOGGLE));toggle.setTextColor(accent);
        button(row,"Ⅰ▶",t("下一首","Next"),()->command(MusicService.NEXT));
        queue=button(row,"☷",t("播放列表","Queue"),()->playlist(true));
        title.setOnClickListener(v->playlist(list.getVisibility()!=VISIBLE));
        badge.setOnClickListener(v->{badge.setVisibility(GONE);body.setVisibility(VISIBLE);playlist(false);tick.run();});
        collapse();
    }
    void playlist(boolean open){
        if(open&&prefs.getInt("count",0)==0){pick();return;}
        list.setVisibility(open?VISIBLE:GONE);row.setVisibility(open?GONE:VISIBLE);
        seek.setVisibility(open?GONE:VISIBLE);revision=-1;
        if(open)refresh();
    }
    void collapse(){body.setVisibility(GONE);badge.setVisibility(VISIBLE);removeCallbacks(tick);dragging=false;}
    void pick(){
        collapse();
        try{getContext().startActivity(new Intent(getContext(),MapSongs.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
        catch(RuntimeException denied){hint();}
    }
    void hint(){Toast.makeText(getContext(),t("请在仪表小播放器中先添加歌曲或启动播放","Open the dashboard player to add or start music"),1).show();}
    void command(String cmd){
        if(prefs.getInt("count",0)==0){pick();return;}
        try{getContext().startForegroundService(new Intent(getContext(),MusicService.class).setAction(cmd));}
        catch(RuntimeException denied){hint();}
    }
    final Runnable tick=new Runnable(){public void run(){
        if(body.getVisibility()!=VISIBLE)return;
        refresh();postDelayed(this,500);
    }};
    void refresh(){
        int count=prefs.getInt("count",0),index=prefs.getInt("index",0);
        MusicService s=MusicService.current;
        boolean ready=s!=null&&s.ready;
        toggle.setText(ready&&s.playing?"Ⅱ":"▶");
        seek.setEnabled(ready);
        if(!dragging)seek.setProgress(ready&&s.duration>0?(int)(s.position()*1000L/s.duration):0);
        if(list.getVisibility()!=VISIBLE){
            title.setText(count==0?t("＋ 添加本地音乐","Add music"):s!=null?s.title:prefs.getString("name"+index,""));
            return;
        }
        title.setText(t("‹ 返回播放  ·  ","‹ Player  ·  ")+count);
        int rev=prefs.getInt("revision",0);
        if(revision==rev)return;
        revision=rev;
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return count;}
            public Object getItem(int n){return prefs.getString("name"+n,"");}
            public long getItemId(int n){return n;}
            public boolean areAllItemsEnabled(){return false;}
            public boolean isEnabled(int n){return MusicLibrary.state(prefs,n)==0;}
            public View getView(int n,View old,ViewGroup parent){
                TextView line=old==null?text("",14):(TextView)old;
                line.setLayoutParams(new AbsListView.LayoutParams(-1,dp(40)));
                line.setText((n+1)+"   "+getItem(n));line.setTextColor(!isEnabled(n)?0xff75808c:n==index?accent:Color.WHITE);
                return line;
            }
        });
        list.setSelection(Math.max(0,index-1));
    }
    protected void onDetachedFromWindow(){removeCallbacks(tick);super.onDetachedFromWindow();}
}

package cn.cellfloat.monitor;

import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

final class MusicPanel extends FrameLayout {
    static final int SONGS=6820,LRC=6821;
    final Dashboard host;
    final RidePanels panels;
    final SharedPreferences prefs;
    final TextView song,artist,time,play,queue,center;
    final LyricView line;
    final LinearLayout drawer;
    final ListView tracks;
    final LinearLayout content;
    float startX,startY;
    boolean swiping,blocked,opened;
    int highlighted=-1,revision=-1;
    final ImageView cover;
    final SeekBar seek;
    String bound;
    Lyrics lyrics;
    Bitmap artwork;
    boolean seeking;
    int dp(int n){return host.dp(n);}
    MusicPanel(RidePanels owner,Dashboard a){
        super(a);host=a;panels=owner;prefs=a.getSharedPreferences("music",0);
        content=new LinearLayout(a);content.setOrientation(LinearLayout.VERTICAL);
        addView(content,-1,-1);
        LinearLayout head=new LinearLayout(a);head.setGravity(Gravity.CENTER_VERTICAL);
        cover=new ImageView(a);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackground(panels.surface(0xff192238,12));cover.setClipToOutline(true);
        cover.setImageResource(R.drawable.moon_hills);head.addView(cover,dp(38),dp(38));
        LinearLayout info=new LinearLayout(a);info.setOrientation(LinearLayout.VERTICAL);info.setPadding(dp(9),0,0,0);
        song=panels.label("",14,panels.ink);artist=panels.label("",12,panels.accent);
        for(TextView text:new TextView[]{song,artist}){
            text.setSingleLine();text.setEllipsize(android.text.TextUtils.TruncateAt.END);
            text.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);info.addView(text,-1,dp(19));
        }
        song.setTypeface(Typeface.DEFAULT_BOLD);head.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        TextView settings=panels.label("⚙︎",18,RidePanels.alpha(panels.ink,165));
        settings.setContentDescription(t("播放器设置","Player settings"));
        settings.setOnClickListener(v->new MusicStyle(this));
        Motion.press(settings);
        head.addView(settings,dp(48),dp(48));
        content.addView(head,-1,-2);
        line=new LyricView(a,owner);
        line.setOnClickListener(v->lyricsMenu());
        content.addView(line,new LinearLayout.LayoutParams(-1,dp(62),1));
        seek=new SeekBar(a);
        android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(panels.accent);
        seek.setProgressTintList(tint);seek.setThumbTintList(tint);
        seek.setContentDescription(t("播放进度","Playback position"));
        content.addView(seek,-1,dp(48));
        time=panels.label("",11,panels.ink);time.setTypeface(Typeface.MONOSPACE);content.addView(time,-1,dp(15));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){seeking=true;}
            public void onProgressChanged(SeekBar b,int p,boolean user){if(user)stamp(p,b.getMax());}
            public void onStopTrackingTouch(SeekBar b){
                MusicService s=MusicService.current;if(s!=null)s.seek(b.getProgress());seeking=false;
            }
        });
        LinearLayout controls=new LinearLayout(a);controls.setGravity(Gravity.CENTER);content.addView(controls,-1,dp(48));
        button(controls,"◀Ⅰ",t("上一首","Previous"),()->send(MusicService.PREV));
        play=button(controls,"▶",t("播放或暂停","Play or pause"),()->send(MusicService.TOGGLE));
        GradientDrawable disc=panels.surface(panels.accent,16);
        play.setBackground(new android.graphics.drawable.InsetDrawable(disc,dp(9),dp(5),dp(9),dp(5)));play.setTextColor(a.theme==2?Color.WHITE:0xff141926);
        button(controls,"Ⅰ▶",t("下一首","Next"),()->send(MusicService.NEXT));
        LinearLayout tools=new LinearLayout(a);tools.setPadding(0,0,dp(24),0);content.addView(tools,-1,dp(48));
        button(tools,t("选歌","Music"),"",()->MusicLibrary.choose(a));
        queue=button(tools,t("‹ 歌单","‹ List"),"",this::list);
        button(tools,t("歌词","Lyrics"),"",this::lyricsMenu);
        center=button(tools,"","",()->{
            boolean enabled=!prefs.getBoolean("centerLyrics",true);
            prefs.edit().putBoolean("centerLyrics",enabled).apply();
            a.stage.invalidate();panels.nowPlaying.layoutMusic();
            update();
        });
        drawer=new LinearLayout(a);drawer.setOrientation(LinearLayout.VERTICAL);
        drawer.setBackgroundColor(panels.base);drawer.setVisibility(GONE);
        addView(drawer,-1,-1);
        LinearLayout bar=new LinearLayout(a);drawer.addView(bar,-1,dp(48));
        button(bar,t("返回 ›","Back ›"),"",()->slide(false));
        button(bar,t("管理","Edit"),"",()->new LocalLists(host).show());
        button(bar,t("音乐库","Library"),"",()->{slide(false);MusicLibrary.choose(host);});
        tracks=new ListView(a);
        tracks.setDivider(null);
        tracks.setOnItemClickListener((parent,view,index,id)->{
            if(MusicLibrary.state(prefs,index)!=0)return;
            prefs.edit().putInt("index",index).apply();send(MusicService.PLAY);slide(false);
        });
        drawer.addView(tracks,new LinearLayout.LayoutParams(-1,0,1));
        update();
    }
    TextView button(LinearLayout row,String title,String hint,Runnable job){
        TextView b=panels.label(title,hint.isEmpty()?12:14,panels.ink);
        if(!hint.isEmpty())b.setContentDescription(hint);
        else {b.setMaxLines(2);b.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);}
        b.setOnClickListener(v->job.run());Motion.press(b);
        LinearLayout.LayoutParams lp=hint.isEmpty()?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(dp(50),-1);row.addView(b,lp);return b;
    }
    static void pick(Dashboard a,boolean lyric){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(lyric?"*/*":"audio/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,!lyric)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try{a.startActivityForResult(i,lyric?LRC:SONGS);}catch(RuntimeException e){a.say(t("没有文件选择器","No file picker"));}
    }
    void lyricsMenu(){
        int index=prefs.getInt("index",0);
        String target=prefs.getString("uri"+index,"");
        if(target.isEmpty()){MusicLibrary.choose(host);return;}
        MusicService s=MusicService.current;
        boolean same=s!=null&&s.index==index;
        String title=same?s.title:prefs.getString("name"+index,"");
        if(title.matches("\\d{7,}")){
            String file=prefs.getString("name"+index,"");
            if(!file.isEmpty())title=file;
        }
        final String searchTitle=title;
        String singer=same?s.artist:"";
        int ms=same?s.duration:0;
        new android.app.AlertDialog.Builder(host).setTitle(title)
            .setItems(new String[]{t("联网搜索同步歌词","Find synced lyrics online"),t("导入本地 LRC","Import LRC")},(d,n)->{
                if(n==0)new LyricSearch(host,prefs,target,ms).prompt(searchTitle,singer);
                else pickLyrics();
            }).show();
    }
    void pickLyrics(){
        String uri=prefs.getString("uri"+prefs.getInt("index",0),"");
        if(uri.isEmpty()){MusicLibrary.choose(host);return;}
        prefs.edit().putString("pending",uri).apply();pick(host,true);
    }
    void send(String action){
        if(prefs.getInt("count",0)==0){MusicLibrary.choose(host);return;}
        try{host.startForegroundService(new Intent(host,MusicService.class).setAction(action));}
        catch(RuntimeException e){host.say(t("无法启动音乐服务","Playback unavailable"));}
    }
    void list(){
        if(prefs.getInt("count",0)==0){MusicLibrary.choose(host);return;}
        prepareList();slide(true);
    }
    void prepareList(){
        if(drawer.getVisibility()==VISIBLE)return;
        String[] items=new String[prefs.getInt("count",0)];
        for(int i=0;i<items.length;i++)items[i]=prefs.getString("name"+i,"");
        highlighted=prefs.getInt("index",0);revision=prefs.getInt("revision",0);
        tracks.setAdapter(new ArrayAdapter<String>(host,android.R.layout.simple_list_item_1,items){
            @Override public boolean areAllItemsEnabled(){return false;}
            @Override public boolean isEnabled(int i){return MusicLibrary.state(prefs,i)==0;}
            public View getView(int i,View recycled,ViewGroup parent){
                TextView v=recycled==null?panels.label("",13,panels.ink):(TextView)recycled;
                v.setGravity(Gravity.CENTER_VERTICAL);v.setSingleLine();
                v.setEllipsize(android.text.TextUtils.TruncateAt.END);v.setMinHeight(dp(43));
                v.setPadding(dp(8),0,dp(8),0);
                int state=MusicLibrary.state(prefs,i);
                v.setEnabled(state==0);
                v.setTextColor(state!=0?(host.theme==2?0xff747a83:0xff9199a8):i==highlighted?panels.accent:panels.ink);
                String prefix=state==1?t("受保护/专用 · ","Protected · "):state==2?t("不可读 · ","Unavailable · "):
                    i==highlighted?"♫  ":(i+1)+"   ";
                v.setText(prefix+getItem(i));
                return v;
            }
        });
        tracks.setSelection(Math.max(0,highlighted-1));
        drawer.setTranslationX(getWidth());drawer.setVisibility(VISIBLE);
    }
    void slide(boolean show){
        opened=show;drawer.animate().cancel();
        drawer.animate().translationX(show?0:getWidth()).setDuration(175)
            .withEndAction(()->{if(!opened)drawer.setVisibility(GONE);}).start();
    }
    boolean back(){
        if(!opened)return false;
        slide(false);return true;
    }
    public boolean onInterceptTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            startX=e.getX();startY=e.getY();swiping=false;
            blocked=!opened&&(prefs.getInt("count",0)==0||
                startY>=seek.getTop()-dp(4)&&startY<=seek.getBottom()+dp(4));
            if(opened)getParent().requestDisallowInterceptTouchEvent(true);
        }else if(action==MotionEvent.ACTION_MOVE&&!blocked){
            float dx=e.getX()-startX,dy=Math.abs(e.getY()-startY);
            if((opened?dx:-dx)>dp(8)&&Math.abs(dx)>1.4f*dy){
                swiping=true;getParent().requestDisallowInterceptTouchEvent(true);
                drawer.animate().cancel();prepareList();drag(dx);return true;
            }
            if(dy>dp(9))blocked=true;
        }
        return false;
    }
    void drag(float dx){drawer.setTranslationX(Math.max(0,Math.min(getWidth(),(opened?0:getWidth())+dx)));}
    public boolean onTouchEvent(MotionEvent e){
        if(!swiping)return super.onTouchEvent(e);
        float dx=e.getX()-startX;
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE)drag(dx);
        if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){
            slide(e.getActionMasked()==MotionEvent.ACTION_UP&&(opened?dx:-dx)>Math.min(dp(40),getWidth()*.22f)?!opened:opened);
            swiping=false;
        }
        return true;
    }
    static String name(ContentResolver resolver,Uri uri){
        try(Cursor c=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getString(0);
        }catch(Exception ignored){}
        return String.valueOf(uri.getLastPathSegment());
    }
    static boolean result(Dashboard a,int code,int result,Intent data){
        if(code==MusicLibrary.TREE){
            if(result==Dashboard.RESULT_OK&&data!=null&&data.getData()!=null)new MusicLibrary(a).scan(data.getData());
            return true;
        }
        if(code!=SONGS&&code!=LRC)return false;
        if(result!=Dashboard.RESULT_OK||data==null)return true;
        SharedPreferences prefs=a.getSharedPreferences("music",0);
        String target=prefs.getString("pending","");
        ContentResolver resolver=a.getContentResolver();
        new Thread(()->{
            try{
                if(code==LRC){
                    String text;
                    try(InputStream in=resolver.openInputStream(data.getData())){text=LyricFiles.read(in);}
                    if(target.isEmpty()||text==null)throw new IOException();
                    prefs.edit().putString("lyric:"+target,text).remove("pending").apply();
                    a.runOnUiThread(()->a.say(t("已绑定同步歌词","Lyrics imported")));return;
                }
                ClipData clip=data.getClipData();
                int count=clip==null?1:clip.getItemCount();
                if(count>100)throw new IOException();
                ArrayList<MusicLibrary.Entry> imports=new ArrayList<>();
                for(int i=0;i<count;i++){
                    Uri uri=clip==null?data.getData():clip.getItemAt(i).getUri();
                    if(uri==null)throw new IOException();
                    try{resolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException ignored){}
                    imports.add(new MusicLibrary.Entry(uri.getPath()==null?"":uri.getPath(),name(resolver,uri),uri,false));
                }
                a.runOnUiThread(()->MusicLibrary.replace(a,imports));
            }catch(Exception e){a.runOnUiThread(()->a.say(code==LRC?t("请选择带时间标签的 LRC","Choose timed LRC"):t("单次最多选择100首可读音频","Select up to 100 readable tracks")));}
        },"music-import").start();
        return true;
    }
    static String clock(int ms){return String.format(Locale.ROOT,"%02d:%02d",ms/60000,ms/1000%60);}
    int lastSecond=-1,totalSecond=-1;
    void stamp(int ms,int max){
        if(lastSecond!=ms/1000||totalSecond!=max/1000){
            lastSecond=ms/1000;totalSecond=max/1000;
            time.setText(clock(ms)+"   /   "+clock(max));
        }
        line.bind(lyrics,ms);
    }
    void update(){
        MusicService s=MusicService.current;
        int index=prefs.getInt("index",0),count=prefs.getInt("count",0);
        boolean show=prefs.getBoolean("centerLyrics",true);
        String label=show?t("中屏✓","On"):t("中屏","Off");
        if(!label.contentEquals(center.getText())){
            center.setContentDescription(show?t("关闭中屏歌词","Hide dashboard lyrics"):t("开启中屏歌词","Show dashboard lyrics"));
            center.setText(label);center.setTextColor(show?panels.accent:panels.ink);
        }
        if(opened&&revision!=prefs.getInt("revision",0)){
            drawer.setVisibility(GONE);prepareList();drawer.setTranslationX(0);
        }
        if(opened&&index!=highlighted){highlighted=index;tracks.invalidateViews();}
        String raw=prefs.getString("lyric:"+prefs.getString("uri"+index,""),"");
        if(!raw.equals(bound)){bound=raw;lyrics=raw.isEmpty()?null:new Lyrics(raw);}
        String title=s==null?prefs.getString("name"+index,t("选择本地音乐","Choose music")):s.title;
        if(!title.contentEquals(song.getText()))song.setText(title);
        String sub=s!=null&&!s.artist.isEmpty()?s.artist:count==0?t("点选歌导入","Choose audio"):(index+1)+" / "+count;
        if(!sub.contentEquals(artist.getText()))artist.setText(sub);
        Bitmap art=s==null?null:s.cover;
        if(artwork!=art){artwork=art;if(art==null)cover.setImageResource(R.drawable.moon_hills);else cover.setImageBitmap(art);}
        String control=s!=null&&s.playing?"Ⅱ":"▶";
        if(!control.contentEquals(play.getText()))play.setText(control);
        seek.setEnabled(s!=null&&s.ready&&s.duration>0);
        if(!seeking){
            int ms=s==null?0:s.position(),max=s==null?0:Math.max(0,s.duration);
            seek.setMax(max);seek.setProgress(ms);stamp(ms,max);
        }
    }
    final Runnable pulse=new Runnable(){public void run(){
        if(isShown()&&getWindowVisibility()==VISIBLE){
            update();MusicService current=MusicService.current;
            removeCallbacks(this);
            postDelayed(this,seeking||current!=null&&current.playing?180:650);
        }
    }};
    @Override protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);
        if(pulse!=null){removeCallbacks(pulse);if(visibility==VISIBLE&&isShown())post(pulse);}
    }
    protected void onVisibilityChanged(View changed,int visibility){
        super.onVisibilityChanged(changed,visibility);
        if(pulse!=null){removeCallbacks(pulse);if(isShown())post(pulse);}
    }
    protected void onAttachedToWindow(){super.onAttachedToWindow();removeCallbacks(pulse);post(pulse);}
    protected void onDetachedFromWindow(){removeCallbacks(pulse);super.onDetachedFromWindow();}
}

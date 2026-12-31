package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import static cn.cellfloat.monitor.Lang.t;

/** Text-only lookups by title and artist. No local file or URI is sent. */
final class LyricSearch {
    final Dashboard host;
    final SharedPreferences prefs;
    final String track;
    final int duration;
    LyricSearch(Dashboard a,SharedPreferences p,String uri,int ms){
        host=a;prefs=p;track=uri;duration=ms;
    }
    void prompt(String title,String artist){
        LinearLayout fields=new LinearLayout(host);
        fields.setOrientation(LinearLayout.VERTICAL);
        int pad=host.dp(18);fields.setPadding(pad,pad,pad,0);
        TextView info=new TextView(host);
        info.setText(t("搜索时仅把下方文字发送给 LRCLIB，不上传歌曲。","Only the text below is sent to LRCLIB. No audio is uploaded."));
        fields.addView(info);
        EditText name=new EditText(host),singer=new EditText(host);
        name.setHint(t("歌曲名","Title"));singer.setHint(t("歌手（可选）","Artist (optional)"));
        name.setSingleLine();singer.setSingleLine();
        String[] suggestion=TrackQuery.suggest(title,artist);
        name.setText(suggestion[0]);
        singer.setText(suggestion[1]);
        fields.addView(name);fields.addView(singer);
        CheckBox extra=new CheckBox(host);extra.setText(t("同时向网易云发送查询文字","Also search NetEase using this text"));
        extra.setChecked(prefs.getBoolean("cloudLyrics",true));fields.addView(extra);
        ScrollView scroll=new ScrollView(host);scroll.addView(fields);
        new AlertDialog.Builder(host).setTitle(t("联网匹配歌词","Find lyrics online")).setView(scroll)
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("搜索","Search"),(dialog,which)->{
                String a=name.getText().toString().trim(),b=singer.getText().toString().trim();
                if(a.isEmpty()||a.length()+b.length()>256){host.say(t("请检查歌名和歌手","Check title and artist"));return;}
                search(a,b,extra.isChecked());
            }).show();
    }
    static final class Match {
        final String label,name,artist;
        String text;
        final int seconds;
        final long id;
        Match(String title,String singer,int length,String album,String lyrics,long songId){
            name=title;artist=singer;seconds=length;text=lyrics;id=songId;
            String source=id==0?"LRCLIB":t("网易云 · 待查歌词","NetEase · check lyrics");
            label=name+"   "+MusicPanel.clock(Math.min(86400,Math.max(0,seconds))*1000)
                +"\n"+artist+" · "+source+(album.isEmpty()?"":" · "+album);
        }
        String resolve()throws Exception{
            if(id>0&&text==null){
                JSONObject response=new JSONObject(get("https://music.163.com/api/song/lyric?id="+id+"&lv=1&kv=-1&tv=-1"));
                JSONObject lrc=response.optJSONObject("lrc");
                String raw=lrc==null?"":lrc.optString("lyric","").trim();
                if(LyricFiles.synced(raw))text=raw;
            }
            return text;
        }
    }
    static boolean stopped(){return Thread.currentThread().isInterrupted();}
    static String get(String url)throws Exception{
        if(stopped())throw new InterruptedIOException();
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        c.setRequestProperty("User-Agent","CellFloat/0.8.3 (https://github.com/kemi1412/CellFloat)");
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(4000);c.setReadTimeout(5500);
        try{
            if(c.getResponseCode()!=200)throw new IOException();
            try(InputStream stream=c.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192];int n;
                while((n=stream.read(buf))!=-1){
                    if(stopped()||bytes.size()+n>2097152)throw new IOException();
                    bytes.write(buf,0,n);
                }
                return bytes.toString("UTF-8");
            }
        }finally{c.disconnect();}
    }
    static String enc(String s)throws IOException{return URLEncoder.encode(s,"UTF-8");}
    static List<Match> lookup(String title,String artist,int mode)throws Exception{
        String query=(title+" "+artist).trim();
        List<Match> list=new ArrayList<>();
        if(mode==2){
            JSONObject root=new JSONObject(get("https://music.163.com/api/search/get?s="+enc(query)+"&type=1&limit=12&offset=0"));
            JSONObject result=root.optJSONObject("result");
            if(result==null)throw new IOException();
            JSONArray songs=result.optJSONArray("songs");
            if(songs==null)return list;
            for(int i=0;i<Math.min(songs.length(),12);i++){
                JSONObject song=songs.optJSONObject(i);if(song==null)continue;
                long id=song.optLong("id",0);if(id<=0)continue;
                JSONArray artists=song.optJSONArray("artists");
                if(artists==null)artists=song.optJSONArray("ar");
                StringJoiner names=new StringJoiner(" / ");
                if(artists!=null)for(int j=0;j<artists.length();j++){
                    JSONObject artistData=artists.optJSONObject(j);
                    if(artistData!=null)names.add(artistData.optString("name",""));
                }
                JSONObject album=song.optJSONObject("album");
                int length=song.optInt("duration",song.optInt("dt",0));
                list.add(new Match(song.optString("name",""),names.toString(),Math.round(length/1000f),
                    album==null?"":album.optString("name",""),null,id));
            }
        }else{
            String params=mode==0?"q="+enc(query):"track_name="+enc(title);
            JSONArray results=new JSONArray(get("https://lrclib.net/api/search?"+params));
            for(int j=0;j<Math.min(30,results.length());j++){
                JSONObject item=results.optJSONObject(j);
                if(item==null||item.isNull("syncedLyrics"))continue;
                String text=item.optString("syncedLyrics","").trim();
                if(LyricFiles.synced(text))list.add(new Match(item.optString("trackName",""),item.optString("artistName",""),
                    item.optInt("duration",0),item.optString("albumName",""),text,0));
            }
        }
        return list;
    }
    static void sort(List<Match> matches,int ms){
        if(ms>0)matches.sort(Comparator.comparingLong(m->Math.abs(m.seconds*1000L-ms)));
    }
    static String automatic(String[] q,int ms,SharedPreferences prefs){
        boolean libraryDown=false;
        for(int mode=0;mode<3;mode++){
            if(stopped()||!prefs.getBoolean("autoLyrics",true))break;
            if(mode==1&&libraryDown||mode==2&&!prefs.getBoolean("cloudLyrics",true))continue;
            try{
                List<Match> items=lookup(q[0],q[1],mode);
                sort(items,ms);
                List<Match> candidates=new ArrayList<>();
                Set<String> artists=new HashSet<>();
                for(Match m:items)if(MusicRules.matches(q,ms,m.name,m.artist,m.seconds)){
                    candidates.add(m);artists.add(MusicRules.key(m.artist));
                }
                if(artists.size()>1)return null;
                for(int i=0;i<Math.min(2,candidates.size());i++){
                    if(stopped()||!prefs.getBoolean("autoLyrics",true)||mode==2&&!prefs.getBoolean("cloudLyrics",true))return null;
                    String found=candidates.get(i).resolve();
                    if(found!=null)return found;
                }
            }catch(Exception failure){if(mode==0)libraryDown=true;}
        }
        return null;
    }
    void search(String title,String artist,boolean extra){
        AlertDialog progress=new AlertDialog.Builder(host).setMessage(t("正在查找同步歌词…","Searching for synced lyrics…"))
            .setNegativeButton(android.R.string.cancel,null).show();
        Thread worker=new Thread(()->{
            ArrayList<Match> collected=new ArrayList<>();
            boolean success=false,libraryDown=false;
            HashSet<String> seen=new HashSet<>();
            for(int mode=0;mode<(extra?3:2)&&!stopped();mode++){
                if(mode==1&&(libraryDown||collected.size()>=8))continue;
                try{
                    for(Match m:lookup(title,artist,mode)){
                        if(seen.add(m.id==0?m.text:"n:"+m.id))collected.add(m);
                    }
                    success=true;
                }catch(Exception unavailable){if(mode==0)libraryDown=true;}
            }
            sort(collected,duration);
            ArrayList<Match> result=success?collected:null;
            host.runOnUiThread(()->{
                if(host.isDestroyed()||host.isFinishing()||!progress.isShowing())return;
                progress.dismiss();
                if(result==null||result.isEmpty()){
                    new AlertDialog.Builder(host).setMessage(result==null?
                        t("歌词服务不可用，请稍后重试或导入 LRC。","Lyrics unavailable. Retry or import LRC."):
                        t("没有找到候选，试试简化歌名或清空歌手。","No candidates. Try a shorter title or remove the artist."))
                        .setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(t("修改搜索","Edit search"),(d,n)->prompt(title,artist)).show();
                    return;
                }
                versions(title,result);
            });
        },"lyric-search");
        progress.setOnDismissListener(d->worker.interrupt());worker.start();
    }
    void versions(String title,List<Match> result){
        String[] choices=new String[result.size()];
        for(int i=0;i<result.size();i++)choices[i]=result.get(i).label;
        new AlertDialog.Builder(host).setTitle(t("选择版本 · ","Select version · ")+title)
            .setItems(choices,(d,n)->{
                Match candidate=result.get(n);
                if(candidate.text!=null){save(candidate);return;}
                AlertDialog loading=new AlertDialog.Builder(host).setMessage(t("读取同步歌词…","Loading lyrics…"))
                    .setNegativeButton(android.R.string.cancel,null).show();
                new Thread(()->{
                    try{candidate.resolve();}catch(Exception unavailable){}
                    host.runOnUiThread(()->{
                        if(host.isDestroyed()||host.isFinishing()||!loading.isShowing())return;
                        loading.dismiss();
                        if(candidate.text!=null)save(candidate);
                        else{
                            host.say(t("此版本未取得同步歌词，请选择其他版本","No synced lyrics. Try another version."));
                            versions(title,result);
                        }
                    });
                },"lyric-version").start();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    void save(Match match){
        if(!track.equals(prefs.getString("uri"+prefs.getInt("index",0),""))){
            host.say(t("歌曲已切换，请重新搜索","Track changed. Search again."));return;
        }
        String key="lyric:"+track;
        if(prefs.contains(key)){
            new AlertDialog.Builder(host).setMessage(t("替换已保存的歌词？","Replace saved lyrics?"))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(t("替换","Replace"),(d,n)->store(key,match)).show();
        }else store(key,match);
    }
    void store(String key,Match match){
        prefs.edit().putString(key,match.text).apply();
        host.say(t("已保存同步歌词","Synced lyrics saved"));
    }
}

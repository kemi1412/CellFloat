package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.EditText;
import java.util.*;
import org.json.*;
import static cn.cellfloat.monitor.Lang.t;

/** Named snapshots keep their own order, independent of the active queue. */
final class LocalLists {
    private final Dashboard host;
    private final SharedPreferences lists,queue;
    private String name;
    private final ArrayList<MusicLibrary.Entry> songs=new ArrayList<>();
    LocalLists(Dashboard host){
        this.host=host;
        lists=host.getSharedPreferences("local_playlists",0);
        queue=host.getSharedPreferences("music",0);
    }
    AlertDialog.Builder dialog(String title){return new AlertDialog.Builder(host).setTitle(title);}
    void show(){
        ArrayList<String> names=new ArrayList<>(lists.getAll().keySet());
        Collections.sort(names);
        names.add(0,t("＋ 新建歌单","＋ New playlist"));
        dialog(t("本地歌单","Local playlists")).setItems(names.toArray(new String[0]),(d,i)->{
            songs.clear();
            if(i==0){editName(true);return;}
            name=names.get(i);
            try{
                JSONArray a=new JSONArray(lists.getString(name,"[]"));
                for(int j=0;j<a.length();j++){
                    JSONArray item=a.getJSONArray(j);
                    songs.add(new MusicLibrary.Entry("",item.getString(1),Uri.parse(item.getString(0)),item.getBoolean(2)));
                }
                detail();
            }catch(JSONException e){host.say(t("无法读取歌单","Cannot read playlist"));}
        }).show();
    }
    void editName(boolean create){
        EditText input=new EditText(host);input.setSingleLine();
        if(!create)input.setText(name);
        dialog(create?t("新建歌单","New playlist"):t("重命名","Rename")).setView(input)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,i)->{
                String next=input.getText().toString().trim();
                if(next.isEmpty()||next.length()>60||lists.contains(next)){
                    host.say(t("请用未重复的名称，限 1 至 60 字","Enter a unique name, 1–60 characters"));editName(create);return;
                }
                SharedPreferences.Editor e=lists.edit();
                if(!create)e.remove(name);
                e.putString(next,create?"[]":lists.getString(name,"[]")).apply();
                name=next;
                if(create&&queue.getInt("count",0)>0)add();else detail();
            }).show();
    }
    void save(){
        JSONArray a=new JSONArray();
        for(MusicLibrary.Entry e:songs)a.put(new JSONArray().put(e.uri).put(e.name).put(e.locked));
        lists.edit().putString(name,a.toString()).apply();
        detail();
    }
    void detail(){
        String[] rows=new String[songs.size()+1];
        rows[0]=t("＋ 从播放队列添加","＋ Add from queue");
        for(int i=0;i<songs.size();i++)rows[i+1]=(i+1)+"   "+songs.get(i).name;
        dialog(name+" · "+songs.size()).setItems(rows,(d,i)->{
            if(i==0){add();return;}
            int pos=i-1;
            dialog(rows[i]).setItems(new String[]{t("置顶","Move to top"),t("上移","Up"),t("下移","Down"),t("移出歌单","Remove")},(a,k)->{
                MusicLibrary.Entry song=songs.remove(pos);
                if(k!=3)songs.add(k==0?0:k==1?Math.max(0,pos-1):Math.min(songs.size(),pos+1),song);
                save();
            }).setOnCancelListener(a->detail()).show();
        }).setNegativeButton(t("返回","Back"),(d,i)->show())
          .setPositiveButton(t("播放","Play"),(d,i)->{
              if(songs.isEmpty()){add();return;}
              MusicLibrary.replace(host,songs);
          }).setNeutralButton(t("更多","More"),(d,i)->dialog(name)
              .setItems(new String[]{t("重命名","Rename"),t("删除歌单","Delete playlist")},(a,k)->{
                  if(k==0)editName(false);
                  else dialog(t("删除歌单？保留原文件","Delete playlist? Files are kept")).setNegativeButton(android.R.string.cancel,null)
                      .setPositiveButton(android.R.string.ok,(b,j)->{lists.edit().remove(name).apply();show();}).show();
              }).show()).show();
    }
    void add(){
        HashSet<String> seen=new HashSet<>();
        for(MusicLibrary.Entry e:songs)seen.add(e.uri);
        ArrayList<MusicLibrary.Entry> pool=new ArrayList<>();
        for(int i=0;i<queue.getInt("count",0);i++){
            String uri=queue.getString("uri"+i,"");
            if(!uri.isEmpty()&&seen.add(uri)&&MusicLibrary.state(queue,i)==0)
                pool.add(new MusicLibrary.Entry("",queue.getString("name"+i,""),Uri.parse(uri),false));
        }
        if(pool.isEmpty()){host.say(t("队列无可添加歌曲，请先从音乐库选歌","No new songs. Import music first."));detail();return;}
        String[] labels=new String[pool.size()];
        for(int i=0;i<labels.length;i++)labels[i]=pool.get(i).name;
        boolean[] checked=new boolean[labels.length];
        dialog(name).setMultiChoiceItems(labels,checked,(d,i,on)->checked[i]=on)
            .setNegativeButton(android.R.string.cancel,(d,i)->detail())
            .setNeutralButton(t("全部添加","Add all"),(d,i)->{songs.addAll(pool);save();})
            .setPositiveButton(t("添加所选","Add selected"),(d,i)->{
                for(int j=0;j<checked.length;j++)if(checked[j])songs.add(pool.get(j));
                save();
            }).show();
    }
}

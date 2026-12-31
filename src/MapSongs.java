package cn.cellfloat.monitor;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

/** Returns directly to navigation after an explicit document selection. */
public final class MapSongs extends Activity {
    protected void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null)return;
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*")
            .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),1);}
        catch(RuntimeException ex){fail();}
    }
    void fail(){Toast.makeText(this,t("无法添加，请选择可播放的本地歌曲","Select playable local music"),1).show();finish();}
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null){finish();return;}
        new Thread(()->{
            ArrayList<MusicLibrary.Entry> tracks=new ArrayList<>();
            ClipData clip=data.getClipData();
            int n=clip==null?1:clip.getItemCount();
            if(n>100){runOnUiThread(this::fail);return;}
            for(int i=0;i<n;i++){
                Uri uri=clip==null?data.getData():clip.getItemAt(i).getUri();
                if(uri==null||!"content".equals(uri.getScheme()))continue;
                ContentResolver resolver=getContentResolver();
                try{resolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException ignored){}
                tracks.add(new MusicLibrary.Entry(uri.getPath()==null?"":uri.getPath(),MusicPanel.name(resolver,uri),uri,false));
            }
            runOnUiThread(()->append(tracks));
        },"map-song-import").start();
    }
    void append(List<MusicLibrary.Entry> tracks){
        if(isDestroyed()||isFinishing())return;
        SharedPreferences p=getSharedPreferences("music",0);
        int count=p.getInt("count",0),first=-1;
        HashMap<String,Integer> seen=new HashMap<>();
        for(int i=0;i<count;i++)seen.put(p.getString("uri"+i,""),i);
        SharedPreferences.Editor e=p.edit();
        for(MusicLibrary.Entry track:tracks){
            if(track.locked)continue;
            Integer index=seen.get(track.uri);
            if(index==null){
                if(count>=5000)continue;
                index=count++;seen.put(track.uri,index);
                e.putString("name"+index,track.name).putString("uri"+index,track.uri).putInt("state"+index,0);
            }else if(MusicLibrary.state(p,index)!=0)continue;
            if(first<0)first=index;
        }
        if(first<0){fail();return;}
        e.putInt("count",count).putInt("index",first).putInt("revision",p.getInt("revision",0)+1).apply();
        try{startForegroundService(new Intent(this,MusicService.class).setAction(MusicService.PLAY));}
        catch(RuntimeException ex){Toast.makeText(this,t("已添加，请点播放","Added. Tap play."),0).show();}
        finish();
    }
}

package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

final class MusicLibrary {
    static final int PERMISSION=6823,TREE=6824;
    private static final int LIMIT=5000;
    private final Dashboard host;
    private final ContentResolver resolver;
    private final CancellationSignal signal=new CancellationSignal();
    private final LinkedHashMap<String,Entry> found=new LinkedHashMap<>();
    private int skipped;

    static final class Entry {
        final String name,uri;
        String lyricUri;
        final int source;
        final boolean locked;
        Entry(String path,String name,Uri uri,boolean drm){
            this(path,name,uri,drm,null);
        }
        Entry(String path,String name,Uri uri,boolean drm,String owner){
            this.name=name;this.uri=uri.toString();source=MusicCatalog.source(path,owner);
            locked=MusicCatalog.protectedFile(name,drm,source);
        }
    }
    final boolean filter;
    MusicLibrary(Dashboard a){filter=a.getSharedPreferences("music",0).getBoolean("musicFilter",true);host=a;resolver=a.getContentResolver();}
    static void choose(Dashboard a){
        String[] options={t("扫描本机音乐 · 按来源导入","Scan device music"),t("选择音乐文件夹","Choose music folder"),
            t("手动选择歌曲","Pick audio files"),t("本地歌单","Local playlists")};
        new AlertDialog.Builder(a).setTitle(t("音乐库","Music library")).setItems(options,(d,i)->{
            try{
                if(i==0){
                    String permission=Build.VERSION.SDK_INT>=33?android.Manifest.permission.READ_MEDIA_AUDIO:android.Manifest.permission.READ_EXTERNAL_STORAGE;
                    if(a.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED)new MusicLibrary(a).scan(null);
                    else a.requestPermissions(new String[]{permission},PERMISSION);
                }else if(i==1){
                    a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),TREE);
                }else if(i==2)MusicPanel.pick(a,false);else new LocalLists(a).show();
            }catch(RuntimeException e){a.say(t("系统未提供此入口","Not available on this device"));}
        }).show();
    }
    static void platforms(Dashboard a){
        ArrayList<String> names=new ArrayList<>();
        ArrayList<Intent> apps=new ArrayList<>();
        for(int i=0;i<MusicCatalog.names.length;i++){
            Intent intent=a.getPackageManager().getLaunchIntentForPackage(MusicCatalog.packages[i]);
            if(intent!=null){names.add(MusicCatalog.names[i]);apps.add(intent);}
        }
        if(apps.isEmpty()){a.say(t("未找到支持的音乐客户端","No supported music apps installed"));return;}
        new AlertDialog.Builder(a).setTitle(t("打开原应用选歌","Choose music in the official app"))
            .setItems(names.toArray(new String[0]),(d,i)->{
                try{a.startActivity(apps.get(i));}
                catch(RuntimeException e){a.say(t("无法打开音乐应用","Unable to open app"));}
            }).show();
    }
    void scan(Uri tree){
        AlertDialog progress=new AlertDialog.Builder(host).setMessage(t("正在查找音乐…","Scanning for music…"))
            .setNegativeButton(android.R.string.cancel,(d,n)->signal.cancel()).setOnCancelListener(d->signal.cancel()).show();
        new Thread(()->{
            boolean error=false;
            try{
                if(tree==null)media();else folder(tree);
            }catch(Exception e){error=true;}
            boolean failed=error;
            host.runOnUiThread(()->{
                if(host.isFinishing()||host.isDestroyed()||signal.isCanceled())return;
                progress.dismiss();
                if(failed||found.isEmpty()){
                    host.say(t("没有找到可访问的音乐，请试试选择音乐文件夹","No accessible music. Try choosing a folder."));return;
                }
                sources();
            });
        },"music-library").start();
    }
    private void media(){
        Uri collection=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        boolean modern=Build.VERSION.SDK_INT>=29;
        String[] cols={"_id","_display_name","mime_type",modern?"relative_path":"_data","is_music","duration","is_ringtone","is_alarm","is_notification","is_podcast","is_drm","owner_package_name"};
        int size=Build.VERSION.SDK_INT>=30?12:11;
        try{readMedia(collection,Arrays.copyOf(cols,size),modern);}
        catch(IllegalArgumentException unsupported){readMedia(collection,Arrays.copyOf(cols,5),modern);}
    }
    private void readMedia(Uri collection,String[] cols,boolean modern){
        try(Cursor c=resolver.query(collection,cols,null,null,"_display_name ASC",signal)){
            if(c==null)return;
            while(found.size()<LIMIT&&c.moveToNext()){
                signal.throwIfCanceled();
                String name=c.getString(1),path=c.getString(3);
                if(name==null)continue;
                if(path==null)path="";
                if(!modern)path=path.substring(0,Math.max(0,path.lastIndexOf('/')));
                Entry entry=new Entry(path,name,ContentUris.withAppendedId(collection,c.getLong(0)),cols.length>10&&c.getInt(10)!=0,cols.length>11?c.getString(11):null);
                String lower=("/"+path+"/").toLowerCase(Locale.ROOT);
                if(lower.contains("/android/data/")||lower.contains("/android/obb/"))continue;
                if(filter&&!entry.locked&&MusicRules.exclude(path,name,cols.length>5?c.getLong(5):0,
                    cols.length>9&&(c.getInt(6)|c.getInt(7)|c.getInt(8)|c.getInt(9))!=0))continue;
                if(entry.source>=0||c.getInt(4)!=0||lower.contains("/music/")||lower.contains("/download/"))
                    found.put(entry.uri,entry);
            }
        }
    }
    private void folder(Uri tree){
        try{resolver.takePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(SecurityException ignored){}
        ArrayDeque<String[]> dirs=new ArrayDeque<>();
        HashSet<String> seen=new HashSet<>();
        String root=DocumentsContract.getTreeDocumentId(tree);
        dirs.add(new String[]{root,root.replace(':','/')});
        while(!dirs.isEmpty()&&found.size()<LIMIT){
            signal.throwIfCanceled();
            String[] dir=dirs.removeFirst();
            if(!seen.add(dir[0]))continue;
            Map<String,String> sidecars=new HashMap<>();
            ArrayList<Entry> tracks=new ArrayList<>();
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,dir[0]);
            try(Cursor c=resolver.query(children,new String[]{"document_id","_display_name","mime_type"},null,null,null,signal)){
                if(c==null){skipped++;continue;}
                while(found.size()<LIMIT&&c.moveToNext()){
                    signal.throwIfCanceled();
                    String id=c.getString(0),name=c.getString(1),mime=c.getString(2);
                    if(id==null||name==null)continue;
                    if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){
                        dirs.add(new String[]{id,dir[1]+"/"+name});continue;
                    }
                    if(name.toLowerCase(Locale.ROOT).endsWith(".lrc")){
                        if(sidecars.size()<LIMIT)sidecars.put(LyricFiles.stem(name),DocumentsContract.buildDocumentUriUsingTree(tree,id).toString());
                        continue;
                    }
                    Entry entry=new Entry(dir[1],name,DocumentsContract.buildDocumentUriUsingTree(tree,id),false);
                    if(entry.locked||MusicCatalog.audio(name,mime)&&(!filter||!MusicRules.exclude(dir[1],name,0,false))){
                        found.put(entry.uri,entry);tracks.add(entry);
                    }
                }
            }catch(SecurityException unavailable){skipped++;}
            for(Entry e:tracks)e.lyricUri=sidecars.get(LyricFiles.stem(e.name));
        }
    }
    private void sources(){
        ArrayList<Entry> all=new ArrayList<>(found.values());
        TreeMap<Integer,ArrayList<Entry>> groups=new TreeMap<>();
        for(Entry e:all)groups.computeIfAbsent(e.source,k->new ArrayList<>()).add(e);
        ArrayList<String> labels=new ArrayList<>();
        ArrayList<ArrayList<Entry>> sets=new ArrayList<>();
        labels.add(t("全部音乐","All music")+"  ·  "+all.size());sets.add(all);
        if(groups.size()>1||groups.firstKey()>=0)for(int i:groups.keySet()){
            String label=i<0?t("其他本地音乐","Other local music"):MusicCatalog.names[i];
            labels.add(label+"  ·  "+groups.get(i).size());sets.add(groups.get(i));
        }
        new AlertDialog.Builder(host).setTitle(t("选择导入来源","Import source"))
            .setItems(labels.toArray(new String[0]),(d,i)->confirm(sets.get(i))).show();
    }
    private void confirm(ArrayList<Entry> items){
        int locked=0;
        for(Entry item:items)if(item.locked)locked++;
        String note=items.size()+t(" 首，受保护或专用格式 "," tracks, protected or proprietary: ")+locked+
            t(" 首。灰色曲目会跳过。追加保留现有歌单，替换后播放首个可用曲目。原文件不变。"," . Disabled tracks are skipped. Replace queue and play the first available track? Files are unchanged.");
        if(found.size()==LIMIT)note+=t("\n本次扫描已达 5000 首上限。","\nScan limited to 5,000 items.");
        if(skipped>0)note+=t("\n有目录无法读取。","\nSome folders were unavailable.");
        new AlertDialog.Builder(host).setTitle(t("导入本地歌单","Import local playlist")).setMessage(note)
            .setNeutralButton(t("追加到歌单","Append"),(d,i)->append(items))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("替换并播放","Replace and play"),(d,i)->replace(host,items)).show();
    }
    private void append(List<Entry> items){
        SharedPreferences p=host.getSharedPreferences("music",0);
        int before=p.getInt("count",0),count=before;
        HashSet<String> seen=new HashSet<>();
        for(int i=0;i<before;i++)seen.add(p.getString("uri"+i,""));
        SharedPreferences.Editor edit=p.edit();
        for(Entry e:items){
            if(e.lyricUri!=null)edit.putString("sidecar:"+e.uri,e.lyricUri);
            if(!seen.add(e.uri))continue;
            edit.putString("uri"+count,e.uri).putString("name"+count,e.name).putInt("state"+count,e.locked?1:0);
            count++;
        }
        edit.putInt("count",count).putInt("revision",p.getInt("revision",0)+1).apply();
        host.say(t("已追加 ","Added ")+(count-before)+t(" 首"," tracks"));
    }
    static int state(SharedPreferences p,int i){
        int stored=p.getInt("state"+i,-1);
        if(stored>=0)return stored;
        return MusicCatalog.protectedFile(p.getString("name"+i,""),false,-1)?1:0;
    }
    static void replace(Dashboard host,List<Entry> items){
        if(host.isDestroyed()||host.isFinishing()||items.isEmpty())return;
        SharedPreferences p=host.getSharedPreferences("music",0);
        SharedPreferences.Editor edit=p.edit();
        int first=-1;
        for(int i=0;i<items.size();i++){
            Entry e=items.get(i);
            if(e.lyricUri!=null)edit.putString("sidecar:"+e.uri,e.lyricUri);
            if(!e.locked&&first<0)first=i;
            edit.putString("uri"+i,e.uri).putString("name"+i,e.name).putInt("state"+i,e.locked?1:0);
        }
        for(int i=items.size();i<p.getInt("count",0);i++)edit.remove("uri"+i).remove("name"+i).remove("state"+i);
        if(MusicService.current!=null)MusicService.current.release();
        edit.putInt("index",Math.max(0,first)).putInt("count",items.size()).putInt("revision",p.getInt("revision",0)+1).apply();
        if(first<0){
            host.stopService(new Intent(host,MusicService.class));host.say(t("全部为受保护或专用格式，可在歌单查看","No playable files. See playlist."));return;
        }
        try{host.startForegroundService(new Intent(host,MusicService.class).setAction(MusicService.PLAY));}
        catch(RuntimeException e){host.say(t("请点播放","Tap play"));}
    }
}

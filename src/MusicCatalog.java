package cn.cellfloat.monitor;

import java.util.Locale;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;

/** Paths are hints for grouping shared files. They never grant access. */
final class MusicCatalog {
    static final String[] names={"网易云音乐","汽水音乐","酷狗音乐","酷我音乐","QQ音乐","咪咕音乐","Apple Music","Spotify","YouTube Music","Amazon Music","Deezer","TIDAL"};
    static final String[] packages={"com.netease.cloudmusic","com.luna.music","com.kugou.android","cn.kuwo.player","com.tencent.qqmusic","cmccwm.mobilemusic","com.apple.android.music","com.spotify.music","com.google.android.apps.youtube.music","com.amazon.mp3","deezer.android.app","com.aspiro.tidal"};
    static final String[][] hints={
        {"netease/cloudmusic/music","netease/cloudmusic","cloudmusic","网易云音乐"},
        {"汽水音乐","luna/music","lunamusic","qishui","qishuimusic"},
        {"kugou/download","kugou/music","kugou","酷狗音乐"},
        {"kuwo/song","kwmusic/song","kuwo","kwmusic","酷我音乐"},
        {"qqmusic/song","qqmusic","qq音乐"},
        {"migu/music","migumusic","咪咕音乐"},
        {"apple music","applemusic"},{"spotify"},{"youtube music","youtubemusic"},{"amazon music"},{"deezer"},{"tidal"}
    };
    static int source(String path){return source(path,null);}
    static int source(String path,String owner){
        if(owner!=null)for(int i=0;i<packages.length;i++)if(packages[i].equals(owner))return i;
        String p="/"+path.toLowerCase(Locale.ROOT).replace('\\','/')+"/";
        for(int i=0;i<hints.length;i++){
            if(p.contains("/"+packages[i]+"/"))return i;
            for(String name:hints[i])if(p.contains("/"+name+"/"))return i;
        }
        return -1;
    }
    private static final Pattern LOCKED=Pattern.compile("ncm|ncmflac|qmc[a-z0-9]*|mflac[a-z0-9]*|mgg[a-z0-9]*|mmp4|bkc(mp3|flac|m4a)|kgm(a|v3)?|vpr|kge|kwm|kflac|kwma|m4p|dcf|ofl|tm[0-9]+|tkm");
    private static final Pattern AUDIO=Pattern.compile("mp3|flac|wav|m4a|ogg|oga|opus|aac|amr|wma|alac|aiff|ape|ac3|mka|mid|midi");
    static String ext(String name){return name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);}
    static boolean protectedFile(String name,boolean drm,int source){
        String ext=ext(name);
        return drm||LOCKED.matcher(ext).matches()||(source==1&&"mdl".equals(ext));
    }
    static boolean audio(String name,String mime){return AUDIO.matcher(ext(name)).matches()||mime!=null&&mime.startsWith("audio/");}
    static int next(int start,int step,int count,IntPredicate playable){
        for(int i=0;i<count;i++){
            int n=Math.floorMod(start+i*step,count);
            if(playable.test(n))return n;
        }
        return -1;
    }
}

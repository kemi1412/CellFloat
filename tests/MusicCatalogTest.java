package cn.cellfloat.monitor;

public final class MusicCatalogTest {
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        String[] folders={"netease/cloudmusic/Music/","Music/汽水音乐/","KuGou/Download","Kuwo/Song",
            "QQMusic/Song/","Music/MiguMusic","Music/Apple Music","Music/Spotify","Music/YouTube Music",
            "Music/Amazon Music","Music/Deezer","Music/TIDAL"};
        check(folders.length==MusicCatalog.names.length&&folders.length==MusicCatalog.packages.length);
        for(int i=0;i<folders.length;i++){
            check(MusicCatalog.source("/storage/emulated/0/"+folders[i])==i);
            check(MusicCatalog.source("Download",MusicCatalog.packages[i])==i);
        }
        check(MusicCatalog.source("Music/MyQQMusic/")==-1);
        for(String ext:new String[]{"NCM","qmc0","qmcflac","mgg","MFLAC","kgm","kgma","kgmv3","vpr","kwm","m4p","dcf"})
            check(MusicCatalog.protectedFile("test."+ext,false,-1));
        check(MusicCatalog.protectedFile("a.mdl",false,1)&&!MusicCatalog.protectedFile("a.mdl",false,-1));
        check(MusicCatalog.protectedFile("test.mp3",true,-1));
        for(String ext:new String[]{"MP3","flac","wav","m4a","ogg","opus","aac"}){
            check(!MusicCatalog.protectedFile("ncm."+ext,false,0));
            check(MusicCatalog.audio("a."+ext,null));
        }
        check(!MusicCatalog.audio("a.jpg","image/jpeg"));
        check(MusicCatalog.next(0,1,0,i->true)==-1);
        check(MusicCatalog.next(0,1,5000,i->false)==-1);
        check(MusicCatalog.next(0,1,5000,i->i==4999)==4999);
        int checks=0;
        for(int len=1;len<=9;len++)for(int options=0;options<1<<len;options++){
            final int mask=options;
            for(int origin=0;origin<len;origin++)for(int dir:new int[]{1,-1}){
                int result=MusicCatalog.next(origin+dir,dir,len,i->(mask&(1<<i))!=0);
                int expected=-1;
                for(int j=1;j<=len;j++){
                    int i=(origin+j*dir+len)%len;
                    if((mask&(1<<i))!=0){expected=i;break;}
                }
                check(result==expected);checks++;
            }
        }
        System.out.println("12 sources, protected formats, 5000 tracks and "+checks+" queue transitions passed");
    }
}

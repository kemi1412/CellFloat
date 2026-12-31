package cn.cellfloat.monitor;
import java.io.*;
public class LyricFilesTest {
    public static void main(String[] args)throws Exception{
        String s="[00:01.20]测试一\n[00:02.40]测试二";
        for(String codec:new String[]{"UTF-8","UTF-16","GB18030"}){
            String decoded=LyricFiles.read(new ByteArrayInputStream(s.getBytes(codec)));
            if(!s.equals(decoded))throw new AssertionError(codec);
        }
        if(!LyricFiles.stem("Song.01.flac").equals(LyricFiles.stem("SONG.01.LRC")))throw new AssertionError();
        if(LyricFiles.read(new ByteArrayInputStream(new byte[262145]))!=null||LyricFiles.synced("no timestamps"))throw new AssertionError();
        System.out.println("Local timed text matching, encodings and size limits passed");
    }
}

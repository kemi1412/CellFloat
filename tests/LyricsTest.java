package cn.cellfloat.monitor;
public class LyricsTest {
    public static void main(String[] args){
        Lyrics l=new Lyrics("[offset:+100]\r\n[ar:歌手]\n[00:01.2][01:12.345]风\n[00:03.45]月\n[00:07]");
        if(!l.at(1099).isEmpty()||!l.at(1100).equals("风")||!l.at(3350).equals("月")
           ||!l.at(6900).isEmpty()||!l.at(72245).equals("风")||!l.at(1200).equals("风")
           ||!new Lyrics("[00:60.00]bad").empty())throw new AssertionError();
        l.window(1100,new String[0]);
        String[] pair=new String[2];l.window(3350,pair);
        if(!"风".equals(pair[0])||!"月".equals(pair[1]))throw new AssertionError("even lyric window");
        if(new MusicSpace().find(800,600,0))throw new AssertionError("zero density");
        System.out.println("LRC timestamps, offsets, repeats, seeking, even window and zero density passed");
    }
}

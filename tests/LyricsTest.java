package cn.cellfloat.monitor;
public class LyricsTest {
    public static void main(String[] args){
        Lyrics l=new Lyrics("[offset:+100]\r\n[ar:歌手]\n[00:01.2][01:12.345]风\n[00:03.45]月\n[00:07]");
        if(!l.at(1099).isEmpty()||!l.at(1100).equals("风")||!l.at(3350).equals("月")
           ||!l.at(6900).isEmpty()||!l.at(72245).equals("风")||!l.at(1200).equals("风")
           ||!new Lyrics("[00:60.00]bad").empty())throw new AssertionError();
        System.out.println("LRC timestamps, offsets, repeats and seeking passed");
    }
}

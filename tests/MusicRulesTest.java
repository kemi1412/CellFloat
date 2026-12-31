package cn.cellfloat.monitor;
public class MusicRulesTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(MusicRules.exclude("DCIM/Recordings","track.wav",90000,false));
        check(MusicRules.exclude("Download","录音_042.m4a",0,false));
        check(MusicRules.exclude("Music","test.ogg",24999,false));
        check(MusicRules.exclude("Music","test.ogg",80000,true));
        check(!MusicRules.exclude("Music","test.ogg",0,false));
        String[] q={"A B","Somebody"};
        check(MusicRules.matches(q,123000,"AB","somebody",120));
        check(!MusicRules.matches(q,123001,"AB","somebody",120));
        check(!MusicRules.matches(q,120000,"AB","Other",120));
        check(!MusicRules.matches(q,120000,"AB Live","Somebody",120));
    }
}

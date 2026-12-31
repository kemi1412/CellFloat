package cn.cellfloat.monitor;

final class MusicTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static void query(String file,String artist,String title,String expected){
        String[] result=TrackQuery.suggest(file,artist);
        if(!title.equals(result[0])||!expected.equals(result[1]))
            throw new AssertionError(file+" -> "+result[0]+" / "+result[1]);
    }
    static void checkBands(){
        float[] samples=new float[AudioBands.N],levels=new float[AudioBands.BANDS];
        for(int rate:new int[]{22050,44100,48000,96000}){
            AudioBands fft=new AudioBands(rate);
            int previous=-1;
            for(int frequency:new int[]{110,440,1760,6000}){
                float peak=0;
                for(float volume:new float[]{0,.02f,.18f,.75f}){
                    for(int i=0;i<samples.length;i++)
                        samples[i]=volume*(float)Math.sin(2*Math.PI*frequency*i/rate);
                    fft.analyze(samples,levels);
                    int best=0;
                    for(int i=0;i<levels.length;i++){
                        check(levels[i]>=0&&levels[i]<=1);
                        if(levels[i]>levels[best])best=i;
                    }
                    if(volume==0)check(levels[best]==0);
                    else check(levels[best]>peak);
                    peak=levels[best];
                    if(volume==.75f){check(best>previous);previous=best;}
                }
            }
        }
        System.out.println("Spectrum silence, pitch and intensity passed at four sample rates");
    }
    public static void main(String[] args){
        checkBands();
        query("01. 白慕寒 - 海屿你 (破碎版2.0)_12456987.mp3","","海屿你 (破碎版2.0)","白慕寒");
        query("129876543_海屿你【无损】.flac","白慕寒","海屿你","白慕寒");
        query("[13245678] 走过 [320kbps].mp3","<unknown>","走过","");
        query("晴天(129844433)","未知歌手","晴天","");
        query("20240711223100雨后","歌手","雨后","歌手");
        query("Track - Artist_123456.mp3","Artist","Track","Artist");
        query("02 - 测试 (1).aac","","测试","");
        query("123456789.mp3","","123456789","");
        query("七里香123456789","","七里香","");
        query("2002年的第一场雪","刀郎","2002年的第一场雪","刀郎");
        query("24K Magic","Bruno Mars","24K Magic","Bruno Mars");
        query("光年之外 (Live 2024)","G.E.M.","光年之外 (Live 2024)","G.E.M.");
        Lyrics l=new Lyrics("[00:01]a\n[00:02]b\n[00:03]c\n[00:04]d");
        check(l.seekLine(0,1,6000)==1000&&l.seekLine(500,-1,6000)==0);
        check(l.seekLine(2450,2,6000)==4000&&l.seekLine(2450,-1,6000)==1000);
        check(l.seekLine(2450,0,6000)==2450&&l.seekLine(2450,-9,6000)==0);
        check(l.seekLine(2450,20,3500)==3499);
        String[] rows=new String[5];
        l.window(l.key(0),rows);check(rows[2].isEmpty()&&rows[3].equals("a"));
        l.window(l.key(2000),rows);check(String.join("",rows).equals("abcd")&&rows[2].equals("b"));
        l.window(l.key(4500),rows);check(rows[2].equals("d")&&rows[3].isEmpty());
        l.window(l.key(1000),rows);check(rows[1].isEmpty()&&rows[2].equals("a"));
        MusicSpace m=new MusicSpace();
        m.add(17,17,339,238);m.add(606,17,1190,82);m.add(839,95,1190,438);m.add(17,452,1190,572);
        check(m.find(1208,590,1.47f)&&m.width>=350);
        m.count=0;
        m.add(17,17,339,238);m.add(839,17,1190,82);m.add(839,95,1190,438);m.add(17,452,1190,572);
        check(m.find(1208,590,1.47f)&&m.height>=415&&m.width>=470&&m.y-m.height/2<25);
        System.out.println("Screenshot music bounds: "+m.width+" x "+m.height+" at y="+(m.y-m.height/2));
        m.add(0,0,1208,590);check(!m.find(1208,590,1.47f));
        // 589 x 1280, 71 px top inset, first cards at screen y=471.
        for(float density:new float[]{1.45f,1.47f,1.5f,1.6f,1.75f}){
            m.count=0;
            for(int i=0;i<4;i++)m.add(17+i*142,400,146+i*142,489);
            m.add(17,500,572,714);
            m.add(17,726,189,953);m.add(200,726,387,953);m.add(398,726,572,953);
            m.add(17,966,288,1192);m.add(300,966,572,1192);
            check(m.find(589,1209,density));
            float top=m.y-m.height/2,free=m.height-MusicSpace.portraitHeader(m.height,density)-46*density;
            float wave=MusicSpace.portraitWave(m.height,density);
            check(top>=14*density-.01f&&top<34&&top+m.height<=400-4*density+.01f);
            check(m.height>=350&&m.width>=540);
            for(float remaining:new float[]{free,free-wave}){
                float band=MusicSpace.portraitLyrics(remaining,density);
                float gap=MusicSpace.portraitGap(remaining,density);
                check(band>=72*density&&band<=96*density&&gap>=15*density);
                check(gap+band<=remaining+.01f);
            }
        }
        System.out.println("Portrait title spacing and three-line band passed");
        java.util.Random random=new java.util.Random(76);
        for(int i=0;i<5000;i++){
            m.count=0;
            for(int j=0;j<i%17;j++){
                float x=random.nextFloat()*800,y=random.nextFloat()*400;
                m.add(x,y,x+100,y+80);
            }
            int w=i%2==0?800:400,h=i%2==0?400:800;
            if(!m.find(w,h,1))continue;
            float left=m.x-m.width/2,right=left+m.width,top=m.y-m.height/2,bottom=top+m.height;
            check(left>=0&&right<=w&&top>=0&&bottom<=h);
            for(int j=0;j<m.count;j+=4)check(left>=m.obstacles[j+2]||right<=m.obstacles[j]||
                top>=m.obstacles[j+3]||bottom<=m.obstacles[j+1]);
        }
        System.out.println("Music search, lyric windows and 5000 randomized center layouts passed");
    }
}

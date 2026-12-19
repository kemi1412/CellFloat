package cn.cellfloat.monitor;

import static cn.cellfloat.monitor.ReadingGuide.Cause.*;

public final class ReadingGuideTest {
    static void require(boolean ok){if(!ok)throw new AssertionError("missing reading explanation");}
    static ReadingGuide guide(int selected,int available,boolean live,boolean capacity){
        return new ReadingGuide(selected,available,true,true,true,true,live,live,capacity);
    }
    public static void main(String[] args){
        final int gps=7<<8;
        require(guide(gps,0,false,false).fields(FIX)==gps);
        require(guide(gps,0,false,false).fields(CONNECT)==0);
        require(guide(2047,gps,false,false).fields(CONNECT)==255);
        require(guide(2047,2047,true,true).missing()==0);
        require(guide(2047,0,true,false).fields(PARTIAL)==127);
        require(guide(2047,0,true,false).fields(FIX)==(gps|128));
        require(guide(gps,3<<9,false,false).fields(SPEED)==256);
        require(guide(0,0,true,true).missing()==0);
        require(guide(192,gps,true,true).fields(CONSUMPTION)==192);
        require(guide(192,gps,true,false).fields(PARTIAL)==64);
        require(new ReadingGuide(2047,0,false,false,false,false,false,false,false).fields(PERMISSION)==gps);
        require(new ReadingGuide(gps,0,true,false,false,false,false,false,false).fields(DISABLED)==gps);
        require(new ReadingGuide(gps,0,true,true,false,false,false,false,false).fields(SYSTEM)==gps);
        require(new ReadingGuide(gps,0,true,true,true,false,false,false,false).fields(SUBSCRIPTION)==gps);
        require(new ReadingGuide(255,0,false,false,false,false,true,false,false).fields(MONITOR)==255);
        int cases=0;
        for(int selected=0;selected<2048;selected++){
            for(int available:new int[]{0,1,63,255,gps,3<<9,2047,0x701,0x31f}){
                for(int mode=0;mode<5;mode++){
                    ReadingGuide guide=new ReadingGuide(selected,available,mode>=1,mode>=2,mode>=3,mode>=4,
                        mode>=1,mode>=2,mode>=3);
                    int assigned=0;
                    for(ReadingGuide.Cause c:ReadingGuide.Cause.values()){
                        int mask=guide.fields(c);
                        require((mask&assigned)==0);assigned|=mask;
                    }
                    require(assigned==(selected&~available));
                    require(assigned==guide.missing());
                    cases++;
                }
            }
        }
        System.out.println("15 reading guide scenarios and "+cases+" missing-field combinations passed");
    }
}

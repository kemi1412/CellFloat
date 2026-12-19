package cn.cellfloat.monitor;
import static cn.cellfloat.monitor.DashLayout.*;
import java.util.Arrays;
import java.util.HashMap;

public final class DashPreviewTest {
    static int checks;
    static void check(boolean v){if(!v)throw new AssertionError("preview "+checks);checks++;}
    public static void main(String[] args){
        String[] sample=new String[11],live=new String[11];
        Arrays.fill(sample,"100");live[8]="0.0";
        int[] expected={256,2047,1792,63,0};
        for(int scenario=LIVE;scenario<=OFFLINE;scenario++){
            String[] result=readings(true,scenario,live,sample);
            check(DisplayPolicy.available(result)==expected[scenario]);
            check(readings(false,scenario,live,sample)==live);
            check(live[8].equals("0.0")&&live[0]==null);
        }
        check(DisplayPolicy.available(readings(true,99,live,sample))==0);
        int clock=1<<DATE;
        check(safePreset(-1)==DEFAULT_SET&&safePreset(99)==DEFAULT_SET);
        check(Protocol.labels.length==DATE&&Protocol.units.length==DATE);
        int all=0;for(int id:presets[DEFAULT_SET])all|=1<<id;
        check(all==0x7fff);
        for(int bits=0;bits<=DATA_FIELDS;bits++){
            String[] frame=new String[DATE];
            for(int id=0;id<DATE;id++)frame[id]=(bits&(1<<id))==0?(id%2==0?null:"—"):(id%2==0?"0":"-2.1");
            check(visible(all,frame,clock,false,false,false)==(bits|clock));
            check(visible(all,frame,clock,true,false,false)==(DATA_FIELDS|clock));
            check(visible(all,frame,clock,true,true,false)==(bits|clock));
            check(visible(all,frame,0x7800,false,false,false)==(bits|0x7800));
            for(int[] set:presets){
                int chosen=0;for(int id:set)chosen|=1<<id;
                int m=visible(chosen,frame,clock,false,false,false);
                check((m&DATA_FIELDS)==DisplayPolicy.visible(chosen,DisplayPolicy.available(frame),false,false));
                check((visible(chosen,frame,clock,true,false,false)&DATA_FIELDS)==(chosen&DATA_FIELDS));
            }
        }
        Protocol.Data board=Protocol.EXAMPLE.withRide(39,12,.46,58,1800);
        String[] full=DisplayPolicy.readings(board,new String[]{"39","12","30"},true);
        check(visible(all,full,clock,false,false,false)==(DATA_FIELDS|clock));
        check(visible(all,DisplayPolicy.readings(board,null,false),clock,false,false,false)==(63|clock));
        check(visible(all,DisplayPolicy.readings(null,new String[]{"0","0","0"},true),clock,false,false,false)==(1792|clock));
        check(displayMask(0,0,false)==0);
        check(displayMask(1<<PET,0,false)==0);
        check(displayMask(1,0,false)==clock);
        check(displayMask(1,0,true)==0);
        check(displayMask(1<<TEMP,1<<TEMP,false)==1<<TEMP);
        check(displayMask(1,1,false)==1);
        check(displayMask(1<<8,1<<8,true)==1<<8);
        check(positionKey("wide.1.8.",8,3,123).equals("wide.1.8.v6.3.123."));
        check(positionKey("wide.1.15.",PET,3,123).equals("wide.1.15.v6.3."));
        for(int i=0;i<presets.length;i++){
            int chosen=0;for(int id:presets[i])chosen|=1<<id;
            for(int bits=0;bits<2048;bits++){
                int mask=displayMask(chosen,bits|clock,false);
                check(mask!=0);
                check((mask&DATA_FIELDS)==(chosen&bits));
                check((mask&clock)==0||(chosen&clock)!=0||(chosen&bits)==0);
                check(displayMask(chosen&~clock,bits|clock,true)==(chosen&bits));
            }
            for(int theme=0;theme<8;theme++)for(String direction:new String[]{"wide.","tall."}){
                String prefix=direction+i+".8.";
                int complete=displayMask(chosen,2047|clock,false);
                int temporary=displayMask(chosen,clock|1792,false);
                HashMap<String,Float> saved=new HashMap<>();
                String key=positionKey(prefix,8,theme,complete);
                saved.put(key,.34f);
                if(temporary!=complete)saved.put(positionKey(prefix,8,theme,temporary),.71f);
                check(saved.get(positionKey(prefix,8,theme,complete))==.34f);
                check(!key.equals(positionKey(prefix,8,(theme+1)%8,complete)));
                check(!key.equals(positionKey(prefix,8,theme,clock)));
            }
        }
        System.out.println(checks+" dashboard preview and data restoration checks passed");
    }
}

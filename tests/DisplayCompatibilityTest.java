package cn.cellfloat.monitor;

public final class DisplayCompatibilityTest {
    private static void verify(boolean ok) { if(!ok)throw new AssertionError(); }
    public static void main(String[] args) {
        verify("keepEmptyFields".equals(DisplayPolicy.KEEP));
        for(int selected=0;selected<2048;selected++)for(int available=0;available<2048;available++){
            int valid=selected&available;
            verify(DisplayPolicy.visible(selected,available,true,false)==selected);
            verify(DisplayPolicy.visible(selected,available,true,true)==valid);
            verify(DisplayPolicy.visible(selected,available,false,false)==valid);
            verify(DisplayPolicy.visible(selected,available,false,true)==valid);
        }
        for(String bad:new String[]{null,""," ","NaN","Infinity","-Infinity","--","—"})verify("—".equals(DisplayPolicy.text(bad)));
        verify("0".equals(DisplayPolicy.text("0")));
        verify(DisplayPolicy.available(new String[]{"0",null,"9"})==5);
        verify(DisplayPolicy.summary(new String[]{"48",null,"0","13"},2047," / ").equals("48V / 0% / Δ13mV"));
        String[] partial=DisplayPolicy.readings(null,new String[]{"0"},true);
        verify(partial.length==11 && "0".equals(partial[8]) && partial[9]==null);
        verify(DisplayPolicy.fresh(8000,1)&&!DisplayPolicy.fresh(8001,1));
        verify(DisplayPolicy.weather(true,1,5400000)&&!DisplayPolicy.weather(true,1,5400001));
        for(int id=0;id<=15;id++)verify(DisplayPolicy.lockField(id)==((0x94f&(1<<id))!=0));
        System.out.println("16777216 visibility checks, stale boundaries, zero and partial samples passed");
    }
}

package cn.cellfloat.monitor;

import java.util.Locale;
import java.util.regex.Pattern;

final class MusicRules {
    private static final Pattern EXCLUDE=Pattern.compile("/(alarms?|notifications?|ringtones?|podcasts?|recordings?|recorders?|voice[ _-]?(recorder|notes?|messages?)|call[ _-]?recordings?|sounds?|sound_recorder|audiobooks?|whatsapp voice notes|录音|通话录音|铃声|微信语音|提示音|有声书)/");
    private static final Pattern VOICE=Pattern.compile("^(通话录音|新录音|语音消息|录音|recording|voice[ _-]?memo|ptt|aud|rec)([ _.-]|\\d)");
    static boolean exclude(String path,String name,long ms,boolean system){
        return system||ms>0&&ms<25000||"amr".equals(MusicCatalog.ext(name))
            ||EXCLUDE.matcher("/"+path.toLowerCase(Locale.ROOT)+"/").find()
            ||VOICE.matcher(name.toLowerCase(Locale.ROOT)).find();
    }
    static String key(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[\\p{P}\\s]+","");}
    static boolean matches(String[] q,int duration,String title,String artist,int seconds){
        String name=key(q[0]);
        return !name.isEmpty()&&seconds>0&&Math.abs(duration-1000L*seconds)<=3000
            &&name.equals(key(title))&&(q[1].isEmpty()||key(q[1]).equals(key(artist)));
    }
}

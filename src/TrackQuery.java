package cn.cellfloat.monitor;

/** Clean a search suggestion only. Keep numeric titles and meaningful versions. */
final class TrackQuery {
    static String clean(String value){
        String raw=value.trim().replaceFirst("(?i)\\.(mp3|m4a|aac|wav|ogg|flac|opus|wma|amr|mp4|ape|aiff|alac)$","");
        String result=raw.replaceAll("(?i)[\\[【(（ ](?:无损(?:音质)?|高品质|hi-res|flac|hq|sq|\\d{2,4}k(?:bps)?)[\\]】)） ]?"," ")
            .trim()
            .replaceFirst("^(?:[\\[(【]?\\d{5,}[\\])】]?[-_.\\s]+|[\\[【(]\\d{5,}[\\]】)]|\\d{1,3}[._、-]\\s*|\\d{1,3}\\s+-\\s+|0\\d{1,2}\\s+)(?=\\D)","")
            .replaceFirst("^(?:\\d{7,})(?=[一-龥])","")
            .replaceFirst("(?:[\\s_.-]*[\\[(【（]\\s*\\d{5,}\\s*[\\])】）]|[\\s_.-]+\\d{5,}|(?<=[一-龥])\\d{7,}|\\s*\\(\\d{1,2}\\))$","")
            .replaceAll("\\s+"," ").trim();
        return result.isEmpty()?raw:result;
    }
    static String[] suggest(String title,String artist){
        String name=clean(title), singer=clean(artist);
        if(singer.matches("(?i)<?unknown( artist)?>?|未知(歌手|艺术家)?|\\d{6,}"))singer="";
        String[] pair=name.split("(?:\\s+[-–—]\\s+|\\s*_-_\\s*)",2);
        if(pair.length==2){
            if(pair[1].equalsIgnoreCase(singer))name=pair[0];
            else if(singer.isEmpty()||pair[0].equalsIgnoreCase(singer)){
                singer=pair[0];name=pair[1];
            }
        }
        return new String[]{name,singer};
    }
}

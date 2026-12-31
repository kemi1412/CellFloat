package cn.cellfloat.monitor;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.Locale;

final class LyricFiles {
    static String stem(String name){
        int i=name.lastIndexOf('.');
        return (i>0?name.substring(0,i):name).toLowerCase(Locale.ROOT);
    }
    static boolean synced(String s){
        return s!=null&&s.length()<=131072&&!new Lyrics(s).empty();
    }
    static String read(InputStream stream)throws IOException{
        if(stream==null)return null;
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buf=new byte[4096];int n;
        while((n=stream.read(buf))!=-1){
            if(out.size()+n>262144)return null;
            out.write(buf,0,n);
        }
        byte[] raw=out.toByteArray();
        if(raw.length<2)return null;
        String s;
        if((raw[0]==-1&&raw[1]==-2)||(raw[0]==-2&&raw[1]==-1))s=new String(raw,StandardCharsets.UTF_16);
        else try{s=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(raw)).toString();}
        catch(CharacterCodingException old){s=Charset.forName("GB18030").newDecoder().decode(ByteBuffer.wrap(raw)).toString();}
        if(s.startsWith("\ufeff"))s=s.substring(1);
        s=s.replace("\r\n","\n").replace('\r','\n');
        return synced(s)?s:null;
    }
}

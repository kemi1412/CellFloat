package cn.cellfloat.monitor;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.zip.*;

final class WhaleStore {
    static final int LITE=16,FULL=100;
    static int kind(long n){
        return n==WhaleIndex.LITE_SIZE?LITE:n==WhaleIndex.FULL_SIZE?FULL:0;
    }
    static boolean contains(int kind,int id){
        if(kind==FULL)return id>=0&&id<100;
        if(kind==LITE)for(int i:WhaleIndex.LITE)if(i==id)return true;
        return false;
    }
    // Only original, byte-verified packs may reach the frame decoder.
    static synchronized int install(InputStream src,File dest)throws IOException{
        if(src==null)throw new IOException();
        File tmp=File.createTempFile("whale-",".partial",dest.getParentFile());
        try{
            MessageDigest hash;
            try{hash=MessageDigest.getInstance("SHA-256");}
            catch(NoSuchAlgorithmException e){throw new IOException(e);}
            long total=0;
            try(FileOutputStream out=new FileOutputStream(tmp)){
                byte[] buf=new byte[65536];int n;
                while((n=src.read(buf))!=-1){
                    total+=n;
                    if(total>WhaleIndex.FULL_SIZE)throw new IOException();
                    hash.update(buf,0,n);out.write(buf,0,n);
                }
                out.getFD().sync();
            }
            int type=kind(total);
            StringBuilder hex=new StringBuilder();
            for(byte b:hash.digest())hex.append(Integer.toHexString(256+(b&255)).substring(1));
            if(type==0||!hex.toString().equals(type==FULL?WhaleIndex.FULL_HASH:WhaleIndex.LITE_HASH))
                throw new IOException("Invalid pack");
            Files.move(tmp.toPath(),dest.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            return type;
        }finally{tmp.delete();}
    }
    static InputStream stream(ZipFile zip,String name)throws IOException{
        ZipEntry entry=zip.getEntry(name);
        if(entry==null)throw new IOException();
        return zip.getInputStream(entry);
    }
}

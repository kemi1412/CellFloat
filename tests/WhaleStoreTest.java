package cn.cellfloat.monitor;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
public class WhaleStoreTest {
    public static void main(String[] args)throws Exception{
        File dest=new File(args[1],"test.zip");
        for(String name:new String[]{"Full","Lite","Full"}){
            File src=new File(args[0],"Whale-"+name+"-v1.zip");
            int expected=name.equals("Lite")?16:100;
            try(InputStream in=new FileInputStream(src)){
                if(WhaleStore.install(in,dest)!=expected)throw new AssertionError();
            }
            try(ZipFile zip=new ZipFile(dest)){
                int n=0;
                for(int i=0;i<100;i++){
                    if(!WhaleStore.contains(expected,i))continue;
                    n++;
                    for(String ext:new String[]{".webp",".bin"})
                        try(InputStream entry=WhaleStore.stream(zip,i+ext)){if(entry.read()<0)throw new AssertionError();}
                }
                if(n!=expected)throw new AssertionError();
            }
            for(int id:new int[]{18,20,51,70,71,72,73,74,91})
                if(!WhaleStore.contains(expected,id))throw new AssertionError();
            byte[] bytes=Files.readAllBytes(src.toPath());
            bytes[180]^=1;
            for(int length:new int[]{bytes.length,256}){
                try{
                    WhaleStore.install(new ByteArrayInputStream(bytes,0,length),dest);
                    throw new AssertionError("Bad import accepted");
                }catch(IOException correct){}
                if(!java.util.Arrays.equals(Files.readAllBytes(src.toPath()),Files.readAllBytes(dest.toPath())))
                    throw new AssertionError("Lost existing pack");
            }
        }
        System.out.println("Full/Lite replacement, frame access and invalid import preservation passed");
    }
}

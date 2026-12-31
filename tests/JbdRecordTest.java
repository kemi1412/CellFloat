package cn.cellfloat.monitor;
import java.util.Arrays;
import java.security.GeneralSecurityException;
import javax.crypto.*;
public final class JbdRecordTest {
    public static void main(String[] args)throws Exception{
        KeyGenerator generator=KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey key=generator.generateKey();
        String address="AA:BB:CC:DD:EE:00";
        byte[] input={48,65,32,95,125,57};
        byte[] data=JbdRecord.seal(key,address,input);
        if(!Arrays.equals(input,JbdRecord.open(key,address,data)))throw new AssertionError();
        for(int n=0;n<3;n++){
            try{
                JbdRecord.open(n==0?generator.generateKey():key,n==1?"AA:BB:CC:DD:EE:01":address,n==2?Arrays.copyOf(data,8):data);
                throw new AssertionError();
            }catch(GeneralSecurityException expected){}
        }
        System.out.println("JBD password storage round trip and device isolation passed");
    }
}

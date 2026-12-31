package cn.cellfloat.monitor;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Each authenticated record is bound to the selected board. */
final class JbdRecord {
    static byte[] seal(SecretKey key,String address,byte[] password)throws GeneralSecurityException{
        if(password.length!=6)throw new IllegalArgumentException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key);
        cipher.updateAAD(address.getBytes(StandardCharsets.US_ASCII));
        byte[] iv=cipher.getIV(),sealed=cipher.doFinal(password);
        if(iv.length!=12||sealed.length!=22)throw new GeneralSecurityException();
        byte[] data=Arrays.copyOf(iv,34);
        System.arraycopy(sealed,0,data,12,sealed.length);
        return data;
    }
    static byte[] open(SecretKey key,String address,byte[] data)throws GeneralSecurityException{
        if(data.length!=34)throw new GeneralSecurityException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,data,0,12));
        cipher.updateAAD(address.getBytes(StandardCharsets.US_ASCII));
        return cipher.doFinal(data,12,data.length-12);
    }
}

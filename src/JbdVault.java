package cn.cellfloat.monitor;

import android.content.*;
import android.os.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Only JBD read-only credentials. Key operations run off the BLE/UI looper. */
final class JbdVault {
    private static final String ALIAS="cellfloat.jbd.read.v1";
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static SharedPreferences store(Context c){return c.getSharedPreferences("jbd.private",0);}
    private static String id(String mac){return mac.toUpperCase(Locale.US);}
    private static SecretKey key()throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        SecretKey existing=(SecretKey)ks.getKey(ALIAS,null);
        if(existing!=null)return existing;
        KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());
        return gen.generateKey();
    }
    static boolean has(Context c,String mac){return store(c).contains(id(mac));}
    static void forget(Context c,String mac){
        store(c).edit().remove(id(mac)).apply();
        worker.execute(()->store(c).edit().remove(id(mac)).commit());
    }
    interface Result { void accept(char[] chars); }
    static void read(Context c,String mac,Result result){
        String address=id(mac),saved=store(c).getString(address,null);
        worker.execute(()->{
            byte[] plain=null;char[] password=new char[6];boolean ok=false;
            try{
                byte[] data=Base64.decode(saved,Base64.NO_WRAP);
                plain=JbdRecord.open(key(),address,data);
                for(int i=0;i<6;i++)password[i]=(char)plain[i];
                ok=JbdAuth.valid(java.nio.CharBuffer.wrap(password));
            }catch(Exception ignored){}
            finally{if(plain!=null)Arrays.fill(plain,(byte)0);}
            boolean valid=ok;
            main.post(()->{
                try{
                    boolean current=saved!=null&&saved.equals(store(c).getString(address,null));
                    result.accept(valid&&current?password:null);
                }finally{Arrays.fill(password,'\0');}
            });
        });
    }
    // Takes ownership of the six bytes and erases them on every exit path.
    static void save(Context c,String mac,byte[] plain){
        String address=id(mac);
        worker.execute(()->{
            boolean ok=false;
            try{
                byte[] data=JbdRecord.seal(key(),address,plain);
                ok=store(c).edit().putString(address,Base64.encodeToString(data,Base64.NO_WRAP)).commit();
            }catch(Exception ignored){}
            finally{Arrays.fill(plain,(byte)0);}
            boolean saved=ok;
            main.post(()->android.widget.Toast.makeText(c,saved?
                Lang.t("已在本机加密记住此板的只读密码","JBD password saved securely on this device"):
                Lang.t("未能保存密码，下次连接请重新输入","Password not saved. Enter it again next time."),android.widget.Toast.LENGTH_SHORT).show());
        });
    }
}

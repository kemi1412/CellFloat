package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
import static cn.cellfloat.monitor.Lang.t;

final class WhalePack {
    static final int PICK=8317;
    static final AtomicBoolean busy=new AtomicBoolean();
    private static volatile int installed=-1;
    static File file(Context c){return new File(c.getNoBackupFilesDir(),"whale-v1.zip");}
    static int kind(Context c){
        if(installed<0)installed=WhaleStore.kind(file(c).length());
        return installed;
    }
    static String label(Context c){
        int n=kind(c);
        return n==0?t("导入大肥鱼动作包  ＋","Import whale pack  +"):
            t("大肥鱼 · "+n+" 个动作  ›", "Whale · "+n+" actions  ›");
    }
    static void manage(Dashboard a){
        int n=kind(a);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(label(a))
            .setMessage(t("选择原始 ZIP，无需解压。精简版 16 个动作，完整版 100 个动作。导入成功后可离线使用。",
                "Select the original ZIP. Lite includes 16 actions, Full includes 100. Works offline."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(n==0?t("选择文件","Choose file"):t("替换","Replace"),(d,i)->{
                try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                    .addCategory(Intent.CATEGORY_OPENABLE),PICK);}
                catch(Exception e){a.say(t("找不到文件选择器","No file picker"));}
            });
        if(n!=0)b.setNeutralButton(t("移除","Remove"),(d,i)->
            new AlertDialog.Builder(a).setMessage(t("移除本应用的动作包？保留静态形象和下载的 ZIP。","Remove this app’s pack? The still image and downloaded ZIP remain."))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(t("移除","Remove"),(dialog,which)->{
                    if(!busy.compareAndSet(false,true))return;
                    try{
                        if(file(a).delete()){installed=0;a.stage.invalidate();a.say(t("动作包已移除","Pack removed"));}
                        else a.say(t("移除失败","Removal failed"));
                    }finally{busy.set(false);}
                }).show());
        b.show();
    }
    static void receive(Dashboard a,Uri uri){
        if(uri==null||!busy.compareAndSet(false,true))return;
        a.say(t("正在校验并导入动作包…","Checking and importing pack…"));
        new Thread(()->{
            try(InputStream in=a.getContentResolver().openInputStream(uri)){
                installed=WhaleStore.install(in,file(a));
                a.runOnUiThread(()->{
                    if(a.isDestroyed()||a.isFinishing())return;
                    int id=a.p.getInt("pet",0);
                    if(id<65||id>65&&!WhaleStore.contains(installed,id-66))PalPicker.use(a,64);
                    else a.show(DashLayout.PET,true);
                    a.say(t("已导入 "+installed+" 个动作","Imported "+installed+" actions"));
                });
            }catch(IOException|RuntimeException e){
                a.runOnUiThread(()->a.say(t("导入失败，请检查动作包版本、文件完整性和可用空间","Check pack version, file integrity and free space")));
            }finally{busy.set(false);}
        },"whale-import").start();
    }
}

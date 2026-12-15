package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.widget.*;
import java.io.*;

/** Per-metric appearance preferences. Images are bounded, copied into private storage. */
final class Appearance {
    final Main main;
    int imageTarget=-1;
    static final int PICK=701;
    Appearance(Main m){main=m;}
    void show(int i){
        LinearLayout root=main.box(false);int pad=main.dp(16);root.setPadding(pad,0,pad,pad);
        main.add(root,main.txt("每个悬浮球独立保存外观；修改后实时生效。",13,Main.MUTED,false),8);
        main.slider(root,"球体直径","size"+i,44,130,72," dp");
        main.slider(root,"文字大小","font"+i,10,28,16," sp");
        main.add(root,main.btn("背景颜色",false,v->color(i,false)),12);
        main.add(root,main.btn("文字颜色",false,v->color(i,true)),8);
        main.add(root,main.btn("从图片选择背景",false,v->{
            imageTarget=i;
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            try{main.startActivityForResult(intent,PICK);}catch(RuntimeException e){main.say("没有可用的图片选择器");}
        }),8);
        main.add(root,main.btn("移除图片背景",false,v->{
            String old=main.prefs.getString("image"+i,"");main.prefs.edit().remove("image"+i).apply();removeOwned(main,old);main.preview();main.say("已恢复纯色背景");
        }),8);
        main.add(root,main.btn("恢复本球默认外观",false,v->{
            String old=main.prefs.getString("image"+i,"");
            main.prefs.edit().remove("size"+i).remove("font"+i).remove("bg"+i).remove("fg"+i).remove("image"+i).apply();
            removeOwned(main,old);main.preview();main.say("已恢复默认外观");
        }),8);
        ScrollView scroll=new ScrollView(main);scroll.addView(root);
        new AlertDialog.Builder(main).setTitle(Protocol.labels[i]+" · 球体外观").setView(scroll).setPositiveButton("完成",null).show();
    }
    void color(int i,boolean foreground){
        String key=(foreground?"fg":"bg")+i;
        EditText input=new EditText(main);input.setSingleLine();input.setHint("#RRGGBB，例如 #102C33");input.setText(String.format("#%06X",main.prefs.getInt(key,foreground?0xff8affd2:0xff0a1f26)&0xffffff));
        LinearLayout root=main.box(false);int p=main.dp(16);root.setPadding(p,p,p,p);main.add(root,input,0);
        LinearLayout swatches=main.box(true);
        int[] colors=foreground?new int[]{0xffffffff,0xff8affd2,0xffffdf67,0xffff9797,0xff77c8ff}:new int[]{0xff0a1f26,0xff134437,0xff1b365d,0xff66283d,0xfffaf5ee};
        for(int c:colors){Button b=main.btn("●",false,v->input.setText(String.format("#%06X",c&0xffffff)));b.setTextColor(c);main.split(swatches,b,2);}main.add(root,swatches,8);
        AlertDialog dialog=new AlertDialog.Builder(main).setTitle(foreground?"文字颜色":"背景颜色").setView(root).setNegativeButton("取消",null).setPositiveButton("应用",null).create();dialog.show();
        dialog.getButton(-1).setOnClickListener(v->{
            String s=input.getText().toString().trim();if(!s.matches("#[0-9a-fA-F]{6}")){input.setError("输入 # 加六位颜色值");return;}
            main.prefs.edit().putInt(key,Color.parseColor(s)).apply();main.preview();dialog.dismiss();
        });
    }
    boolean result(int request,int result,Intent data){
        if(request!=PICK)return false;
        int metric=imageTarget;imageTarget=-1;
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null||metric<0||metric>=6)return true;
        Uri uri=data.getData();main.say("正在导入图片…");
        Context app=main.getApplicationContext();
        new Thread(()->{
            File imported=null;
            try{
                BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
                try(InputStream s=app.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(s,null,bounds);}
                if(bounds.outWidth<=0||bounds.outHeight<=0)throw new IOException("Not an image");
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;
                while(Math.max(bounds.outWidth,bounds.outHeight)/opts.inSampleSize>768)opts.inSampleSize*=2;
                Bitmap decoded;try(InputStream s=app.getContentResolver().openInputStream(uri)){decoded=BitmapFactory.decodeStream(s,null,opts);}
                if(decoded==null)throw new IOException("Image decode failed");
                int side=Math.min(decoded.getWidth(),decoded.getHeight());
                Bitmap cropped=Bitmap.createBitmap(decoded,(decoded.getWidth()-side)/2,(decoded.getHeight()-side)/2,side,side);
                Bitmap bitmap=Bitmap.createScaledBitmap(cropped,512,512,true);
                File dir=new File(app.getFilesDir(),"bubbles");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Storage unavailable");
                imported=File.createTempFile("bubble-",".png",dir);
                try(FileOutputStream out=new FileOutputStream(imported)){if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Save failed");}
                if(bitmap!=cropped)bitmap.recycle();if(cropped!=decoded)cropped.recycle();decoded.recycle();
                String old=main.prefs.getString("image"+metric,"");main.prefs.edit().putString("image"+metric,imported.getAbsolutePath()).apply();removeOwned(app,old);
                main.h.post(()->{if(!main.isDestroyed()){main.preview();main.say("已应用到"+Protocol.labels[metric]+"悬浮球");}});
            }catch(Exception|OutOfMemoryError e){if(imported!=null)imported.delete();main.h.post(()->{if(!main.isDestroyed())main.say("图片导入失败，请换一张普通图片");});}
        },"bubble-image-import").start();return true;
    }
    private static void removeOwned(Context context,String path){
        if(path.isEmpty())return;
        try{File f=new File(path);File dir=new File(context.getFilesDir(),"bubbles");if(f.getCanonicalFile().getParentFile().equals(dir.getCanonicalFile()))f.delete();}catch(IOException ignored){}
    }
}

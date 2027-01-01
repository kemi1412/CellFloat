package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;
import static cn.cellfloat.monitor.TileBackdrop.key;
import java.io.*;

/** Per-metric appearance preferences. Images are bounded, copied into private storage. */
final class Appearance {
    final Main main;
    int imageTarget=-1;Ink.Sample sample;AlertDialog editor;
    static final int PICK=701,GLOBAL=-2;
    Runnable baseRefresh,itemRefresh;
    void refresh(){
        if(baseRefresh!=null)baseRefresh.run();
        if(itemRefresh!=null)itemRefresh.run();
    }
    void background(LinearLayout root,int id,Ink.Sample preview,Switch fill){
        SharedPreferences p=main.prefs;
        String image=key("image",id),use=key("usePhoto",id);
        main.add(root,main.txt(t("背景与文字","Background & text"),15,Main.INK,true),14);
        main.row(root,t("背景颜色","Fill color"),v->color(id,false),t("文字颜色","Text color"),v->color(id,true));
        main.row(root,t("选择图片","Choose image"),v->{
            imageTarget=id<0?GLOBAL:id;
            Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            try{main.startActivityForResult(intent,PICK);}catch(RuntimeException e){imageTarget=-1;main.say(t("没有可用的图片选择器","No image picker"));}
        },t("移除图片","Remove image"),v->{
            String old=p.getString(image,"");
            SharedPreferences.Editor e=p.edit().remove(image);
            if(id<0)e.remove(use);else e.putBoolean(use,false);
            e.apply();removeOwned(main,old);main.preview();
        });
        Switch photo=main.toggle(t("使用背景图片","Use image"));
        Switch frost=main.toggle(t("毛玻璃","Frosted glass"));
        main.add(root,photo,4);main.add(root,frost,2);
        photo.setOnClickListener(v->{
            SharedPreferences.Editor e=p.edit().putBoolean(use,photo.isChecked());
            if(photo.isChecked())e.putBoolean(key("fill",id),true);
            e.apply();main.preview();
        });
        frost.setOnClickListener(v->{
            SharedPreferences.Editor e=p.edit().putBoolean(key("frosted",id),frost.isChecked());
            if(frost.isChecked())e.putBoolean(key("fill",id),true);
            e.apply();main.preview();
        });
        main.add(root,main.txt(t("磨砂效果会柔化自选图片，纯色背景叠加半透明高光。","Softens your photo, or adds translucent highlights to a solid fill."),12,Main.MUTED,false),0);
        main.slider(root,t("背景不透明度","Background opacity"),key("surfaceOpacity",id),0,100,TileBackdrop.opacity(p,id),"%");
        Runnable update=()->{
            photo.setVisibility(TileBackdrop.path(p,id).isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
            photo.setChecked(TileBackdrop.enabled(p,id));frost.setChecked(TileBackdrop.glass(p,id));
            fill.setChecked(Ink.flag(p,"fill",id));preview.invalidate();
        };
        if(id<0)baseRefresh=update;else itemRefresh=update;
        update.run();
        if(id<0){
            main.add(root,main.btn(t("统一背景到 11 项","Apply background to all"),false,v->
                new AlertDialog.Builder(main).setMessage(t("让全部读数跟随默认背景？单项图片和底色将被移除，文字颜色和形状保留。","Remove per-tile images and fills? Text colors and shapes stay."))
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,x)->{
                    SharedPreferences.Editor e=p.edit();
                    String[] old=new String[11];
                    for(int i=0;i<11;i++){
                        old[i]=p.getString("image"+i,"");
                        clearBackground(e,i);
                    }
                    e.apply();for(String path:old)removeOwned(main,path);
                    main.preview();
                }).show()),6);
        }
    }
    SharedPreferences.Editor clearBackground(SharedPreferences.Editor edit,int id){
        for(String k:new String[]{"image","bg","fill","surfaceOpacity","usePhoto","frosted"})edit.remove(key(k,id));
        return edit;
    }
    Appearance(Main m){main=m;}
    void show(int i){
        LinearLayout root=main.box(false);int pad=main.dp(16);root.setPadding(pad,0,pad,pad);
        main.add(root,main.txt(Lang.t("每张独立卡片可单独设置主题；修改后实时生效。","Changes apply immediately to this bubble."),13,Main.MUTED,false),8);
        sample=main.palette(root,i);
        main.slider(root,Lang.t("卡片大小","Tile size"),"size"+i,44,130,72," dp");
        main.slider(root,Lang.t("文字大小","Text size"),"font"+i,10,28,16," sp");
        main.add(root,main.btn(Lang.t("恢复单项默认外观","Reset style"),false,v->{
            String old=main.prefs.getString("image"+i,"");
            main.clearShape(clearBackground(main.prefs.edit(),i),i).remove("size"+i).remove("font"+i).remove("fg"+i).apply();
            removeOwned(main,old);main.preview();if(editor!=null)editor.dismiss();main.say(Lang.t("已恢复默认外观","Defaults restored"));
        }),8);
        ScrollView scroll=new ScrollView(main);scroll.addView(root);
        editor=new AlertDialog.Builder(main).setTitle(Protocol.labels[i]+Lang.t(" · 浮窗外观"," · Style")).setView(scroll).setPositiveButton(Lang.t("完成","Done"),null).setOnDismissListener(d->{itemRefresh=null;sample=null;editor=null;}).show();
    }
    void color(int i,boolean foreground){
        String key=key(foreground?"fg":"bg",i);
        EditText input=new EditText(main);input.setSingleLine();input.setHint(Lang.t("#RRGGBB，例如 #102C33","#RRGGBB, e.g. #102C33"));input.setText(String.format("#%06X",TileBackdrop.value(main.prefs,foreground?"fg":"bg",i,foreground?FloatSkin.base(FloatSkin.theme(main.prefs,i)):FloatSkin.top[FloatSkin.theme(main.prefs,i)])&0xffffff));
        LinearLayout root=main.box(false);int p=main.dp(16);root.setPadding(p,p,p,p);main.add(root,input,0);
        LinearLayout swatches=main.box(true);
        int[] colors=foreground?new int[]{0xffffffff,0xff8affd2,0xffffdf67,0xffff9797,0xff77c8ff}:new int[]{0xff0a1f26,0xff134437,0xff1b365d,0xff66283d,0xfffaf5ee};
        for(int c:colors){Button b=main.btn("●",false,v->input.setText(String.format("#%06X",c&0xffffff)));b.setTextColor(c);main.split(swatches,b,2);}main.add(root,swatches,8);
        AlertDialog dialog=new AlertDialog.Builder(main).setTitle(foreground?Lang.t("文字颜色","Text color"):Lang.t("背景颜色","Background")).setView(root).setNeutralButton(t("恢复默认","Default"),(d,v)->{
            main.prefs.edit().remove(key).apply();main.preview();
        }).setNegativeButton(Lang.t("取消","Cancel"),null).setPositiveButton(Lang.t("应用","Apply"),null).create();dialog.show();
        dialog.getButton(-1).setOnClickListener(v->{
            String s=input.getText().toString().trim();if(!s.matches("#[0-9a-fA-F]{6}")){input.setError(Lang.t("输入 # 加六位颜色值","Enter # and six hex digits"));return;}
            SharedPreferences.Editor e=main.prefs.edit().putInt(key,Color.parseColor(s));
            if(!foreground)e.putBoolean(key("usePhoto",i),false).putBoolean(key("fill",i),true);
            e.apply();main.preview();dialog.dismiss();
        });
    }
    void pickOrbit(int index){
        imageTarget=11+index;
        try{main.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),PICK);}
        catch(RuntimeException unavailable){imageTarget=-1;main.say(t("没有可用的图片选择器","No image picker"));}
    }
    void clearOrbit(int index){
        String k="image"+(11+index);String old=main.prefs.getString(k,"");
        main.prefs.edit().remove(k).remove("usePhoto"+(11+index)).apply();removeOwned(main,old);main.preview();
    }
    boolean result(int request,int result,Intent data){
        if(request!=PICK)return false;
        int metric=imageTarget;imageTarget=-1;
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null||(metric<0&&metric!=GLOBAL)||metric>=15)return true;
        String group=main.groupPrefix();
        Uri uri=data.getData();main.say(Lang.t("正在导入图片…","Importing…"));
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
                String image=key("image",metric);
                String old=main.prefs.getString(image,"");
                SharedPreferences.Editor edit=main.prefs.edit().putString(image,imported.getAbsolutePath()).putBoolean(key("usePhoto",metric),true)
                    .putBoolean(key("fill",metric),true);
                if(metric>=11)edit.putInt(group+"orbitArt"+(metric-11),OrbitArt.PHOTO);
                edit.apply();
                removeOwned(app,old);
                main.h.post(()->{if(!main.isDestroyed()){main.preview();main.say(metric>=11?t("装饰球图片已更新","Orb image updated"):metric==GLOBAL?t("已更新默认背景","Default image updated"):Lang.t("已应用到","Applied to ")+Protocol.labels[metric]+Lang.t("悬浮球"," bubble"));}});
            }catch(Exception|OutOfMemoryError e){if(imported!=null)imported.delete();main.h.post(()->{if(!main.isDestroyed())main.say(Lang.t("图片导入失败，请换一张普通图片","Import failed. Try another image."));});}
        },"bubble-image-import").start();return true;
    }
    private static void removeOwned(Context context,String path){
        if(path.isEmpty())return;
        try{File f=new File(path);File dir=new File(context.getFilesDir(),"bubbles");if(f.getCanonicalFile().getParentFile().equals(dir.getCanonicalFile()))f.delete();}catch(IOException ignored){}
    }
}

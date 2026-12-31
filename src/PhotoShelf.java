package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

/** Only validated local copies appear here. A template never contains a path. */
final class PhotoShelf {
    static boolean valid(String name){
        return name.equals("dash-bg")||name.matches("scene-[0-9a-f-]{36}");
    }
    static File current(Context c,SharedPreferences p){
        String name=p.getString("photoId","dash-bg");
        return new File(c.getFilesDir(),valid(name)?name:"dash-bg");
    }
    static File next(Context c){return new File(c.getFilesDir(),"scene-"+UUID.randomUUID());}
    static void apply(Dashboard a,File f,Bitmap image,PhotoTheme colors){
        a.theme=colors.apply(a.p,f.getName());
        a.loadedPhoto=f.getName();a.stage.bg=image;a.stage.invalidate();Motion.swap(a.stage);
        if(a.panels!=null)a.panels.restyle();
    }
    static void select(Dashboard a,File f){
        int ticket=++a.mediaGeneration[0];
        new Thread(()->{
            try{
                Bitmap image=Dashboard.decode(f,false).bitmap;
                PhotoTheme colors=new PhotoTheme(image);
                a.runOnUiThread(()->{
                    if(ticket==a.mediaGeneration[0]&&!a.isFinishing()&&!a.isDestroyed()&&f.isFile())
                        apply(a,f,image,colors);
                });
            }catch(IOException|RuntimeException|OutOfMemoryError ex){
                a.runOnUiThread(()->a.say(t("无法读取图片，保留当前主题","Photo unavailable. Theme unchanged.")));
            }
        },"photo-switch").start();
    }
    static void open(Dashboard a){
        File[] files=a.getFilesDir().listFiles(f->valid(f.getName())&&f.isFile());
        if(files==null||files.length==0){a.pick(false);return;}
        Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());
        GridView grid=new GridView(a);grid.setNumColumns(2);
        int gap=a.dp(8);grid.setPadding(gap,gap,gap,gap);
        grid.setHorizontalSpacing(gap);grid.setVerticalSpacing(gap);
        AlertDialog d=new AlertDialog.Builder(a).setTitle(t("我的图片主题","Photo themes"))
            .setView(grid).setPositiveButton(t("＋ 导入图片","Add photo"),(v,i)->a.pick(false))
            .setNegativeButton(android.R.string.cancel,null)
            .setNeutralButton(t("内置主题","Built in"),(v,i)->a.chooseTheme()).create();
        java.util.concurrent.ExecutorService queue=java.util.concurrent.Executors.newSingleThreadExecutor();
        android.util.LruCache<File,Bitmap> cache=new android.util.LruCache<>(16);
        grid.setAdapter(new BaseAdapter(){
            public int getCount(){return files.length;}
            public Object getItem(int i){return files[i];}
            public long getItemId(int i){return i;}
            public View getView(int i,View old,ViewGroup root){
                File f=files[i];
                FrameLayout card=new FrameLayout(a);
                card.setLayoutParams(new AbsListView.LayoutParams(-1,a.dp(118)));
                card.setBackgroundColor(0xff132338);
                ImageView image=new ImageView(a);image.setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(image,-1,-1);
                boolean active=a.p.getInt("photoTheme",-1)==a.theme&&f.equals(current(a,a.p));
                TextView caption=new TextView(a);caption.setGravity(Gravity.CENTER);
                caption.setBackgroundColor(0xb00a1422);caption.setTextColor(active?a.accent():Color.WHITE);
                caption.setText((active?"✓  ":"")+t("图片 ","Photo ")+(files.length-i));
                card.addView(caption,new FrameLayout.LayoutParams(-1,a.dp(31),Gravity.BOTTOM));
                Bitmap thumb=cache.get(f);
                if(thumb!=null)image.setImageBitmap(thumb);
                else if(!queue.isShutdown())queue.execute(()->{
                    try{
                        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
                        BitmapFactory.decodeFile(f.getPath(),o);
                        o.inJustDecodeBounds=false;o.inSampleSize=1;
                        while(maxSize(o)>420)o.inSampleSize*=2;
                        Bitmap b=BitmapFactory.decodeFile(f.getPath(),o);
                        if(b!=null){cache.put(f,b);image.post(()->image.setImageBitmap(b));}
                    }catch(RuntimeException|OutOfMemoryError ignored){}
                });
                return card;
            }
            int maxSize(BitmapFactory.Options o){return Math.max(o.outWidth,o.outHeight)/o.inSampleSize;}
        });
        grid.setOnItemClickListener((v,card,i,id)->{d.dismiss();select(a,files[i]);});
        grid.setOnItemLongClickListener((v,card,i,id)->{
            File f=files[i];
            new AlertDialog.Builder(a).setMessage(t("删除这张主题的本机副本？相册原图不受影响。","Delete local theme copy? Your original stays in the gallery."))
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(t("删除","Delete"),(dialog,k)->{
                    if(!f.delete()){a.say(t("删除失败","Delete failed"));return;}
                    if(f.equals(current(a,a.p))){
                        a.mediaGeneration[0]++;a.p.edit().remove("photoTheme").remove("photoId").apply();
                        a.loadedPhoto="";a.stage.bg=null;a.stage.invalidate();if(a.panels!=null)a.panels.restyle();
                    }
                    a.p.edit().remove("amount."+f.getName()).apply();d.dismiss();
                }).show();return true;
        });
        d.setOnDismissListener(v->queue.shutdownNow());d.show();
    }
}

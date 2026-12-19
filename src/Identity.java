package cn.cellfloat.monitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.text.InputFilter;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** In-app identity and an explicitly custom launcher shortcut; installed resources stay intact. */
public final class Identity {
    public static final int REQUEST=702;
    public static final String DEFAULT_NAME="BMS Float";
    private static final String SHORTCUT_ID="cellfloat-custom-entry",ICON_PREF="appIcon";
    private static final Object ICON_LOCK=new Object();
    private static final ExecutorService WORKER=Executors.newSingleThreadExecutor(r->{
        Thread t=new Thread(r,"CellFloat-identity");t.setDaemon(true);return t;
    });
    private static WeakReference<Panel> currentPanel=new WeakReference<>(null);

    private Identity(){}

    public static String name(Context context){return label(string(prefs(context),"appName",""));}

    /** Only decodes our own bounded, <=256px imported PNG, never an external URI. */
    public static Icon icon(Context context){
        synchronized(ICON_LOCK){
            Bitmap bitmap=readIcon(savedIcon(context));
            return bitmap==null?Icon.createWithResource(context,R.drawable.logo):Icon.createWithBitmap(bitmap);
        }
    }

    public static void show(Activity activity,Runnable changed){
        if(!alive(activity))return;
        Panel old=currentPanel.get();
        if(old!=null&&old.activity.get()==activity&&old.dialog.isShowing())return;
        Panel panel=new Panel(activity,changed);currentPanel=new WeakReference<>(panel);panel.open();
    }

    /** Main.onActivityResult must forward request 702 here. True means this request was handled. */
    public static boolean onResult(Activity activity,int request,int result,Intent data,Runnable changed){
        if(request!=REQUEST)return false;
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null||!alive(activity))return true;
        Uri uri=data.getData();Context app=activity.getApplicationContext();
        toast(activity,Lang.t("正在导入图标…","Importing…"));
        WORKER.execute(()->{
            File imported=null;
            try{
                imported=importIcon(app,uri);final File ready=imported;
                activity.runOnUiThread(()->{
                    if(!alive(activity)){deleteOwned(app,ready);return;}
                    Panel panel=currentPanel.get();
                    if(panel==null||panel.activity.get()!=activity||!panel.dialog.isShowing()){
                        show(activity,changed);panel=currentPanel.get();
                    }
                    if(panel==null){deleteOwned(app,ready);return;}
                    panel.takeIcon(ready);toast(activity,Lang.t("图标已选取，点保存后应用并创建桌面快捷入口","Save to apply the icon"));
                });
            }catch(Exception|OutOfMemoryError ex){
                if(imported!=null)deleteOwned(app,imported);
                activity.runOnUiThread(()->{if(alive(activity))toast(activity,Lang.t("图标导入失败，请选取 16 MB 以内的普通图片","Try a smaller image"));});
            }
        });
        return true;
    }

    private static final class Panel {
        final WeakReference<Activity> activity;
        final Runnable changed;
        final AlertDialog dialog;
        final EditText edit;
        final ImageView preview;
        final TextView iconStatus;
        File draft;
        boolean busy;

        Panel(Activity a,Runnable changed){
            this.activity=new WeakReference<>(a);this.changed=changed;
            int pad=dp(a,20);LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(pad,dp(a,8),pad,0);
            TextView help=new TextView(a);help.setText(Lang.t("自定义应用内显示名称与图片，并创建或更新自定义桌面快捷入口。Android 已安装应用自身的名称和图标仍由安装资源决定，下面的设置不会替换安装包资源。","Change the app name and shortcut. The installed launcher entry stays unchanged."));
            help.setTextSize(14);box.addView(help);
            edit=new EditText(a);edit.setSingleLine(true);edit.setHint(DEFAULT_NAME);edit.setText(name(a));
            edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(60)});edit.setContentDescription(Lang.t("自定义显示名称","Display name"));
            LinearLayout.LayoutParams input=new LinearLayout.LayoutParams(-1,-2);input.topMargin=dp(a,12);box.addView(edit,input);
            LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);
            preview=new ImageView(a);preview.setImageResource(R.drawable.logo);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setContentDescription(Lang.t("自定义图标预览","Preview"));row.addView(preview,new LinearLayout.LayoutParams(dp(a,64),dp(a,64)));
            android.widget.Button choose=new android.widget.Button(a);choose.setText(Lang.t("选择图片图标","Select icon"));choose.setAllCaps(false);
            choose.setOnClickListener(v->{
                if(busy)return;
                Intent open=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
                open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try{a.startActivityForResult(open,REQUEST);}catch(RuntimeException ex){toast(a,Lang.t("当前没有可用的图片选择器","No picker available"));}
            });
            row.addView(choose,new LinearLayout.LayoutParams(0,-2,1));box.addView(row);
            iconStatus=new TextView(a);iconStatus.setText(Lang.t("图片只会导入本应用私有目录；原图保留。名称留空使用默认值。","Images are stored privately."));
            iconStatus.setTextSize(12);box.addView(iconStatus);
            TextView confirm=new TextView(a);confirm.setText(Lang.t("首次创建需由桌面确认；请求发起后不代表入口已经添加。","Confirm the shortcut in your launcher."));confirm.setTextSize(12);
            LinearLayout.LayoutParams hint=new LinearLayout.LayoutParams(-1,-2);hint.topMargin=dp(a,10);box.addView(confirm,hint);
            dialog=new AlertDialog.Builder(a).setTitle(Lang.t("名称与自定义桌面入口","Name and shortcut")).setView(box)
                .setNegativeButton(Lang.t("取消","Cancel"),null).setNeutralButton(Lang.t("恢复默认","Reset"),null).setPositiveButton(Lang.t("保存并创建/更新入口","Save and update shortcut"),null).create();
            dialog.setOnDismissListener(d->{if(!busy&&draft!=null){deleteOwned(a.getApplicationContext(),draft);draft=null;}});
        }

        void open(){
            Activity a=activity.get();if(!alive(a))return;dialog.show();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->save(false));
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->save(true));
            File saved=savedIcon(a);loadPreview(saved);
        }

        void takeIcon(File file){
            Activity a=activity.get();if(!alive(a)){if(a!=null)deleteOwned(a.getApplicationContext(),file);return;}
            if(draft!=null)deleteOwned(a.getApplicationContext(),draft);draft=file;
            iconStatus.setText(Lang.t("已选取图标；保存后用于应用内预览和自定义桌面入口。","Save to apply"));loadPreview(file);
        }

        void loadPreview(File file){
            WORKER.execute(()->{
                Bitmap bitmap; synchronized(ICON_LOCK){bitmap=readIcon(file);}
                final Bitmap image=bitmap;Activity a=activity.get();if(a==null)return;
                a.runOnUiThread(()->{
                    if(!alive(a)||!dialog.isShowing())return;
                    if(image==null)preview.setImageResource(R.drawable.logo);else preview.setImageBitmap(image);
                });
            });
        }

        void save(boolean reset){
            Activity a=activity.get();if(busy||!alive(a))return;
            busy=true;dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
            dialog.setCancelable(false);
            String value=reset?DEFAULT_NAME:label(edit.getText().toString());File chosen=reset?null:draft;
            Context app=a.getApplicationContext();
            WORKER.execute(()->{
                String message;
                try{
                    synchronized(ICON_LOCK){
                        SharedPreferences p=prefs(app);File previous=savedIcon(app);
                        SharedPreferences.Editor writer=p.edit();
                        if(reset)writer.remove("appName").remove(ICON_PREF);
                        else{
                            writer.putString("appName",value);
                            if(chosen!=null)writer.putString(ICON_PREF,chosen.getName());
                        }
                        if(!writer.commit())throw new IOException("identity save failed");
                        if((reset||chosen!=null)&&previous!=null&&!previous.equals(chosen))deleteOwned(app,previous);
                    }
                    if(!alive(a))message=Lang.t("已保存应用内名称和图标；再次打开此面板可创建桌面快捷入口","Saved");
                    else message=publish(a,!reset);
                }catch(Exception|OutOfMemoryError ex){message=Lang.t("保存或提交桌面入口失败，请稍后重试","Could not save");}
                final String result=message;
                a.runOnUiThread(()->{
                    busy=false;
                    // A committed draft now belongs to prefs; never delete it on dismiss.
                    File committed=savedIcon(app);
                    if(draft!=null&&draft.equals(committed))draft=null;
                    if(!alive(a)){if(draft!=null){deleteOwned(app,draft);draft=null;}return;}
                    dialog.setCancelable(true);
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                    if(changed!=null)changed.run();toast(a,result);dialog.dismiss();
                });
            });
        }
    }

    /** Runs on the worker: a pin request may take seconds and only asks the launcher. */
    private static String publish(Activity a,boolean create){
        ShortcutManager manager=a.getSystemService(ShortcutManager.class);
        if(manager==null)return Lang.t("应用内设置已保存；当前系统未提供桌面快捷入口服务","Saved. Shortcut unavailable.");
        Intent launch=new Intent(a,Main.class).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        ShortcutInfo shortcut=new ShortcutInfo.Builder(a,SHORTCUT_ID).setShortLabel(name(a)).setLongLabel(name(a))
            .setIcon(icon(a)).setIntent(launch).build();
        boolean pinned=false;for(ShortcutInfo info:manager.getPinnedShortcuts())if(SHORTCUT_ID.equals(info.getId())){pinned=true;break;}
        if(pinned){
            boolean updated=manager.updateShortcuts(Collections.singletonList(shortcut));
            return updated?Lang.t("应用内设置已保存；已向桌面提交自定义入口更新，显示以桌面为准","Shortcut requested"):Lang.t("应用内设置已保存；桌面入口暂未接受更新，请稍后重试","Shortcut unavailable");
        }
        if(!create)return Lang.t("已恢复默认名称和图标；当前没有本应用创建的自定义桌面入口","Defaults restored");
        if(!manager.isRequestPinShortcutSupported())return Lang.t("应用内设置已保存；当前桌面不支持添加自定义快捷入口","Launcher unsupported");
        return manager.requestPinShortcut(shortcut,null)?Lang.t("应用内设置已保存；已向桌面发起添加请求，请在桌面确认","Shortcut requested"):Lang.t("应用内设置已保存；桌面未接受添加请求，可稍后重试","Shortcut declined");
    }

    private static File importIcon(Context context,Uri uri)throws IOException{
        File source=File.createTempFile("identity-source-",".tmp",context.getFilesDir()),target=null;
        try{
            try(InputStream in=context.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(source)){
                if(in==null)throw new IOException("empty image stream");byte[] buffer=new byte[8192];long total=0;int count;
                while((count=in.read(buffer))!=-1){total+=count;if(total>16L*1024*1024)throw new IOException("image too large");out.write(buffer,0,count);}
            }
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            BitmapFactory.decodeFile(source.getAbsolutePath(),bounds);
            if(bounds.outWidth<=0||bounds.outHeight<=0||bounds.outWidth>32768||bounds.outHeight>32768
                ||(long)bounds.outWidth*bounds.outHeight>268435456L)throw new IOException("invalid image bounds");
            BitmapFactory.Options decode=new BitmapFactory.Options();decode.inScaled=false;decode.inSampleSize=1;
            while((bounds.outWidth+decode.inSampleSize-1)/decode.inSampleSize>256
                ||(bounds.outHeight+decode.inSampleSize-1)/decode.inSampleSize>256)decode.inSampleSize*=2;
            Bitmap bitmap=BitmapFactory.decodeFile(source.getAbsolutePath(),decode);
            if(bitmap==null)throw new IOException("invalid image");
            try{
                target=File.createTempFile("identity-import-",".png",context.getFilesDir());
                try(FileOutputStream out=new FileOutputStream(target)){
                    if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("png encode failed");
                }
            }finally{bitmap.recycle();}
            return target;
        }catch(IOException|RuntimeException|OutOfMemoryError ex){if(target!=null)deleteOwned(context,target);throw ex;}
        finally{deleteOwned(context,source);}
    }

    private static Bitmap readIcon(File file){
        if(file==null||!file.isFile()||file.length()>1024*1024)return null;
        try{
            BitmapFactory.Options size=new BitmapFactory.Options();size.inJustDecodeBounds=true;
            BitmapFactory.decodeFile(file.getAbsolutePath(),size);
            if(size.outWidth<=0||size.outHeight<=0||size.outWidth>256||size.outHeight>256)return null;
            return BitmapFactory.decodeFile(file.getAbsolutePath());
        }catch(RuntimeException|OutOfMemoryError ex){return null;}
    }

    private static File savedIcon(Context context){
        String filename=string(prefs(context),ICON_PREF,"");
        if(!filename.startsWith("identity-import-")||!filename.endsWith(".png")||filename.contains("/")||filename.contains("\\"))return null;
        File file=new File(context.getFilesDir(),filename);return owned(context,file)?file:null;
    }
    private static boolean owned(Context context,File file){
        if(file==null)return false;String name=file.getName();
        if(!(name.startsWith("identity-import-")&&name.endsWith(".png"))
            &&!(name.startsWith("identity-source-")&&name.endsWith(".tmp")))return false;
        try{return context.getFilesDir().getCanonicalFile().equals(file.getCanonicalFile().getParentFile());}catch(IOException ex){return false;}
    }
    private static void deleteOwned(Context context,File file){if(owned(context,file))file.delete();}
    private static SharedPreferences prefs(Context context){return context.getApplicationContext().getSharedPreferences("ui",Context.MODE_PRIVATE);}
    private static String string(SharedPreferences prefs,String key,String fallback){try{return prefs.getString(key,fallback);}catch(ClassCastException ex){return fallback;}}
    private static String label(String value){
        String text=value==null?"":value.replaceAll("[\\p{Cntrl}\\p{Cf}]","").trim();
        if(text.isEmpty())return DEFAULT_NAME;
        return text.codePointCount(0,text.length())>60?text.substring(0,text.offsetByCodePoints(0,60)):text;
    }
    private static boolean alive(Activity activity){return activity!=null&&!activity.isFinishing()&&!activity.isDestroyed();}
    private static int dp(Context context,int value){return Math.round(context.getResources().getDisplayMetrics().density*value);}
    private static void toast(Context context,String message){Toast.makeText(context,message,Toast.LENGTH_LONG).show();}
}

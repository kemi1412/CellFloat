package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

final class ThemeExchange {
    static final int SAVE=7891,LOAD=7892;
    static void menu(Dashboard a){
        if(a.draft.dirty()){
            a.say(t("排版尚未生效。请先生效，或返回放弃改动后再进入。","Apply layout changes or exit to discard them first."));return;
        }
        new AlertDialog.Builder(a).setTitle(t("主题模板","Theme templates"))
            .setMessage(t("交换当前横竖屏组合、布局与卡片样式。仅传递参数，不含私人图片、歌词、地点或设备信息。自定义头像以默认形象代替。","Transfers both active layouts and styles. No photos, lyrics, locations or device data. Custom avatars use a built-in fallback."))
            .setPositiveButton(t("导出","Export"),(d,i)->pick(a,true))
            .setNeutralButton(t("导入","Import"),(d,i)->pick(a,false))
            .setNegativeButton(android.R.string.cancel,null).show();
    }
    static void pick(Dashboard a,boolean save){
        Intent intent=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(save?"application/octet-stream":"*/*");
        if(save)intent.putExtra(Intent.EXTRA_TITLE,"CellFloat-"+System.currentTimeMillis()+".cftheme");
        try{a.startActivityForResult(intent,save?SAVE:LOAD);}
        catch(RuntimeException e){a.say(t("未找到系统文件选择器","File picker unavailable"));}
    }
    static void transfer(Dashboard a,Uri uri,boolean save){
        if(uri==null||!"content".equals(uri.getScheme()))return;
        SharedPreferences p=a.p;
        Map<String,Object> snapshot=new HashMap<>();
        if(save){
            snapshot.put("portrait",DashFields.style(p,false));snapshot.put("land",DashFields.style(p,true));
            snapshot.putAll(p.getAll());snapshot.put("shared.theme",Dashboard.sharedTheme(p));
        }
        new Thread(()->{
            try{
                if(save){
                    byte[] bytes=ThemeFile.encode(snapshot);
                    try(OutputStream out=a.getContentResolver().openOutputStream(uri,"wt")){out.write(bytes);}
                    a.runOnUiThread(()->a.say(t("模板已导出","Template exported")));
                }else{
                    Map<String,Object> set;
                    try(InputStream in=a.getContentResolver().openInputStream(uri)){set=ThemeFile.decode(in);}
                    a.runOnUiThread(()->confirm(a,set));
                }
            }catch(Exception e){
                a.runOnUiThread(()->a.say(save?t("导出失败，请检查保存位置","Could not export"):t("模板无效、版本不兼容或文件不可读，未修改设置","Invalid or inaccessible file. No settings changed.")));
            }
        },"theme-file").start();
    }
    static void confirm(Dashboard a,Map<String,Object> set){
        if(a.isFinishing()||a.isDestroyed()||a.draft.dirty())return;
        int theme=(int)set.get("shared.theme");
        String title=theme==SkyLayout.ID?SkyFace.names()[(int)set.getOrDefault("scenery",0)]:Dashboard.themeNames()[theme];
        if((int)set.getOrDefault("cockpit",0)>0)title=Cabin.names()[(int)set.get("cockpit")];
        new AlertDialog.Builder(a).setTitle(t("应用模板 · ","Apply theme · ")+title)
            .setMessage(t("竖屏 · ","Portrait · ")+a.styles[(int)set.get("portrait")]+"\n"+
                t("横屏 · ","Landscape · ")+a.styles[(int)set.get("land")]+"\n\n"+
                t("将替换上述组合的排版、全局主题和卡片外观。其他组合的排版保留。本机照片不会被删除。建议先导出原模板。","Replaces these layouts and global styles. Other layouts and local files are retained. Export a backup first."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("确认应用","Apply"),(d,i)->{
                SharedPreferences.Editor e=a.p.edit();
                for(String k:a.p.getAll().keySet())if(ThemeFile.range(k)!=null&&ThemeFile.scoped(k,set)){
                    if(k.startsWith("fx.")&&!set.containsKey("fx.mode"))continue;
                    if(k.startsWith("cabinDial.")&&!set.containsKey(k)&&!k.equals("cabinDial."+set.get("cockpit")))continue;
                    e.remove(k);
                }
                for(Map.Entry<String,Object> item:set.entrySet()){
                    Object v=item.getValue();String k=item.getKey();
                    if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);
                    else if(v instanceof Float)e.putFloat(k,(Float)v);
                    else e.putInt(k,(Integer)v);
                }
                e.putBoolean("skyCustom",false).remove("photoTheme").remove("photoId").apply();
                a.mediaGeneration[0]++;a.stage.bg=null;a.loadedPhoto="";
                a.readStyle();a.stage.invalidate();a.say(t("主题已应用","Theme applied"));
            }).show();
    }
}

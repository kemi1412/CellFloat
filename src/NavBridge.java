package cn.cellfloat.monitor;

import android.content.Context;
import android.hardware.display.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import io.github.lengsukq.opaldesk.daemon.platform.VirtualDisplayFactory;
import static io.github.lengsukq.opaldesk.daemon.contract.DisplayContract.*;

/** Shizuku UserService. No exported Android service, arbitrary commands or caller-supplied display IDs. */
public final class NavBridge extends Binder {
    static final int OPEN=1, MAP=2, TOUCH=3, END=4, LIST=5, OUTPUT=6, DESTROY=16777115;
    static final String TOKEN="cn.cellfloat.monitor.NavBridge";
    private final Context app;
    private final int owner;
    private NavTransfer transfer;
    private VirtualDisplay display;
    private Surface output;
    private Object input;
    private Method route, inject;
    static final int RESIZE=7;
    private int id=-1,screenDpi;
    public NavBridge(Context context){
        app=context;
        owner=app.getApplicationInfo().uid;
    }
    private void release(){
        if(transfer!=null){transfer.restore();transfer=null;}
        id=-1;
        try{if(display!=null)display.release();}
        finally{display=null;if(output!=null)output.release();output=null;}
    }
    private String open(Parcel data)throws Exception{
        release();
        output=Surface.CREATOR.createFromParcel(data);
        int dpi=data.readInt();
        screenDpi=dpi;
        if(dpi<160||dpi>320||!output.isValid())return "无效画面尺寸";
        Context shell=app.createPackageContext("com.android.shell",0);
        DisplayManager dm=shell.getSystemService(DisplayManager.class);
        int mode=data.readInt();
        int destroy=mode==1?VD_FLAG_DESTROY_CONTENT_ON_REMOVAL|DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION:0;

        // Do not opt into ROTATES_WITH_CONTENT on the dedicated landscape display.
        int[] flags={VD_FLAGS_BASE_PUBLIC|VD_FLAG_TRUSTED|destroy,VD_FLAGS_BASE_PUBLIC|destroy};
        int[] chosen=new int[1];
        display=VirtualDisplayFactory.createWithFlagFallback(dm,"CellFloat Nav",NavSurface.width(dpi),NavSurface.height(dpi),NavSurface.mapDensity(dpi),flags,30f,output,chosen);
        if(display==null||display.getDisplay()==null)return "系统拒绝创建导航屏";
        id=display.getDisplay().getDisplayId();
        if(id<=0)return "无独立显示屏";
        Class<?> c;
        try{c=Class.forName("android.hardware.input.InputManagerGlobal");}
        catch(ClassNotFoundException old){c=Class.forName("android.hardware.input.InputManager");}
        input=c.getMethod("getInstance").invoke(null);
        route=InputEvent.class.getMethod("setDisplayId",int.class);
        inject=c.getMethod("injectInputEvent",InputEvent.class,int.class);
        return null;
    }
    private String launch(String name,boolean full)throws Exception{
        java.lang.Process p=new ProcessBuilder(NavLaunch.args(name,id,owner/100000,full))
            .redirectErrorStream(true).start();
        try{
            if(!p.waitFor(4,TimeUnit.SECONDS))return "高德启动超时";
            StringBuilder output=new StringBuilder();
            try(BufferedReader lines=new BufferedReader(new InputStreamReader(p.getInputStream()))){
                String line;
                while((line=lines.readLine())!=null)output.append(line).append('\n');
            }
            String text=output.toString().trim();
            return NavLaunch.failed(p.exitValue(),text)?"退出码 "+p.exitValue()+"\n"+text:null;
        }finally{p.destroy();}
    }
    private String map(String[] names)throws Exception{
        if(names==null||names.length==0||names.length>3)return "未找到可用的高德桌面入口";
        StringBuilder detail=new StringBuilder("高德窗口启动失败 · 屏 "+id+"\n");
        for(String name:names){
            String error=launch(name,true);
            if(error!=null&&error.contains("--windowingMode")&&error.contains("Unknown option"))
                error=launch(name,false);
            if(error==null)return null;
            detail.append(name).append('\n').append(error).append('\n');
            if(!NavLaunch.missing(error))break;
        }
        return detail.toString();
    }
    private String handle(int op,Parcel data)throws Exception{
        if(op==END){release();return null;}
        if(op==OPEN)return open(data);
        if(id<=0||display==null||!display.getDisplay().isValid())return "导航屏已断开";
        if(op==RESIZE){
            int height=data.readInt(),base=NavSurface.height(screenDpi);
            if(height<base*.76f||height>base*1.26f)return "地图高度超出范围";
            display.resize(NavSurface.width(screenDpi),height,NavSurface.mapDensity(screenDpi));
            return null;
        }
        if(op==OUTPUT){
            Surface next=data.readInt()==0?null:Surface.CREATOR.createFromParcel(data);
            try{
                if(next!=null&&!next.isValid())return "导航画面已失效";
                display.setSurface(next);
                if(output!=null)output.release();
                output=next;next=null;
                return null;
            }finally{if(next!=null)next.release();}
        }
        if(op==MAP){
            if(data.readInt()==1){
                transfer=new NavTransfer(owner/100000,id);
                return transfer.resume(data.readInt());
            }
            return map(data.createStringArray());
        }
        MotionEvent e=MotionEvent.CREATOR.createFromParcel(data);
        try{
            e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            route.invoke(e,id);
            if(!Boolean.TRUE.equals(inject.invoke(input,e,0)))return "系统拒绝触控";
            return null;
        }finally{e.recycle();}
    }
    @Override protected synchronized boolean onTransact(int op,Parcel data,Parcel reply,int flags)throws RemoteException{
        if(op==DESTROY){release();System.exit(0);return true;}
        if(op<OPEN||op>RESIZE)return super.onTransact(op,data,reply,flags);
        if(Binder.getCallingUid()!=owner)throw new SecurityException();
        data.enforceInterface(TOKEN);
        long token=Binder.clearCallingIdentity();
        try{
            String error;
            try{
                if(op==LIST){
                    java.util.Map<Integer,String> tasks=new NavTransfer(owner/100000,id).candidates(0,-1);
                    reply.writeNoException();reply.writeString(null);reply.writeInt(tasks.size());
                    for(java.util.Map.Entry<Integer,String> entry:tasks.entrySet()){
                        reply.writeInt(entry.getKey());reply.writeString(entry.getValue());
                    }
                    return true;
                }
                error=handle(op,data);
            }
            catch(Exception|LinkageError ex){
                Throwable cause=ex.getCause()==null?ex:ex.getCause();
                error=(op==OPEN?"建屏":op==LIST?"高德任务查询":op==MAP?"启动":"触控")+"失败 · "+cause.getClass().getSimpleName();
            }
            reply.writeNoException();reply.writeString(error);reply.writeInt(id);
            return true;
        }finally{Binder.restoreCallingIdentity(token);}
    }
}

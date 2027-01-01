package cn.cellfloat.monitor;

import android.app.ActivityManager.RunningTaskInfo;
import android.app.ActivityOptions;
import android.os.Bundle;
import android.os.SystemClock;
import java.lang.reflect.Method;

/** Executed only in the authorized Shizuku service for an explicit resume request. */
final class NavTransfer {
    final Class<?> api;
    final Object service;
    final int user,target;
    int task=-1;
    NavTransfer(int user,int target)throws Exception{
        if(target<=0)throw new IllegalArgumentException();
        this.user=user;this.target=target;
        api=Class.forName("android.app.IActivityTaskManager");
        service=Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
    }
    java.util.LinkedHashMap<Integer,String> candidates(int display,int wanted)throws Exception{
        java.util.LinkedHashMap<Integer,String> matches=new java.util.LinkedHashMap<>();
        for(Object o:NavTasks.read(service,api)){
            if(!(o instanceof RunningTaskInfo))continue;
            RunningTaskInfo r=(RunningTaskInfo)o;
            if(r.baseActivity==null||r.topActivity==null)continue;
            if(!NavLaunch.PKG.equals(r.topActivity.getPackageName()))continue;
            int owner=o.getClass().getField("userId").getInt(o);
            int screen=o.getClass().getField("displayId").getInt(o);
            if(NavTasks.match(owner,user,screen,display,r.taskId,wanted,r.baseActivity.getPackageName(),
                r.topActivity.getPackageName(),r.numActivities)){
                String name=r.topActivity.getClassName();
                matches.put(r.taskId,"#"+r.taskId+" · "+name.substring(name.lastIndexOf('.')+1)+" · "+r.numActivities+" 页");
            }
        }
        return matches;
    }
    int find(int display,int wanted)throws Exception{
        java.util.Map<Integer,String> found=candidates(display,wanted);
        return found.size()==1?found.keySet().iterator().next():-1;
    }
    boolean arrived(int display)throws Exception{
        for(int i=0;i<12;i++){
            if(find(display,task)==task)return true;
            SystemClock.sleep(55);
        }
        return false;
    }
    boolean move(int display)throws Exception{
        Method method;
        try{method=api.getMethod("moveRootTaskToDisplay",int.class,int.class);}
        catch(NoSuchMethodException old){method=api.getMethod("moveStackToDisplay",int.class,int.class);}
        method.invoke(service,task,display);
        return arrived(display);
    }
    String resume(int selected)throws Exception{
        if(selected<=0||find(0,selected)!=selected)return "所选高德任务已变化，请重新接续。未另开首页。";
        task=selected;
        String reason="系统没有移动任务";
        try{if(move(target))return null;}
        catch(Exception ex){reason=detail(ex);}
        if(find(target,task)==task)return null;
        if(find(0,task)==task){
            try{
                Bundle options=ActivityOptions.makeBasic().setLaunchDisplayId(target).toBundle();
                api.getMethod("startActivityFromRecents",int.class,Bundle.class).invoke(service,task,options);
                if(arrived(target))return null;
            }catch(Exception ex){reason+=" / "+detail(ex);}
        }
        return "未确认高德 #"+task+" 移至屏 "+target+" · "+reason+"。未另开首页。";
    }
    static String detail(Exception ex){
        Throwable cause=ex.getCause()==null?ex:ex.getCause();
        return cause.getClass().getSimpleName();
    }
    void restore(){
        // Never move a different task. The public display also uses Android's default removal policy.
        try{if(task>0&&find(target,task)==task)move(0);}catch(Exception ignored){}
    }
}

package android.app;
public class IActivityTaskManager {
 public ActivityManager.RunningTaskInfo r=new ActivityManager.RunningTaskInfo();
 public int mode;
 public ActivityManager.RunningTaskInfo home;
 public java.util.List<?> getTasks(int max,boolean flag,boolean extras,int id){return home==null?java.util.Arrays.asList(r):java.util.Arrays.asList(home,r);}
 private ActivityManager.RunningTaskInfo task(int id){
  if(home!=null&&home.taskId==id)return home;
  if(r.taskId==id)return r;
  throw new AssertionError("unknown task");
 }
 public void moveRootTaskToDisplay(int id,int dst){if(mode==1||mode==2)throw new SecurityException();if(mode!=3)task(id).displayId=dst;}
 public void startActivityFromRecents(int id,android.os.Bundle opts){if(mode==2)throw new SecurityException();if(mode!=3)task(id).displayId=opts.id;}
}

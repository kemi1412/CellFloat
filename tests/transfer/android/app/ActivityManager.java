package android.app;
public class ActivityManager {
 public static class RunningTaskInfo {
 public int taskId=17,userId=0,displayId=0,numActivities=2;
 public RunningTaskInfo topActivity=this,baseActivity=this;
 public String getPackageName(){return "com.autonavi.minimap";}
 public String getClassName(){return taskId==21?"map.Home":"map.Navigation";}
 }
}

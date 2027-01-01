package cn.cellfloat.monitor;
import android.app.*;
public class Check {
 public static void main(String[] args)throws Exception{
  IActivityTaskManager s=ActivityTaskManager.s;
  s.home=new ActivityManager.RunningTaskInfo();s.home.taskId=21;
  NavTransfer multiple=new NavTransfer(0,13);
  if(multiple.find(0,-1)!=-1||multiple.candidates(0,-1).size()!=2)throw new AssertionError("ambiguous Amap tasks");
  if(multiple.resume(19)==null||multiple.task!=-1)throw new AssertionError("stale selection");
  if(multiple.resume(17)!=null||multiple.task!=17||s.r.displayId!=13||s.home.displayId!=0)throw new AssertionError("wrong task");
  multiple.restore();
  s.home=null;
  for(int mode=0;mode<4;mode++){
   s.mode=mode;
   NavTransfer t=new NavTransfer(0,13);
   if((t.resume(17)==null)!=(mode<2))throw new AssertionError();
   if(s.r.displayId!=(mode<2?13:0))throw new AssertionError();
   s.mode=0;t.restore();
   if(s.r.displayId!=0)throw new AssertionError();
  }
  NavTransfer t=new NavTransfer(0,13);t.resume(17);s.r.taskId=18;t.restore();
  if(s.r.displayId!=13)throw new AssertionError();
  System.out.println("mock transfer, recents fallback, denial, no-op, restore and replacement task checks PASS");
 }
}

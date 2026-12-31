package cn.cellfloat.monitor;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Android grants broad notification access. Read only active map guidance, in memory. */
public final class RouteNotice extends NotificationListenerService {
    static final String[] PACKAGES={"com.autonavi.minimap","com.baidu.BaiduMap","com.tencent.map"};
    private static volatile RouteNotice current;
    static boolean connected(){return current!=null;}
    // Opt-in map mode only. Do not persist the text or query other apps for routing data.
    static boolean guiding(String pkg){
        RouteNotice listener=current;
        if(listener==null||!java.util.Arrays.asList(PACKAGES).contains(pkg))return false;
        try{
            StatusBarNotification[] items=listener.getActiveNotifications();
            if(items==null)return false;
            for(StatusBarNotification item:items){
                if(!pkg.equals(item.getPackageName()))continue;
                Notification n=item.getNotification();
                if(Notification.CATEGORY_NAVIGATION.equals(n.category))return true;
                if(!item.isOngoing())continue;
                String line=n.extras.getCharSequence(Notification.EXTRA_TITLE,"")+" "+
                    n.extras.getCharSequence(Notification.EXTRA_TEXT,"")+" "+
                    n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT,"");
                if(line.contains("导航结束")||line.contains("已结束导航"))continue;
                if(line.contains("导航")||line.toLowerCase(java.util.Locale.ROOT).contains("navigat"))return true;
            }
        }catch(RuntimeException revoked){}
        return false;
    }
    static String summary(String pkg){
        if(current==null)return null;
        try{
            StatusBarNotification[] items=current.getActiveNotifications();
            if(items==null)return "";
            String result="";
            long newest=Long.MIN_VALUE;
            for(StatusBarNotification item:items){
                if(!pkg.equals(item.getPackageName())||item.getPostTime()<newest)continue;
                Notification n=item.getNotification();
                if(!Notification.CATEGORY_NAVIGATION.equals(n.category)&&!item.isOngoing())continue;
                CharSequence title=n.extras.getCharSequence(Notification.EXTRA_TITLE);
                CharSequence body=n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
                if(body==null)body=n.extras.getCharSequence(Notification.EXTRA_TEXT);
                String text=((title==null?"":title.toString())+"\n"+(body==null?"":body.toString())).trim();
                if(!text.isEmpty()){result=text;newest=item.getPostTime();}
            }
            return result;
        }catch(RuntimeException revoked){return null;}
    }
    public void onListenerConnected(){current=this;}
    public void onListenerDisconnected(){if(current==this)current=null;}
    public void onDestroy(){onListenerDisconnected();super.onDestroy();}
}

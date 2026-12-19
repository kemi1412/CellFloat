package cn.cellfloat.monitor;

import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.widget.*;
import static cn.cellfloat.monitor.Lang.t;

final class LockSupport {
    static String hint(){
        switch(LockOptions.family(Build.MANUFACTURER,Build.BRAND)){
            case XIAOMI:return t("小米系手机请检查「通知与控制中心」或「通知与状态栏」里的锁屏通知。","On Xiaomi devices, check Lock screen notifications under Notifications & Control center or Notifications & status bar.");
            case HUAWEI:return t("华为或荣耀手机请检查「通知和状态栏」中的锁屏通知，以及是否隐藏通知内容。","On Huawei or Honor, check lock screen notifications and content privacy in Notifications & status bar.");
            case SAMSUNG:return t("三星手机请检查「锁屏通知」并确认是否允许显示内容。","On Galaxy, check Lock screen notifications and Show content.");
            default:return t("在系统通知设置中查找「锁屏通知」，确认允许显示内容。","Check lock screen notifications and whether content may be shown.");
        }
    }
    static void show(Main a){
        NotificationManager manager=a.getSystemService(NotificationManager.class);
        boolean enabled=manager.areNotificationsEnabled(),publicOn=a.prefs.getBoolean("keyguard",false);
        NotificationChannel channel=manager.getNotificationChannel("overlay");
        boolean muted=channel!=null&&channel.getImportance()==NotificationManager.IMPORTANCE_NONE;
        LinearLayout panel=a.box(false);int gap=a.dp(19);
        panel.setPadding(gap,a.dp(8),gap,gap);panel.setBackgroundColor(Main.WHITE);
        ScrollView scroll=new ScrollView(a);scroll.addView(panel);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(t("锁屏显示检查","Lock screen check"))
            .setView(scroll).setNegativeButton(t("关闭","Close"),null).create();
        a.add(panel,a.txt(publicOn?t("锁屏公开显示已开启","Public readings on"):t("锁屏公开显示已关闭","Public readings off"),16,Main.INK,true),4);
        a.add(panel,a.txt(t("停车后先打开锁屏仪表，再锁屏、亮屏。轻点退出。独立仪表无需悬浮窗权限。","While parked, open the dedicated panel, lock the phone and wake the screen. Tap to exit. No overlay permission needed."),14,Main.MUTED,false),8);
        a.add(panel,a.btn(t("打开锁屏仪表","Open lock display"),true,v->{dialog.dismiss();a.lockDisplay();}),10);
        a.add(panel,a.txt(!enabled?t("应用通知已关闭","App notifications off"):muted?t("悬浮窗通知类别已关闭","Overlay channel off"):t("应用通知已开启","App notifications on"),16,Main.INK,true),18);
        a.add(panel,a.txt(t("普通浮窗被系统遮挡时，可在悬浮窗模式下用通知查看已勾选的速度、电量和电压。需允许锁屏公开显示，旁人也可看到。","When regular overlays are hidden, the overlay notification can show selected speed, charge and voltage. Public readings must be enabled and are visible to others."),14,Main.MUTED,false),6);
        a.add(panel,a.btn(t("检查通知设置","Notification settings"),false,v->{
            dialog.dismiss();
            if(Build.VERSION.SDK_INT>=33&&!a.has(Manifest.permission.POST_NOTIFICATIONS)){
                a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},PermissionFlow.NOTICE);
            }else if(!enabled||channel==null||!a.open(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,"overlay")))a.notificationSettings();
        }),10);
        a.add(panel,a.txt(hint()+" "+t("各版本菜单可能不同，应用不能判断厂商开关的实际状态。","Menus vary. Manufacturer-specific settings cannot be verified here."),14,Main.MUTED,false),14);
        a.add(panel,a.btn(t("系统应用详情","App details"),false,v->{dialog.dismiss();a.details();}),10);
        dialog.show();a.bringForward(dialog);
    }
}

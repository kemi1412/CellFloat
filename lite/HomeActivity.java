package cn.cellfloat.monitor;

import android.widget.LinearLayout;

abstract class HomeActivity extends android.app.Activity {
    void mountDashboard(Main main,LinearLayout root){}
    void dashboardState(int axis,boolean wide,int count){}
    void mountOverlay(Main main,LinearLayout root){}
    void overlayFormat(int index,String name){}
    void mountDevices(Main main,LinearLayout root){}
    void deviceControls(int mode,boolean running,String recent){}
    void deviceReading(String label,String status,boolean pair){}
    boolean hasCompose(){return false;}
    void homeExtras(String detail,boolean busy){}
    boolean composeSettings(Main main, LinearLayout root){return false;}
    boolean composeHome(Main main, LinearLayout root){return false;}
    void updateHome(String status, boolean connected, String[] fields, boolean keep){}
}

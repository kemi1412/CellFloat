package cn.cellfloat.monitor;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Build;
import android.widget.*;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;
import static cn.cellfloat.monitor.Lang.t;

/** Listen only while the navigation dialog is on screen. */
final class NavAccess extends LinearLayout {
    static final int REQUEST=125;
    final Dashboard host;
    final TextView status;
    final Button auth;
    boolean waiting;
    final Runnable timeout=()->{waiting=false;refresh();};
    final Shizuku.OnBinderReceivedListener connected=()->post(this::reset);
    final Shizuku.OnBinderDeadListener disconnected=()->post(this::reset);
    final Shizuku.OnRequestPermissionResultListener result=(code,grant)->{
        if(code==REQUEST)post(this::reset);
    };
    final RideSheet sheet;
    NavAccess(Dashboard a,RideSheet sheet){
        super(a);host=a;setOrientation(VERTICAL);
        this.sheet=sheet;
        status=new TextView(a);status.setTextSize(14);status.setPadding(0,0,0,a.dp(6));addView(status);
        auth=sheet.action(t("重新授权","Request access"),false,v->authorize());
        sheet.add(this,auth);
        Button refresh=sheet.action(t("刷新状态","Refresh status"),false,v->refresh());
        Button manage=sheet.action(t("打开 Shizuku","Open Shizuku"),false,v->manager());
        if(sheet.narrow){sheet.add(this,manage);sheet.add(this,refresh);}
        else {
            LinearLayout row=new LinearLayout(a);
            row.addView(manage,new LayoutParams(0,-2,1));
            LayoutParams lp=new LayoutParams(0,-2,1);lp.leftMargin=a.dp(8);
            row.addView(refresh,lp);sheet.add(this,row);
        }
    }
    static NavGrant read(){
        int sdk=Build.VERSION.SDK_INT;
        if(sdk<30)return NavGrant.UNSUPPORTED;
        try{
            if(!Shizuku.pingBinder())return NavGrant.OFFLINE;
            int version=Shizuku.getVersion();
            if(version<13)return NavGrant.OLD;
            // Query the live service; the client library caches positive grants in this process.
            IShizukuService api=IShizukuService.Stub.asInterface(Shizuku.getBinder());
            boolean granted=api.checkSelfPermission();
            return NavGrant.resolve(sdk,true,version,granted,!granted&&api.shouldShowRequestPermissionRationale());
        }catch(Exception e){return NavGrant.UNKNOWN;}
    }
    void manager(){
        try{
            Intent i=host.getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if(i!=null){host.startActivity(i);return;}
        }catch(RuntimeException ignored){}
        host.say(t("请检查当前用户是否安装了 Shizuku","Check that Shizuku is installed for this user"));
    }
    void reset(){waiting=false;removeCallbacks(timeout);refresh();}
    NavGrant refresh(){
        NavGrant state=read();
        if(state!=NavGrant.ASK){waiting=false;removeCallbacks(timeout);}
        status.setTextColor(sheet.ink);
        status.setText("Shizuku · "+(waiting?t("等待确认授权…","Waiting for access…"):t(state.text,state.en)));
        auth.setText(waiting?t("等待授权结果","Waiting for access"):t("重新授权","Request access"));
        auth.setVisibility(state==NavGrant.ASK?VISIBLE:GONE);
        auth.setEnabled(!waiting);
        return state;
    }
    void authorize(){
        NavGrant state=refresh();
        if(waiting)return;
        if(state==NavGrant.READY){manager();return;}
        if(state==NavGrant.ASK){
            waiting=true;refresh();
            if(!waiting)return;
            postDelayed(timeout,15000);
            try{Shizuku.requestPermission(REQUEST);}
            catch(RuntimeException e){reset();host.say(t("授权请求失败，请检查 Shizuku 服务","Request failed. Check Shizuku."));}
            return;
        }
        if(state==NavGrant.UNSUPPORTED){host.say(t(state.text,state.en));return;}
        new AlertDialog.Builder(host).setTitle(t("Shizuku 授权","Shizuku access")).setMessage(t(state.text+"。返回后会自动检查状态。",state.en+". Access is checked on return."))
            .setPositiveButton(t("打开 Shizuku","Open Shizuku"),(d,i)->manager()).setNegativeButton(android.R.string.cancel,null).show();
    }
    void launch(AlertDialog dialog,boolean test,boolean resume){
        if(refresh()!=NavGrant.READY){authorize();return;}
        dialog.dismiss();
        NavLab.start(host,test?null:NavLaunch.PKG,true,resume);
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        Shizuku.addBinderReceivedListener(connected);
        Shizuku.addBinderDeadListener(disconnected);
        Shizuku.addRequestPermissionResultListener(result);
        refresh();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus&&isAttachedToWindow())refresh();
    }
    @Override protected void onDetachedFromWindow(){
        Shizuku.removeBinderReceivedListener(connected);
        Shizuku.removeBinderDeadListener(disconnected);
        Shizuku.removeRequestPermissionResultListener(result);
        removeCallbacks(timeout);
        super.onDetachedFromWindow();
    }
}

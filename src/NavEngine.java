package cn.cellfloat.monitor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import rikka.shizuku.Shizuku;

/** A single foreground session. All shell IPC runs off the drawing thread. */
final class NavEngine implements ServiceConnection {
    final NavLab panel;
    final Handler main=new Handler(Looper.getMainLooper());
    final HandlerThread thread=new HandlerThread("NavWindow");
    final Handler worker;
    final Shizuku.UserServiceArgs args;
    final int dpi;
    final Surface surface;
    volatile boolean stopped;
    boolean ready,frame;
    int displayId;
    int selected;
    int[] ids;
    String[] labels;
    AlertDialog picker;
    IBinder remote;
    NavEngine(NavLab p,int density){
        panel=p;dpi=density;surface=p.output;
        args=new Shizuku.UserServiceArgs(new ComponentName(p.host,NavBridge.class))
            .processNameSuffix("navwindow").version(137).daemon(false);
        pixels=NavSurface.height(dpi);
        thread.start();worker=new Handler(thread.getLooper());
    }
    void bind(){
        NavGrant state=NavAccess.read();
        if(state!=NavGrant.READY){fail(state.text);return;}
        stage("连接 Shizuku 服务");
        try{Shizuku.bindUserService(args,this);}
        catch(RuntimeException ex){panel.fail("无法绑定增强服务，请检查 Shizuku 授权");}
    }
    void stage(String message){
        if(stopped)return;
        panel.status.setText(message);
        if(panel.compact)panel.loading(message,ready&&frame);
        panel.report(message);
    }
    void fail(String reason){main.post(()->{if(!stopped)panel.fail(reason);});}
    private void entries(Parcel data){
        android.content.pm.PackageManager pm=panel.host.getPackageManager();
        java.util.LinkedHashSet<String> names=new java.util.LinkedHashSet<>();
        Intent primary=pm.getLaunchIntentForPackage(NavLaunch.PKG);
        if(primary!=null&&primary.getComponent()!=null&&NavLaunch.PKG.equals(primary.getComponent().getPackageName()))
            names.add(primary.getComponent().getClassName());
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(NavLaunch.PKG);
        for(android.content.pm.ResolveInfo r:pm.queryIntentActivities(query,0)){
            android.content.pm.ActivityInfo a=r.activityInfo;
            // Keep the alias, since its target may not itself be exported.
            if(a!=null&&a.exported&&a.enabled&&NavLaunch.PKG.equals(a.packageName))names.add(a.name);
            if(names.size()>=3)break;
        }
        data.writeStringArray(names.toArray(new String[0]));
    }
    void output(Surface next){
        if(next==null){
            main.removeCallbacks(fit);fitPending=false;
            gesture.reset();
        }
        worker.post(()->{
            try{if(next==null)cancelRemoteGesture();if(!stopped)send(NavBridge.OUTPUT,null,next);}
            catch(Exception ex){fail("导航画面切换失败 · "+ex.getMessage());}
            finally{if(next!=null)next.release();}
        });
    }
    int send(int op,MotionEvent e)throws Exception{return send(op,e,null);}
    int send(int op,MotionEvent e,Surface next)throws Exception{
        Parcel data=Parcel.obtain(),reply=Parcel.obtain();
        try{
            data.writeInterfaceToken(NavBridge.TOKEN);
            if(op==NavBridge.RESIZE)data.writeInt(requestHeight);
            if(op==NavBridge.OUTPUT){data.writeInt(next==null?0:1);if(next!=null)next.writeToParcel(data,0);}
            if(op==NavBridge.OPEN){surface.writeToParcel(data,0);data.writeInt(dpi);data.writeInt(panel.pkg==null?1:0);}
            if(op==NavBridge.MAP){
                data.writeInt(panel.resume?1:0);
                if(panel.resume)data.writeInt(selected);else entries(data);
            }
            if(e!=null)e.writeToParcel(data,0);
            if(!remote.transact(op,data,reply,0))throw new RemoteException("服务不兼容");
            reply.readException();
            String error=reply.readString();
            if(error!=null)throw new Exception(error);
            int result=reply.readInt();
            if(op==NavBridge.LIST){
                if(result<1||result>100)throw new Exception("未找到主屏高德任务。请在高德开始导航，再从最近任务切回仪表。");
                ids=new int[result];labels=new String[result];
                for(int i=0;i<result;i++){ids[i]=reply.readInt();labels[i]=reply.readString();}
            }
            return result;
        }finally{data.recycle();reply.recycle();}
    }
    public void onServiceConnected(ComponentName name,IBinder service){
        if(stopped||remote!=null)return;
        if(service==null||!service.pingBinder()||NavAccess.read()!=NavGrant.READY){fail("导航服务未就绪，请核对 Shizuku 授权");return;}
        remote=service;stage("导航服务已连接 · 正在建屏");
        worker.post(()->{
            try{
                if(stopped)return;
                int id=send(NavBridge.OPEN,null);
                if(stopped)return;
                main.post(()->stage("独立屏 "+id+(panel.pkg==null?" · 准备触控测试":panel.resume?" · 接续高德":" · 启动高德")));
                if(panel.resume){
                    int count=send(NavBridge.LIST,null);
                    if(stopped)return;
                    if(count>1){main.post(()->choose(id));return;}
                    selected=ids[0];
                }
                if(stopped)return;
                if(panel.pkg!=null)send(NavBridge.MAP,null);
                main.post(()->{
                    if(stopped)return;
                    displayId=id;
                    if(panel.pkg==null){
                        try{panel.showProbe(id);}
                        catch(RuntimeException ex){panel.fail("无法显示触控测试页");return;}
                    }
                    ready=true;show();
                });
            }catch(Exception ex){fail("增强模式 · "+ex.getMessage());}
        });
    }
    void choose(int id){
        if(stopped||panel.host.isFinishing()||panel.host.isDestroyed())return;
        panel.removeCallbacks(panel.timeout);
        stage("发现多个高德任务，请选择原导航窗口");
        picker=new AlertDialog.Builder(panel.host).setTitle("选择高德任务 · 请优先选导航页")
            .setItems(labels,(dialog,index)->{
                if(stopped)return;
                selected=ids[index];
                stage("正在移动高德 #"+selected);
                panel.postDelayed(panel.timeout,18000);
                worker.post(()->{
                    if(stopped)return;
                    try{
                        send(NavBridge.MAP,null);
                        main.post(()->{if(!stopped){displayId=id;ready=true;show();}});
                    }catch(Exception ex){fail("接续失败 · "+ex.getMessage());}
                });
            }).setNegativeButton(android.R.string.cancel,(d,i)->panel.close())
            .setOnCancelListener(d->panel.close()).show();
    }
    public void onServiceDisconnected(ComponentName name){fail("Shizuku 连接已断开");}
    void show(){
        if(!ready||stopped)return;
        queueSize();
        if(!frame){stage("独立屏 "+displayId+" · 等待地图画面");if(panel.compact)panel.checkImage();return;}
        panel.removeCallbacks(panel.timeout);
        stage(panel.pkg==null?"屏 "+displayId+" · 点击圆心或双指触摸":
            panel.resume?"高德 #"+selected+" 已移屏 · 请核对路线":"━   高德地图   ━");
    }
    int pixels,requestHeight;
    boolean resizing;
    final MapGesture gesture=new MapGesture();
    final Matrix inputScale=new Matrix();
    boolean fitPending;
    final Runnable fit=this::resize;
    void queueSize(){
        if(!panel.compact||!ready||stopped)return;
        main.removeCallbacks(fit);main.postDelayed(fit,150);
    }
    void resize(){
        if(gesture.getActive()){fitPending=true;return;}
        if(stopped||resizing||panel.detached||panel.dragging!=null||!panel.screen.isAvailable()||panel.screen.getWidth()<32)return;
        int height=panel.active()?Math.round(NavSurface.width(dpi)*(float)panel.screen.getHeight()/panel.screen.getWidth()):NavSurface.height(dpi);
        if(height==pixels)return;
        resizing=true;requestHeight=height;
        panel.screen.getSurfaceTexture().setDefaultBufferSize(NavSurface.width(dpi),height);
        worker.post(()->{
            if(stopped)return;
            try{send(NavBridge.RESIZE,null);main.post(()->{pixels=height;resizing=false;queueSize();});}
            catch(Exception ex){main.post(()->{
                resizing=false;if(stopped)return;
                if(panel.screen.isAvailable())panel.screen.getSurfaceTexture().setDefaultBufferSize(NavSurface.width(dpi),pixels);
                panel.host.say("系统未调整虚拟屏，暂按窗口高度显示");
            });}
        });
    }
    // Confined to the binder worker. Keep only one event, recycled on end or detach.
    private MotionEvent pendingCancel;
    private void cancelRemoteGesture(){
        if(pendingCancel==null)return;
        try{
            pendingCancel.setAction(MotionEvent.ACTION_CANCEL);
            if(remote!=null)send(NavBridge.TOUCH,pendingCancel);
        }catch(Exception ignored){}finally{pendingCancel.recycle();pendingCancel=null;}
    }
    boolean touch(MotionEvent src){
        int action=src.getActionMasked();
        boolean end=action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL;
        boolean accepted=gesture.accept(action==MotionEvent.ACTION_DOWN,end,
            !resizing&&!stopped&&ready&&frame&&!panel.detached&&panel.screen.getWidth()>0&&panel.screen.getHeight()>0);
        if(!gesture.getActive()&&fitPending){fitPending=false;queueSize();}
        if(!accepted)return true;
        MotionEvent copy=MotionEvent.obtainNoHistory(src);
        if(action==MotionEvent.ACTION_DOWN)inputScale.setScale(NavSurface.scale(NavSurface.width(dpi),panel.screen.getWidth()),NavSurface.scale(pixels,panel.screen.getHeight()));
        copy.transform(inputScale);
        worker.post(()->{
            try{if(!stopped){
                if(action==MotionEvent.ACTION_DOWN)cancelRemoteGesture();
                send(NavBridge.TOUCH,copy);
                if(pendingCancel!=null)pendingCancel.recycle();
                pendingCancel=end?null:copy;
            }}
            catch(Exception ex){fail("触控转发失败 · "+ex.getMessage());}
            finally{if(copy!=pendingCancel)copy.recycle();}
        });
        return true;
    }
    void close(){
        stopped=true;
        main.removeCallbacks(fit);
        if(picker!=null){picker.dismiss();picker=null;}
        worker.post(()->{
            cancelRemoteGesture();
            try{if(remote!=null)send(NavBridge.END,null);}catch(Exception ignored){}
            try{Shizuku.unbindUserService(args,this,true);}catch(RuntimeException ignored){}
            thread.quitSafely();
        });
    }
}

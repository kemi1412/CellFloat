package cn.cellfloat.monitor;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;
import android.Manifest;
import android.content.pm.PackageManager;
import java.util.UUID;

public final class Monitor extends Service {
    static Monitor active; // accessed only on the main looper
    // Pick the language when the UI reads an idle state, including after a locale switch.
    private static String idleZh="等待连接",idleEn="Waiting for connection";
    static String lastMessage(){return Lang.t(idleZh,idleEn);}
    private static void idle(String zh,String en){idleZh=zh;idleEn=en;}
    static final class PairTarget{
        final String address,name;final int protocol;
        PairTarget(String address,String name,int protocol){this.address=address;this.name=name;this.protocol=protocol;}
    }
    static PairTarget pairTarget;
    private boolean needsPairing(int status){
        if(status!=BluetoothGatt.GATT_INSUFFICIENT_AUTHENTICATION&&status!=BluetoothGatt.GATT_INSUFFICIENT_ENCRYPTION)return false;
        pairTarget=new PairTarget(address,name,mode);
        finish("需要蓝牙认证，请到设备页查看配对选项","Bluetooth authentication required. See Devices for pairing.");
        return true;
    }
    static final String STOP="cn.cellfloat.monitor.STOP";
    final Handler h=new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private NotificationManager nm;

    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic tx,rx;
    private Protocol decoder;
    private JkIdentity jkInfo;
    private boolean antRequired;
    private AntLogin ant;
    private byte[] antWrite;
    private JbdAuth jbdAuth;
    private boolean jbdAuthWrite,jbdLoading,jbdChecked,jbdAutomatic,jbdGranted;
    private byte[] jbdPending;
    void dropJbdSecret(){
        if(jbdPending!=null)java.util.Arrays.fill(jbdPending,(byte)0);
        jbdPending=null;
    }
    private boolean jbdReadDenied;
    private int mode,attempt,packets,jbdQueries;
    private long started,ready,last,lastQuery,lastNotify;
    private String address,name,summary,previous;
    private boolean initialized,waitingWrite,remembered;
    private Protocol.Data data;
    private Protocol.Data displayData,early;
    private long earlyAt;
    private boolean firstJkWrite,awaitJkStatus;
    private final Runnable jkStatus=()->{
        if(active==this&&mode==Protocol.JK&&gatt!=null&&last==0&&ready>0&&!waitingWrite)query();
    };
    // Deliver first data on the main looper, independently of the 0.5/0.75/1s UI timers.
    private void changed(){
        Overlay o=Overlay.active;
        if(o!=null&&Modes.allowed(o))o.draw(false);
        Dashboard screen=Dashboard.foreground;
        if(screen!=null&&screen.visible)screen.stage.invalidate();
        Main home=Modes.home;
        if(home!=null&&home.resumed){home.h.removeCallbacks(home.pulse);home.h.post(home.pulse);}
    }
    Telemetry log; String rideKey;
    private RideStats rideStats=new RideStats();
    private LocationManager locations;
    private final ForegroundMode.Source gpsSource=new ForegroundMode.Source();
    private long nextProviderCheck;
    private String travelProvider(boolean enabled){
        return enabled&&hasLocationPermission()?TripSource.availableProvider(locations,true):null;
    }
    private long gpsAt;private boolean speedKnown,locationForeground,trackingLocation;
    private final LocationListener locationListener=new LocationListener(){
        public void onStatusChanged(String provider,int status,Bundle b){}
        public void onProviderEnabled(String provider){}
        public void onProviderDisabled(String provider){
            if(gpsSource.matches(provider)){gpsAt=0;speedKnown=false;rideStats.interruptFix();}
        }
        public void onLocationChanged(Location l){
        if(!trackingLocation||!gpsSource.matches(l.getProvider())||!hasLocationPermission()||!prefs.getBoolean("gpsEnabled",true))return;
        long fix=l.getElapsedRealtimeNanos()/1000000;
        if(!l.hasAccuracy()||!Float.isFinite(l.getAccuracy())||l.getAccuracy()<=0||l.getAccuracy()>35||fix<=gpsAt||!DisplayPolicy.fresh(now(),fix))return;
        boolean measured=l.hasSpeed()&&Float.isFinite(l.getSpeed())&&l.getSpeed()>=0&&l.getSpeed()<50;
        if(!rideStats.onLocation(l.getLatitude(),l.getLongitude(),measured?l.getSpeed()*3.6:Double.NaN,l.getAccuracy(),fix))return;
        gpsAt=fix;speedKnown=measured;
        RideBook.get(Monitor.this).gps(fix,rideStats,measured?l.getSpeed()*3.6:Double.NaN);
        refreshRideData();draw(false,false);
    }};
    private static UUID id(String v){return UUID.fromString("0000"+v+"-0000-1000-8000-00805f9b34fb");}
    static final UUID SERVICE=id("ffe0"),CHAR=id("ffe1"),CCCD=id("2902");
    static UUID service(int mode){return mode==3?id("ff00"):mode==4?id("fff0"):SERVICE;}
    private long now(){return SystemClock.elapsedRealtime();}
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onCreate(){
        super.onCreate();prefs=getSharedPreferences("ui",0);locations=(LocationManager)getSystemService(LOCATION_SERVICE);
        log=new Telemetry(this,prefs);
        nm=getSystemService(NotificationManager.class);
        NotificationChannel ch=new NotificationChannel("status",Lang.t("电池监测","Battery monitor"),NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);nm.createNotificationChannel(ch);
    }
    private Notification notification(String detail){
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),flags);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Monitor.class).setAction(STOP),flags);
        Notification.Builder builder=new Notification.Builder(this,"status").setContentTitle(displayName()+"  ·  "+Protocol.brands[mode]).setContentText(detail)
            .setSmallIcon(R.drawable.notif).setOngoing(true).setShowWhen(false).setOnlyAlertOnce(true).setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE).addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,R.drawable.notif),Lang.t("停止监测","Stop monitoring"),stop).build());
        if(prefs.getBoolean("keyguard",false)){
            Protocol.Data d=current();
            String v=d==null?detail:DisplayPolicy.summary(fields(),15,"   ");
            builder.setPublicVersion(new Notification.Builder(this,"status").setSmallIcon(R.drawable.notif)
                .setContentTitle("BMS Float").setContentText(v).setVisibility(Notification.VISIBILITY_PUBLIC).build());
        }
        return builder.build();
    }
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i==null||STOP.equals(i.getAction())){finish("监测已停止","Stopped");return START_NOT_STICKY;}
        pairTarget=null;persistRide();setGps(false);h.removeCallbacksAndMessages(null);release();
        name=i.getStringExtra("name");address=i.getStringExtra("address");mode=i.getIntExtra("mode",0);remembered=false;
        if(name==null||name.isEmpty())name=Lang.t("保护板","BMS");
        if(mode<0||mode>4||!BluetoothAdapter.checkBluetoothAddress(address)){finish("设备地址无效","Invalid address");return START_NOT_STICKY;}
        antRequired=mode==Protocol.ANT&&i.getBooleanExtra("ant.level1",false);
        rideKey="ride."+mode+address;
        RideBook.get(this).select(rideKey,name);
        rideStats=new RideStats();
        if(!prefs.contains(rideKey)&&prefs.contains("rideStats.v1")){
            DeviceStore.Device recent=new DeviceStore(this).last();
            if(matches(recent))prefs.edit().putString(rideKey,prefs.getString("rideStats.v1","1")).remove("rideStats.v1").apply();
        }
        rideStats.restore(prefs.getString(rideKey,"1"));log.select(rideKey);
        try{
            Notification connecting=notification(Lang.t("正在连接","Connecting"));
            if(Build.VERSION.SDK_INT>=29){
                boolean wants=prefs.getBoolean("gpsEnabled",true)&&hasLocationPermission()
                    &&TripSource.availableProvider(locations,true)!=null;
                locationForeground=ForegroundMode.start(ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,wants,types->startForeground(42,connecting,types));
            }else{startForeground(42,connecting);locationForeground=true;}
        }
        catch(RuntimeException e){finish("无法启动后台服务，请检查附近设备权限","Check Nearby devices permission");return START_NOT_STICKY;}
        jkInfo=null;active=this;attempt=0;connect();return START_NOT_STICKY;
    }
    private void finish(String zh,String en){RideBook.get(this).select("gps",null);idle(zh,en);active=null;persistRide();setGps(false);h.removeCallbacksAndMessages(null);release();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    @Override public void onDestroy(){if(active==this){RideBook.get(this).select("gps",null);active=null;idle("监测已停止","Stopped");}persistRide();setGps(false);h.removeCallbacksAndMessages(null);release();log.close();super.onDestroy();}
    @Override public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(active==this)resetBar();}
    private void release(){
        firstJkWrite=awaitJkStatus=false;h.removeCallbacks(jkStatus);early=null;earlyAt=0;discovering=null;
        eraseAntWrite();
        if(ant!=null){ant.close();ant=null;}
        dropJbdSecret();jbdLoading=jbdChecked=jbdAutomatic=jbdGranted=false;
        jbdAuthWrite=false;if(jbdAuth!=null){jbdAuth.close();jbdAuth=null;}
        BluetoothGatt old=gatt;gatt=null;tx=null;rx=null;data=displayData=null;last=ready=lastQuery=0;initialized=waitingWrite=false;
        if(old!=null){try{old.disconnect();}catch(RuntimeException ignored){}try{old.close();}catch(RuntimeException ignored){}}
    }
    private void retry(String msg){
        if(active!=this)return;
        if(ant!=null){finish("只读验证中断，请检查连接后重试","Read-only verification interrupted. Reconnect manually.");return;}
        if(jbdAuth!=null){finish("嘉佰达密码验证中断，请检查连接后重新输入","JBD password check was interrupted. Reconnect and enter it again.");return;}
        h.removeCallbacksAndMessages(null);release();int delay=attempt==0?5:attempt==1?10:30;attempt++;
        status(msg+" · "+delay+Lang.t(" 秒后重连"," s until retry"));h.postDelayed(this::connect,delay*1000L);
    }
    private void connect(){
        if(active!=this)return;
        try{
            BluetoothAdapter adapter=getSystemService(BluetoothManager.class).getAdapter();
            if(adapter==null||!adapter.isEnabled()){retry(Lang.t("蓝牙未开启","Bluetooth off"));return;}
            jkInfo=mode==Protocol.JK?new JkIdentity():null;
            started=now();decoder=new Protocol(mode,this::now);packets=0;jbdQueries=0;jbdReadDenied=false;status(Lang.t("正在连接","Connecting"));
            gatt=adapter.getRemoteDevice(address).connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);
            if(gatt==null){retry(Lang.t("无法建立连接","Connection failed"));return;}
            h.postDelayed(tick,500);
        }catch(SecurityException e){finish("请允许附近设备权限","Allow Nearby devices");}catch(RuntimeException e){retry(Lang.t("蓝牙连接失败","Bluetooth connection failed"));}
    }
    private void post(BluetoothGatt g,Runnable task){
        h.post(()->{if(active!=this||gatt!=g)return;
            try{task.run();}catch(SecurityException ex){finish("附近设备权限已关闭","Permission revoked");}catch(RuntimeException ex){retry(Lang.t("蓝牙通信异常","Bluetooth error"));}
        });
    }
    private BluetoothGatt discovering;
    private void discover(BluetoothGatt g){
        if(discovering==g)return;
        discovering=g;status(Lang.t("查找蓝牙服务","Discovering services"));if(!g.discoverServices())retry(Lang.t("无法发现服务","Discovery failed"));
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int code,int state){post(g,()->{
            if(code!=0||state==BluetoothProfile.STATE_DISCONNECTED){retry(Lang.t("连接断开 (","Disconnected (")+code+")");return;}
            if(state==BluetoothProfile.STATE_CONNECTED){
                status(Lang.t("协商蓝牙数据包大小","Negotiating packet size"));
                if(!g.requestMtu(512))discover(g);
                else h.postDelayed(()->post(g,()->discover(g)),2200);
            }
        });}
        @Override public void onMtuChanged(BluetoothGatt g,int mtu,int code){post(g,()->discover(g));}
        @Override public void onServicesDiscovered(BluetoothGatt g,int code){post(g,()->{
            BluetoothGattService service=g.getService(service(mode));
            if(code!=0){retry(Lang.t("服务发现失败 (","Discovery failed (")+code+")");return;}
            if(service==null){finish("未找到 BLE 服务，请确认型号和设备","Missing service. Check model.");return;}
            for(BluetoothGattCharacteristic c:service.getCharacteristics()){
                UUID read=mode==3?id("ff01"):mode==4?id("fff1"):CHAR;
                UUID write=mode==3?id("ff02"):mode==4?id("fff2"):CHAR;
                int prop=c.getProperties();
                if(read.equals(c.getUuid())&&(prop&(BluetoothGattCharacteristic.PROPERTY_NOTIFY|BluetoothGattCharacteristic.PROPERTY_INDICATE))!=0)rx=c;
                if(write.equals(c.getUuid())&&tx==null&&(prop&(BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE|BluetoothGattCharacteristic.PROPERTY_WRITE))!=0)tx=c;
            }
            if(tx==null||rx==null){finish("缺少 BLE 读数通道，此型号暂不支持","Unsupported BLE channels");return;}
            if(!g.setCharacteristicNotification(rx,true)){retry(Lang.t("无法监听数据","Cannot listen"));return;}
            BluetoothGattDescriptor cccd=rx.getDescriptor(CCCD);
            if(cccd==null){begin();return;}
            cccd.setValue((rx.getProperties()&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE);
            if(!g.writeDescriptor(cccd))retry(Lang.t("无法订阅数据","Cannot subscribe"));
        });}
        @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int code){post(g,()->{
            if(needsPairing(code))return;
            if(code!=0)retry(Lang.t("订阅失败 (","Subscription error (")+code+")");else begin();
        });}
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int code){post(g,()->{
            if(c!=tx)return;
            if(jbdAuthWrite){
                jbdAuthWrite=false;
                if(needsPairing(code))return;
                if(code!=0&&jbdAuth!=null)jbdAuthFailed("嘉佰达认证帧发送失败","JBD authentication write failed");
                return;
            }
            boolean completed=waitingWrite;waitingWrite=false;if(needsPairing(code))return;
            if(ant!=null){
                if(antWrite==null)return;
                eraseAntWrite();
                if(code!=0){antWriteFailed();return;}
                ant.written(now());checkAnt();return;
            }
            if(code==0&&completed&&mode==Protocol.JK&&firstJkWrite&&last==0){
                firstJkWrite=false;awaitJkStatus=true;
                h.postDelayed(jkStatus,jkInfo!=null&&jkInfo.identified()?0:350);
            }
            if(code!=0)retry(Lang.t("查询失败 (","Query failed (")+code+")");
        });}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){byte[] bytes=c.getValue();if(bytes!=null)receive(g,c,bytes.clone());}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){receive(g,c,value);}
    };
    private void receive(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] bytes){
        post(g,()->{
            if(c!=rx||bytes==null)return;
            if(mode==Protocol.JBD&&jbdAuth!=null){
                jbdAuthWrite=false;
                byte[] next=jbdAuth.receive(bytes,now());
                if(next!=null)sendJbdAuth(next);
                if(jbdAuth!=null&&jbdAuth.state(now())==JbdAuth.State.ENTRY)requestJbd();
                checkJbdAuth();
                return;
            }
            if(antRequired&&ready==0){
                if(ant!=null){ant.receive(bytes,now());checkAnt();}
                return;
            }
            if(jkInfo!=null&&!jkInfo.identified()){
                jkInfo.feed(bytes);
                if(jkInfo.identified()&&awaitJkStatus&&!waitingWrite&&last==0){
                    h.removeCallbacks(jkStatus);h.post(jkStatus);
                }
            }
            packets++;
            Protocol.Data d=decoder.feed(bytes);
            if(mode==Protocol.JBD&&decoder.accessDenied&&!jbdReadDenied){
                jbdReadDenied=true;
                status(Lang.t("嘉佰达拒绝当前只读查询，请核对型号和固件认证等级","JBD rejected this read-only query. Check model and firmware access level"));
            }
            if(d!=null)publish(d,mode==Protocol.JBD||mode==Protocol.DALY?decoder.measuredAt():now());
            else if(last==0&&early==null&&(mode==Protocol.JBD||mode==Protocol.DALY)){
                early=decoder.baseReading();
                if(early!=null){
                    earlyAt=decoder.measuredAt();
                    summary=Lang.t("已收到基础读数 · 等待单体信息","Pack readings · Waiting for cells");
                    changed();
                }
            }
        });
    }
    private void publish(Protocol.Data d,long received){
        if(received<=0||received<last||now()-received>5000)return;
        if(mode==Protocol.JBD&&jbdGranted&&jbdPending!=null){
            JbdVault.save(getApplicationContext(),address,jbdPending);jbdPending=null;
        }
        boolean becameLive=data==null||current()==null;
        early=null;h.removeCallbacks(jkStatus);awaitJkStatus=false;
        if(!remembered){
            new DeviceStore(this).connected(mode,address,name);
            if(mode==Protocol.ANT){
                SharedPreferences.Editor edit=prefs.edit();
                if(antRequired)edit.putBoolean(AntLogin.key(address),true);
                else edit.remove(AntLogin.key(address));
                edit.apply();
            }
            remembered=true;
        }
        data=d;last=received;log.record(d,last,speedKnown&&DisplayPolicy.fresh(now(),gpsAt)?rideStats.snapshot(now()).speedKmh:Double.NaN);RideBook.get(this).board(d,last);
        rideStats.onBms(d.remainingAh,d.ma/1000.0,d.mv/1000.0,last);
        refreshRideData();persistRide();attempt=0;
        String cells=d.count>0?d.count+Lang.t(" 串 · ","S · "):"";
        boolean partial=d.delta<0||d.count==0;
        summary=(partial?Lang.t("部分读数 · ","Partial · "):Lang.t("实时 · ","Live · "))+cells+d.layout;
        if(becameLive)changed();
        draw(false,becameLive);
    }
    private void begin(){
        if(ready!=0||ant!=null)return;
        if(antRequired){
            ant=new AntLogin(now());
            status(Lang.t("请回到应用输入蚂蚁一级密码","Open the app for ANT read-only access"));
        }else startReading();
    }
    private byte[] jbdAddress(){
        byte[] result=new byte[6];String[] parts=address.split(":");
        if(parts.length!=6)throw new IllegalArgumentException("Invalid BLE address");
        for(int i=0;i<6;i++)result[i]=(byte)Integer.parseInt(parts[i],16);
        return result;
    }
    private void probeJbdPassword(){
        if(mode!=Protocol.JBD||jbdAuth!=null||active!=this)return;
        try{
            jbdLoading=jbdChecked=jbdAutomatic=jbdGranted=false;dropJbdSecret();
            jbdAuth=new JbdAuth(jbdAddress(),now());
            status(Lang.t("正在检查嘉佰达只读访问","Checking JBD read-only access"));
            sendJbdAuth(jbdAuth.start(now()));
        }catch(RuntimeException ex){jbdAuthFailed("无法开始嘉佰达认证","Could not start JBD authentication");}
    }
    private void sendJbdAuth(byte[] frame){
        if(frame==null||jbdAuth==null||gatt==null||tx==null){if(frame!=null)java.util.Arrays.fill(frame,(byte)0);return;}
        try{
            int writeType=(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0?
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT:BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
            boolean sent;
            jbdAuthWrite=true;
            if(Build.VERSION.SDK_INT>=33)sent=gatt.writeCharacteristic(tx,frame,writeType)==BluetoothStatusCodes.SUCCESS;
            else{tx.setWriteType(writeType);sent=tx.setValue(frame)&&gatt.writeCharacteristic(tx);}
            java.util.Arrays.fill(frame,(byte)0);
            if(!sent){jbdAuthWrite=false;jbdAuthFailed("嘉佰达认证帧未发送","JBD authentication frame was not sent");}
            else status(Lang.t("等待嘉佰达只读验证","Waiting for JBD read-only verification"));
        }catch(SecurityException e){java.util.Arrays.fill(frame,(byte)0);jbdAuthWrite=false;finish("附近设备权限已关闭","Permission revoked");}
        catch(RuntimeException e){java.util.Arrays.fill(frame,(byte)0);jbdAuthWrite=false;jbdAuthFailed("嘉佰达认证帧发送失败","JBD authentication write failed");}
    }
    private void requestJbd(){
        if(jbdChecked)return;
        jbdChecked=true;
        if(!JbdVault.has(this,address)){
            status(Lang.t("请回到应用输入嘉佰达只读密码","Open the app to enter the JBD read-only password"));return;
        }
        JbdAuth session=jbdAuth;
        jbdLoading=true;
        status(Lang.t("正在使用已记住的嘉佰达密码验证","Verifying saved JBD password"));
        JbdVault.read(getApplicationContext(),address,chars->{
            if(active!=this||jbdAuth!=session)return;
            jbdLoading=false;
            if(awaitingJbd()!=session)return;
            if(chars==null){
                status(Lang.t("请重新输入嘉佰达只读密码","Re-enter the JBD read-only password"));return;
            }
            jbdAutomatic=true;
            submitJbd(session,java.nio.CharBuffer.wrap(chars),false);
        });
    }
    String jbdAddressLabel(){return address;}
    JbdAuth awaitingJbd(){
        return !jbdLoading&&active==this&&gatt!=null&&jbdAuth!=null&&jbdAuth.state(now())==JbdAuth.State.ENTRY?jbdAuth:null;
    }
    void submitJbd(JbdAuth prompt,CharSequence value,boolean remember){
        if(prompt==null||prompt!=awaitingJbd())return;
        byte[] next=jbdAuth.submit(value,now());
        if(next==null){checkJbdAuth();return;}
        if(remember){
            jbdPending=new byte[6];
            for(int i=0;i<6;i++)jbdPending[i]=(byte)value.charAt(i);
        }else if(!jbdAutomatic&&JbdVault.has(this,address))JbdVault.forget(this,address);
        sendJbdAuth(next);
    }
    void cancelJbd(JbdAuth prompt){if(prompt!=null&&prompt==awaitingJbd())finish("已取消嘉佰达只读验证","JBD read-only verification cancelled");}
    private void checkJbdAuth(){
        if(jbdAuth==null)return;
        switch(jbdAuth.state(now())){
            case EXPIRED:jbdAuthFailed("嘉佰达验证超时，请确认型号和密码","JBD authentication timed out. Check model and password.");break;
            case DENIED:
                if(jbdAutomatic){
                    JbdVault.forget(this,address);
                    jbdAuthFailed("已记住的嘉佰达密码被拒绝，已清除，请重新连接输入","Saved JBD password rejected and cleared. Reconnect to enter it again.");break;
                }
                jbdAuthFailed("嘉佰达未接受只读认证，请核对型号、固件和密码","JBD did not accept read-only authentication. Check model, firmware and password.");break;
            case BAD_FRAME:jbdAuthFailed("嘉佰达认证响应校验失败","JBD authentication response checksum failed");break;
            case GRANTED:
                jbdGranted=true;jbdAuth.close();jbdAuth=null;jbdAuthWrite=false;jbdQueries=0;startReading();break;
            default:break;
        }
    }
    private void jbdAuthFailed(String zh,String en){if(jbdAuth!=null){jbdAuth.close();jbdAuth=null;}jbdAuthWrite=false;finish(zh,en);}
    String antAddress(){return address;}
    AntLogin awaitingAnt(){
        return active==this&&gatt!=null&&ant!=null&&ant.state(now())==AntLogin.State.ENTRY?ant:null;
    }
    void cancelAnt(AntLogin prompt){
        if(prompt!=null&&prompt==awaitingAnt())finish("已取消只读验证","Read-only verification cancelled");
    }
    void submitAnt(AntLogin prompt,CharSequence value){
        if(prompt==null||prompt!=awaitingAnt())return;
        antWrite=ant.submit(value,now());
        if(antWrite==null){checkAnt();return;}
        try{
            int writeType=(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)!=0?
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT:BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
            boolean sent;
            if(Build.VERSION.SDK_INT>=33)sent=gatt.writeCharacteristic(tx,antWrite,writeType)==BluetoothStatusCodes.SUCCESS;
            else{
                tx.setWriteType(writeType);
                sent=tx.setValue(antWrite)&&gatt.writeCharacteristic(tx);
            }
            if(!sent){antWriteFailed();return;}
            status(Lang.t("等待蚂蚁只读验证结果","Waiting for ANT verification"));
        }catch(SecurityException e){finish("附近设备权限已关闭","Permission revoked");}
        catch(RuntimeException e){antWriteFailed();}
    }
    private void eraseAntWrite(){
        if(antWrite==null)return;
        java.util.Arrays.fill(antWrite,(byte)0);
        if(tx!=null&&Build.VERSION.SDK_INT<33&&tx.getValue()==antWrite)tx.setValue(new byte[0]);
        antWrite=null;
    }
    private void antWriteFailed(){finish("只读验证未发出，请检查蓝牙","Verification write failed. Check Bluetooth.");}
    private void checkAnt(){
        switch(ant.state(now())){
            case EXPIRED:finish("只读验证超时，请确认型号后重连","Verification timed out. Check model before reconnecting.");break;
            case DENIED:finish("未获一级只读权限，请核对型号和密码","Level 1 access not granted. Check model and password.");break;
            case BAD_FRAME:finish("只读验证回复无效，请核对协议","Invalid verification reply. Check protocol.");break;
            case GRANTED:ant.close();ant=null;startReading();break;
            default:break;
        }
    }
    private void startReading(){
        ready=now();summary=Lang.t("已连接，等待读数","Connected, awaiting data");
        query();
        if(active==this&&ready!=0)setGps(prefs.getBoolean("gpsEnabled",true));
    }
    private void query(){
        if(waitingWrite||ready==0||ant!=null||jbdAuth!=null)return;
        if(mode==Protocol.JBD&&last==0&&packets==0&&!jbdGranted&&jbdQueries>=3){probeJbdPassword();return;}
        try{
            h.removeCallbacks(jkStatus);awaitJkStatus=false;
            firstJkWrite=mode==Protocol.JK&&!initialized;
            Protocol.Data pending=decoder.endCycle();
            if(pending!=null)publish(pending,decoder.measuredAt());
            boolean noReply=(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0;
            tx.setWriteType(noReply?BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE:BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            tx.setValue(decoder.next(!initialized));initialized=true;lastQuery=now();waitingWrite=true;
            if(!gatt.writeCharacteristic(tx))retry(Lang.t("状态查询未发出","Query not sent"));
            else if(mode==Protocol.JBD&&last==0&&packets==0)jbdQueries++;
        }catch(SecurityException e){finish("请允许附近设备权限","Allow Nearby devices");}catch(RuntimeException e){retry(Lang.t("查询中断","Query interrupted"));}
    }
    String jkLabel(){return jkInfo==null?"":jkInfo.label(Lang.en);}
    private String waitingForReadings(boolean timeout){
        if(jkInfo!=null&&jkInfo.identified())return Lang.t("已识别极空，暂无电池读数。请核对 JK02 型号及连接方式",
                "JK identified, no readings yet. Check JK02 support and pairing.");
        if(packets==0)return Lang.t("暂无回应，请核对协议","No response. Check protocol.");
        return timeout?Lang.t("未收到有效状态帧","No valid frame"):Lang.t("等待有效数据","Waiting for valid data");
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(active!=Monitor.this||gatt==null)return;
        long t=now();
        if(ant!=null)checkAnt();
        if(jbdAuth!=null)checkJbdAuth();
        if(ant==null&&jbdAuth==null&&ready==0){if(t-started>18000){retry(Lang.t("连接超时","Connection timeout"));return;}}
        else if(ant==null&&jbdAuth==null){
            if(t>=nextProviderCheck){
                nextProviderCheck=t+2000;
                boolean enabled=prefs.getBoolean("gpsEnabled",true);
                String provider=travelProvider(enabled);
                if(gpsSource.changed(provider)){
                    gpsAt=0;speedKnown=false;rideStats.interruptFix();
                    subscribeGps(provider);
                }
            }
            long age=t-(last==0?ready:last);
            if(age>15000){retry(last!=0?Lang.t("数据已中断","Data interrupted"):waitingForReadings(true));return;}
            if(data!=null&&age>5000){data=null;status(Lang.t("数据已过期","Stale data"));}
            if(last==0&&age>5000&&summary.startsWith(Lang.t("已连接","Connected")))status(waitingForReadings(false));
            if(t-lastQuery>=(mode==4?400:1000)&&(mode!=Protocol.JK||age>=3000||last==0&&t-ready<2000))query();
            if(data!=null){refreshRideData();persistRide();if(now()-lastNotify>1000)draw(false,false);}
        }
        if(gatt!=null)h.postDelayed(this,500);
    }};
    boolean ownsGps(){return trackingLocation;}
    Protocol.Data current(){
        if(data==null&&early!=null&&now()-earlyAt<4000)return early;
        return data!=null&&now()-last<=5000?displayData:null;
    }
    private boolean hasLocationPermission(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    String[] fields(){
        Protocol.Data d=current();
        boolean fresh=hasLocationPermission()&&prefs.getBoolean("gpsEnabled",true)&&DisplayPolicy.fresh(now(),gpsAt);
        return DisplayPolicy.readings(d,d==null?null:new String[]{speedKnown?d.value(8):null,d.value(9),d.value(10)},fresh);
    }
    void setGps(boolean enabled){
        String provider=travelProvider(enabled);
        if(gpsSource.changed(provider)){
            gpsAt=0;speedKnown=false;rideStats.interruptFix();
        }
        subscribeGps(provider);
    }
    private void subscribeGps(String provider){
        trackingLocation=false;
        if(locations!=null)try{locations.removeUpdates(locationListener);}catch(RuntimeException ignored){}
        if(provider!=null)try{
            if(Build.VERSION.SDK_INT>=29&&!locationForeground){
                startForeground(42,notification(Lang.t("GPS行程记录中","Recording trip")),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE|ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
                locationForeground=true;
            }
            boolean gps=LocationManager.GPS_PROVIDER.equals(provider);
            locations.requestLocationUpdates(provider,gps?1000:1500,gps?3f:5f,locationListener,Looper.getMainLooper());
            trackingLocation=true;
        }catch(RuntimeException ignored){
            // The OS can decline GPS while the app is in the background. BLE remains usable.
        }
        if(!trackingLocation){gpsAt=0;speedKnown=false;rideStats.interruptFix();}
        if(active==this)draw(false,true);
    }
    private void refreshRideData(){Protocol.Data d=data;if(d==null)return;RideStats.Snapshot r=rideStats.snapshot(now());displayData=d.withRide(r.speedKmh,r.tripKm,r.currentRateAhKm,r.rangeKm,r.tripSeconds);}
    private void persistRide(){if(rideKey!=null)prefs.edit().putString(rideKey,rideStats.serialize()).apply();}
    boolean matches(DeviceStore.Device d){return d!=null&&mode==d.mode&&address.equalsIgnoreCase(d.mac);}
    String displayName(){DeviceStore.Device d=new DeviceStore(this).find(mode,address);return d==null?name:d.title();}
    String detail(){return displayName()+"  ·  "+summary+(Overlay.active!=null&&Overlay.active.bar.failed?Lang.t("\n系统未允许显示悬浮窗"," · Overlay permission needed"):"");}
    private void status(String text){summary=text;draw(false,true);}
    String consumption(){return rideStats.consumption();}

    void resetBar(){refresh();}
    void refresh(){draw(true,true);}
    private void draw(boolean restyle,boolean immediate){
        if(active!=this)return;
        Protocol.Data d=current();int mask=prefs.getInt("group."+prefs.getInt("activeGroup",0)+".mask",prefs.getInt("mask",2047));
        String text=d==null?summary:mask==0?Lang.t("监测中 · 浮窗项目均已关闭","Monitoring · All fields off"):DisplayPolicy.summary(fields(),mask,"   ");
        if(text.isEmpty())text=summary;
        if(log.warning.length()>0&&d!=null)text=log.warning+" · "+text;

        if((immediate||now()-lastNotify>=1000)&&(!text.equals(previous)||immediate)){
            previous=text;lastNotify=now();try{nm.notify(42,notification(text));}catch(SecurityException ignored){}
        }
    }
}

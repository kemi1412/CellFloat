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
    static String lastMessage="等待连接";
    static final String STOP="cn.cellfloat.monitor.STOP";
    final Handler h=new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private NotificationManager nm;
    private FloatBar bar;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic tx,rx;
    private Protocol decoder;
    private int mode,attempt,packets;
    private long started,ready,last,lastQuery,lastNotify;
    private String address,name,summary,previous;
    private boolean initialized,waitingWrite,remembered;
    private Protocol.Data data;
    private Protocol.Data displayData;
    private RideStats rideStats=new RideStats();
    private LocationManager locations;
    private final LocationListener locationListener=new LocationListener(){@Override public void onLocationChanged(Location l){
        rideStats.onLocation(l.getLatitude(),l.getLongitude(),l.hasSpeed()?l.getSpeed()*3.6:0,l.hasAccuracy()?l.getAccuracy():999,SystemClock.elapsedRealtime());
        refreshRideData();draw(false,false);
    }};
    private static UUID id(String v){return UUID.fromString("0000"+v+"-0000-1000-8000-00805f9b34fb");}
    static final UUID SERVICE=id("ffe0"),CHAR=id("ffe1"),CCCD=id("2902");
    private long now(){return SystemClock.elapsedRealtime();}
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onCreate(){
        super.onCreate();prefs=getSharedPreferences("ui",0);bar=new FloatBar(this);locations=(LocationManager)getSystemService(LOCATION_SERVICE);
        rideStats.restore(prefs.getString("rideStats.v1","1"));
        nm=getSystemService(NotificationManager.class);
        NotificationChannel ch=new NotificationChannel("status","电池监测",NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);nm.createNotificationChannel(ch);
    }
    private Notification notification(String detail){
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),flags);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Monitor.class).setAction(STOP),flags);
        return new Notification.Builder(this,"status").setContentTitle(displayName()+"  ·  "+Protocol.brands[mode]).setContentText(detail)
            .setSmallIcon(R.drawable.notif).setOngoing(true).setShowWhen(false).setOnlyAlertOnce(true).setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE).addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,R.drawable.notif),"停止监测",stop).build()).build();
    }
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i==null||STOP.equals(i.getAction())){finish("监测已停止");return START_NOT_STICKY;}
        h.removeCallbacksAndMessages(null);release();
        name=i.getStringExtra("name");address=i.getStringExtra("address");mode=i.getIntExtra("mode",0);remembered=false;
        if(name==null||name.isEmpty())name="保护板";
        if(mode<0||mode>2||!BluetoothAdapter.checkBluetoothAddress(address)){finish("设备地址无效");return START_NOT_STICKY;}
        try{if(Build.VERSION.SDK_INT>=29){int types=ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE;if(prefs.getBoolean("gpsEnabled",true)&&hasLocationPermission())types|=ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;startForeground(42,notification("正在连接"),types);}else startForeground(42,notification("正在连接"));}
        catch(RuntimeException e){finish("无法启动后台服务，请检查附近设备权限");return START_NOT_STICKY;}
        active=this;attempt=0;connect();return START_NOT_STICKY;
    }
    private void finish(String msg){lastMessage=msg;active=null;persistRide();setGps(false);h.removeCallbacksAndMessages(null);release();bar.hide();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    @Override public void onDestroy(){if(active==this){active=null;lastMessage="监测已停止";}persistRide();setGps(false);h.removeCallbacksAndMessages(null);release();bar.hide();super.onDestroy();}
    @Override public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(active==this){bar.hide();refresh();}}
    private void release(){
        BluetoothGatt old=gatt;gatt=null;tx=null;rx=null;data=null;last=ready=lastQuery=0;initialized=waitingWrite=false;
        if(old!=null){try{old.disconnect();}catch(RuntimeException ignored){}try{old.close();}catch(RuntimeException ignored){}}
    }
    private void retry(String msg){
        if(active!=this)return;
        h.removeCallbacksAndMessages(null);release();int delay=attempt==0?5:attempt==1?10:30;attempt++;
        status(msg+" · "+delay+" 秒后重连");h.postDelayed(this::connect,delay*1000L);
    }
    private void connect(){
        if(active!=this)return;
        try{
            BluetoothAdapter adapter=getSystemService(BluetoothManager.class).getAdapter();
            if(adapter==null||!adapter.isEnabled()){retry("蓝牙未开启");return;}
            started=now();decoder=new Protocol(mode);packets=0;status("正在连接");
            gatt=adapter.getRemoteDevice(address).connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);
            if(gatt==null){retry("无法建立连接");return;}
            h.postDelayed(tick,500);
        }catch(SecurityException e){finish("请允许附近设备权限");}catch(RuntimeException e){retry("蓝牙连接失败");}
    }
    private void post(BluetoothGatt g,Runnable task){
        h.post(()->{if(active!=this||gatt!=g)return;
            try{task.run();}catch(SecurityException ex){finish("附近设备权限已关闭");}catch(RuntimeException ex){retry("蓝牙通信异常");}
        });
    }
    private BluetoothGatt discovering;
    private void discover(BluetoothGatt g){
        if(discovering==g)return;
        discovering=g;status("查找蓝牙服务");if(!g.discoverServices())retry("无法发现服务");
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int code,int state){post(g,()->{
            if(code!=0||state==BluetoothProfile.STATE_DISCONNECTED){retry("连接断开 ("+code+")");return;}
            if(state==BluetoothProfile.STATE_CONNECTED){
                status("协商蓝牙数据包大小");
                if(!g.requestMtu(512))discover(g);
                else h.postDelayed(()->post(g,()->discover(g)),2200);
            }
        });}
        @Override public void onMtuChanged(BluetoothGatt g,int mtu,int code){post(g,()->discover(g));}
        @Override public void onServicesDiscovered(BluetoothGatt g,int code){post(g,()->{
            BluetoothGattService service=g.getService(SERVICE);
            if(code!=0){retry("服务发现失败 ("+code+")");return;}
            if(service==null){finish("未找到 FFE0 服务，请确认型号和设备");return;}
            for(BluetoothGattCharacteristic c:service.getCharacteristics()){
                if(!CHAR.equals(c.getUuid()))continue;
                int prop=c.getProperties();
                if((prop&(BluetoothGattCharacteristic.PROPERTY_NOTIFY|BluetoothGattCharacteristic.PROPERTY_INDICATE))!=0)rx=c;
                if(tx==null&&(prop&(BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE|BluetoothGattCharacteristic.PROPERTY_WRITE))!=0)tx=c;
            }
            if(tx==null||rx==null){finish("缺少 FFE1 读数通道，此型号暂不支持");return;}
            if(!g.setCharacteristicNotification(rx,true)){retry("无法监听数据");return;}
            BluetoothGattDescriptor cccd=rx.getDescriptor(CCCD);
            if(cccd==null){begin();return;}
            cccd.setValue((rx.getProperties()&BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0?BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE:BluetoothGattDescriptor.ENABLE_INDICATION_VALUE);
            if(!g.writeDescriptor(cccd))retry("无法订阅数据");
        });}
        @Override public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int code){post(g,()->{
            if(code!=0)retry("订阅失败 ("+code+")");else begin();
        });}
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int code){post(g,()->{
            waitingWrite=false;if(code!=0)retry("查询失败 ("+code+")");
        });}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){byte[] bytes=c.getValue();if(bytes!=null)receive(g,c,bytes.clone());}
        @Override public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value){receive(g,c,value);}
    };
    private void receive(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] bytes){
        post(g,()->{
            if(c!=rx||bytes==null)return;packets++;
            Protocol.Data d=decoder.feed(bytes);if(d==null)return;
            boolean becameLive=current()==null;
            if(!remembered){new DeviceStore(this).connected(mode,address,name);remembered=true;}
            data=d;last=now();rideStats.onBms(Double.isFinite(d.remainingAh)?d.remainingAh:Double.NaN,d.ma/1000.0,d.mv/1000.0,last);refreshRideData();persistRide();attempt=0;summary="实时 · "+d.count+" 串 · "+d.layout;draw(false,becameLive);
        });
    }
    private void begin(){ready=now();status("已连接，等待读数");setGps(prefs.getBoolean("gpsEnabled",true));query();}
    private void query(){
        if(waitingWrite)return;
        try{
            boolean noReply=(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0;
            tx.setWriteType(noReply?BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE:BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            tx.setValue(Protocol.request(mode,!initialized));initialized=true;lastQuery=now();waitingWrite=true;
            if(!gatt.writeCharacteristic(tx))retry("状态查询未发出");
        }catch(SecurityException e){finish("请允许附近设备权限");}catch(RuntimeException e){retry("查询中断");}
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(active!=Monitor.this||gatt==null)return;
        long t=now();
        if(ready==0){if(t-started>18000){retry("连接超时");return;}}
        else{
            long age=t-(last==0?ready:last);
            if(age>15000){retry(last!=0?"数据已中断":packets==0?"无回应，请核对协议":"未收到有效状态帧");return;}
            if(data!=null&&age>5000){data=null;status("数据已过期");}
            if(last==0&&age>5000&&summary.startsWith("已连接"))status(packets==0?"暂无回应，请核对协议":"等待有效数据");
            if(t-lastQuery>=1000&&(mode!=Protocol.JK||age>=3000||last==0&&t-ready<2000))query();
            if(data!=null){refreshRideData();persistRide();if(now()-lastNotify>1000)draw(false,false);}
        }
        if(gatt!=null)h.postDelayed(this,500);
    }};
    Protocol.Data current(){return now()-last<=5000?displayData:null;}
    private boolean hasLocationPermission(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    void setGps(boolean enabled){
        if(locations==null)return;try{locations.removeUpdates(locationListener);}catch(RuntimeException ignored){}
        if(!enabled||!hasLocationPermission()){summary=enabled?"等待GPS定位权限":"GPS行程已关闭";if(active==this)draw(false,true);return;}
        if(Build.VERSION.SDK_INT>=29){try{startForeground(42,notification("GPS行程记录中"),ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE|ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);}catch(RuntimeException ignored){}}
        try{if(locations.isProviderEnabled(LocationManager.GPS_PROVIDER))locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,3f,locationListener,Looper.getMainLooper());
            else if(locations.isProviderEnabled(LocationManager.NETWORK_PROVIDER))locations.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,1500,5f,locationListener,Looper.getMainLooper());
            else summary="GPS已开启 · 请打开手机定位";
        }catch(SecurityException|IllegalArgumentException e){summary="GPS定位不可用";}
        if(active==this)draw(false,true);
    }
    private void refreshRideData(){Protocol.Data d=data;if(d==null)return;RideStats.Snapshot r=rideStats.snapshot(now());displayData=d.withRide(r.speedKmh,r.tripKm,r.learned? r.learnedAhKm:r.currentRateAhKm,r.rangeKm,r.tripSeconds);}
    private void persistRide(){prefs.edit().putString("rideStats.v1",rideStats.serialize()).apply();}
    boolean matches(DeviceStore.Device d){return d!=null&&mode==d.mode&&address.equalsIgnoreCase(d.mac);}
    String displayName(){DeviceStore.Device d=new DeviceStore(this).find(mode,address);return d==null?name:d.title();}
    String detail(){return displayName()+"  ·  "+summary+(bar.failed?"\n系统未允许显示悬浮窗":"");}
    private void status(String text){summary=text;draw(false,true);}
    void refresh(){draw(true,true);}
    private void draw(boolean restyle,boolean immediate){
        if(active!=this)return;
        Protocol.Data d=current();int mask=prefs.getInt("group."+prefs.getInt("activeGroup",0)+".mask",prefs.getInt("mask",2047));
        String text=d==null?summary:mask==0?"监测中 · 浮窗项目均已关闭":d.line(mask,false);
        bar.render(d,summary,restyle,false);
        if((immediate||now()-lastNotify>=1000)&&(!text.equals(previous)||immediate)){
            previous=text;lastNotify=now();try{nm.notify(42,notification(text));}catch(SecurityException ignored){}
        }
    }
}

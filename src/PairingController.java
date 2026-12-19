package cn.cellfloat.monitor;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.content.Intent;
import android.os.*;
import android.provider.Settings;
import static cn.cellfloat.monitor.Lang.t;

/** The system handles PIN entry. Check just the selected device while the app is visible. */
final class PairingController {
    private final Main host;
    private BondFlow session;
    private boolean level1;
    private AlertDialog waiting;
    private final Runnable check=this::poll;
    PairingController(Main host){this.host=host;}

    private BluetoothDevice selected(String address){
        BluetoothManager manager=host.getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
        if(adapter==null||!adapter.isEnabled())return null;
        return adapter.getRemoteDevice(address);
    }
    void start(String address,String name,int protocol,boolean level1){
        if(session!=null||Monitor.active!=null)return;
        if(!host.allowed()){host.permissions();return;}
        try{
            BluetoothDevice device=selected(address);
            if(device==null){failed(t("请先打开蓝牙","Turn Bluetooth on first."));return;}
            int state=device.getBondState();
            if(state==BluetoothDevice.BOND_NONE&&!device.createBond()){
                failed(t("系统未能发起配对，请确认保护板支持系统配对。","Pairing did not start. Check that this BMS supports Android pairing."));return;
            }
            this.level1=protocol==Protocol.ANT&&level1;
            session=new BondFlow(address,name,protocol,SystemClock.elapsedRealtime());
            session.seenBonding=state==BluetoothDevice.BOND_BONDING;
            resume();
        }catch(RuntimeException ex){failed(t("无法配对，请检查蓝牙和附近设备权限。","Check Bluetooth and Nearby devices access."));}
    }
    void pause(){host.h.removeCallbacks(check);}
    void resume(){if(session!=null&&host.resumed){pause();poll();}}
    void clear(){
        pause();
        if(session!=null)session.cancel();
        session=null;
        if(waiting!=null){waiting.dismiss();waiting=null;}
    }
    void save(Bundle b){
        if(session==null)return;
        b.putString("bond.address",session.address);b.putString("bond.name",session.name);
        b.putInt("bond.protocol",session.protocol);b.putLong("bond.start",session.since);
        b.putBoolean("bond.seen",session.seenBonding);
        b.putBoolean("bond.ant",level1);
    }
    void restore(Bundle b){
        String address=b.getString("bond.address","");int protocol=b.getInt("bond.protocol",-1);
        if(!BluetoothAdapter.checkBluetoothAddress(address)||protocol<0||protocol>=Protocol.brands.length)return;
        session=new BondFlow(address,b.getString("bond.name",""),protocol,b.getLong("bond.start"));
        session.seenBonding=b.getBoolean("bond.seen");
        level1=protocol==Protocol.ANT&&b.getBoolean("bond.ant");
    }
    private void poll(){
        BondFlow s=session;
        if(s==null||!host.resumed)return;
        if(host.isFinishing()||host.isDestroyed()||Monitor.active!=null){clear();return;}
        if(!host.allowed()){clear();host.permissions();return;}
        BondFlow.Result result;
        try{
            BluetoothDevice device=selected(s.address);
            if(device==null){failed(t("蓝牙已关闭","Bluetooth is off."));return;}
            int state=device.getBondState();
            BondFlow.Status status=state==BluetoothDevice.BOND_BONDED?BondFlow.Status.BONDED:
                state==BluetoothDevice.BOND_BONDING?BondFlow.Status.BONDING:BondFlow.Status.NONE;
            result=s.poll(SystemClock.elapsedRealtime(),device.getAddress(),status,host.resumed,host.allowed());
        }catch(RuntimeException ex){failed(t("暂时无法确认配对状态","Cannot check pairing."));return;}
        switch(result){
            case WAIT:
                if(waiting==null)waiting=new AlertDialog.Builder(host).setTitle(t("等待系统配对","Waiting for Android pairing"))
                    .setMessage(s.name+"\n"+s.address+"\n\n"+t("请在系统提示中输入配对码。配对成功后将开始只读监测。","Use the Android pairing prompt. Read-only monitoring will start after pairing."))
                    .setNegativeButton(t("停止等待","Stop waiting"),(d,i)->clear()).setOnCancelListener(d->clear()).show();
                host.bringForward(waiting);host.h.postDelayed(check,650);break;
            case CONNECT:
                clear();host.select(s.protocol);host.start(s.address,s.name,level1);break;
            case TIMED_OUT:failed(t("等待配对超时，未启动监测。","Pairing timed out. Monitoring did not start."));break;
            case CANCELLED:failed(t("配对已取消或未成功。","Pairing cancelled or unsuccessful."));break;
            default:clear();
        }
    }
    private void failed(String reason){
        clear();
        if(host.isFinishing()||host.isDestroyed())return;
        AlertDialog reasonBox=new AlertDialog.Builder(host).setTitle(t("系统配对未完成","Pairing incomplete"))
            .setMessage(reason+"\n\n"+t("系统配对码和厂商 App 的连接密码可能不同。","Android pairing and the vendor app may use different codes."))
            .setPositiveButton(t("蓝牙设置","Bluetooth settings"),(d,i)->host.open(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)))
            .setNegativeButton(android.R.string.cancel,null).show();
        host.bringForward(reasonBox);
    }
}

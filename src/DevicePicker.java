package cn.cellfloat.monitor;

import android.app.Dialog;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.ParcelUuid;
import android.os.SystemClock;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

/** Scan only while the chooser is open. Never connect or pair on an advertisement. */
final class DevicePicker {
    final Main host;
    private final int protocol;
    private final Dialog window;
    private final TextView status,empty;
    private final EditText search;
    private final CheckBox likely;
    private final Button retry;
    private final Results results=new Results();
    private final BluetoothAdapter adapter;
    private final Runnable finish=()->end(null);
    private final Runnable refresh=this::refresh;
    private BoardMatches matches;
    private BluetoothLeScanner scanner;
    private ScanCallback callback;
    private long until;
    private String problem;
    private int dp(int size){return host.dp(size);}
    DevicePicker(Main host,BluetoothAdapter adapter){
        this.host=host;this.adapter=adapter;this.protocol=host.mode;
        window=new Dialog(host);
        window.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel=host.box(false);panel.setBackground(host.glass(Main.WHITE,Main.BG,23));
        int pad=dp(16);panel.setPadding(pad,pad,pad,pad);
        panel.setFocusableInTouchMode(true);
        LinearLayout header=host.box(true);
        host.split(header,host.txt(t("附近设备","Nearby devices"),19,Main.INK,true),0);
        header.addView(host.txt(Protocol.brands[protocol],13,Main.TEAL,true));host.add(panel,header,0);
        search=new EditText(host);search.setSingleLine();search.setHint(t("名称、备注或蓝牙地址","Name, note or address"));
        search.setTextSize(14);search.setTextColor(Main.INK);search.setHintTextColor(Main.MUTED);
        search.setImeOptions(EditorInfo.IME_ACTION_DONE);
        search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setBackground(host.rect(host.dark?0xff192a40:0xffe0edf7,13));
        search.setPadding(dp(12),0,dp(12),0);search.setMinimumHeight(dp(44));host.add(panel,search,10);
        likely=new CheckBox(host);likely.setText(t("只看疑似保护板","Likely BMS only"));likely.setTextSize(13);likely.setTextColor(Main.INK);
        likely.setButtonTintList(android.content.res.ColorStateList.valueOf(host.dark?Main.MINT:Main.TEAL));
        status=host.txt("",12,Main.MUTED,false);
        LinearLayout tools=host.box(true);tools.addView(likely);host.split(tools,status,4);status.setGravity(Gravity.END);host.add(panel,tools,4);
        FrameLayout choices=new FrameLayout(host);
        ListView list=new ListView(host);list.setDivider(null);list.setAdapter(results);
        empty=host.txt("",14,Main.MUTED,false);empty.setGravity(Gravity.CENTER);
        choices.addView(list,-1,-1);choices.addView(empty,-1,-1);list.setEmptyView(empty);
        panel.addView(choices,new LinearLayout.LayoutParams(-1,0,1));
        list.setOnItemClickListener((parent,view,index,id)->{
            BoardMatches.Entry e=(BoardMatches.Entry)view.getTag();
            if(e==null||e.id!=id||!window.isShowing())return;
            close();host.confirmDevice(e.address,name(e),protocol,hint(e));
        });
        LinearLayout actions=host.box(true);
        retry=host.btn("",true,v->{if(callback!=null)end(null);else begin();});
        host.split(actions,host.btn(t("关闭","Close"),false,v->close()),0);host.split(actions,retry,8);host.add(panel,actions,9);
        window.setContentView(panel);
        window.setOnDismissListener(d->{end(null);if(host.devicePicker==this)host.devicePicker=null;});
        window.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){refresh();}
        });
        likely.setOnCheckedChangeListener((v,state)->refresh());
        panel.requestFocus();
    }
    void open(){
        window.show();host.bringForward(window);
        android.util.DisplayMetrics dm=host.getResources().getDisplayMetrics();
        window.getWindow().setLayout(Math.min(dp(460),dm.widthPixels-dp(24)),Math.min(dp(570),dm.heightPixels-dp(64)));
        begin();
    }
    void close(){end(null);window.dismiss();}
    private String name(BoardMatches.Entry e){return e.name.isEmpty()?t("未命名设备","Unnamed device"):e.name;}
    private String hint(BoardMatches.Entry e){
        if(e.saved>=0)return t("曾连接 · ","Saved · ")+Protocol.brands[e.saved];
        int mask=e.candidates();
        if(mask==0)return e.likely()?t("疑似保护板","Possible BMS"):t("协议未知","Unknown protocol");
        String family;
        if(mask==BoardMatches.FFE0)family="JK / ANT";
        else if(mask==6)family="ANT";
        else if(Integer.bitCount(mask)==1)family=Protocol.brands[Integer.numberOfTrailingZeros(mask)];
        else return t("多种可能，请核对协议","Ambiguous · Check protocol");
        return t("可能是 ","Possible ")+family;
    }
    private void begin(){
        matches=new BoardMatches();
        for(DeviceStore.Device d:host.history.all())if(d.lastConnected>0)matches.remember(d.mac,d.title(),d.mode);
        problem=null;
        try{
            if(!host.allowed()){end(t("请允许蓝牙扫描权限","Allow Bluetooth scanning"));return;}
            scanner=adapter.getBluetoothLeScanner();
            if(scanner==null){end(t("请打开手机蓝牙后重试","Turn on Bluetooth and retry"));return;}
            callback=new ScanCallback(){
                public void onScanResult(int type,ScanResult result){if(callback==this)observe(result);}
                public void onBatchScanResults(List<ScanResult> batch){if(callback==this)for(ScanResult result:batch)observe(result);}
                public void onScanFailed(int code){if(callback==this)end(t("扫描失败，请稍后再试","Scan failed. Retry later")+" ("+code+")");}
            };
            until=SystemClock.elapsedRealtime()+12000;
            scanner.startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),callback);
            host.h.postDelayed(finish,12000);refresh();
        }catch(RuntimeException e){end(t("请检查蓝牙与附近设备权限","Check Bluetooth and Nearby devices"));}
    }
    private void observe(ScanResult result){
        if(callback==null||result==null||result.getDevice()==null)return;
        try{
            BluetoothDevice device=result.getDevice();
            String address=device.getAddress();
            if(!BluetoothAdapter.checkBluetoothAddress(address))return;
            ScanRecord record=result.getScanRecord();
            String name=record==null?null:record.getDeviceName();
            if(name==null||name.trim().isEmpty())name=device.getName();
            int service=0;
            if(record!=null&&record.getServiceUuids()!=null)for(ParcelUuid advertised:record.getServiceUuids()){
                UUID id=advertised.getUuid();
                if(id.equals(Monitor.service(Protocol.JBD)))service|=BoardMatches.FF00;
                else if(id.equals(Monitor.service(Protocol.DALY)))service|=BoardMatches.FFF0;
                else if(id.equals(Monitor.service(Protocol.JK)))service|=BoardMatches.FFE0;
            }
            matches.observe(address,name,service,result.getRssi());
        }catch(SecurityException ex){end(t("授权已变更，请重新检查","Permissions changed. Check access."));}
    }
    private void end(String error){
        host.h.removeCallbacks(finish);host.h.removeCallbacks(refresh);
        ScanCallback old=callback;callback=null;
        if(old!=null&&scanner!=null)try{scanner.stopScan(old);}catch(RuntimeException ignored){}
        scanner=null;problem=error;
        if(window.isShowing())refresh();
    }
    private void refresh(){
        host.h.removeCallbacks(refresh);
        if(matches==null||!window.isShowing())return;
        boolean scanning=callback!=null;
        results.rows=matches.visible(search.getText().toString(),likely.isChecked(),protocol);
        results.notifyDataSetChanged();
        int seconds=(int)Math.max(0,(until-SystemClock.elapsedRealtime()+999)/1000);
        status.setText(results.rows.size()+" / "+matches.size()+(scanning?"  ·  "+seconds+" s":""));
        retry.setText(scanning?t("停止扫描","Stop scan"):t("重新扫描","Scan again"));
        empty.setText(problem!=null?problem:matches.size()>0?t("无匹配结果，请清除搜索或取消筛选","No matches. Clear the search or filter."):
            scanning?t("正在扫描，请唤醒保护板","Scanning. Wake your BMS."):t("未发现设备，请确认蓝牙开启并断开厂商应用","No devices. Check Bluetooth and disconnect the vendor app."));
        if(scanning)host.h.postDelayed(refresh,650);
    }
    final class Results extends BaseAdapter {
        List<BoardMatches.Entry> rows=Collections.emptyList();
        public int getCount(){return rows.size();}
        public BoardMatches.Entry getItem(int position){return rows.get(position);}
        public long getItemId(int position){return getItem(position).id;}
        public boolean hasStableIds(){return true;}
        public View getView(int position,View convert,ViewGroup parent){
            BoardMatches.Entry e=getItem(position);
            LinearLayout row;
            if(convert==null){
                row=host.box(false);row.setPadding(dp(12),dp(9),dp(12),dp(9));
                for(int i=0;i<3;i++){
                    TextView line=host.txt("",i==0?15:12,i==0?Main.INK:Main.MUTED,i==0);
                    line.setMaxLines(1);line.setEllipsize(TextUtils.TruncateAt.END);host.add(row,line,i==0?0:3);
                }
            }else row=(LinearLayout)convert;
            row.setTag(e);row.setBackground(host.rect(e.likely()?(host.dark?0xff132939:0xffe1f3f6):Color.TRANSPARENT,12));
            ((TextView)row.getChildAt(0)).setText(e.note.isEmpty()?name(e):e.note);
            TextView info=(TextView)row.getChildAt(1);info.setText(hint(e));
            info.setTextColor(e.likely()?(host.dark?Main.MINT:Main.TEAL):Main.MUTED);
            ((TextView)row.getChildAt(2)).setText(e.address+(e.rssi>=0||e.rssi< -127?"":"    "+e.rssi+" dBm"));
            return row;
        }
    }
}

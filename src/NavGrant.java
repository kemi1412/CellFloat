package cn.cellfloat.monitor;

enum NavGrant {
    UNSUPPORTED("增强模式需要 Android 11 及以上","Enhanced mode needs Android 11 or later"),
    OFFLINE("服务未连接，请先启动 Shizuku","Service offline. Start Shizuku first"),
    OLD("请更新并启动 Shizuku 13.1 或更高版本","Start Shizuku 13.1 or later"),
    MANUAL("请在 Shizuku 的已授权应用中允许本应用","Allow BMS Float in Authorized apps"),
    ASK("服务已连接，等待授权","Service connected. Access required"),
    READY("接口返回允许，导航服务待验证","Access reported. Map service not yet verified"),
    UNKNOWN("状态未知，请刷新或重启服务","Status unknown. Refresh or restart the service");
    final String text,en;
    NavGrant(String text,String en){this.text=text;this.en=en;}
    static NavGrant resolve(int sdk,boolean online,int version,boolean granted,boolean manual){
        if(sdk<30)return UNSUPPORTED;
        if(!online)return OFFLINE;
        if(version<13)return OLD;
        if(granted)return READY;
        return manual?MANUAL:ASK;
    }
}

package cn.cellfloat.monitor

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Reading(val label:String, val value:String, val unit:String)
private data class Summary(val title:String, val weather:String, val status:String, val live:Boolean,
    val overlay:Boolean, val help:String, val readings:List<Reading>, val demo:Boolean)

abstract class HomeActivity : ComponentActivity() {
    private var axisState by mutableStateOf(EditAxis())
    fun dashboardState(axis:Int,wide:Boolean,count:Int){axisState=EditAxis(axis,wide,count)}
    fun mountDashboard(main:Main,root:LinearLayout)=mountSection(main,root,embedded=true){DashboardControls(main,axisState)}
    private val devices = DeviceScreenState()
    fun mountDevices(main: Main, root: LinearLayout) = mountSection(main,root) { Devices(main,devices) }
    fun deviceControls(mode:Int,running:Boolean,recent:String?){
        devices.mode=mode;devices.running=running;devices.recent=recent
    }
    fun deviceReading(label:String?,status:String?,pair:Boolean){
        devices.board=label.orEmpty();devices.status=status.orEmpty();devices.pair=pair
    }
    fun hasCompose() = true
    private var format by mutableStateOf(0)
    private var group by mutableStateOf("")
    fun overlayFormat(index:Int,name:String){format=index;group=name}
    fun mountOverlay(main:Main,root:LinearLayout)=mountSection(main,root,embedded=true){
        Row(verticalAlignment=Alignment.CenterVertically){
            Text(group,Modifier.weight(1f),color=Color(Main.MUTED),fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            TextButton(onClick={main.chooseGroup()}){Text(Lang.t("切换分组","Groups"))}
        }
        ChoiceRow((0..2).map{OverlayPreview.name(it)},format){ index ->
            if(index!=format){
                OverlayPreview.choose(main.prefs,main.groupPrefix(),index)
                main.syncFormats();main.preview();Motion.swap(main.overlaySample)
            }
        }
    }
    fun composeSettings(main:Main, root:LinearLayout):Boolean {
        if(!main.modernHome) return false
        root.addView(ComposeView(main).apply {
            id=android.view.View.generateViewId()
            setContent {
                MaterialTheme(colors=if(main.dark) darkColors(primary=Color(0xff86edcf)) else lightColors(primary=Color(0xff006d61))) {
                    Preferences(main)
                }
            }
        },-1,-2)
        return true
    }
    private var summary by mutableStateOf<Summary?>(null)
    private var stats by mutableStateOf("")
    private var busy by mutableStateOf(false)
    fun homeExtras(detail:String,running:Boolean){stats=detail;busy=running}

    fun composeHome(main:Main, root:LinearLayout):Boolean {
        if(main.prefs.getBoolean("classicHome",false)) return false
        updateHome(Lang.t("等待连接","Waiting for connection"),false,arrayOfNulls(11),false)
        root.addView(ComposeView(main).apply {
            id=android.view.View.generateViewId()
            setContent {
                MaterialTheme(colors=if(main.dark) darkColors(primary=Color(0xff86edcf)) else lightColors(primary=Color(0xff006d61))) {
                    summary?.let { RideHome(main,it,stats,busy) }
                }
            }
        },-1,-2)
        return true
    }

    fun updateHome(status:String, live:Boolean, fields:Array<String?>, keep:Boolean) {
        val main=this as Main
        val on=Modes.allowed(main)
        val mask=DisplayPolicy.visible(2047,DisplayPolicy.available(fields),keep,false)
        val readings=(0..10).mapNotNull { i ->
            if((mask and (1 shl i))==0) null else Reading(Caption.name(main.prefs,i), DisplayPolicy.text(fields.getOrNull(i)),Caption.unit(main.prefs,i))
        }
        summary=Summary(Identity.name(main), Weather.label(main),status,live,on,ReadingHelp.overview(main,on),readings,main.demo && Monitor.active==null)
    }
}

@Composable private fun Preferences(main: Main) {
    val language=listOf("系统 / System","中文","English")
    val index=main.prefs.getInt("language",0).coerceIn(0,2)
    var choosing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical=16.dp), verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            RoadAction(Lang.t("语言 · "+if(index==0)"系统" else language[index],"Language"),Modifier.weight(1f)){choosing=true}
            RoadAction(if(main.dark) Lang.t("切换浅色","Light mode") else Lang.t("切换深色","Dark mode"),Modifier.weight(1f)){
                main.prefs.edit().putBoolean("dark",!main.dark).apply();main.recreate()
            }
        }
        RoadPanel {
            Tool(Lang.t("名称与桌面入口图标","Name and shortcut icon"),4){Identity.show(main){Monitor.active?.refresh()}}
            Tool(Lang.t("使用经典首页","Use classic home"),0){main.prefs.edit().putBoolean("classicHome",true).apply();main.recreate()}
        }
        RoadPanel {
            Tool(Lang.t("使用教程","Quick start"),11,divider=true){main.help()}
            Tool(Lang.t("权限中心","Permissions"),10,divider=false){main.permissions()}
        }
    }
    if(choosing) AlertDialog(onDismissRequest={choosing=false},title={Text("中文 / EN")},text={
        Column {
            language.forEachIndexed { i, label ->
                Text(if(i==index) "✓  $label" else label,Modifier.fillMaxWidth().clickable {
                    choosing=false
                    if(i!=index){main.prefs.edit().putInt("language",i).apply();main.recreate()}
                }.padding(vertical=16.dp))
            }
        }
    },confirmButton={TextButton(onClick={choosing=false}){Text(Lang.t("取消","Cancel"))}})
}

@Composable private fun RideHome(main:Main, state:Summary, stats:String,busy:Boolean) {
    val ink=Color(Main.INK)
    val muted=Color(Main.MUTED)
    val mint=Color(0xff95ffdb)
    val rounded=RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth(), verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text(state.title,Modifier.weight(1f),color=ink,fontSize=28.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            val pill=RoundedCornerShape(30.dp)
            Row(Modifier.widthIn(max=136.dp).heightIn(min=48.dp).clip(pill).background(if(main.dark) Road.night else Road.day).border(1.dp,Road.line(),pill)
                .clickable(role=Role.Button){Weather.show(main)}.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                RoadIcon(7,21);Spacer(Modifier.width(6.dp))
                Text(state.weather.ifBlank{Lang.t("天气","Weather")},color=ink,fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.fillMaxWidth().clip(rounded)){
            AndroidView(factory={PassView(main)},modifier=Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=14.dp)){
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(state.overlay,role=Role.Switch,onValueChange={main.enableOverlay(it)}),verticalAlignment=Alignment.CenterVertically){
                    Text(Lang.t("悬浮窗","Overlay"),Modifier.weight(1f),fontWeight=FontWeight.Bold,color=Color.White,fontSize=21.sp)
                    Switch(state.overlay,onCheckedChange=null,colors=SwitchDefaults.colors(checkedThumbColor=mint,uncheckedThumbColor=Color.White,uncheckedTrackColor=Color.White))
                }
                Box(Modifier.fillMaxWidth(.61f).heightIn(min=48.dp).clickable{main.overlayHelp()},contentAlignment=Alignment.CenterStart){
                    Text(if(state.overlay)state.help else Lang.t("无需连接保护板","No BMS required"),color=Color(0xffe2f2ff),fontSize=14.sp)
                }
                Spacer(Modifier.height(30.dp))
                Row(Modifier.clip(rounded).background(Road.glass).border(1.dp,Color(0x40d1eeff),rounded).clickable(role=Role.Button){main.dashboard()}
                    .heightIn(min=48.dp).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
                    RoadIcon(3,24,mint);Spacer(Modifier.width(8.dp));Text(Lang.t("全屏仪表","Ride fullscreen"),fontWeight=FontWeight.SemiBold,color=Color.White,fontSize=16.sp)
                    Spacer(Modifier.width(10.dp));RoadIcon(8,19,Color.White)
                }
            }
        }
        RoadPanel{
            Column(Modifier.padding(horizontal=16.dp,vertical=12.dp)){
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable(role=Role.Button){main.showTab(1)},verticalAlignment=Alignment.CenterVertically){
                    RoadIcon(1,23);Spacer(Modifier.width(9.dp))
                    Text(Lang.t("保护板","Battery monitor"),Modifier.weight(1f),color=ink,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                    RoadIcon(12,18,muted)
                }
                if(state.demo) {
                    Surface(color=if(main.dark) Color(0xff493512) else Color(0xffffedc5),shape=RoundedCornerShape(10.dp)) {
                        Text(state.status,Modifier.fillMaxWidth().padding(10.dp),color=if(main.dark) Color(0xffffdc92) else Color(0xff664000),fontSize=15.sp,fontWeight=FontWeight.Bold)
                    }
                } else Text(state.status,color=if(state.live) MaterialTheme.colors.primary else muted,fontSize=14.sp)
                if(stats.isNotBlank())Text(stats,Modifier.padding(top=6.dp),color=muted,fontSize=14.sp)
                Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    RoadAction(if(busy) Lang.t("管理设备","Devices") else Lang.t("连接设备","Connect"),Modifier.weight(1f),primary=true){main.showTab(1)}
                    if(!busy)RoadAction(if(state.demo) Lang.t("退出演示","Exit demo") else Lang.t("体验演示","Try demo"),Modifier.weight(1f)){main.toggleDemo()}
                }
                val config=LocalConfiguration.current
                val cols=when {config.screenWidthDp>=720 && LocalDensity.current.fontScale<=1.2f -> 3
                    config.screenWidthDp<350 && LocalDensity.current.fontScale>1.2f -> 1
                    else -> 2}
                state.readings.chunked(cols).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(top=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        pair.forEach { item ->
                            Column(Modifier.weight(1f)){
                                Text(item.label+"  "+item.unit,color=muted,fontSize=13.sp)
                                Text(item.value,color=ink,fontSize=if(item.value.length>7) 20.sp else 27.sp,fontWeight=FontWeight.Bold)
                            }
                        }
                        repeat(cols-pair.size){Spacer(Modifier.weight(1f))}
                    }
                }
            }
        }
        Text(Lang.t("常用工具","Quick access"),color=ink,fontWeight=FontWeight.Bold,fontSize=19.sp)
        RoadPanel{
            Column {
                Tool(Lang.t("骑行定位","Ride GPS"),9){
                    if(!main.hasLocationPermission()) main.requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION),9)
                    else {main.setGps(true);main.open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))}
                }
                Tool(Lang.t("权限中心","Permissions"),10){main.permissions()}
                Tool(Lang.t("使用指南","Getting started"),11){main.help()}
            }
        }
    }
}

@Composable private fun Tool(label:String,icon:Int,divider:Boolean=icon!=0&&icon!=11,action:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(role=Role.Button,onClick=action).heightIn(min=56.dp).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
        RoadIcon(icon,23);Spacer(Modifier.width(10.dp))
        Text(label,Modifier.weight(1f),color=Color(Main.INK),fontSize=16.sp)
        RoadIcon(12,18,Color(Main.MUTED))
    }
    if(divider) Divider(Modifier.padding(horizontal=16.dp),color=Road.line())
}

package cn.cellfloat.monitor

import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.cellfloat.monitor.Lang.t

internal class DeviceScreenState {
    var mode by mutableStateOf(0)
    var running by mutableStateOf(false)
    var recent by mutableStateOf<String?>(null)
    var board by mutableStateOf("")
    var status by mutableStateOf("")
    var pair by mutableStateOf(false)
}

internal fun mountSection(main:Main, root:LinearLayout, embedded:Boolean=false, content:@Composable ColumnScope.()->Unit) {
    main.add(root,ComposeView(main).apply {
        id=View.generateViewId()
        setContent {
            MaterialTheme(colors=if(main.dark) darkColors(primary=Color(0xff86edcf)) else lightColors(primary=Color(0xff006d61))) {
                CompositionLocalProvider(LocalContentColor provides Color(Main.INK)){
                    if(embedded) Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
                    else RoadPanel{Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)}
                }
            }
        }
    },if(embedded)0 else 14)
}

@Composable internal fun ChoiceRow(labels:List<String>,selected:Int,enabled:Boolean=true,pick:(Int)->Unit){
    val columns=if(androidx.compose.ui.platform.LocalDensity.current.fontScale>1.25f) 2 else 3
    labels.indices.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            row.forEach { i ->
                val active=selected==i
                RoadAction(labels[i],Modifier.weight(1f),primary=active,selectedItem=active,enabled=enabled){pick(i)}
            }
        }
    }
}

@Composable internal fun Devices(main:Main,state:DeviceScreenState){
    Text(t("选择保护板","Select BMS"),fontSize=17.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold)
    ChoiceRow(Protocol.brands.toList(),state.mode,!state.running){ if(Monitor.active==null) main.select(it) }
    Text(main.boardHint(state.mode),color=Color(Main.MUTED),fontSize=13.sp)
    if(state.board.isNotBlank()) SelectionContainer { Text(state.board,color=MaterialTheme.colors.primary) }
    if(state.status.isNotBlank()) Text(state.status,fontSize=14.sp)
    val action=Modifier.fillMaxWidth().heightIn(min=48.dp)
    if(state.running){
        RoadAction(t("停止监测","Stop monitoring"),danger=true){main.stopService(Intent(main,Monitor::class.java))}
    }else{
        RoadAction(t("扫描附近设备","Scan nearby"),primary=true){if(Monitor.active==null) main.prepare(false)}
        state.recent?.let { title ->
            RoadAction(t("连接上次设备 · ","Last device · ")+title){if(Monitor.active==null){main.selectedDevice=main.history.last();main.prepare(true)}}
        }
        if(state.pair) TextButton(onClick={main.pairTarget()},modifier=action){Text(t("需要蓝牙认证 · 查看配对选项","Authentication needed · Pairing options"))}
    }
}

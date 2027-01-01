package cn.cellfloat.monitor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import cn.cellfloat.monitor.Lang.t

internal data class EditAxis(val axis:Int=0,val wide:Boolean=false,val count:Int=0)

@Composable internal fun DashboardControls(main:Main,state:EditAxis){
    var menu by remember { mutableStateOf(false) }
    val labels=Dashboard.axisNames()
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(t("预览方向","Preview"),Modifier.weight(1f),color=Color(Main.MUTED),fontSize=14.sp)
        Box {
            TextButton(onClick={menu=true}){ Text(labels[state.axis]+"  ▾",fontSize=15.sp) }
            DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
                labels.forEachIndexed { i,label ->
                    DropdownMenuItem(onClick={menu=false;main.previewAxis=i;main.refreshThemes()}){
                        Text(if(i==state.axis)"✓  $label" else label,color=if(i==state.axis)MaterialTheme.colors.primary else MaterialTheme.colors.onSurface)
                    }
                }
            }
        }
    }
    Divider(color=Road.line())
    val fieldName=(if(state.wide)t("横屏读数","Landscape") else t("竖屏读数","Portrait"))+"  ${state.count}/11"
    if(LocalDensity.current.fontScale>1.25f){
        DashLink(Modifier.fillMaxWidth(),3,t("编辑布局","Edit layout")){main.editor()}
        DashLink(Modifier.fillMaxWidth(),2,fieldName){main.selectMetrics()}
    }else Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        DashLink(Modifier.weight(.95f),3,t("编辑布局","Edit layout")){main.editor()}
        Box(Modifier.width(1.dp).height(22.dp).background(Road.line()))
        DashLink(Modifier.weight(1.15f),2,fieldName){main.selectMetrics()}
    }
}

@Composable private fun DashLink(modifier:Modifier,icon:Int,name:String,action:()->Unit){
    Row(modifier.heightIn(min=48.dp).clip(RoundedCornerShape(10.dp)).clickable(role=Role.Button,onClick=action).padding(horizontal=3.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
        RoadIcon(icon,20);Spacer(Modifier.width(6.dp));Text(name,color=Color(Main.INK),fontSize=14.sp)
    }
}

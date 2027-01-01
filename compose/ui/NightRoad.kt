package cn.cellfloat.monitor

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

internal object Road {
    val ice=Color(0xffa3e9ff)
    val glass=Color(0xcd1a334d)
    val accent=Brush.horizontalGradient(listOf(Color(0xff007680),Color(0xff1653a4)))
    val night=Brush.linearGradient(listOf(Color(0xff172539),Color(0xff101927)))
    val day=Brush.linearGradient(listOf(Color.White,Color(0xfff3f9fe)))
    val nightKey=Brush.linearGradient(listOf(Color(0xff213651),Color(0xff182b43)))
    val dayKey=Brush.linearGradient(listOf(Color(0xffe5f4fc),Color(0xffdcebf3)))
    val panel=RoundedCornerShape(23.dp)
    val key=RoundedCornerShape(16.dp)
    @Composable fun line()=if(MaterialTheme.colors.isLight)Color(0x20153653) else Color(0x21d6eeff)
    @Composable fun icon()=if(MaterialTheme.colors.isLight)Color(Main.TEAL) else ice
}

@Composable internal fun RoadIcon(id:Int, size:Int=22, color:Color=Road.icon()){
    AndroidView(factory={Ink.Glyph(it,id,color.toArgb()).apply{importantForAccessibility=android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO}},
        modifier=Modifier.size(size.dp),update={v->if(v.color!=color.toArgb()){v.color=color.toArgb();v.invalidate()}})
}

@Composable internal fun RoadPanel(content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().clip(Road.panel).background(if(MaterialTheme.colors.isLight)Road.day else Road.night)
        .border(1.dp,Road.line(),Road.panel),content=content)
}

@Composable internal fun RoadAction(label:String,modifier:Modifier=Modifier.fillMaxWidth(),primary:Boolean=false,
                                   selectedItem:Boolean?=null,enabled:Boolean=true,danger:Boolean=false,onClick:()->Unit){
    val light=MaterialTheme.colors.isLight
    val fill=when{
        danger->SolidColor(if(light) Color(0xffffeae6) else Color(0xff41242c))
        primary->Road.accent
        light->Road.dayKey
        else->Road.nightKey
    }
    val ink=when{
        danger->if(light) Color(0xff912b22) else Color(0xffffc8c4)
        primary->Color.White
        else->MaterialTheme.colors.primary
    }
    val selectedModifier=if(selectedItem!=null)Modifier.semantics{selected=selectedItem} else Modifier
    Box(modifier.heightIn(min=48.dp).clip(Road.key).background(fill).border(1.dp,Road.line(),Road.key)
        .then(selectedModifier).clickable(enabled=enabled,role=Role.Button,onClick=onClick)
        .padding(horizontal=5.dp,vertical=9.dp),contentAlignment=Alignment.Center){
        Text(label,color=if(enabled||primary)ink else Color(Main.MUTED),fontSize=if(selectedItem!=null)13.sp else 15.sp,
            textAlign=androidx.compose.ui.text.style.TextAlign.Center,fontWeight=androidx.compose.ui.text.font.FontWeight.Medium)
    }
}

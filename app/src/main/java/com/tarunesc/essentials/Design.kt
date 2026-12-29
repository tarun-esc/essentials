package com.tarunesc.essentials

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

val Display = FontFamily(Font(R.font.space))
val Red = Color(0xffef303c)
val ink @Composable get() = MaterialTheme.colorScheme.onBackground
val muted @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val panel @Composable get() = MaterialTheme.colorScheme.surface
val bg @Composable get() = MaterialTheme.colorScheme.background
val light = lightColorScheme(primary=Color(0xff171717),onPrimary=Color.White,background=Color(0xfff4f4f2),
    surface=Color.White,onSurface=Color(0xff171717),onBackground=Color(0xff121212),onSurfaceVariant=Color(0xff686869))
val dark = darkColorScheme(primary=Color.White,onPrimary=Color.Black,background=Color(0xff080808),
    surface=Color(0xff1c1c1c),onSurface=Color.White,onBackground=Color(0xfff9f9f9),onSurfaceVariant=Color(0xffaeaeae))

val Phone.photo get() = when(this) {
    Phone.A -> R.drawable.phone1
    Phone.AP -> R.drawable.phone2
    Phone.THREE -> R.drawable.phone3
    Phone.CMF -> R.drawable.phone4
    Phone.LITE -> R.drawable.phone5
    Phone.FOUR -> R.drawable.phone6
    Phone.FOURP -> R.drawable.phone7
    Phone.B -> R.drawable.phone8
}
val Shortcut.icon get() = when(this) {
    Shortcut.NONE -> R.drawable.ic_circle_dashed
    Shortcut.SOUND -> R.drawable.ic_audio_lines
    Shortcut.CAMERA -> R.drawable.ic_camera
    Shortcut.FLASH -> R.drawable.ic_flashlight
    Shortcut.QR -> R.drawable.ic_qr_code
    Shortcut.APP -> R.drawable.ic_grid_3x3
    Shortcut.POWER -> R.drawable.ic_power
    Shortcut.SPACE -> R.drawable.ic_layers_2
}
@Composable fun Symbol(id:Int, label:String?=null, color:Color=ink, size:Int=22) {
    Icon(painterResource(id),label,Modifier.size(size.dp),tint=color)
}
@Composable fun Caption(value:String) {
    Text(value,color=muted,fontSize=14.sp,lineHeight=20.sp)
}
@Composable fun Section(title:String) {
    Text(title.uppercase(),Modifier.padding(start=5.dp,top=25.dp,bottom=10.dp),color=muted,
        fontSize=11.sp,letterSpacing=1.4.sp,fontFamily=FontFamily.Monospace)
}
@Composable fun Heading(value:String) {
    Text(value,Modifier.padding(top=13.dp,bottom=22.dp),fontFamily=Display,color=ink,
        fontSize=35.sp,lineHeight=40.sp,letterSpacing=(-1.2).sp)
}
@Composable fun Group(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)),verticalArrangement=Arrangement.spacedBy(2.dp),content=content)
}
@Composable fun Tile(title:String,detail:String?=null,icon:Int?=null,active:Boolean=true,
    leading:(@Composable ()->Unit)?=null, tail:(@Composable ()->Unit)?=null, tap:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(panel)
        .clickable(enabled=active,onClick=tap).heightIn(min=62.dp).alpha(if(active) 1f else .52f)
        .padding(horizontal=18.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(15.dp)) {
        if(leading!=null) leading() else if(icon!=null) Symbol(icon)
        Column(Modifier.weight(1f)) {
            Text(title,color=ink,fontSize=16.sp,lineHeight=21.sp)
            if(!detail.isNullOrBlank()) Caption(detail)
        }
        if(tail!=null) tail() else if(active) Symbol(R.drawable.ic_chevron_right,color=muted,size=18)
    }
}
@Composable fun Toggle(title:String,detail:String?,value:Boolean,change:(Boolean)->Unit) {
    Tile(title,detail,tail={
        Switch(value,null,colors=SwitchDefaults.colors(checkedTrackColor=Red,checkedThumbColor=Color.White,
            uncheckedTrackColor=muted.copy(.26f),uncheckedThumbColor=muted,uncheckedBorderColor=Color.Transparent))
    }) { change(!value) }
}
@Composable fun Primary(label:String,tap:()->Unit) {
    Button(onClick=tap,modifier=Modifier.fillMaxWidth().heightIn(min=58.dp),
        colors=ButtonDefaults.buttonColors(containerColor=ink,contentColor=bg)) {
        Text(label,fontSize=17.sp,fontWeight=FontWeight.Medium)
    }
}
@Composable fun DotMark() {
    val c=ink
    Canvas(Modifier.width(32.dp).height(24.dp)) {
        for(y in 0..4) for(x in 0..6) {
            if (x==0 || y%2==0 && x<4 || (y==4 && x==6))
                drawCircle(if(x==6) Red else c,1.65.dp.toPx(),Offset((2+x*4.5f).dp.toPx(),(3+y*4.5f).dp.toPx()))
        }
    }
}
@Composable fun PhoneArt(phone: Phone?) {
    val color=ink
    Box(Modifier.fillMaxWidth().heightIn(min=250.dp,max=390.dp).aspectRatio(.96f),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val step=12.dp.toPx()
            for(i in -18..18) for(j in -18..18) {
                val r=kotlin.math.sqrt((i*i+j*j).toFloat())*step
                val opacity=(1f-r/(size.minDimension*.51f)).coerceIn(0f,1f)
                drawCircle(color.copy(alpha=opacity*.43f),1.dp.toPx(),center+Offset(i*step,j*step))
            }
        }
        if(phone!=null) Image(painterResource(phone.photo),phone.title,Modifier.fillMaxSize())
        else Symbol(R.drawable.ic_smartphone,size=110)
    }
}
@Composable fun GestureGlyph(press:Press) {
    val c=ink
    Canvas(Modifier.size(29.dp)) {
        val radius=4.dp.toPx()
        when(press) {
            Press.SINGLE -> {
                drawCircle(c,radius)
                drawCircle(c.copy(.45f),radius*2.4f,style=Stroke(1.5.dp.toPx()))
            }
            Press.DOUBLE -> for(i in listOf(-1,1)) drawCircle(c,radius,center+Offset(i*6.dp.toPx(),0f))
            Press.HOLD -> drawLine(c,Offset(radius,center.y),Offset(size.width-radius,center.y),radius*2,StrokeCap.Round)
        }
    }
}
@Composable fun Demo(press:Press) {
    val cycle=rememberInfiniteTransition(label="Gesture")
    val t by cycle.animateFloat(0f,1f,infiniteRepeatable(tween(2000,easing=LinearEasing)),label="Press")
    val c=ink
    val on=t in .13f..(if(press==Press.HOLD) .72f else .23f) || press==Press.DOUBLE && t in .32f.. .42f
    Box(Modifier.fillMaxWidth().height(153.dp).clip(RoundedCornerShape(26.dp))
        .border(1.dp,muted.copy(.23f),RoundedCornerShape(26.dp)),contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(118.dp)) {
            val w=size.width*.46f
            val h=size.height*.95f
            val p=center-Offset(w/2,h/2)
            drawRoundRect(c.copy(.38f),p,Size(w,h),CornerRadius(9.dp.toPx()),Stroke(2.dp.toPx()))
            val spot=center+Offset(w/2+3.dp.toPx(),4.dp.toPx())
            drawCircle(c.copy(.35f),2.dp.toPx(),Offset(center.x,p.y+7.dp.toPx()))
            drawLine(if(on) Red else c,spot-Offset(0f,7.dp.toPx()),spot+Offset(0f,7.dp.toPx()),3.dp.toPx(),StrokeCap.Round)
            for(i in 0..2) drawCircle(if(on) Red else c.copy(.35f),1.6.dp.toPx(),spot+Offset((9+i*5).dp.toPx(),0f))
            if(on) drawCircle(Red.copy(.15f),17.dp.toPx(),spot)
        }
    }
}

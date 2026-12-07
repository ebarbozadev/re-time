package com.ebarbozadev.retime.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ebarbozadev.retime.shared.resources.Res
import com.ebarbozadev.retime.shared.resources.inter_variable
import org.jetbrains.compose.resources.Font

private val CardShape=RoundedCornerShape(12.dp)
private val FieldShape=RoundedCornerShape(9.dp)

@Composable internal fun ReTimeTheme(theme:String,content:@Composable ()->Unit) {
    val dark=theme=="Dark" || theme=="System" && isSystemInDarkTheme()
    // Explicit semantic roles: do not inherit Material purple, surface tint or dialog tones.
    val scheme=if(dark) darkColorScheme(
        primary=Color(0xFF9EA8FF),onPrimary=Color(0xFF101B49),primaryContainer=Color(0xFF262B49),onPrimaryContainer=Color(0xFFDCE1FF),
        secondary=Color(0xFFB1B9F9),onSecondary=Color(0xFF1D2452),secondaryContainer=Color(0xFF292D44),onSecondaryContainer=Color(0xFFE2E4FF),
        tertiary=Color(0xFFB1B9F9),onTertiary=Color(0xFF1D2452),tertiaryContainer=Color(0xFF292D44),onTertiaryContainer=Color(0xFFE2E4FF),
        background=Color(0xFF15161D),onBackground=Color(0xFFF4F4FA),surface=Color(0xFF1E2029),onSurface=Color(0xFFF4F4FA),
        surfaceVariant=Color(0xFF282B38),onSurfaceVariant=Color(0xFFBCC1D1),outline=Color(0xFF555A70),outlineVariant=Color(0xFF393D4C),
        surfaceTint=Color.Transparent,surfaceContainerLowest=Color(0xFF15161D),surfaceContainerLow=Color(0xFF1C1E26),
        surfaceContainer=Color(0xFF22242E),surfaceContainerHigh=Color(0xFF292B38),surfaceContainerHighest=Color(0xFF303342)
    ) else lightColorScheme(
        primary=Color(0xFF3046F1),onPrimary=Color.White,primaryContainer=Color(0xFFEBE9FD),onPrimaryContainer=Color(0xFF2537CF),
        secondary=Color(0xFF3046F1),onSecondary=Color.White,secondaryContainer=Color(0xFFE6E2FC),onSecondaryContainer=Color(0xFF17182C),
        tertiary=Color(0xFF3046F1),onTertiary=Color.White,tertiaryContainer=Color(0xFFEBE9FD),onTertiaryContainer=Color(0xFF17182C),
        background=Color(0xFFF9F9FD),onBackground=Color(0xFF11121C),surface=Color(0xFFFCFCFE),onSurface=Color(0xFF11121C),
        surfaceVariant=Color(0xFFF1F0FC),onSurfaceVariant=Color(0xFF565B70),outline=Color(0xFFCDD0DE),outlineVariant=Color(0xFFE1E2EC),
        surfaceTint=Color.Transparent,surfaceContainerLowest=Color.White,surfaceContainerLow=Color(0xFFF9F9FD),
        surfaceContainer=Color(0xFFF5F5FB),surfaceContainerHigh=Color(0xFFF1F0FC),surfaceContainerHighest=Color(0xFFE7E6F0)
    )
    val inter=FontFamily(
        Font(Res.font.inter_variable,FontWeight.Normal),Font(Res.font.inter_variable,FontWeight.Medium),
        Font(Res.font.inter_variable,FontWeight.SemiBold),Font(Res.font.inter_variable,FontWeight.Bold)
    )
    fun style(size:Int,line:Int,weight:FontWeight=FontWeight.Normal,tracking:Double=0.0)=TextStyle(
        fontFamily=inter,fontSize=size.sp,lineHeight=line.sp,fontWeight=weight,letterSpacing=tracking.sp
    )
    val typography=Typography(
        displayLarge=style(48,54,FontWeight.Bold,-1.4),displayMedium=style(42,48,FontWeight.Bold,-1.1),
        displaySmall=style(40,46,FontWeight.Bold,-1.2).copy(fontFeatureSettings="tnum"),
        headlineLarge=style(30,36,FontWeight.Bold,-0.8),headlineMedium=style(26,32,FontWeight.Bold,-0.6),
        headlineSmall=style(24,30,FontWeight.Bold,-0.4),
        titleLarge=style(22,28,FontWeight.Bold,-0.4),titleMedium=style(16,22,FontWeight.SemiBold,-0.1),
        titleSmall=style(14,20,FontWeight.SemiBold),bodyLarge=style(16,23),bodyMedium=style(14,20),
        bodySmall=style(12,17),labelLarge=style(14,20,FontWeight.SemiBold),labelMedium=style(12,17,FontWeight.Medium),
        labelSmall=style(11,15,FontWeight.Medium)
    )
    MaterialTheme(colorScheme=scheme,typography=typography,shapes=Shapes(small=FieldShape,medium=CardShape,large=RoundedCornerShape(18.dp)),content=content)
}

@Composable internal fun PageTitle(value:String,modifier:Modifier=Modifier) {
    Text(value,modifier=modifier,style=MaterialTheme.typography.headlineLarge,maxLines=2)
}
@Composable internal fun PageSection(value:String) {
    Text(value,style=MaterialTheme.typography.titleLarge)
}
@Composable internal fun Section(value:String) {
    Text(value,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,fontSize=17.sp,lineHeight=22.sp)
}
@Composable internal fun Small(value:String) {
    Text(value,color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodySmall,fontSize=13.sp,lineHeight=19.sp)
}
@Composable internal fun Line() { HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant) }

@Composable internal fun BigMetric(value:String,label:String,explanation:String?=null) {
    val c=MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(),shape=CardShape,color=c.surfaceVariant) {
        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text(label,Modifier.weight(1f),fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold)
                GlyphIcon(Glyph.Info,c.onSurfaceVariant,18)
            }
            Text(value,style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.Bold)
            explanation?.let { Small(it) }
        }
    }
}
@Composable internal fun MetricBox(label:String,value:String,modifier:Modifier=Modifier,icon:Glyph?=null) {
    val c=MaterialTheme.colorScheme
    Surface(modifier.heightIn(min=84.dp).border(1.dp,c.outlineVariant,CardShape),shape=CardShape,color=c.surface) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                if(icon!=null) GlyphIcon(icon,c.onSurfaceVariant,17)
                Text(label,fontSize=12.sp,lineHeight=16.sp,fontWeight=FontWeight.Medium,color=c.onSurfaceVariant)
            }
            Text(value,style=MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings="tnum"),fontWeight=FontWeight.Bold)
        }
    }
}
@Composable internal fun Panel(title:String,body:String) {
    val c=MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(),shape=CardShape,color=c.surfaceVariant) {
        Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(title,fontWeight=FontWeight.Bold,fontSize=14.sp); Small(body)
        }
    }
}
@Composable internal fun InfoNote(value:String,tinted:Boolean=false) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().then(if(tinted) Modifier.background(c.surfaceVariant,FieldShape).border(1.dp,c.outlineVariant,FieldShape).padding(11.dp) else Modifier.padding(vertical=2.dp)),
        horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.Top) {
        GlyphIcon(Glyph.Info,c.onSurfaceVariant,17)
        Text(value,Modifier.weight(1f),color=c.onSurfaceVariant,fontSize=12.sp,lineHeight=17.sp)
    }
}
@Composable internal fun IconTile(icon:Glyph) {
    Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer,CardShape),contentAlignment=Alignment.Center) {
        GlyphIcon(icon,MaterialTheme.colorScheme.primary,23)
    }
}
@Composable internal fun InsightPanel(title:String,body:String) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().background(c.surfaceVariant,CardShape).border(1.dp,c.outlineVariant,CardShape).padding(12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        IconTile(Glyph.Chart)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,fontWeight=FontWeight.Bold,fontSize=14.sp);Small(body)
        }
    }
}
@Composable internal fun MenuCard(icon:Glyph,title:String,body:String,action:()->Unit) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(CardShape).background(c.surface).border(1.dp,c.outlineVariant,CardShape)
        .clickable(role=Role.Button,onClick=action).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        IconTile(icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,fontWeight=FontWeight.Bold,fontSize=15.sp);Small(body)
        }
        GlyphIcon(Glyph.Chevron,c.onSurfaceVariant,18)
    }
}
@Composable internal fun SettingAction(label:String,description:String,icon:Glyph?=null,outlined:Boolean=false,action:()->Unit) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(CardShape).then(if(outlined) Modifier.background(c.surface).border(1.dp,c.outlineVariant,CardShape) else Modifier)
        .clickable(role=Role.Button,onClick=action).heightIn(min=66.dp).padding(horizontal=if(outlined) 12.dp else 0.dp,vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if(icon!=null) IconTile(icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(label,fontWeight=FontWeight.SemiBold,fontSize=15.sp,lineHeight=20.sp);Small(description)
        }
        GlyphIcon(Glyph.Chevron,c.onSurfaceVariant,18)
    }
    if(!outlined) Line()
}
@Composable internal fun EditorialSwitch(checked:Boolean,onCheckedChange:(Boolean)->Unit,enabled:Boolean=true,description:String?=null) {
    val c=MaterialTheme.colorScheme
    Box(Modifier.size(52.dp,48.dp).semantics { if(description!=null) contentDescription=description }
        .toggleable(value=checked,enabled=enabled,role=Role.Switch,onValueChange=onCheckedChange),contentAlignment=Alignment.Center) {
        val track=if(checked) c.primary else c.outline
        val knob=if(checked) c.onPrimary else c.surface
        Box(Modifier.size(50.dp,27.dp).background(track.copy(alpha=if(enabled) 1f else .45f),RoundedCornerShape(50)).padding(3.dp),
            contentAlignment=if(checked) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(21.dp).background(knob,RoundedCornerShape(50)))
        }
    }
}
@Composable internal fun ToggleRow(label:String,value:Boolean,icon:Glyph?=null,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if(icon!=null) IconTile(icon)
        Text(label,Modifier.weight(1f),fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold)
        EditorialSwitch(value,onChange,description=label)
    }
}
@Composable internal fun SoftButton(label:String,onClick:()->Unit,enabled:Boolean=true,modifier:Modifier=Modifier,icon:Glyph?=null,wide:Boolean=false) {
    val c=MaterialTheme.colorScheme
    Box(modifier.heightIn(min=48.dp).clip(FieldShape).clickable(enabled=enabled,role=Role.Button,onClick=onClick),
        contentAlignment=Alignment.Center) {
        Row((if(wide) Modifier.fillMaxWidth() else Modifier).background(c.primaryContainer.copy(alpha=if(enabled) 1f else .45f),FieldShape).padding(horizontal=14.dp,vertical=10.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally)) {
            if(icon!=null) GlyphIcon(icon,if(enabled)c.primary else c.onSurfaceVariant,18)
            Text(label,color=if(enabled)c.primary else c.onSurfaceVariant,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
        }
    }
}
@Composable internal fun EditorialChip(selected:Boolean,onClick:()->Unit,label:@Composable ()->Unit,modifier:Modifier=Modifier,wide:Boolean=false) {
    val c=MaterialTheme.colorScheme
    Box(modifier.heightIn(min=48.dp).clip(FieldShape).semantics { this.selected=selected }
        .clickable(role=Role.RadioButton,onClick=onClick),contentAlignment=Alignment.Center) {
        Box((if(wide) Modifier.fillMaxWidth() else Modifier).heightIn(min=36.dp).background(if(selected)c.secondaryContainer else c.background,FieldShape)
            .then(if(!selected) Modifier.border(1.dp,c.outline,FieldShape) else Modifier).padding(horizontal=12.dp,vertical=7.dp),
            contentAlignment=Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides (if(selected)c.onSecondaryContainer else c.onSurfaceVariant)) {
                ProvideTextStyle(MaterialTheme.typography.labelMedium.copy(fontWeight=FontWeight.SemiBold,fontSize=13.sp)) { label() }
            }
        }
    }
}
@Composable internal fun EditorialField(value:String,onValueChange:(String)->Unit,modifier:Modifier=Modifier,
    label:(@Composable ()->Unit)?=null,placeholder:(@Composable ()->Unit)?=null,singleLine:Boolean=true,
    shape:Shape=FieldShape,visualTransformation:VisualTransformation=VisualTransformation.None,leadingIcon:(@Composable ()->Unit)?=null) {
    val c=MaterialTheme.colorScheme
    val interaction=remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        if(label!=null) CompositionLocalProvider(LocalContentColor provides c.onSurfaceVariant) {
            ProvideTextStyle(MaterialTheme.typography.labelMedium) { label() }
        }
        BasicTextField(value=value,onValueChange=onValueChange,singleLine=singleLine,visualTransformation=visualTransformation,
            modifier=Modifier.fillMaxWidth().clip(shape).border(1.dp,if(focused)c.primary else c.outline,shape),
            textStyle=MaterialTheme.typography.bodyMedium.copy(color=c.onSurface,fontWeight=FontWeight.Medium),
            cursorBrush=SolidColor(c.primary),interactionSource=interaction,
            decorationBox={ inner ->
                Row(Modifier.fillMaxWidth().heightIn(min=48.dp).padding(horizontal=13.dp,vertical=10.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    leadingIcon?.invoke()
                    Box(Modifier.weight(1f)) {
                        if(value.isEmpty() && placeholder!=null) CompositionLocalProvider(LocalContentColor provides c.onSurfaceVariant) {
                            ProvideTextStyle(MaterialTheme.typography.bodyMedium) { placeholder() }
                        }
                        inner()
                    }
                }
            })
    }
}
@Composable internal fun Choice(label:String,value:String,options:List<Pair<String,String>>,change:(String)->Unit,icon:Glyph?=null) {
    val c=MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(label,style=MaterialTheme.typography.labelMedium,color=c.onSurfaceVariant)
        Box {
            Row(Modifier.fillMaxWidth().heightIn(min=46.dp).clip(FieldShape).border(1.dp,c.outline,FieldShape)
                .clickable(enabled=options.isNotEmpty(),role=Role.Button){expanded=true}.padding(horizontal=13.dp,vertical=9.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                if(icon!=null) GlyphIcon(icon,c.onSurfaceVariant,19)
                Text(options.firstOrNull { it.first==value }?.second ?: value.ifBlank { "Selecionar" },Modifier.weight(1f),
                    fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=2,textAlign=TextAlign.Start)
                GlyphIcon(Glyph.Down,c.onSurfaceVariant,16)
            }
            DropdownMenu(expanded,{expanded=false},modifier=Modifier.heightIn(max=320.dp),containerColor=c.surface,tonalElevation=0.dp) {
                options.forEach { (id,name)->DropdownMenuItem(text={Text(name)},onClick={change(id);expanded=false}) }
            }
        }
    }
}
@Composable internal fun EditorialDialog(onDismissRequest:()->Unit,title:@Composable ()->Unit,text:@Composable ()->Unit,
    confirmButton:@Composable ()->Unit,dismissButton:@Composable ()->Unit) {
    val c=MaterialTheme.colorScheme
    Dialog(onDismissRequest=onDismissRequest) {
        Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),color=c.surfaceContainerLow,tonalElevation=0.dp) {
            Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                CompositionLocalProvider(LocalContentColor provides c.onSurface) {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
                    Box(Modifier.weight(1f,fill=false)) {
                        ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
                    dismissButton()
                    Spacer(Modifier.width(8.dp))
                    confirmButton()
                }
            }
        }
    }
}

internal enum class Glyph { Home,Grid,Shield,Chart,Settings,Info,Search,Calendar,Lock,Bell,Profile,Rules,History,Download,Cloud,Restore,Trash,Sun,Layers,Target,Bolt,Chevron,Down }
@Composable internal fun GlyphIcon(glyph:Glyph,color:Color,dpSize:Int=20) {
    Canvas(Modifier.size(dpSize.dp)) {
        val u=size.minDimension/24f
        fun p(x:Float,y:Float)=Offset(x*u,y*u)
        val sw=1.75f*u
        val outline=Stroke(width=sw,cap=StrokeCap.Round,join=StrokeJoin.Round)
        fun line(x1:Float,y1:Float,x2:Float,y2:Float)=drawLine(color,p(x1,y1),p(x2,y2),sw,cap=StrokeCap.Round)
        fun circle(x:Float,y:Float,r:Float)=drawCircle(color,r*u,p(x,y),style=outline)
        fun dot(x:Float,y:Float,r:Float=1f)=drawCircle(color,r*u,p(x,y))
        fun rect(x:Float,y:Float,w:Float,h:Float,r:Float=2f)=drawRoundRect(color,p(x,y),Size(w*u,h*u),CornerRadius(r*u),style=outline)
        fun path(vararg points:Pair<Float,Float>,close:Boolean=false) {
            if(points.isEmpty()) return
            val q=Path().apply { moveTo(points[0].first*u,points[0].second*u);points.drop(1).forEach { lineTo(it.first*u,it.second*u) };if(close)this.close() }
            drawPath(q,color,style=outline)
        }
        when(glyph) {
            Glyph.Home -> path(3f to 11f,12f to 3f,21f to 11f,21f to 21f,15f to 21f,15f to 14f,9f to 14f,9f to 21f,3f to 21f,close=true)
            Glyph.Grid -> for(x in listOf(4f,14f))for(y in listOf(4f,14f))rect(x,y,6f,6f,1.5f)
            Glyph.Shield -> {
                val q=Path().apply{moveTo(12*u,3*u);lineTo(20*u,6*u);lineTo(20*u,12*u);quadraticBezierTo(20*u,18*u,12*u,22*u);quadraticBezierTo(4*u,18*u,4*u,12*u);lineTo(4*u,6*u);close()}
                drawPath(q,color,style=outline)
            }
            Glyph.Chart -> {line(5f,21f,5f,14f);line(12f,21f,12f,9f);line(19f,21f,19f,4f)}
            Glyph.Settings -> {
                val points=(0..31).map { i->val angle=(i*MathCompat.PI/16).toFloat();val r=if(i%4==1||i%4==2)10f else 8f; (12+r*kotlin.math.cos(angle)) to (12+r*kotlin.math.sin(angle)) }
                path(*points.toTypedArray(),close=true);circle(12f,12f,3.2f)
            }
            Glyph.Info -> {circle(12f,12f,9f);dot(12f,8f,.9f);line(12f,11f,12f,16f)}
            Glyph.Search -> {circle(10.5f,10.5f,6.7f);line(15.5f,15.5f,21f,21f)}
            Glyph.Calendar,Glyph.History -> {rect(3f,5f,18f,16f);line(3f,10f,21f,10f);line(7f,3f,7f,7f);line(17f,3f,17f,7f)}
            Glyph.Lock -> {
                rect(5f,10f,14f,11f)
                drawArc(color,180f,180f,false,p(8f,3f),Size(8*u,10*u),style=outline);line(8f,8f,8f,10f);line(16f,8f,16f,10f)
            }
            Glyph.Bell -> {
                val q=Path().apply{moveTo(4*u,18*u);lineTo(6*u,15*u);lineTo(6*u,10*u);quadraticBezierTo(6*u,4*u,12*u,4*u);quadraticBezierTo(18*u,4*u,18*u,10*u);lineTo(18*u,15*u);lineTo(20*u,18*u);close()}
                drawPath(q,color,style=outline);drawArc(color,0f,180f,false,p(10f,18f),Size(4*u,4*u),style=outline)
            }
            Glyph.Profile -> {circle(12f,7f,3.5f);val q=Path().apply{moveTo(4*u,21*u);lineTo(4*u,18*u);quadraticBezierTo(4*u,13*u,12*u,13*u);quadraticBezierTo(20*u,13*u,20*u,18*u);lineTo(20*u,21*u);close()};drawPath(q,color,style=outline)}
            Glyph.Rules -> for(y in listOf(6f,12f,18f)){dot(4f,y);line(8f,y,21f,y)}
            Glyph.Download -> {line(12f,3f,12f,16f);path(6f to 10f,12f to 16f,18f to 10f);path(4f to 18f,4f to 21f,20f to 21f,20f to 18f)}
            Glyph.Cloud -> {val q=Path().apply{moveTo(6*u,19*u);cubicTo(0f,19*u,0f,10*u,6*u,10*u);cubicTo(6*u,2*u,18*u,2*u,18*u,10*u);cubicTo(25*u,10*u,25*u,19*u,18*u,19*u);close()};drawPath(q,color,style=outline)}
            Glyph.Restore -> {drawArc(color,-135f,300f,false,p(3f,3f),Size(18*u,18*u),style=outline);path(3f to 3f,3f to 9f,9f to 9f)}
            Glyph.Trash -> {path(5f to 7f,6.5f to 21f,17.5f to 21f,19f to 7f);line(3f,7f,21f,7f);path(9f to 7f,9f to 3f,15f to 3f,15f to 7f);line(10f,11f,10f,17f);line(14f,11f,14f,17f)}
            Glyph.Sun -> {circle(12f,12f,4.5f);for(i in 0..7){val a=i*kotlin.math.PI/4;line((12+7*kotlin.math.cos(a)).toFloat(),(12+7*kotlin.math.sin(a)).toFloat(),(12+10*kotlin.math.cos(a)).toFloat(),(12+10*kotlin.math.sin(a)).toFloat())}}
            Glyph.Layers -> {path(3f to 8f,12f to 3f,21f to 8f,12f to 13f,close=true);path(3f to 12f,12f to 17f,21f to 12f);path(3f to 16f,12f to 21f,21f to 16f)}
            Glyph.Target -> {circle(12f,12f,9f);circle(12f,12f,5.5f);circle(12f,12f,2f)}
            Glyph.Bolt -> path(13f to 2f,4f to 14f,11f to 14f,10f to 22f,20f to 9f,13f to 9f,close=true)
            Glyph.Chevron -> path(9f to 5f,16f to 12f,9f to 19f)
            Glyph.Down -> path(5f to 9f,12f to 16f,19f to 9f)
        }
    }
}
private object MathCompat { const val PI=3.141592653589793 }

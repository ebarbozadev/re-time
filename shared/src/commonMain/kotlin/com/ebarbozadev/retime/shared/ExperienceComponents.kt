package com.ebarbozadev.retime.shared

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ExperienceShape=RoundedCornerShape(22.dp)
private val HeroBlue=Color(0xFF3559DB)
private val HeroDeep=Color(0xFF243D9F)

@Composable internal fun ExperienceCard(content:@Composable ColumnScope.()->Unit) {
    Surface(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.surface,shape=ExperienceShape) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}

@Composable internal fun WeekStrip(days:List<CalendarDay>,selected:String,today:String,choose:(String)->Unit) {
    if(days.isEmpty()) return
    val c=MaterialTheme.colorScheme
    val names=listOf("S","T","Q","Q","S","S","D")
    val fullNames=listOf("Segunda-feira","Terça-feira","Quarta-feira","Quinta-feira","Sexta-feira","Sábado","Domingo")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        days.forEachIndexed { index,day ->
            val active=day.date==selected
            val available=day.date<=today
            Column(Modifier.weight(1f).heightIn(min=64.dp).clip(RoundedCornerShape(16.dp))
                .background(if(active)c.primary else c.surface)
                .semantics { this.selected=active; contentDescription=fullNames.getOrElse(index){""}+", "+day.date }
                .clickable(enabled=available,role=Role.Tab){choose(day.date)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                val color=if(active)c.onPrimary else if(available)c.onSurface else c.onSurfaceVariant.copy(alpha=.55f)
                Text(names.getOrElse(index){""},fontSize=11.sp,color=color,fontWeight=FontWeight.Medium)
                Text(day.number.toString(),fontSize=17.sp,fontWeight=FontWeight.Bold,color=color)
            }
        }
    }
}

@Composable internal fun UsageHero(label:String,value:Long?,comparison:String?,onInfo:()->Unit) {
    Column(Modifier.fillMaxWidth().clip(ExperienceShape).background(Brush.linearGradient(listOf(HeroBlue,HeroDeep))).padding(20.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text(label,Modifier.weight(1f),fontSize=14.sp,fontWeight=FontWeight.Medium,color=Color(0xFFE7EDFF))
            IconButton(onClick=onInfo) { GlyphIcon(Glyph.Info,Color.White,20) }
        }
        Crossfade(targetState=value,animationSpec=tween(MotionSpec.Metric),label="usageMetric") { amount ->
            Text(amount?.let(::formatUsageDuration) ?: "—",color=Color.White,
                style=MaterialTheme.typography.displayLarge.copy(fontFeatureSettings="tnum"),fontWeight=FontWeight.Bold)
        }
        Text(comparison ?: if(value==null) "Aguardando seus registros" else "Tempo observado",color=Color(0xFFE7EDFF),fontSize=13.sp)
    }
}

@Composable internal fun ControlHero(create:()->Unit) {
    Column(Modifier.fillMaxWidth().clip(ExperienceShape).background(Brush.linearGradient(listOf(HeroDeep,HeroBlue))).padding(22.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        GlyphIcon(Glyph.Shield,Color.White,30)
        Text("Seu tempo, suas regras.",color=Color.White,style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
        Text("Configure limites de acordo com sua rotina.",color=Color(0xFFE7EDFF),fontSize=14.sp)
        Button(onClick=create,colors=ButtonDefaults.buttonColors(containerColor=Color.White,contentColor=HeroDeep),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) { Text("Criar uma regra") }
    }
}

@Composable internal fun ProfileTile(name:String,profile:ProfileRecord?,modifier:Modifier=Modifier,status:String?=null,edit:()->Unit) {
    val c=MaterialTheme.colorScheme
    val glyph=when(name) {"Trabalho"->Glyph.Rules;"Estudo"->Glyph.Target;"Descanso"->Glyph.Sun;else->Glyph.Profile}
    Column(modifier.clip(ExperienceShape).background(c.surface).clickable(role=Role.Button,onClick=edit).heightIn(min=120.dp).padding(14.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp)) {
        IconTile(glyph)
        Text(name,fontSize=15.sp,fontWeight=FontWeight.Bold)
        Small(status ?: if(profile==null) if(name=="Personalizado")"Criar perfil" else "Configurar" else "Configurar")
    }
}

@Composable private fun classificationColor(label:String):Color {
    val dark=MaterialTheme.colorScheme.background==Color(0xFF101216)
    return when(label.lowercase()) {
        "produtivo" -> if(dark) Color(0xFF6DD6AD) else Color(0xFF16835E)
        "lazer" -> if(dark) Color(0xFF9CAEFF) else Color(0xFF3559DB)
        "distração","distracao" -> if(dark) Color(0xFFF4B087) else Color(0xFFB75A28)
        else -> if(dark) Color(0xFF9DA8B9) else Color(0xFF697687)
    }
}
@Composable internal fun DistributionCard(values:List<Pair<String,Long>>,onInfo:()->Unit) {
    val total=values.sumOf { it.second }
    ExperienceCard {
        if(total<=0) Small("Classifique seus aplicativos para explorar sua rotina.")
        else {
            Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(8.dp))) {
                values.filter { it.second>0 }.forEach { (label,value) ->
                    Box(Modifier.weight(value.toFloat()/total).fillMaxHeight().background(classificationColor(label)))
                }
            }
            values.forEach { (label,value) ->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(classificationColor(label)))
                    Text(label,Modifier.weight(1f),fontSize=13.sp,fontWeight=FontWeight.Medium)
                    Small(kotlin.math.round(value.toDouble()/total*100).toInt().toString()+"%")
                    Text(formatUsageDuration(value),fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                }
            }
        }
        TextButton(onClick=onInfo){Text("Sobre a distribuição")}
    }
}

@Composable internal fun DurationEditor(value:String,change:(String)->Unit,max:Int,unit:String) {
    val c=MaterialTheme.colorScheme
    val step=if(unit=="min") 5 else 1
    val number=(value.toIntOrNull() ?: 1).coerceIn(1,max)
    val haptic=androidx.compose.ui.platform.LocalHapticFeedback.current
    ExperienceCard {
        Small(if(unit=="min") "Duração" else if(unit=="s") "Tempo de pausa" else "Quantidade")
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
            OutlinedButton(onClick={change((number-step).coerceAtLeast(1).toString());haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)},enabled=number>1){Text("−")}
            Text(number.toString()+" "+unit,fontSize=25.sp,fontWeight=FontWeight.Bold,color=c.primary)
            OutlinedButton(onClick={change((number+step).coerceAtMost(max).toString());haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)},enabled=number<max){Text("+")}
        }
        if(unit=="min") Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            listOf(15,30,60).filter { it<=max }.forEach { preset -> EditorialChip(number==preset,{change(preset.toString())},{Text(preset.toString()+"m")}) }
        }
        EditorialField(value,{change(it.filter(Char::isDigit).take(5))},label={Text("Valor exato ("+unit+")")},singleLine=true)
    }
}

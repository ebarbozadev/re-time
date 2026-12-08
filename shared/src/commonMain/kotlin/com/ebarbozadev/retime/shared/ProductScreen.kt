package com.ebarbozadev.retime.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Shape = RoundedCornerShape(10.dp)
private enum class Page(val title: String,val label: String) {
    Home("Hoje","Início"), Apps("Aplicativos","Apps"), Control("Controle","Controle"),
    Analysis("Análises","Análises"), Settings("Ajustes","Ajustes")
}
private val kindNames=mapOf(
    RuleKind.Daily to "Limite diário",RuleKind.Weekly to "Limite semanal",RuleKind.Session to "Por sessão",
    RuleKind.Openings to "Aberturas diárias",RuleKind.ForbiddenHours to "Horário proibido",
    RuleKind.AllowedHours to "Horário permitido",RuleKind.Interval to "Intervalo entre acessos",
    RuleKind.Always to "Bloqueio permanente",RuleKind.Pause to "Pausa de conscientização"
)
private val levelNames=mapOf(RestrictionLevel.Notice to "Conscientização",RestrictionLevel.Flexible to "Flexível",RestrictionLevel.Strict to "Rigoroso")
private fun ruleName(rule: RuleRecord) = kindNames[runCatching { RuleKind.valueOf(rule.kind) }.getOrNull()] ?: rule.kind
private fun clock(m: Int) = (m/60).toString().padStart(2,'0')+":"+(m%60).toString().padStart(2,'0')
private fun parseClock(s: String): Int? {
    val p=s.split(":"); if(p.size!=2) return null
    val h=p[0].toIntOrNull() ?: return null; val m=p[1].toIntOrNull() ?: return null
    return if(h in 0..23 && m in 0..59) h*60+m else null
}
private fun ruleValue(rule: RuleRecord): String = when(rule.kind) {
    RuleKind.ForbiddenHours.name, RuleKind.AllowedHours.name -> clock(rule.startMinute)+" – "+clock(rule.endMinute)
    RuleKind.Always.name -> "Até desativar"
    RuleKind.Openings.name -> rule.amount.toString()+" acessos"
    RuleKind.Pause.name -> rule.amount.toString()+" s"
    else -> formatUsageDuration(rule.amount*60_000)
}
private fun elapsed(value: Long?): String = value?.let(::formatUsageDuration) ?: "—"
private fun shortDate(value: String) = if(value.length>=10) value.substring(8,10)+"/"+value.substring(5,7) else value

@Composable fun ReTimeScreen(s: ProductState, icons: Map<String,ImageBitmap>, actions: ProductActions) {
    var page by remember { mutableStateOf(Page.Home) }
    var controlSection by remember { mutableStateOf("") }
    var settingsSection by remember { mutableStateOf("") }
    var analysisSection by remember { mutableStateOf("Resumo") }
    var analysisDate by remember { mutableStateOf<String?>(null) }
    var homeDate by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf("Todos") }
    var appSort by remember { mutableStateOf("Uso") }
    var info by remember { mutableStateOf<Pair<String,String>?>(null) }
    val haptic=LocalHapticFeedback.current
    var selected by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var ruleDraft by remember { mutableStateOf<RuleRecord?>(null) }
    var profileDraft by remember { mutableStateOf<ProfileRecord?>(null) }
    var goalDraft by remember { mutableStateOf<GoalRecord?>(null) }
    var classDraft by remember { mutableStateOf<SessionRecord?>(null) }
    var confirm by remember { mutableStateOf("") }
    var passwordMode by remember { mutableStateOf("") }
    val catalog=(s.catalog+s.todayApps.map { CatalogApp(it.appId,it.name) }).distinctBy { it.id }
    val categories=s.settings.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    fun newRule(app: String?=null) {
        val target=app ?: s.catalog.firstOrNull { it.canControl }?.id
        ruleDraft=when {
            target!=null -> RuleRecord("",target,false,RuleKind.Daily.name,30,RestrictionLevel.Notice.name)
            categories.isNotEmpty() -> RuleRecord("",categories.first(),true,RuleKind.Daily.name,30,RestrictionLevel.Notice.name)
            else -> RuleRecord("","",false,RuleKind.Daily.name,30,RestrictionLevel.Notice.name)
        }
    }

    ReTimeTheme(s.theme) {
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                key(page,selected,controlSection,settingsSection) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=18.dp),
                        verticalArrangement=Arrangement.spacedBy(16.dp)) {
                        val id=selected
                        if(id!=null) {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                TextButton(onClick={selected=null}) { Text("‹  Voltar") }
                                Spacer(Modifier.width(6.dp))
                                Text(s.appName(id),fontSize=23.sp,fontWeight=FontWeight.Bold,maxLines=2)
                            }
                            AppDetail(s,id,icons[id],actions,{newRule(id)},{ruleDraft=it})
                        } else {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                if(page==Page.Control && controlSection.isNotEmpty()) {
                                    Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
                                        TextButton(onClick={controlSection=""}) { Text("‹") }
                                        PageTitle(when(controlSection) { "rules"->"Regras";"profiles"->"Perfis";else->"Intervenções" })
                                    }
                                } else if(page==Page.Settings && settingsSection.isNotEmpty()) {
                                    Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
                                        TextButton(onClick={settingsSection=""}) { Text("‹ Voltar") }
                                        PageTitle(settingsSection,Modifier.weight(1f))
                                    }
                                } else PageTitle(page.title,Modifier.weight(1f))
                                if(page==Page.Control) {
                                    if(controlSection=="rules") SoftButton("+ Nova regra",{newRule()},enabled=!s.loading)
                                    else if(controlSection=="profiles") SoftButton("+ Novo perfil",{profileDraft=ProfileRecord("","")},enabled=!s.loading)
                                } else if(page==Page.Home || page==Page.Analysis) IconButton(onClick={
                                    info="Sobre seus dados" to "O tempo é uma estimativa dos eventos de uso disponibilizados pelo Android. Dias e horários sem observações não equivalem a zero. Os desbloqueios são eventos observados da tela de bloqueio; notificações são contadas após a conexão do serviço. Os dados são atualizados ao abrir o app e periodicamente durante o uso."
                                }) { GlyphIcon(Glyph.Info,MaterialTheme.colorScheme.onSurfaceVariant,22) }
                            }
                            if(s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                            s.error?.let { error -> MenuCard(Glyph.Info,"Não foi possível atualizar","Toque para tentar novamente.") { actions.refresh() }; TextButton(onClick={info="Detalhes da atualização" to error}){Text("Ver detalhes")} }
                            when(page) {
                                Page.Home -> {
                                    val chosen=homeDate.takeIf { it==s.date || s.calendarWeek.any { day -> day.date==it && day.date<=s.date } } ?: s.date
                                    val day=s.currentZoneDays.firstOrNull { it.date==chosen }
                                    val calendar=s.calendarWeek.firstOrNull { it.date==chosen }
                                    val isToday=chosen==s.date
                                    Small(if(isToday) s.dateLabel else day?.label ?: chosen)
                                    WeekStrip(s.calendarWeek,chosen,s.date) { homeDate=it;haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                                    if(s.access!=UsageAccess.Authorized && s.date.isNotBlank()) {
                                        MenuCard(Glyph.Shield,"Comece a conhecer seu tempo","Permita o acesso ao uso para acompanhar sua rotina.") { actions.usageSettings() }
                                    }
                                    val comparison=if(isToday) comparableDailyChange(s,day) else null
                                    UsageHero(if(isToday) "Tempo de uso hoje" else "Tempo de uso",day?.observedMillis,
                                        comparison?.let { comparisonLabel(it,"ontem, no mesmo intervalo") },
                                        onInfo={info="Tempo de uso" to "Estimativa a partir de eventos do Android. O tempo de apps simultâneos é contado uma vez no total. Comparações usam intervalos equivalentes quando há registros suficientes; não certificam cobertura completa."})
                                    if("metrics" !in s.hiddenDashboardSections) {
                                        val from=calendar?.start ?: day?.dayStart
                                        val until=calendar?.end ?: day?.dayEnd
                                        val n=if(from!=null&&until!=null) s.notifications.count { it.at>=from && it.at<until && it.at<=s.now } else 0
                                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                            MetricBox("Desbloqueios",day?.unlocks?.toString() ?: "—",Modifier.weight(1f),Glyph.Lock)
                                            MetricBox("Notificações",if(n>0)n.toString() else "—",Modifier.weight(1f),Glyph.Bell)
                                        }
                                    }
                                    if("chart" !in s.hiddenDashboardSections && day!=null && day.observedMillis!=null) {
                                        ExperienceCard { Section("Atividade por horário"); BarChart(day.hours(),day.hourLabels.split("|"),3_600_000) }
                                    }
                                    if(day!=null && s.sessions.any { it.dayKey==day.key }) {
                                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                            Section("Distribuição do tempo")
                                            TextButton(onClick={analysisDate=chosen;analysisSection="Produtividade";page=Page.Analysis}) { Text("Detalhes") }
                                        }
                                        DistributionCard(classifiedDurations(s,s.sessions.filter { it.dayKey==day.key }),{info="Distribuição do tempo" to "Soma de sessões por aplicativo, excluindo apps marcados para não contar na produtividade. Atividades simultâneas podem se sobrepor. As cores representam a classificação registrada da sessão."})
                                    }
                                    if("apps" !in s.hiddenDashboardSections) {
                                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                            Section("Apps mais usados")
                                            TextButton(onClick={page=Page.Apps}) { Text("Ver todos") }
                                        }
                                        val used=s.apps.filter { day!=null && it.dayKey==day.key }.sortedByDescending { it.millis }.take(5)
                                        if(used.isEmpty()&&s.access==UsageAccess.Authorized&&!s.loading) MenuCard(Glyph.Chart,"Seu dia começa aqui","Os apps aparecem conforme você os utiliza.") { page=Page.Apps }
                                        if(used.isNotEmpty()) ExperienceCard {
                                            used.forEach { row -> UsageRow(s,row.appId,row.millis,icons[row.appId],showLimits=isToday,onClick={page=Page.Apps;selected=row.appId}) }
                                        }
                                    }
                                    if("goals" !in s.hiddenDashboardSections && isToday) {
                                        if(s.goals.isNotEmpty()) GoalsSection(s,actions,{goalDraft=it})
                                        else MenuCard(Glyph.Target,"Defina uma meta","Escolha como quer usar seu tempo.") { goalDraft=GoalRecord("","",60) }
                                    }
                                    if("insights" !in s.hiddenDashboardSections && isToday && day?.observedMillis!=null)
                                        MenuCard(Glyph.Chart,"Conheça seus hábitos","Explore horários e recomendações.") { analysisDate=null;analysisSection="Hábitos";page=Page.Analysis }
                                    TextButton(onClick={settingsSection="Personalizar painel";page=Page.Settings}) { Text("Personalizar painel") }
                                }
                                Page.Apps -> {
                                    EditorialField(search,{search=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Buscar aplicativo")},shape=Shape,leadingIcon={GlyphIcon(Glyph.Search,MaterialTheme.colorScheme.onSurfaceVariant,20)})
                                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                        listOf("Todos","Com limites","Categorias").forEach { filter ->
                                            EditorialChip(appFilter==filter,{appFilter=filter;category=""},{Text(filter)})
                                        }
                                    }
                                    if(appFilter=="Categorias") {
                                        if(categories.isEmpty()) MenuCard(Glyph.Layers,"Organize seus aplicativos","Abra um app e atribua uma categoria.") { appFilter="Todos" }
                                        else Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                            EditorialChip(category.isEmpty(),{category=""},{Text("Todas")})
                                            categories.forEach { c->EditorialChip(category==c,{category=c},{Text(c)}) }
                                        }
                                    }
                                    val used=s.todayApps.associateBy { it.appId }
                                    val filtered=catalog.filter {
                                        (appFilter!="Categorias" || (category.isEmpty() && s.settingsFor(it.id).category.isNotBlank()) || (category.isNotBlank() && s.settingsFor(it.id).category==category)) &&
                                        (appFilter!="Com limites" || hasConfiguredRule(s,it.id)) &&
                                        (it.name.contains(search,true)||it.id.contains(search,true))
                                    }
                                    val visible=if(appSort=="Nome") filtered.sortedBy { it.name.lowercase() }
                                        else filtered.sortedWith(compareByDescending<CatalogApp> { used[it.id]?.millis ?: -1L }.thenBy { it.name.lowercase() })
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                        Text(if(appSort=="Uso") "MAIS UTILIZADOS" else "ORDEM ALFABÉTICA",fontSize=11.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onSurfaceVariant,letterSpacing=1.sp)
                                        TextButton(onClick={appSort=if(appSort=="Uso")"Nome" else "Uso"}) { Text(if(appSort=="Uso") "Por nome" else "Por tempo") }
                                    }
                                    if(s.access!=UsageAccess.Authorized && s.date.isNotBlank()) MenuCard(Glyph.Shield,"Ative o acompanhamento","Veja o tempo de uso dos seus apps.") { actions.usageSettings() }
                                    if(visible.isEmpty()&&!s.loading) Small(if(appFilter=="Com limites") "Nenhum limite configurado. Crie uma regra em Controle." else "Nenhum aplicativo encontrado.")
                                    if(visible.isNotEmpty()) ExperienceCard {
                                        visible.forEach { item -> UsageRow(s,item.id,used[item.id]?.millis,icons[item.id],relativeTo=s.todayApps.maxOfOrNull { it.millis },onClick={selected=item.id}) }
                                    }
                                }
                                Page.Control -> {
                                    val connected=s.interventionConsent && s.interventionReady
                                    val configure={if(s.interventionConsent) actions.accessibilitySettings() else confirm="consent"}
                                    if(controlSection.isEmpty()) {
                                        ControlHero { haptic.performHapticFeedback(HapticFeedbackType.LongPress);newRule() }
                                        if(!connected) MenuCard(Glyph.Shield,"Ativar intervenções","Permita que o Re:Time aplique suas regras.") { configure() }
                                        Section("Perfis de utilização")
                                        val templates=listOf("Trabalho","Estudo","Descanso","Personalizado")
                                        templates.chunked(2).forEach { names ->
                                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                                names.forEach { name ->
                                                    val existing=s.profiles.firstOrNull { it.name.equals(name,true) }
                                                    ProfileTile(name,existing,Modifier.weight(1f)) {
                                                        profileDraft=existing ?: ProfileRecord("",if(name=="Personalizado") "" else name)
                                                    }
                                                }
                                            }
                                        }
                                        MenuCard(Glyph.Profile,"Todos os perfis","${s.profiles.size} perfil(is) configurado(s)") { controlSection="profiles" }
                                        MenuCard(Glyph.Rules,"Regras de utilização","${s.rules.count { it.enabled }} ativa(s) · ${s.rules.size} configurada(s)") { controlSection="rules" }
                                        MenuCard(Glyph.History,"Histórico de intervenções","Veja as intervenções registradas.") { controlSection="history" }
                                    } else {
                                        if(controlSection.isEmpty() || controlSection=="rules") {
                                            if(!connected) {
                                                Panel("Intervenções não conectadas","As regras podem ser salvas; isso não significa que o Android esteja aplicando bloqueios.")
                                                Button(onClick=configure,shape=Shape) { Text("Configurar intervenções") }
                                            } else InfoNote("Intervenções experimentais: horários, bloqueio permanente e pausa em apps elegíveis. Contadores estimados não disparam bloqueios rígidos.",true)
                                            Section("Regras")
                                            if(s.rules.isEmpty()) InfoNote("Nenhuma regra configurada. Use Nova regra para começar.",true)
                                            s.rules.sortedBy { it.target }.forEach { rule ->
                                                Surface(shape=Shape,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth().border(1.dp,MaterialTheme.colorScheme.outlineVariant,Shape)) {
                                                    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                                        Column(Modifier.weight(1f).clickable { ruleDraft=rule }) {
                                                            Text(if(rule.group) rule.target+" · categoria" else s.appName(rule.target),fontWeight=FontWeight.SemiBold)
                                                            Small(ruleName(rule)+" · "+ruleValue(rule))
                                                            Small(levelNames[runCatching { RestrictionLevel.valueOf(rule.level) }.getOrNull()] ?: rule.level)
                                                        }
                                                        EditorialSwitch(rule.enabled,{actions.saveRule(rule.copy(enabled=it))},!s.loading,"Ativar regra")
                                                    }
                                                }
                                            }
                                        }
                                        if(controlSection.isEmpty() || controlSection=="profiles") {
                                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                                Section("Perfis")
                                                SoftButton("+ Novo perfil",{profileDraft=ProfileRecord("","")})
                                            }
                                            if(s.profiles.isEmpty()) Small("Crie perfis de trabalho, estudo ou descanso. Associe regras ao perfil no editor.")
                                            Column {
                                                s.profiles.forEach { profile ->
                                                    Row(Modifier.fillMaxWidth().clickable { profileDraft=profile }.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                                                        IconTile(Glyph.Profile)
                                                        Spacer(Modifier.width(12.dp))
                                                        Column(Modifier.weight(1f)) {
                                                            Text(profile.name,fontWeight=FontWeight.SemiBold)
                                                            Small(if(profile.scheduled) clock(profile.startMinute)+" – "+clock(profile.endMinute) else "Ativação manual")
                                                        }
                                                        EditorialSwitch(profile.enabled,{actions.saveProfile(profile.copy(enabled=it))},!s.loading,"Ativar perfil")
                                                    }
                                                    Line()
                                                }
                                            }
                                        }
                                        if(controlSection.isEmpty() || controlSection=="history") {
                                            Section("Intervenções registradas")
                                            if(s.interventions.isEmpty()) InfoNote("Nenhuma intervenção registrada.",true)
                                            Column {
                                                s.interventions.take(8).forEach { event ->
                                                    Column(Modifier.fillMaxWidth().padding(vertical=10.dp)) {
                                                        Text(s.appName(event.appId),fontWeight=FontWeight.Medium)
                                                        Small((s.timeLabels[event.at] ?: "")+" · "+event.outcome)
                                                    }
                                                    Line()
                                                }
                                            }
                                        }
                                    }
                                }
                                Page.Analysis -> AnalysisPage(s,actions,{classDraft=it},{goalDraft=it},{ruleDraft=it},{confirm="export"},analysisSection,{analysisSection=it},{info=it},analysisDate)
                                Page.Settings -> {
                                    when(settingsSection) {
                                        "" -> ExperienceCard {
                                            SettingAction("Permissões","Acompanhamento e intervenções",Glyph.Shield) { settingsSection="Permissões" }
                                            SettingAction("Aparência","Tema claro, escuro ou automático",Glyph.Sun) { settingsSection="Aparência" }
                                            SettingAction("Personalizar painel","Escolha o que aparece no início",Glyph.Grid) { settingsSection="Personalizar painel" }
                                            SettingAction("Dados e privacidade","Exportação, backup e exclusão",Glyph.Lock) { settingsSection="Dados e privacidade" }
                                            SettingAction("Conta","Uso local, sem cadastro",Glyph.Profile) { settingsSection="Conta" }
                                            SettingAction("Sobre","Re:Time e integridade dos dados",Glyph.Info) { settingsSection="Sobre" }
                                        }
                                        "Permissões" -> {
                                            SettingAction("Acesso aos dados de uso",if(s.access==UsageAccess.Authorized) "Autorizado" else "Não autorizado",Glyph.Shield,true,actions.usageSettings)
                                            ToggleRow("Atualizar em segundo plano",s.backgroundMonitoring,onChange=actions.setBackgroundMonitoring)
                                            Small("Atualização local a cada 30 minutos, sujeita ao Android.")
                                            SettingAction("Acesso às notificações",if(s.listenerConnected&&s.notificationsAllowed) "Conectado" else if(s.notificationsAllowed) "Aguardando conexão" else "Não autorizado",Glyph.Bell,true,actions.notificationSettings)
                                            ToggleRow("Consentir intervenções",s.interventionConsent) { if(it) confirm="consent" else actions.setInterventionConsent(false) }
                                            Small("O serviço observa somente o aplicativo ativo, sem ler mensagens ou conteúdo da tela.")
                                            SettingAction("Serviço de intervenção",if(s.interventionReady) "Conectado" else "Desconectado",Glyph.Bolt,true) { if(s.interventionConsent) actions.accessibilitySettings() else confirm="consent" }
                                            if(!s.interventionConsent) Small("Nenhuma intervenção será aplicada sem consentimento.")
                                            TextButton(onClick=actions.refresh,enabled=!s.loading){Text("Verificar permissões")}
                                        }
                                        "Aparência" -> Choice("Tema",s.theme,listOf("System" to "Automático","Light" to "Claro","Dark" to "Escuro"),actions.setTheme,Glyph.Sun)
                                        "Personalizar painel" -> ExperienceCard {
                                            dashboardSections.forEach { (key,label) ->
                                                val glyph=when(key) { "chart"->Glyph.Chart;"metrics"->Glyph.Lock;"apps"->Glyph.Grid;"goals"->Glyph.Target;else->Glyph.Layers }
                                                ToggleRow(label,key !in s.hiddenDashboardSections,glyph) { actions.setDashboardSection(key,it) }
                                                Line()
                                            }
                                        }
                                        "Dados e privacidade" -> ExperienceCard {
                                            SettingAction("Exportar histórico CSV","Arquivo local com uso dos apps",Glyph.Download) { confirm="export" }
                                            SettingAction("Backup criptografado","Somente configurações",Glyph.Cloud) { passwordMode="backup" }
                                            SettingAction("Restaurar configurações","Substitui regras, perfis e metas",Glyph.Restore) { passwordMode="restore" }
                                            SettingAction("Excluir histórico","Mantém suas configurações",Glyph.Trash) { confirm="delete" }
                                        }
                                        "Conta" -> Panel("Seus dados, no seu dispositivo","O Re:Time funciona sem cadastro. Login e sincronização em nuvem ainda não estão disponíveis.")
                                        "Sobre" -> {
                                            Section("Re:Time")
                                            Small("Uma relação mais consciente com seu tempo.")
                                            InfoNote("Versão de desenvolvimento. Monitoramento estimado e intervenções experimentais; validação em dispositivos reais pendente.",true)
                                            TextButton(onClick={info="Como os dados são calculados" to "O uso é reconstruído a partir dos eventos Android disponíveis. Ausência de dados não equivale a zero. Notificações são observadas após conexão. Regras baseadas em contadores estimados não impõem bloqueios rígidos."}) { Text("Entenda seus dados") }
                                            TextButton(onClick=actions.refresh,enabled=!s.loading) { Text("Atualizar dados") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Line()
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal=8.dp,vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    Page.entries.forEach { item ->
                        val active=item==page
                        val color=if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        val glyph=when(item) { Page.Home->Glyph.Home;Page.Apps->Glyph.Grid;Page.Control->Glyph.Shield;Page.Analysis->Glyph.Chart;Page.Settings->Glyph.Settings }
                        Column(Modifier.weight(1f).heightIn(min=58.dp).clip(RoundedCornerShape(12.dp))
                            .background(if(active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .semantics { this.selected=active }
                            .clickable(role=Role.Tab) { page=item;selected=null;controlSection="";settingsSection="";if(item==Page.Analysis) analysisDate=null },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                            GlyphIcon(glyph,color,22)
                            Spacer(Modifier.height(5.dp))
                            Text(item.label,fontSize=11.sp,color=color,fontWeight=if(active) FontWeight.SemiBold else FontWeight.Medium,maxLines=1,letterSpacing=0.sp)
                        }
                    }
                }
            }
        }
        info?.let { note -> EditorialDialog(onDismissRequest={info=null},title={Text(note.first)},text={Text(note.second)},confirmButton={Button(onClick={info=null}){Text("Entendi")}},dismissButton={}) }
        ruleDraft?.let { draft -> RuleEditor(draft,s,categories,{ruleDraft=null},{actions.saveRule(it);ruleDraft=null},{
            actions.deleteRule(it);ruleDraft=null
        }) }
        profileDraft?.let { ProfileEditor(it,{profileDraft=null},{p->actions.saveProfile(p);profileDraft=null},{id->actions.deleteProfile(id);profileDraft=null}) }
        goalDraft?.let { GoalEditor(it,categories,{goalDraft=null},{g->actions.saveGoal(g);goalDraft=null},{id->actions.deleteGoal(id);goalDraft=null}) }
        classDraft?.let { slice ->
            var label by remember(slice) { mutableStateOf(slice.classification) }
            EditorialDialog(onDismissRequest={classDraft=null},title={Text("Classificar sessão")},text={
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Small(s.appName(slice.appId)+" · "+formatUsageDuration(slice.end-slice.start))
                    EditorialField(label,{label=it.take(60)},label={Text("Classificação personalizada")},singleLine=true)
                }
            },confirmButton={Button(shape=Shape,onClick={actions.reclassify(slice,label);classDraft=null}){Text("Salvar")}},
                dismissButton={TextButton(onClick={classDraft=null}){Text("Cancelar")}})
        }
        if(confirm.isNotEmpty()) {
            val title=when(confirm) { "consent"->"Permitir intervenção voluntária?";"export"->"Exportar dados de uso?";else->"Excluir histórico?" }
            val body=when(confirm) {
                "consent"->"O Re:Time observa a mudança de aplicativo pelo serviço de acessibilidade, sem ler o conteúdo da tela. Pode redirecionar apps elegíveis conforme regras escolhidas e registrar o identificador do aplicativo e o horário da intervenção somente no dispositivo. Esses dados não são enviados pelo Re:Time a terceiros. Ajustes, emergência e desinstalação permanecem disponíveis. O consentimento pode ser revogado aqui e no Android."
                "export"->"O CSV contém nomes dos aplicativos e durações observadas. Escolha um destino seguro. A exportação não é criptografada."
                else->"Esta ação exclui observações, sessões, notificações e eventos de intervenção salvos. Não apaga dados nativos do Android. Não reimportaremos períodos anteriores à exclusão."
            }
            EditorialDialog(onDismissRequest={confirm=""},title={Text(title)},text={Text(body)},
                confirmButton={Button(shape=Shape,onClick={when(confirm){"consent"->{actions.setInterventionConsent(true);actions.accessibilitySettings()};"export"->actions.exportCsv();else->actions.clearHistory()};confirm=""}){Text("Confirmar")}},
                dismissButton={TextButton(onClick={confirm=""}){Text("Cancelar")}})
        }
        if(passwordMode.isNotEmpty()) PasswordDialog(passwordMode=="restore",{passwordMode=""},{password->
            if(passwordMode=="restore") actions.importSettings(password) else actions.exportSettings(password)
            passwordMode=""
        })
    }
}

@Composable private fun UsagePermission(s: ProductState,a: ProductActions) {
    if(s.access!=UsageAccess.Authorized) {
        Panel("Acesso ao uso",accessMessage(s.access)+" O histórico já salvo pode ser consultado; não serão coletados novos dados sem autorização.")
        OutlinedButton(onClick=a.usageSettings,shape=Shape) { Text("Permitir acesso") }
    } else Unit
}
@Composable private fun AppIcon2(name: String,icon: ImageBitmap?,size: Int=44) {
    if(icon!=null) Image(icon,null,Modifier.size(size.dp))
    else Box(Modifier.size(size.dp).background(MaterialTheme.colorScheme.surfaceVariant,Shape),contentAlignment=Alignment.Center) {
        Text(name.firstOrNull()?.uppercase() ?: "?",fontWeight=FontWeight.SemiBold)
    }
}
@Composable private fun ProgressLine(fraction: Float) {
    val color=MaterialTheme.colorScheme.primary
    val animated by animateFloatAsState(fraction.coerceIn(0f,1f),label="progress")
    Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.outline,RoundedCornerShape(4.dp))) {
        Box(Modifier.fillMaxWidth(animated).fillMaxHeight().background(color,RoundedCornerShape(4.dp)))
    }
}
@Composable private fun UsageRow(s: ProductState,id: String,millis: Long?,icon: ImageBitmap?,showLimits:Boolean=true,relativeTo:Long?=null,onClick:()->Unit) {
    val rule=s.rules.filter { it.enabled&&!it.group&&it.target==id&&it.kind==RuleKind.Daily.name&&it.days and (1 shl s.weekday)!=0&&(it.profile.isBlank()||it.profile in s.currentProfiles()) }.minByOrNull { it.amount }.takeIf { showLimits && !s.settingsFor(id).excludeControl }
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).heightIn(min=68.dp).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        AppIcon2(s.appName(id),icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(s.appName(id),fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=15.sp,letterSpacing=(-0.15).sp)
                    Small(if(rule!=null) "Limite: "+ruleValue(rule) else if(showLimits && hasConfiguredRule(s,id)) "Regra configurada" else if(s.settingsFor(id).category.isNotBlank()) s.settingsFor(id).category else if(showLimits) "Sem limite" else "Uso observado")
                }
                Column(horizontalAlignment=Alignment.End) {
                    Text(elapsed(millis),fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                    if(rule!=null && millis!=null && millis>=rule.amount*60_000L) Text("Limite atingido (estim.)",fontSize=10.sp,color=MaterialTheme.colorScheme.error)
                    else if(rule!=null && millis!=null) Small("Restam aprox. "+formatUsageDuration(rule.amount*60_000L-millis))
                }
            }
            if(rule!=null&&millis!=null&&rule.amount>0) ProgressLine(millis.toFloat()/(rule.amount*60_000f))
            else if(relativeTo!=null&&relativeTo>0&&millis!=null) ProgressLine(millis.toFloat()/relativeTo)
        }
        GlyphIcon(Glyph.Chevron,MaterialTheme.colorScheme.onSurfaceVariant,18)
    }
    Line()
}
@Composable private fun DayChart(day: DayRecord?) {
    Section("Uso por horário")
    if(day==null) { Panel("Sem observação","O gráfico será exibido quando houver intervalos registrados."); return }
    BarChart(day.hours(),day.hourLabels.split("|"),3_600_000)
}
@Composable private fun BarChart(values: List<Long?>,labels: List<String>,minimumMax: Long=60_000L) {
    if(values.isEmpty()||values.all { it==null }) { Small("Sem dados disponíveis para este gráfico."); return }
    val max=maxOf(minimumMax,values.filterNotNull().maxOrNull() ?: 0L)
    val blue=MaterialTheme.colorScheme.primary
    val divider=MaterialTheme.colorScheme.outline
    val description=labels.zip(values).joinToString("; ") { (l,v)->l+": "+elapsed(v) }
    var picked by remember(values,labels) { mutableIntStateOf(-1) }
    val haptic=LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(138.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Small(elapsed(max)); Small(elapsed(max/2)); Small("0")
        }
        Column(Modifier.weight(1f)) {
            Canvas(Modifier.fillMaxWidth().height(138.dp).pointerInput(values) { detectTapGestures { pos -> picked=(pos.x/size.width*values.size).toInt().coerceIn(0,values.lastIndex);haptic.performHapticFeedback(HapticFeedbackType.LongPress) } }.semantics { contentDescription=description }) {
                for(i in 0..2) { val y=size.height*i/2;drawLine(divider,Offset(0f,y),Offset(size.width,y),1.dp.toPx()) }
                val step=size.width/values.size
                values.forEachIndexed { i,v-> if(v!=null&&v>0) {
                    val h=(size.height*v.toFloat()/max).coerceAtLeast(2.dp.toPx()).coerceAtMost(size.height)
                    drawRoundRect(if(picked<0||picked==i) blue else blue.copy(alpha=.35f),Offset(i*step+step*.22f,size.height-h),Size(step*.56f,h),CornerRadius(3.dp.toPx()))
                } }
            }
            val stride=if(labels.size<=7) 1 else (labels.size+5)/6
            Row(Modifier.fillMaxWidth().padding(top=4.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                labels.filterIndexed { index,_->index%stride==0 }.forEach { Text(it,fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,letterSpacing=0.sp) }
            }
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
        TextButton(onClick={picked=if(picked<=0) values.lastIndex else picked-1}) { Text("‹") }
        Small(if(picked<0) "Toque no gráfico para explorar" else (labels.getOrNull(picked) ?: "")+" · "+(values.getOrNull(picked)?.let(::formatUsageDuration) ?: "Sem registro"))
        TextButton(onClick={picked=(picked+1)%values.size}) { Text("›") }
    }
}

@Composable private fun AppDetail(s: ProductState,id: String,icon: ImageBitmap?,a: ProductActions,newRule:()->Unit,edit:(RuleRecord)->Unit) {
    val config=s.settingsFor(id)
    val row=s.todayApps.firstOrNull { it.appId==id }
    val eligible=s.catalog.any { it.id==id&&it.canControl }
    var category by remember(config) { mutableStateOf(config.category) }
    var classification by remember(config) { mutableStateOf(config.classification) }
    var monitor by remember(config) { mutableStateOf(config.excludeMonitoring) }
    var control by remember(config) { mutableStateOf(config.excludeControl) }
    var productivity by remember(config) { mutableStateOf(config.excludeProductivity) }
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        AppIcon2(s.appName(id),icon,48)
        Column { Text(s.appName(id),fontWeight=FontWeight.SemiBold,fontSize=18.sp); Small(id) }
    }
    BigMetric(elapsed(row?.millis),"Uso observado hoje")
    val appSessions=s.todaySessions.filter { it.appId==id }
    val appNotifications=s.notifications.count { it.appId==id && it.at>=s.currentDayStart && it.at<=s.now }
    Small("Aberturas: "+(row?.openings?.toString() ?: "—")+" · sessões: "+(if(appSessions.isNotEmpty()) appSessions.size.toString() else "—"))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        MetricBox("Maior sessão",elapsed(appSessions.maxOfOrNull { it.end-it.start }),Modifier.weight(1f))
        MetricBox("Notificações",if(appNotifications>0 || s.listenerConnected && s.notificationsAllowed) appNotifications.toString() else "—",Modifier.weight(1f))
    }
    if(appSessions.isNotEmpty()) {
        Small("Primeiro uso: "+(s.timeLabels[appSessions.minOf { it.start }] ?: "—"))
        Small("Último uso: "+(s.timeLabels[appSessions.maxOf { it.end }] ?: "—"))
    }
    Small("Notificações observadas após a conexão do serviço.")
    Section("Organização")
    EditorialField(category,{category=it.take(60)},Modifier.fillMaxWidth(),label={Text("Categoria")},singleLine=true,shape=Shape)
    val existing=s.settings.map { it.category }.filter { it.isNotBlank() }.distinct()
    if(existing.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        existing.forEach { EditorialChip(category==it,{category=it},{Text(it)}) }
    }
    EditorialField(classification,{classification=it.take(60)},Modifier.fillMaxWidth(),label={Text("Classificação")},singleLine=true,shape=Shape)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        (listOf("Produtivo","Lazer","Distração","Neutro")+s.settings.map { it.classification }.filter { it.isNotBlank() }).distinct().forEach {
            EditorialChip(classification==it,{classification=it},{Text(it)})
        }
    }
    Section("Exclusões independentes")
    ToggleRow("Excluir do monitoramento",monitor){monitor=it}
    ToggleRow("Excluir do controle",control){control=it}
    ToggleRow("Excluir da produtividade",productivity){productivity=it}
    Button(onClick={a.saveApp(config.copy(category=category,classification=classification,excludeMonitoring=monitor,excludeControl=control,excludeProductivity=productivity))},
        enabled=!s.loading,shape=Shape) { Text("Salvar organização") }
    Small("A organização é independente das regras. As próximas importações aplicam a exclusão; histórico arquivado não é alterado automaticamente.")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        Section("Limites individuais")
        TextButton(onClick=newRule,enabled=eligible) { Text("+ Nova regra") }
    }
    if(!eligible) Small("Intervenções não são permitidas para funções essenciais, apps de sistema ou apps não identificados com segurança.")
    val own=s.rules.filter { !it.group&&it.target==id }
    if(own.isEmpty()) Small("Nenhuma regra individual configurada.")
    own.forEach { RuleDetail(it,s,id,a,edit) }
    Section("Limites coletivos da categoria")
    val group=s.rules.filter { it.group&&it.target==config.category&&config.category.isNotBlank() }
    if(group.isEmpty()) Small("Nenhum limite coletivo. Crie uma regra para a categoria em Controle.")
    group.forEach { RuleDetail(it,s,id,a,edit) }
}
@Composable private fun RuleDetail(rule: RuleRecord,s: ProductState,app: String,a: ProductActions,edit:(RuleRecord)->Unit) {
    SettingAction(ruleName(rule),ruleValue(rule)+(if(rule.enabled) " · ativa" else " · desativada")){edit(rule)}
    val hit=evaluateRules(listOf(rule.spec()),s.currentRuleInput(app)).hits.firstOrNull()
    if(hit?.kind==DecisionKind.Restricted && rule.level==RestrictionLevel.Flexible.name && rule.kind!=RuleKind.Pause.name) {
        val used=s.extensions.count { it.ruleId==rule.id&&it.appId==app&&it.grantedAt>=s.currentDayStart }
        val last=s.extensions.filter { it.ruleId==rule.id&&it.appId==app }.maxOfOrNull { it.grantedAt }
        OutlinedButton(onClick={a.extend(rule.id,app)},enabled=used<rule.maxExtensions&&(last==null||s.now-last>=rule.extensionIntervalMinutes*60_000L)&&!s.loading,shape=Shape) {
            Text("Solicitar +"+rule.extensionMinutes+"min")
        }
        Small("Extensões usadas hoje: "+used+"/"+rule.maxExtensions+". Não anulam outras regras.")
    } else if(hit?.kind==DecisionKind.Uncertain) Small("Dados ou permissão insuficientes para aplicar restrição.")
}

@Composable private fun AnalysisPage(s: ProductState,a: ProductActions,reclassify:(SessionRecord)->Unit,goal:(GoalRecord)->Unit,editRule:(RuleRecord)->Unit,export:()->Unit,section:String,onSection:(String)->Unit,onInfo:(Pair<String,String>)->Unit,initialDate:String?) {
    var period by remember(initialDate) { mutableStateOf(if(initialDate==null) "Semana" else "Dia") }
    var date by remember(initialDate) { mutableStateOf(initialDate ?: s.date) }
    var show by remember { mutableIntStateOf(30) }
    val current=s.currentZoneDays.sortedByDescending { it.dayStart }
    val options=(listOf(s.date to "Hoje")+current.map { it.date to it.label }).filter { it.first.isNotEmpty() }.distinctBy { it.first }
    val effectiveDate=date.ifEmpty { s.date }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("Resumo","Hábitos","Produtividade","Histórico").forEach { tab -> EditorialChip(section==tab,{onSection(tab)},{Text(tab)}) }
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf("Dia","Semana","Mês").forEach { label ->
            EditorialChip(period==label,{period=label;show=30},{Text(label)},modifier=Modifier.weight(1f),wide=true)
        }
    }
    if(period=="Dia") Choice("Data",effectiveDate,options,{date=it;show=30},Glyph.Calendar)
    val start=if(period=="Semana") s.recentWeekStart else s.recentMonthStart
    val selected=if(period=="Dia") current.filter { it.date==effectiveDate }
        else current.filter { it.dayStart>=start && it.dayStart<=s.currentDayStart }
    val values=selected.mapNotNull { it.observedMillis }
    if(section=="Resumo") {
        UsageHero(if(period=="Dia") "Tempo de uso" else if(period=="Semana") "Média diária · últimos 7 dias" else "Média diária · últimos 30 dias",
            if(values.isEmpty()) null else if(period=="Dia") values.sum() else values.sum()/values.size,
            if(period=="Semana") comparableWeeklyChange(s)?.let { comparisonLabel(it,"na semana anterior") } ?: (if(values.isNotEmpty()) "${values.size} dia(s) com registros" else null)
            else if(period=="Dia") comparableDailyChange(s,selected.firstOrNull())?.let { comparisonLabel(it,"no dia anterior, no mesmo intervalo") }
            else if(values.isNotEmpty()) "${values.size} dia(s) com registros" else null,
            onInfo={onInfo("Sobre a média" to "A média inclui somente dias com duração observada; dias sem registros não entram no cálculo. As durações são estimativas.")})
        if(period=="Dia") DayChart(selected.firstOrNull())
        else ExperienceCard {
            Section("Atividade no período")
            val ascending=selected.sortedBy { it.dayStart }
            BarChart(ascending.map { it.observedMillis },ascending.map { shortDate(it.date) })
        }
    }
    val keys=selected.map { it.key }.toSet()
    val slices=s.sessions.filter { it.dayKey in keys }
    if(section=="Produtividade") {
        Section("Distribuição do tempo")
        DistributionCard(classifiedDurations(s,slices),{onInfo("Como classificamos" to "Soma de sessões por app; atividades simultâneas podem se sobrepor. Apps excluídos da produtividade não entram na distribuição. Abra um app ou uma sessão para classificá-lo.")})
        GoalsSection(s,a,goal)
        MenuCard(Glyph.Layers,"Classificar sessões","Revise o contexto de uso na linha do tempo.") { onSection("Histórico") }
    }
    if(section=="Resumo") {
        MenuCard(Glyph.Chart,"Explore seus hábitos","Conheça horários de maior uso e sugestões.") { onSection("Hábitos") }
    }
    if(section=="Hábitos") {
    val night=nightShare(selected)
    if(night!=null) ExperienceCard { Small("Uso noturno · 22h–06h"); Text(night.toString()+"%",style=MaterialTheme.typography.displaySmall); Small("do tempo observado no período"); ProgressLine(night/100f) }
    Section("Mapa de uso por horário")
    val heat=selected.sortedBy { it.dayStart }.takeLast(7)
    if(heat.isEmpty()) Small("Sem observações para mapa de calor.")
    heat.forEach { day ->
        Row(Modifier.fillMaxWidth().semantics { contentDescription=day.label+": "+day.hourLabels.split("|").zip(day.hours()).joinToString { (hour,value)->hour+" "+elapsed(value) } },
            horizontalArrangement=Arrangement.spacedBy(2.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(shortDate(day.date),Modifier.width(42.dp),fontSize=10.sp)
            day.hours().forEach { v->
                val color=if(v==null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary.copy(alpha=(v/3_600_000f).coerceIn(.18f,1f))
                Box(Modifier.weight(1f).height(14.dp).background(color,RoundedCornerShape(2.dp)))
            }
        }
    }
    if(heat.isNotEmpty()) Small("Cada célula = uma hora local · cinza = não observado.")
    if(period=="Dia" && effectiveDate!=s.date) Small("As recomendações são calculadas a partir do dia atual e do histórico recente.")
    Insights(s,editRule)
    }
    if(section=="Histórico") {
    Section("Linha do tempo")
    if(slices.isEmpty()) Small("Nenhuma sessão disponível.")
    Column {
        slices.sortedByDescending { it.start }.take(show).forEach { slice ->
            SettingAction(s.appName(slice.appId)+" · "+elapsed(slice.end-slice.start),
                (s.timeLabels[slice.start] ?: "")+" – "+(s.timeLabels[slice.end] ?: "")+" · "+slice.classification.ifBlank { "Não classificado" }) { reclassify(slice) }
        }
    }
    if(slices.size>show) TextButton(onClick={show+=30}){Text("Mostrar mais")}
    Section("Relatório")
    SoftButton("Exportar histórico CSV",export,modifier=Modifier.fillMaxWidth(),icon=Glyph.Download,wide=true)
    Small("O CSV contém as durações por app armazenadas.")
    }
}
@Composable private fun GoalsSection(s: ProductState,a: ProductActions,edit:(GoalRecord)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
        Section("Metas")
        SoftButton("+ Nova meta",{edit(GoalRecord("","",60))})
    }
    if(s.goals.isEmpty()) Small("Defina uma meta de tempo, sem criar bloqueio.")
    s.goals.forEach { goal ->
        val observed=if(goal.category.isBlank()) s.today?.observedMillis else {
            val ids=s.settings.filter { it.category==goal.category }.map { it.appId }.toSet()
            val sessions=s.todaySessions.filter { it.appId in ids }
            unionMillis(sessions.map { TimeSpan(it.start,it.end) }).takeIf { sessions.isNotEmpty() }
        }
        Column(Modifier.fillMaxWidth().clickable { edit(goal) }.padding(vertical=4.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(goal.name,fontWeight=FontWeight.SemiBold)
            Small((if(goal.minimum) "Mínimo: " else "Máximo: ")+formatUsageDuration(goal.targetMinutes*60_000L)+" · "+elapsed(observed)+" observado")
            if(observed!=null) ProgressLine(observed.toFloat()/(goal.targetMinutes*60_000f))
        }
        Line()
    }
}
@Composable private fun Insights(s: ProductState,edit:(RuleRecord)->Unit) {
    Section("Padrões observados")
    val day=s.today
    val peak=day?.hours()?.mapIndexedNotNull { index,value -> value?.let { index to it } }?.maxByOrNull { it.second }
    if(day!=null && peak!=null) {
        val hour=day.hourLabels.split("|").getOrNull(peak.first) ?: "—"
        InsightPanel("Maior uso observado hoje",hour+" · "+elapsed(peak.second)+" de atividades observadas nesta faixa. Não é uma previsão de comportamento.")
    }
    val opened=s.todayApps.filter { (it.openings ?: 0)>0 }.maxByOrNull { it.openings ?: 0 }
    if(opened!=null) InfoNote("Maior número de aberturas observadas: "+s.appName(opened.appId)+" · "+opened.openings)
    if(peak==null&&opened==null) Small("Aguardando eventos reais para identificar padrões.")
    Section("Recomendações")
    val prior=s.currentZoneDays.filter { it.date!=s.date&&it.from==it.dayStart&&it.until>=it.dayEnd }.take(7)
    var count=0
    if(prior.size>=7) s.rules.filter { it.enabled&&!it.group&&it.kind==RuleKind.Daily.name&&it.days==127 }.forEach { rule ->
        val estimates=prior.mapNotNull { d->s.apps.firstOrNull { it.dayKey==d.key&&it.appId==rule.target }?.millis }
        val candidate=if(estimates.size==7) suggestedDailyMinutes(estimates,rule.amount) else null
        if(candidate!=null&&count<3) {
            count++
            Panel("Revise o limite de "+s.appName(rule.target),"Em sete dias arquivados com duração observada, a estimativa sugere testar "+candidate+"min/dia. A cobertura pode ser incompleta.")
            TextButton(onClick={edit(rule.copy(amount=candidate))}){Text("Revisar proposta")}
        }
    }
    if(count==0) Small("Use o Re:Time por mais alguns dias para receber sugestões personalizadas.")
}

@Composable private fun DaysEditor(days:Int,change:(Int)->Unit) {
    Small("Dias da semana")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        listOf("Seg","Ter","Qua","Qui","Sex","Sáb","Dom").forEachIndexed { i,label ->
            EditorialChip(days and (1 shl i)!=0,{change(days xor (1 shl i))},{Text(label)})
        }
    }
}
@Composable private fun RuleEditor(original: RuleRecord,s: ProductState,categories:List<String>,close:()->Unit,save:(RuleRecord)->Unit,delete:(String)->Unit) {
    var draft by remember(original) { mutableStateOf(original) }
    var amount by remember(original) { mutableStateOf(original.amount.toString()) }
    var start by remember(original) { mutableStateOf(clock(original.startMinute)) }
    var end by remember(original) { mutableStateOf(clock(original.endMinute)) }
    var extra by remember(original) { mutableStateOf(original.extensionMinutes.toString()) }
    var maximum by remember(original) { mutableStateOf(original.maxExtensions.toString()) }
    var interval by remember(original) { mutableStateOf(original.extensionIntervalMinutes.toString()) }
    val kind=runCatching { RuleKind.valueOf(draft.kind) }.getOrDefault(RuleKind.Daily)
    val scheduled=kind==RuleKind.ForbiddenHours||kind==RuleKind.AllowedHours
    val numeric=kind!=RuleKind.Always&&!scheduled
    val maxAmount=when(kind){RuleKind.Weekly->10080L;RuleKind.Openings->10000L;RuleKind.Pause->60L;else->1440L}
    val targets=if(draft.group) categories.map { it to it } else s.catalog.filter { it.canControl }.map { it.id to it.name }
    val valid=draft.days!=0&&targets.any { it.first==draft.target }&&(!numeric||(amount.toLongOrNull() ?: -1L) in 1L..maxAmount)&&
        (!scheduled||parseClock(start)!=null&&parseClock(end)!=null&&parseClock(start)!=parseClock(end))&&
        (extra.toIntOrNull() ?: -1) in 1..60&&(maximum.toIntOrNull() ?: -1) in 0..10&&(interval.toIntOrNull() ?: -1) in 0..1440&&!(draft.group&&kind==RuleKind.Pause)
    EditorialDialog(onDismissRequest=close,title={Text(if(original.id.isBlank()) "Nova regra" else "Editar regra")},
        text={Column(Modifier.heightIn(max=540.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            ToggleRow("Limite coletivo por categoria",draft.group) {
                draft=draft.copy(group=it,target=if(it) categories.firstOrNull().orEmpty() else s.catalog.firstOrNull { app->app.canControl }?.id.orEmpty())
            }
            Choice(if(draft.group) "Categoria" else "Aplicativo",draft.target,targets,{draft=draft.copy(target=it)})
            if(targets.isEmpty()) InfoNote(if(draft.group) "Crie uma categoria na organização dos aplicativos." else "Nenhum app elegível para controle. Instale um app não essencial ou configure uma categoria. Funções essenciais permanecem protegidas.",true)
            Choice("Modalidade",draft.kind,kindNames.entries.filter { !draft.group||it.key!=RuleKind.Pause }.map { it.key.name to it.value },{draft=draft.copy(kind=it)})
            if(numeric) DurationEditor(amount,{amount=it},maxAmount.toInt(),when(kind){RuleKind.Openings->"acessos";RuleKind.Pause->"s";else->"min"})
            if(scheduled) {
                EditorialField(start,{start=it.take(5)},label={Text("Início (HH:mm)")},singleLine=true)
                EditorialField(end,{end=it.take(5)},label={Text("Fim (HH:mm)")},singleLine=true)
            }
            DaysEditor(draft.days){draft=draft.copy(days=it)}
            if(kind!=RuleKind.Pause) Choice("Nível",draft.level,levelNames.entries.map { it.key.name to it.value },{draft=draft.copy(level=it)})
            Choice("Perfil",draft.profile,listOf("" to "Independente")+s.profiles.map { it.id to it.name },{draft=draft.copy(profile=it)})
            if(draft.level==RestrictionLevel.Flexible.name&&kind!=RuleKind.Pause) {
                EditorialField(extra,{extra=it.filter(Char::isDigit).take(2)},label={Text("Minutos adicionais")},singleLine=true)
                EditorialField(maximum,{maximum=it.filter(Char::isDigit).take(2)},label={Text("Extensões por dia")},singleLine=true)
                EditorialField(interval,{interval=it.filter(Char::isDigit).take(4)},label={Text("Intervalo entre extensões (min)")},singleLine=true)
            }
            ToggleRow("Ativa",draft.enabled){draft=draft.copy(enabled=it)}
            Small("Contadores de uso estimados não aplicam bloqueio rigoroso. Horários, bloqueios permanentes e pausas exigem serviço consentido. Configurações de dias e exceções são locais.")
            if(original.id.isNotBlank()) TextButton(onClick={delete(original.id)}){Text("Excluir regra",color=MaterialTheme.colorScheme.error)}
        }},confirmButton={Button(shape=Shape,enabled=valid,onClick={
            save(draft.copy(amount=if(numeric) amount.toLong() else 0,startMinute=parseClock(start) ?: 0,endMinute=parseClock(end) ?: 0,
                extensionMinutes=extra.toInt(),maxExtensions=maximum.toInt(),extensionIntervalMinutes=interval.toInt()))
        }){Text("Salvar")}},dismissButton={TextButton(onClick=close){Text("Cancelar")}})
}
@Composable private fun ProfileEditor(original:ProfileRecord,close:()->Unit,save:(ProfileRecord)->Unit,delete:(String)->Unit) {
    var draft by remember(original){mutableStateOf(original)}
    var start by remember(original){mutableStateOf(clock(original.startMinute))}
    var end by remember(original){mutableStateOf(clock(original.endMinute))}
    val valid=draft.name.isNotBlank()&&draft.days!=0&&(!draft.scheduled||parseClock(start)!=null&&parseClock(end)!=null&&parseClock(start)!=parseClock(end))
    EditorialDialog(onDismissRequest=close,title={Text("Perfil de utilização")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            EditorialField(draft.name,{draft=draft.copy(name=it.take(60))},label={Text("Nome")},placeholder={Text("Nome")},singleLine=true)
            ToggleRow("Agendamento",draft.scheduled){draft=draft.copy(scheduled=it)}
            if(draft.scheduled) {
                DaysEditor(draft.days){draft=draft.copy(days=it)}
                EditorialField(start,{start=it.take(5)},label={Text("Início (HH:mm)")},singleLine=true)
                EditorialField(end,{end=it.take(5)},label={Text("Fim (HH:mm)")},singleLine=true)
            }
            ToggleRow("Ativo",draft.enabled){draft=draft.copy(enabled=it)}
            if(original.id.isNotBlank()) TextButton(onClick={delete(original.id)}){Text("Excluir perfil")}
        }
    },confirmButton={Button(shape=Shape,enabled=valid,onClick={save(draft.copy(startMinute=parseClock(start)?:0,endMinute=parseClock(end)?:0))}){Text("Salvar")}},
        dismissButton={TextButton(onClick=close){Text("Cancelar")}})
}
@Composable private fun GoalEditor(original:GoalRecord,categories:List<String>,close:()->Unit,save:(GoalRecord)->Unit,delete:(String)->Unit) {
    var draft by remember(original){mutableStateOf(original)}
    var minutes by remember(original){mutableStateOf(original.targetMinutes.toString())}
    EditorialDialog(onDismissRequest=close,title={Text("Meta pessoal")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            EditorialField(draft.name,{draft=draft.copy(name=it.take(60))},label={Text("Nome")},placeholder={Text("Nome")},singleLine=true)
            DurationEditor(minutes,{minutes=it},1440,"min")
            Choice("Escopo",draft.category,listOf("" to "Uso observado total")+categories.map { it to it },{draft=draft.copy(category=it)})
            ToggleRow("Meta mínima (em vez de máxima)",draft.minimum){draft=draft.copy(minimum=it)}
            Small("Metas não bloqueiam aplicativos.")
            if(original.id.isNotBlank()) TextButton(onClick={delete(original.id)}){Text("Excluir meta")}
        }
    },confirmButton={Button(shape=Shape,enabled=draft.name.isNotBlank()&&(minutes.toIntOrNull() ?: -1) in 1..1440,onClick={save(draft.copy(targetMinutes=minutes.toInt()))}){Text("Salvar")}},
        dismissButton={TextButton(onClick=close){Text("Cancelar")}})
}
@Composable private fun PasswordDialog(restore:Boolean,close:()->Unit,submit:(String)->Unit) {
    var password by remember { mutableStateOf("") }
    EditorialDialog(onDismissRequest=close,title={Text(if(restore) "Restaurar configurações" else "Backup criptografado")},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Small(if(restore) "A restauração substitui configurações e desativa regras/perfis até nova confirmação. Não altera seu histórico."
                else "Backup de configurações com senha, sem histórico de uso. Guarde a senha; ela não pode ser recuperada.")
            EditorialField(password,{password=it.take(256)},label={Text("Senha (mín. 12 caracteres)")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
        }},confirmButton={Button(shape=Shape,enabled=password.length>=12,onClick={val p=password;password="";submit(p)}){Text("Selecionar arquivo")}},
        dismissButton={TextButton(onClick={password="";close()}){Text("Cancelar")}})
}

@Composable fun InterventionScreen(name:String,pause:Boolean,remaining:Int,seconds:Int,onExit:()->Unit,onContinue:()->Unit,onSettings:()->Unit) {
    ReTimeTheme("System") {
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.Center) {
                AppIcon2(name,null,56)
                Spacer(Modifier.height(28.dp))
                Text(if(pause) "Uma pausa antes de continuar" else "Limite ou restrição ativa",fontWeight=FontWeight.Bold,fontSize=25.sp,textAlign=TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(if(pause) "Por que você está abrindo "+name+"?" else "Uma regra configurada restringe "+name+".",textAlign=TextAlign.Center,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                if(pause) {
                    val fraction=if(seconds>0) (seconds-remaining).toFloat()/seconds else 1f
                    val blue=MaterialTheme.colorScheme.primary
                    val outline=MaterialTheme.colorScheme.outline
                    Box(Modifier.size(132.dp),contentAlignment=Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(outline,radius=size.minDimension/2-5.dp.toPx(),style=Stroke(8.dp.toPx()))
                            drawArc(blue,-90f,360*fraction.coerceIn(0f,1f),false,topLeft=Offset(5.dp.toPx(),5.dp.toPx()),size=Size(size.width-10.dp.toPx(),size.height-10.dp.toPx()),style=Stroke(8.dp.toPx()))
                        }
                        Text(remaining.toString()+" s",fontSize=30.sp,fontWeight=FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(32.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick=onExit,modifier=Modifier.weight(1f),shape=Shape){Text("Voltar")}
                    if(pause) Button(onClick=onContinue,enabled=remaining==0,modifier=Modifier.weight(1f),shape=Shape){Text("Continuar")}
                    else Button(onClick=onSettings,modifier=Modifier.weight(1f),shape=Shape){Text("Ver regra")}
                }
                if(pause) TextButton(onClick=onSettings){Text("Ajustes do Re:Time")}
            }
        }
    }
}

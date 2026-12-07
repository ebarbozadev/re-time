package com.ebarbozadev.retime.shared

import androidx.compose.foundation.Canvas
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

@Composable private fun ReTimeTheme(theme: String, content: @Composable () -> Unit) {
    val dark=theme=="Dark" || (theme=="System" && isSystemInDarkTheme())
    val scheme=if(dark) darkColorScheme(
        primary=Color(0xFF9EB0FF),onPrimary=Color(0xFF17234A),background=Color(0xFF15171B),
        surface=Color(0xFF1D2025),onBackground=Color(0xFFF2F3F5),onSurface=Color(0xFFF2F3F5),
        onSurfaceVariant=Color(0xFFB6BDC7),outline=Color(0xFF40454E),surfaceVariant=Color(0xFF252932)
    ) else lightColorScheme(
        primary=Color(0xFF3559DB),onPrimary=Color.White,background=Color(0xFFF8F9FA),
        surface=Color.White,onBackground=Color(0xFF17191C),onSurface=Color(0xFF17191C),
        onSurfaceVariant=Color(0xFF59616B),outline=Color(0xFFE6E8EC),surfaceVariant=Color(0xFFEEF0F3)
    )
    MaterialTheme(colorScheme=scheme,content=content)
}
@Composable fun ReTimeScreen(s: ProductState, icons: Map<String,ImageBitmap>, actions: ProductActions) {
    var page by remember { mutableStateOf(Page.Home) }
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
        if(target!=null) ruleDraft=RuleRecord("",target,false,RuleKind.Daily.name,30,RestrictionLevel.Notice.name)
        else if(categories.isNotEmpty()) ruleDraft=RuleRecord("",categories.first(),true,RuleKind.Daily.name,30,RestrictionLevel.Notice.name)
    }

    ReTimeTheme(s.theme) {
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                key(page,selected) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=16.dp),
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
                                Text(page.title,fontSize=28.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold)
                                if(page==Page.Control) Button(onClick={newRule()},enabled=s.catalog.any { it.canControl } || categories.isNotEmpty(),shape=Shape) { Text("+ Nova regra") }
                                else TextButton(onClick=actions.refresh,enabled=!s.loading) { Text("Atualizar") }
                            }
                            if(s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                            s.error?.let { Panel("Operação indisponível",it) }
                            when(page) {
                                Page.Home -> {
                                    Small(s.dateLabel)
                                    BigMetric(elapsed(s.today?.observedMillis),"Uso observado de aplicativos")
                                    UsagePermission(s,actions)
                                    if("chart" !in s.hiddenDashboardSections) DayChart(s.today)
                                    if("metrics" !in s.hiddenDashboardSections) {
                                    val n=s.notifications.count { it.at>=s.currentDayStart && it.at<=s.now }
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                        MetricBox("Desbloqueios",s.today?.unlocks?.toString() ?: "—",Modifier.weight(1f))
                                        MetricBox("Notificações",if(n>0 || s.listenerConnected && s.notificationsAllowed) n.toString() else "—",Modifier.weight(1f))
                                    }
                                    Small("Contagens observadas; notificações não incluem o período anterior à conexão do serviço.")
                                    }
                                    if("apps" !in s.hiddenDashboardSections) {
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                        Section("Apps mais usados")
                                        TextButton(onClick={page=Page.Apps}) { Text("Ver todos") }
                                    }
                                    if(s.todayApps.isEmpty()) Small("Nenhuma duração observada disponível para hoje.")
                                    s.todayApps.sortedByDescending { it.millis }.take(5).forEach { row ->
                                        UsageRow(s,row.appId,row.millis,icons[row.appId],onClick={page=Page.Apps;selected=row.appId})
                                    }
                                    }
                                    if("goals" !in s.hiddenDashboardSections) GoalsSection(s,actions,{goalDraft=it})
                                    if("insights" !in s.hiddenDashboardSections) Insights(s,{ruleDraft=it})
                                    TextButton(onClick={page=Page.Settings}) { Text("Personalizar painel") }
                                }
                                Page.Apps -> {
                                    OutlinedTextField(search,{search=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Buscar aplicativo")},shape=Shape)
                                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected=category.isEmpty(),onClick={category=""},label={Text("Todos")})
                                        categories.forEach { c -> FilterChip(selected=category==c,onClick={category=c},label={Text(c)}) }
                                    }
                                    val used=s.todayApps.associateBy { it.appId }
                                    val visible=catalog.filter {
                                        (category.isEmpty() || s.settingsFor(it.id).category==category) &&
                                            (it.name.contains(search,true)||it.id.contains(search,true))
                                    }.sortedWith(compareByDescending<CatalogApp> { used[it.id]?.millis ?: -1L }.thenBy { it.name.lowercase() })
                                    Small("Aplicativos visíveis ao Android. — indica duração não observada, não zero.")
                                    if(visible.isEmpty()&&!s.loading) Small("Nenhum aplicativo encontrado.")
                                    visible.forEach { item -> UsageRow(s,item.id,used[item.id]?.millis,icons[item.id],onClick={selected=item.id}) }
                                }
                                Page.Control -> {
                                    if(!s.interventionConsent || !s.interventionReady) {
                                        Panel("Intervenções não conectadas","As regras podem ser salvas; isso não significa que o Android esteja aplicando bloqueios.")
                                        OutlinedButton(onClick={if(s.interventionConsent) actions.accessibilitySettings() else confirm="consent"},shape=Shape) { Text("Configurar intervenções") }
                                    }
                                    else Panel("Intervenções experimentais","Horários, bloqueio permanente e pausa podem redirecionar apps elegíveis. Contadores estimados não disparam bloqueios rígidos.")
                                    Section("Regras")
                                    if(s.rules.isEmpty()) Small("Nenhuma regra configurada. Crie limites individuais ou coletivos.")
                                    s.rules.sortedBy { it.target }.forEach { rule ->
                                        Surface(shape=Shape,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth().border(1.dp,MaterialTheme.colorScheme.outline,Shape)) {
                                            Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                                Column(Modifier.weight(1f).clickable { ruleDraft=rule }) {
                                                    Text(if(rule.group) rule.target+" · categoria" else s.appName(rule.target),fontWeight=FontWeight.SemiBold)
                                                    Small(ruleName(rule)+" · "+ruleValue(rule))
                                                    Small(levelNames[runCatching { RestrictionLevel.valueOf(rule.level) }.getOrNull()] ?: rule.level)
                                                }
                                                Switch(checked=rule.enabled,onCheckedChange={actions.saveRule(rule.copy(enabled=it))},enabled=!s.loading)
                                            }
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                        Section("Perfis")
                                        TextButton(onClick={profileDraft=ProfileRecord("","")}) { Text("Novo perfil") }
                                    }
                                    if(s.profiles.isEmpty()) Small("Crie perfis de trabalho, estudo ou descanso. Associe regras ao perfil no editor.")
                                    s.profiles.forEach { profile ->
                                        Row(Modifier.fillMaxWidth().clickable { profileDraft=profile }.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(profile.name,fontWeight=FontWeight.SemiBold)
                                                Small(if(profile.scheduled) clock(profile.startMinute)+" – "+clock(profile.endMinute) else "Ativação manual")
                                            }
                                            Switch(profile.enabled,{actions.saveProfile(profile.copy(enabled=it))},enabled=!s.loading)
                                        }
                                        Line()
                                    }
                                    Section("Intervenções registradas")
                                    if(s.interventions.isEmpty()) Small("Nenhuma intervenção registrada.")
                                    s.interventions.take(8).forEach { event ->
                                        Text(s.appName(event.appId),fontWeight=FontWeight.Medium)
                                        Small((s.timeLabels[event.at] ?: "")+" · "+event.outcome)
                                        Line()
                                    }
                                }
                                Page.Analysis -> AnalysisPage(s,actions,{classDraft=it},{goalDraft=it},{ruleDraft=it},{confirm="export"})
                                Page.Settings -> {
                                    Section("Permissões e integridade")
                                    SettingAction("Acesso aos dados de uso",if(s.access==UsageAccess.Authorized) "Autorizado" else "Não autorizado",actions.usageSettings)
                                    ToggleRow("Atualizar uso em segundo plano",s.backgroundMonitoring,actions.setBackgroundMonitoring)
                                    Small("Opcional, atualização local agendada a cada 30 minutos, sujeita às otimizações do Android. Não é um cronômetro em tempo real.")
                                    SettingAction("Acesso às notificações",if(s.listenerConnected&&s.notificationsAllowed) "Conectado" else if(s.notificationsAllowed) "Autorizado, aguardando conexão" else "Não autorizado",actions.notificationSettings)
                                    ToggleRow("Consentir intervenções",s.interventionConsent) { if(it) confirm="consent" else actions.setInterventionConsent(false) }
                                    Small("O serviço usa somente o identificador do app ativo. Não lê texto, tela ou mensagens. Você pode revogar o acesso a qualquer momento.")
                                    SettingAction("Serviço de intervenção",if(s.interventionReady) "Conectado" else "Desconectado") { if(s.interventionConsent) actions.accessibilitySettings() else confirm="consent" }
                                    if(!s.interventionConsent) Small("O aplicativo não age sobre outros apps sem consentimento interno.")
                                    Section("Aparência")
                                    Choice("Tema",s.theme,listOf("System" to "Automático","Light" to "Claro","Dark" to "Escuro"),actions.setTheme)
                                    Small("Tokens claros aprovados; tema escuro provisório e fonte do sistema até validação visual.")
                                    Section("Personalizar painel")
                                    dashboardSections.forEach { (key,label) ->
                                        ToggleRow(label,key !in s.hiddenDashboardSections) { actions.setDashboardSection(key,it) }
                                    }
                                    Section("Dados e privacidade")
                                    SettingAction("Exportar histórico CSV","Arquivo local, contém nomes e uso de apps") { confirm="export" }
                                    SettingAction("Backup criptografado","Somente configurações, sem histórico ou conta") { passwordMode="backup" }
                                    SettingAction("Restaurar configurações","Substitui regras, perfis, categorias e metas") { passwordMode="restore" }
                                    SettingAction("Excluir histórico","Mantém configurações e impede reimportação anterior") { confirm="delete" }
                                    Section("Conta")
                                    Small("O Re:Time funciona sem cadastro. Login Google/Apple e sincronização em nuvem não foram configurados.")
                                    Section("Sobre")
                                    Small("Re:Time · revisão de desenvolvimento. Histórico estimado; funcionalidades e políticas sujeitas à validação em dispositivos reais.")
                                }
                            }
                        }
                    }
                }
                Line()
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(vertical=4.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
                    Page.entries.forEach { item ->
                        val active=item==page
                        val color=if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Column(Modifier.weight(1f).heightIn(min=54.dp).semantics { this.selected=active }
                            .clickable(role=Role.Tab) { page=item;selected=null },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                            PageIcon(item,color)
                            Spacer(Modifier.height(4.dp))
                            Text(item.label,fontSize=10.sp,color=color,fontWeight=if(active) FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
                        }
                    }
                }
            }
        }
        ruleDraft?.let { draft -> RuleEditor(draft,s,categories,{ruleDraft=null},{actions.saveRule(it);ruleDraft=null},{
            actions.deleteRule(it);ruleDraft=null
        }) }
        profileDraft?.let { ProfileEditor(it,{profileDraft=null},{p->actions.saveProfile(p);profileDraft=null},{id->actions.deleteProfile(id);profileDraft=null}) }
        goalDraft?.let { GoalEditor(it,categories,{goalDraft=null},{g->actions.saveGoal(g);goalDraft=null},{id->actions.deleteGoal(id);goalDraft=null}) }
        classDraft?.let { slice ->
            var label by remember(slice) { mutableStateOf(slice.classification) }
            AlertDialog(onDismissRequest={classDraft=null},title={Text("Classificar sessão")},text={
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Small(s.appName(slice.appId)+" · "+formatUsageDuration(slice.end-slice.start))
                    OutlinedTextField(label,{label=it.take(60)},label={Text("Classificação personalizada")},singleLine=true)
                }
            },confirmButton={TextButton(onClick={actions.reclassify(slice,label);classDraft=null}){Text("Salvar")}},
                dismissButton={TextButton(onClick={classDraft=null}){Text("Cancelar")}})
        }
        if(confirm.isNotEmpty()) {
            val title=when(confirm) { "consent"->"Permitir intervenção voluntária?";"export"->"Exportar dados de uso?";else->"Excluir histórico?" }
            val body=when(confirm) {
                "consent"->"O Re:Time observa a mudança de aplicativo pelo serviço de acessibilidade, sem ler o conteúdo da tela. Pode redirecionar apps elegíveis conforme regras escolhidas e registrar o identificador do aplicativo e o horário da intervenção somente no dispositivo. Esses dados não são enviados pelo Re:Time a terceiros. Ajustes, emergência e desinstalação permanecem disponíveis. O consentimento pode ser revogado aqui e no Android."
                "export"->"O CSV contém nomes dos aplicativos e durações observadas. Escolha um destino seguro. A exportação não é criptografada."
                else->"Esta ação exclui observações, sessões, notificações e eventos de intervenção salvos. Não apaga dados nativos do Android. Não reimportaremos períodos anteriores à exclusão."
            }
            AlertDialog(onDismissRequest={confirm=""},title={Text(title)},text={Text(body)},
                confirmButton={TextButton(onClick={when(confirm){"consent"->{actions.setInterventionConsent(true);actions.accessibilitySettings()};"export"->actions.exportCsv();else->actions.clearHistory()};confirm=""}){Text("Confirmar")}},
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
    } else Small("Estimativa parcial dos eventos Android · não equivale ao tempo de tela certificado.")
}
@Composable private fun Small(value: String) {
    Text(value,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=13.sp,lineHeight=18.sp)
}
@Composable private fun Section(value: String) { Text(value,fontSize=16.sp,fontWeight=FontWeight.SemiBold) }
@Composable private fun Line() { HorizontalDivider(color=MaterialTheme.colorScheme.outline) }
@Composable private fun BigMetric(value: String,label: String) {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Small(label)
        Text(value,style=MaterialTheme.typography.displaySmall.copy(fontFeatureSettings="tnum"),fontWeight=FontWeight.Bold)
    }
}
@Composable private fun MetricBox(label: String,value: String,modifier: Modifier=Modifier) {
    Surface(modifier.border(1.dp,MaterialTheme.colorScheme.outline,Shape),shape=Shape,color=MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Small(label); Text(value,style=MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings="tnum"),fontWeight=FontWeight.Bold)
        }
    }
}
@Composable private fun Panel(title: String,body: String) {
    Surface(Modifier.fillMaxWidth().border(1.dp,MaterialTheme.colorScheme.outline,Shape),shape=Shape,color=MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) { Text(title,fontWeight=FontWeight.SemiBold,fontSize=14.sp); Small(body) }
    }
}
@Composable private fun ToggleRow(label: String,value: Boolean,onChange: (Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(label,Modifier.weight(1f),fontSize=14.sp)
        Switch(value,onChange)
    }
}
@Composable private fun SettingAction(label: String,description: String,action: ()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick=action).heightIn(min=52.dp).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) { Text(label,fontWeight=FontWeight.Medium); Small(description) }
        Text("›",fontSize=24.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Line()
}
@Composable private fun AppIcon2(name: String,icon: ImageBitmap?,size: Int=40) {
    if(icon!=null) Image(icon,null,Modifier.size(size.dp))
    else Box(Modifier.size(size.dp).background(MaterialTheme.colorScheme.surfaceVariant,Shape),contentAlignment=Alignment.Center) {
        Text(name.firstOrNull()?.uppercase() ?: "?",fontWeight=FontWeight.SemiBold)
    }
}
@Composable private fun ProgressLine(fraction: Float) {
    val color=MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.outline,RoundedCornerShape(4.dp))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f,1f)).fillMaxHeight().background(color,RoundedCornerShape(4.dp)))
    }
}
@Composable private fun UsageRow(s: ProductState,id: String,millis: Long?,icon: ImageBitmap?,onClick:()->Unit) {
    val rule=s.rules.filter { it.enabled&&!it.group&&it.target==id&&it.kind==RuleKind.Daily.name&&it.days and (1 shl s.weekday)!=0&&(it.profile.isBlank()||it.profile in s.currentProfiles()) }.minByOrNull { it.amount }
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).heightIn(min=56.dp).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        AppIcon2(s.appName(id),icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(s.appName(id),fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=14.sp)
                    Small(elapsed(millis))
                }
                Column(horizontalAlignment=Alignment.End) {
                    if(rule!=null) { Small("Limite diário"); Text(ruleValue(rule),fontSize=13.sp,fontWeight=FontWeight.Medium) }
                    else if(s.settingsFor(id).category.isNotBlank()) Small(s.settingsFor(id).category)
                }
            }
            if(rule!=null&&millis!=null&&rule.amount>0) ProgressLine(millis.toFloat()/(rule.amount*60_000f))
        }
        Text("›",fontSize=22.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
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
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(122.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Small(elapsed(max)); Small(elapsed(max/2)); Small("0")
        }
        Column(Modifier.weight(1f)) {
            Canvas(Modifier.fillMaxWidth().height(122.dp).semantics { contentDescription=description }) {
                for(i in 0..4) { val y=size.height*i/4;drawLine(divider,Offset(0f,y),Offset(size.width,y),1.dp.toPx()) }
                val step=size.width/values.size
                values.forEachIndexed { i,v-> if(v!=null&&v>0) {
                    val h=(size.height*v.toFloat()/max).coerceAtLeast(2.dp.toPx()).coerceAtMost(size.height)
                    drawRoundRect(blue,Offset(i*step+step*.18f,size.height-h),Size(step*.64f,h),CornerRadius(2.dp.toPx()))
                } }
            }
            val stride=if(labels.size<=7) 1 else (labels.size+5)/6
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                labels.filterIndexed { index,_->index%stride==0 }.forEach { Text(it,fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
    Small("Barras ausentes representam dados não observados.")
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
    OutlinedTextField(category,{category=it.take(60)},Modifier.fillMaxWidth(),label={Text("Categoria")},singleLine=true,shape=Shape)
    val existing=s.settings.map { it.category }.filter { it.isNotBlank() }.distinct()
    if(existing.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        existing.forEach { FilterChip(category==it,{category=it},{Text(it)}) }
    }
    OutlinedTextField(classification,{classification=it.take(60)},Modifier.fillMaxWidth(),label={Text("Classificação")},singleLine=true,shape=Shape)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        (listOf("Produtivo","Lazer","Distração","Neutro")+s.settings.map { it.classification }.filter { it.isNotBlank() }).distinct().forEach {
            FilterChip(classification==it,{classification=it},{Text(it)})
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

@Composable private fun AnalysisPage(s: ProductState,a: ProductActions,reclassify:(SessionRecord)->Unit,goal:(GoalRecord)->Unit,editRule:(RuleRecord)->Unit,export:()->Unit) {
    var period by remember { mutableStateOf("Dia") }
    var date by remember { mutableStateOf(s.date) }
    var show by remember { mutableIntStateOf(30) }
    val current=s.currentZoneDays.sortedByDescending { it.dayStart }
    val options=(listOf(s.date to "Hoje")+current.map { it.date to it.label }).filter { it.first.isNotEmpty() }.distinctBy { it.first }
    val effectiveDate=date.ifEmpty { s.date }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf("Dia","Semana","Mês").forEach { label ->
            FilterChip(period==label,{period=label;show=30},{Text(label)},modifier=Modifier.weight(1f))
        }
    }
    if(period=="Dia") Choice("Data",effectiveDate,options,{date=it;show=30})
    val start=if(period=="Semana") s.recentWeekStart else s.recentMonthStart
    val selected=if(period=="Dia") current.filter { it.date==effectiveDate }
        else current.filter { it.dayStart>=start && it.dayStart<=s.currentDayStart }
    val values=selected.mapNotNull { it.observedMillis }
    BigMetric(if(values.isEmpty()) "—" else elapsed(if(period=="Dia") values.sum() else (values.sum()/values.size)),
        if(period=="Dia") "Uso observado" else "Média por dia com duração observada")
    Small("Dias com duração: "+values.size+" · estimativas, não cobertura completa. Dados ausentes não entram na média.")
    if(period=="Dia") DayChart(selected.firstOrNull())
    else {
        Section("Histórico do período")
        val ascending=selected.sortedBy { it.dayStart }
        BarChart(ascending.map { it.observedMillis },ascending.map { shortDate(it.date) })
    }
    val keys=selected.map { it.key }.toSet()
    val slices=s.sessions.filter { it.dayKey in keys }
    val productivity=slices.filter { !s.settingsFor(it.appId).excludeProductivity }.groupBy { it.classification.ifBlank { "Não classificado" } }
        .mapValues { (_,rows)->rows.sumOf { it.end-it.start } }.toList().sortedByDescending { it.second }
    val denominator=productivity.sumOf { it.second }
    Section("Distribuição por classificação")
    if(denominator<=0) Small("Nenhuma sessão classificada ou observada.")
    productivity.forEach { (label,value) ->
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(label,Modifier.weight(1f),fontSize=14.sp)
            Small(if(denominator>0) ((value.toDouble()/denominator)*100).toInt().toString()+"%" else "—")
            Text(elapsed(value),fontSize=13.sp)
        }
        if(denominator>0) ProgressLine(value.toFloat()/denominator)
    }
    Small("Soma de sessões por app; atividades simultâneas podem se sobrepor. Não equivale à união de tempo de tela.")
    Section("Comparação")
    val last=current.filter { it.date!=s.date && it.from==it.dayStart && it.until>=it.dayEnd && it.observedMillis!=null }.take(2)
    if(last.size==2 && last[0].dayEnd-last[0].dayStart==last[1].dayEnd-last[1].dayStart && last[0].dayStart==last[1].dayEnd) {
        val pct=changePercent(last[0].observedMillis,last[1].observedMillis,true)
        Small(if(pct==null) "Base de comparação indisponível." else "Dois dias civis consecutivos arquivados: "+(if(pct>=0) "+" else "")+((pct*10).toInt()/10.0)+"% de duração observada (estimativa).")
    } else Small("Ainda não há dois dias consecutivos arquivados com janela equivalente.")
    Section("Mapa de uso por horário")
    val heat=current.filter { it.dayStart>=s.recentWeekStart && it.dayStart<=s.currentDayStart }.take(7).reversed()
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
    Section("Linha do tempo")
    if(slices.isEmpty()) Small("Nenhuma sessão disponível.")
    slices.sortedByDescending { it.start }.take(show).forEach { slice ->
        SettingAction(s.appName(slice.appId)+" · "+elapsed(slice.end-slice.start),
            (s.timeLabels[slice.start] ?: "")+" – "+(s.timeLabels[slice.end] ?: "")+" · "+slice.classification.ifBlank { "Não classificado" }) { reclassify(slice) }
    }
    if(slices.size>show) TextButton(onClick={show+=30}){Text("Mostrar mais")}
    GoalsSection(s,a,goal)
    Insights(s,editRule)
    Section("Relatório")
    TextButton(onClick=export){Text("Exportar histórico CSV")}
    Small("O relatório em tela reflete o período selecionado. O CSV contém as durações por app armazenadas.")
}
@Composable private fun GoalsSection(s: ProductState,a: ProductActions,edit:(GoalRecord)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
        Section("Metas")
        TextButton(onClick={edit(GoalRecord("","",60))}) { Text("Nova meta") }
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
        Panel("Maior uso observado hoje",hour+" · "+elapsed(peak.second)+" de atividades observadas nesta faixa. Não é uma previsão de comportamento.")
    }
    val opened=s.todayApps.filter { (it.openings ?: 0)>0 }.maxByOrNull { it.openings ?: 0 }
    if(opened!=null) Small("Maior número de aberturas observadas: "+s.appName(opened.appId)+" · "+opened.openings)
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
    if(count==0) Small("Ainda não há evidência suficiente para sugerir uma alteração de limite. Nenhuma regra é modificada automaticamente.")
}

@Composable private fun Choice(label: String,value: String,options: List<Pair<String,String>>,change:(String)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Small(label)
        Box {
            OutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth(),enabled=options.isNotEmpty(),shape=Shape) {
                Text(options.firstOrNull { it.first==value }?.second ?: value.ifBlank { "Selecionar" },Modifier.weight(1f),textAlign=TextAlign.Start,maxLines=2)
                Text("⌄")
            }
            DropdownMenu(expanded,{expanded=false},modifier=Modifier.heightIn(max=320.dp)) {
                options.forEach { (id,name)->DropdownMenuItem(text={Text(name)},onClick={change(id);expanded=false}) }
            }
        }
    }
}
@Composable private fun DaysEditor(days:Int,change:(Int)->Unit) {
    Small("Dias da semana")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        listOf("Seg","Ter","Qua","Qui","Sex","Sáb","Dom").forEachIndexed { i,label ->
            FilterChip(days and (1 shl i)!=0,{change(days xor (1 shl i))},{Text(label)})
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
    AlertDialog(onDismissRequest=close,title={Text(if(original.id.isBlank()) "Nova regra" else "Editar regra")},
        text={Column(Modifier.heightIn(max=540.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            ToggleRow("Limite coletivo por categoria",draft.group) {
                draft=draft.copy(group=it,target=if(it) categories.firstOrNull().orEmpty() else s.catalog.firstOrNull { app->app.canControl }?.id.orEmpty())
            }
            Choice(if(draft.group) "Categoria" else "Aplicativo",draft.target,targets,{draft=draft.copy(target=it)})
            Choice("Modalidade",draft.kind,kindNames.entries.filter { !draft.group||it.key!=RuleKind.Pause }.map { it.key.name to it.value },{draft=draft.copy(kind=it)})
            if(numeric) OutlinedTextField(amount,{amount=it.filter(Char::isDigit).take(5)},label={Text(when(kind){RuleKind.Openings->"Quantidade";RuleKind.Pause->"Segundos";else->"Minutos"})},singleLine=true)
            if(scheduled) {
                OutlinedTextField(start,{start=it.take(5)},label={Text("Início (HH:mm)")},singleLine=true)
                OutlinedTextField(end,{end=it.take(5)},label={Text("Fim (HH:mm)")},singleLine=true)
            }
            DaysEditor(draft.days){draft=draft.copy(days=it)}
            if(kind!=RuleKind.Pause) Choice("Nível",draft.level,levelNames.entries.map { it.key.name to it.value },{draft=draft.copy(level=it)})
            Choice("Perfil",draft.profile,listOf("" to "Independente")+s.profiles.map { it.id to it.name },{draft=draft.copy(profile=it)})
            if(draft.level==RestrictionLevel.Flexible.name&&kind!=RuleKind.Pause) {
                OutlinedTextField(extra,{extra=it.filter(Char::isDigit).take(2)},label={Text("Minutos adicionais")},singleLine=true)
                OutlinedTextField(maximum,{maximum=it.filter(Char::isDigit).take(2)},label={Text("Extensões por dia")},singleLine=true)
                OutlinedTextField(interval,{interval=it.filter(Char::isDigit).take(4)},label={Text("Intervalo entre extensões (min)")},singleLine=true)
            }
            ToggleRow("Ativa",draft.enabled){draft=draft.copy(enabled=it)}
            Small("Contadores de uso estimados não aplicam bloqueio rigoroso. Horários, bloqueios permanentes e pausas exigem serviço consentido. Configurações de dias e exceções são locais.")
            if(original.id.isNotBlank()) TextButton(onClick={delete(original.id)}){Text("Excluir regra",color=MaterialTheme.colorScheme.error)}
        }},confirmButton={TextButton(enabled=valid,onClick={
            save(draft.copy(amount=if(numeric) amount.toLong() else 0,startMinute=parseClock(start) ?: 0,endMinute=parseClock(end) ?: 0,
                extensionMinutes=extra.toInt(),maxExtensions=maximum.toInt(),extensionIntervalMinutes=interval.toInt()))
        }){Text("Salvar")}},dismissButton={TextButton(onClick=close){Text("Cancelar")}})
}
@Composable private fun ProfileEditor(original:ProfileRecord,close:()->Unit,save:(ProfileRecord)->Unit,delete:(String)->Unit) {
    var draft by remember(original){mutableStateOf(original)}
    var start by remember(original){mutableStateOf(clock(original.startMinute))}
    var end by remember(original){mutableStateOf(clock(original.endMinute))}
    val valid=draft.name.isNotBlank()&&draft.days!=0&&(!draft.scheduled||parseClock(start)!=null&&parseClock(end)!=null&&parseClock(start)!=parseClock(end))
    AlertDialog(onDismissRequest=close,title={Text("Perfil de utilização")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(draft.name,{draft=draft.copy(name=it.take(60))},label={Text("Nome")},singleLine=true)
            ToggleRow("Agendamento",draft.scheduled){draft=draft.copy(scheduled=it)}
            if(draft.scheduled) {
                DaysEditor(draft.days){draft=draft.copy(days=it)}
                OutlinedTextField(start,{start=it.take(5)},label={Text("Início (HH:mm)")},singleLine=true)
                OutlinedTextField(end,{end=it.take(5)},label={Text("Fim (HH:mm)")},singleLine=true)
            }
            ToggleRow("Ativo",draft.enabled){draft=draft.copy(enabled=it)}
            if(original.id.isNotBlank()) TextButton(onClick={delete(original.id)}){Text("Excluir perfil")}
        }
    },confirmButton={TextButton(enabled=valid,onClick={save(draft.copy(startMinute=parseClock(start)?:0,endMinute=parseClock(end)?:0))}){Text("Salvar")}},
        dismissButton={TextButton(onClick=close){Text("Cancelar")}})
}
@Composable private fun GoalEditor(original:GoalRecord,categories:List<String>,close:()->Unit,save:(GoalRecord)->Unit,delete:(String)->Unit) {
    var draft by remember(original){mutableStateOf(original)}
    var minutes by remember(original){mutableStateOf(original.targetMinutes.toString())}
    AlertDialog(onDismissRequest=close,title={Text("Meta pessoal")},text={
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            OutlinedTextField(draft.name,{draft=draft.copy(name=it.take(60))},label={Text("Nome")},singleLine=true)
            OutlinedTextField(minutes,{minutes=it.filter(Char::isDigit).take(4)},label={Text("Minutos por dia")},singleLine=true)
            Choice("Escopo",draft.category,listOf("" to "Uso observado total")+categories.map { it to it },{draft=draft.copy(category=it)})
            ToggleRow("Meta mínima (em vez de máxima)",draft.minimum){draft=draft.copy(minimum=it)}
            Small("Metas não bloqueiam aplicativos.")
            if(original.id.isNotBlank()) TextButton(onClick={delete(original.id)}){Text("Excluir meta")}
        }
    },confirmButton={TextButton(enabled=draft.name.isNotBlank()&&(minutes.toIntOrNull() ?: -1) in 1..1440,onClick={save(draft.copy(targetMinutes=minutes.toInt()))}){Text("Salvar")}},
        dismissButton={TextButton(onClick=close){Text("Cancelar")}})
}
@Composable private fun PasswordDialog(restore:Boolean,close:()->Unit,submit:(String)->Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest=close,title={Text(if(restore) "Restaurar configurações" else "Backup criptografado")},
        text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Small(if(restore) "A restauração substitui configurações e desativa regras/perfis até nova confirmação. Não altera seu histórico."
                else "Backup de configurações com senha, sem histórico de uso. Guarde a senha; ela não pode ser recuperada.")
            OutlinedTextField(password,{password=it.take(256)},label={Text("Senha (mín. 12 caracteres)")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
        }},confirmButton={TextButton(enabled=password.length>=12,onClick={val p=password;password="";submit(p)}){Text("Selecionar arquivo")}},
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
@Composable private fun PageIcon(page:Page,color:Color) {
    Canvas(Modifier.size(22.dp)) {
        val u=size.width/24f
        fun p(x:Float,y:Float)=Offset(x*u,y*u)
        fun line(x:Float,y:Float,x2:Float,y2:Float)=drawLine(color,p(x,y),p(x2,y2),1.7f*u)
        when(page) {
            Page.Home->{
                val path=Path().apply{moveTo(3*u,11*u);lineTo(12*u,3*u);lineTo(21*u,11*u);lineTo(21*u,21*u);lineTo(15*u,21*u);lineTo(15*u,14*u);lineTo(9*u,14*u);lineTo(9*u,21*u);lineTo(3*u,21*u);close()}
                drawPath(path,color,style=Stroke(1.7f*u))
            }
            Page.Apps->for(x in listOf(4f,14f)) for(y in listOf(4f,14f)) drawRoundRect(color,p(x,y),Size(6*u,6*u),CornerRadius(1.4f*u),style=Stroke(1.7f*u))
            Page.Control->{
                val path=Path().apply{moveTo(12*u,3*u);lineTo(20*u,6*u);lineTo(20*u,12*u);quadraticBezierTo(20*u,18*u,12*u,22*u);quadraticBezierTo(4*u,18*u,4*u,12*u);lineTo(4*u,6*u);close()}
                drawPath(path,color,style=Stroke(1.7f*u))
            }
            Page.Analysis->{line(5f,20f,5f,13f);line(12f,20f,12f,8f);line(19f,20f,19f,3f)}
            Page.Settings->{drawCircle(color,8*u,p(12f,12f),style=Stroke(1.7f*u));drawCircle(color,3*u,p(12f,12f),style=Stroke(1.7f*u));line(12f,1f,12f,4f);line(12f,20f,12f,23f);line(1f,12f,4f,12f);line(20f,12f,23f,12f)}
        }
    }
}

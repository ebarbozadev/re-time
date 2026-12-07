package com.ebarbozadev.retime.shared

import androidx.compose.foundation.Canvas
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
                key(page,selected,controlSection) {
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=16.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp)) {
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
                                } else PageTitle(page.title,Modifier.weight(1f))
                                if(page==Page.Control) {
                                    if(controlSection.isEmpty() || controlSection=="rules") SoftButton("+ Nova regra",{newRule()},enabled=!s.loading)
                                    else if(controlSection=="profiles") SoftButton("+ Novo perfil",{profileDraft=ProfileRecord("","")},enabled=!s.loading)
                                } else TextButton(onClick=actions.refresh,enabled=!s.loading) { Text("Atualizar") }
                            }
                            if(s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                            s.error?.let { Panel("Operação indisponível",it) }
                            when(page) {
                                Page.Home -> {
                                    Small(s.dateLabel)
                                    BigMetric(elapsed(s.today?.observedMillis),"Uso observado de aplicativos",
                                        "Estimativa parcial dos eventos Android · não equivale ao tempo de tela certificado.")
                                    if(s.access!=UsageAccess.Authorized) UsagePermission(s,actions)
                                    if("chart" !in s.hiddenDashboardSections) DayChart(s.today)
                                    if("metrics" !in s.hiddenDashboardSections) {
                                    val n=s.notifications.count { it.at>=s.currentDayStart && it.at<=s.now }
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                        MetricBox("Desbloqueios",s.today?.unlocks?.toString() ?: "—",Modifier.weight(1f),Glyph.Lock)
                                        MetricBox("Notificações",if(n>0 || s.listenerConnected && s.notificationsAllowed) n.toString() else "—",Modifier.weight(1f),Glyph.Bell)
                                    }
                                    InfoNote("Contagens observadas; notificações não incluem o período anterior à conexão do serviço.")
                                    }
                                    if("apps" !in s.hiddenDashboardSections) {
                                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                                        Section("Apps mais usados")
                                        TextButton(onClick={page=Page.Apps}) { Text("Ver todos") }
                                    }
                                    if(s.todayApps.isEmpty()) Small("Nenhuma duração observada disponível para hoje.")
                                    Column {
                                        s.todayApps.sortedByDescending { it.millis }.take(5).forEach { row ->
                                            UsageRow(s,row.appId,row.millis,icons[row.appId],onClick={page=Page.Apps;selected=row.appId})
                                        }
                                    }
                                    }
                                    if("goals" !in s.hiddenDashboardSections) GoalsSection(s,actions,{goalDraft=it})
                                    if("insights" !in s.hiddenDashboardSections) Insights(s,{ruleDraft=it})
                                    TextButton(onClick={page=Page.Settings}) { Text("Personalizar painel") }
                                }
                                Page.Apps -> {
                                    EditorialField(search,{search=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Buscar aplicativo")},shape=Shape,leadingIcon={GlyphIcon(Glyph.Search,MaterialTheme.colorScheme.onSurfaceVariant,20)})
                                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                        EditorialChip(selected=category.isEmpty(),onClick={category=""},label={Text("Todos")})
                                        categories.forEach { c -> EditorialChip(selected=category==c,onClick={category=c},label={Text(c)}) }
                                    }
                                    val used=s.todayApps.associateBy { it.appId }
                                    val visible=catalog.filter {
                                        (category.isEmpty() || s.settingsFor(it.id).category==category) &&
                                            (it.name.contains(search,true)||it.id.contains(search,true))
                                    }.sortedWith(compareByDescending<CatalogApp> { used[it.id]?.millis ?: -1L }.thenBy { it.name.lowercase() })
                                    InfoNote("Aplicativos visíveis ao Android. — indica duração não observada, não zero.")
                                    if(visible.isEmpty()&&!s.loading) Small("Nenhum aplicativo encontrado.")
                                    Column {
                                        visible.forEach { item -> UsageRow(s,item.id,used[item.id]?.millis,icons[item.id],onClick={selected=item.id}) }
                                    }
                                }
                                Page.Control -> {
                                    val connected=s.interventionConsent && s.interventionReady
                                    val configure={if(s.interventionConsent) actions.accessibilitySettings() else confirm="consent"}
                                    if(controlSection.isEmpty() && s.rules.isEmpty()) {
                                        Column(Modifier.fillMaxWidth().padding(top=38.dp,bottom=24.dp),horizontalAlignment=Alignment.CenterHorizontally,
                                            verticalArrangement=Arrangement.spacedBy(12.dp)) {
                                            Box(Modifier.size(88.dp).background(MaterialTheme.colorScheme.secondaryContainer,RoundedCornerShape(50)),
                                                contentAlignment=Alignment.Center) { GlyphIcon(Glyph.Shield,MaterialTheme.colorScheme.primary,44) }
                                            Text("Nenhuma regra configurada",fontSize=20.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
                                            Text("Crie limites de uso, defina perfis e configure intervenções para um uso mais consciente.",
                                                fontSize=13.sp,lineHeight=19.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center)
                                            if(!connected) Button(onClick=configure,shape=Shape) { Text("Configurar intervenções") }
                                            else Button(onClick={newRule()},shape=Shape) { Text("Criar primeira regra") }
                                            if(!connected) InfoNote("Intervenções não conectadas. As regras podem ser salvas sem ativar o serviço.")
                                        }
                                        Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                                            MenuCard(Glyph.Profile,"Perfis",if(s.profiles.isEmpty()) "Crie perfis de trabalho, estudo ou descanso." else "${s.profiles.size} perfil(is) configurado(s).") { controlSection="profiles" }
                                            MenuCard(Glyph.Rules,"Regras","Defina limites individuais ou coletivos.") { controlSection="rules" }
                                            MenuCard(Glyph.History,"Intervenções registradas","Veja o histórico de intervenções.") { controlSection="history" }
                                        }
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
                                Page.Analysis -> AnalysisPage(s,actions,{classDraft=it},{goalDraft=it},{ruleDraft=it},{confirm="export"})
                                Page.Settings -> {
                                    PageSection("Permissões e integridade")
                                    SettingAction("Acesso aos dados de uso",if(s.access==UsageAccess.Authorized) "Autorizado" else "Não autorizado",Glyph.Shield,true,actions.usageSettings)
                                    ToggleRow("Atualizar uso em segundo plano",s.backgroundMonitoring,onChange=actions.setBackgroundMonitoring)
                                    Small("Atualização local agendada a cada 30 minutos, sujeita às otimizações do Android. Não é um cronômetro em tempo real.")
                                    Line()
                                    SettingAction("Acesso às notificações",if(s.listenerConnected&&s.notificationsAllowed) "Conectado" else if(s.notificationsAllowed) "Autorizado, aguardando conexão" else "Não autorizado",Glyph.Bell,true,actions.notificationSettings)
                                    ToggleRow("Consentir intervenções",s.interventionConsent) { if(it) confirm="consent" else actions.setInterventionConsent(false) }
                                    Small("O serviço usa somente o identificador do app ativo. Não lê texto, tela ou mensagens. Você pode revogar o acesso a qualquer momento.")
                                    Line()
                                    SettingAction("Serviço de intervenção",if(s.interventionReady) "Conectado" else "Desconectado",Glyph.Bolt,true) { if(s.interventionConsent) actions.accessibilitySettings() else confirm="consent" }
                                    if(!s.interventionConsent) Small("O aplicativo não age sobre outros apps sem consentimento interno.")
                                    Spacer(Modifier.height(8.dp))
                                    PageSection("Aparência")
                                    Choice("Tema",s.theme,listOf("System" to "Automático","Light" to "Claro","Dark" to "Escuro"),actions.setTheme,Glyph.Sun)
                                    InfoNote("O tema segue sua preferência. A tipografia Inter e os números tabulares são usados na interface compartilhada.",true)
                                    Spacer(Modifier.height(6.dp))
                                    PageSection("Personalizar painel")
                                    Column {
                                        dashboardSections.forEach { (key,label) ->
                                            val glyph=when(key) { "chart"->Glyph.Chart;"metrics"->Glyph.Lock;"apps"->Glyph.Grid;"goals"->Glyph.Target;else->Glyph.Layers }
                                            ToggleRow(label,key !in s.hiddenDashboardSections,glyph) { actions.setDashboardSection(key,it) }
                                            Line()
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    PageSection("Dados e privacidade")
                                    Column {
                                        SettingAction("Exportar histórico CSV","Arquivo local, contém nomes e uso de apps",Glyph.Download) { confirm="export" }
                                        SettingAction("Backup criptografado","Somente configurações, sem histórico ou conta",Glyph.Cloud) { passwordMode="backup" }
                                        SettingAction("Restaurar configurações","Substitui regras, perfis, categorias e metas",Glyph.Restore) { passwordMode="restore" }
                                        SettingAction("Excluir histórico","Mantém configurações e impede reimportação anterior",Glyph.Trash) { confirm="delete" }
                                    }
                                    PageSection("Conta")
                                    InfoNote("O Re:Time funciona sem cadastro. Login Google/Apple e sincronização em nuvem não foram configurados.",true)
                                    PageSection("Sobre")
                                    InfoNote("Re:Time · revisão de desenvolvimento. Histórico estimado; funcionalidades e políticas sujeitas à validação em dispositivos reais.",true)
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
                            .clickable(role=Role.Tab) { page=item;selected=null;controlSection="" },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                            GlyphIcon(glyph,color,22)
                            Spacer(Modifier.height(5.dp))
                            Text(item.label,fontSize=11.sp,color=color,fontWeight=if(active) FontWeight.SemiBold else FontWeight.Medium,maxLines=1,letterSpacing=0.sp)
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
    Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.outline,RoundedCornerShape(4.dp))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f,1f)).fillMaxHeight().background(color,RoundedCornerShape(4.dp)))
    }
}
@Composable private fun UsageRow(s: ProductState,id: String,millis: Long?,icon: ImageBitmap?,onClick:()->Unit) {
    val rule=s.rules.filter { it.enabled&&!it.group&&it.target==id&&it.kind==RuleKind.Daily.name&&it.days and (1 shl s.weekday)!=0&&(it.profile.isBlank()||it.profile in s.currentProfiles()) }.minByOrNull { it.amount }
    Row(Modifier.fillMaxWidth().clickable(onClick=onClick).heightIn(min=76.dp).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        AppIcon2(s.appName(id),icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(s.appName(id),fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=15.sp,letterSpacing=(-0.15).sp)
                    Small(elapsed(millis))
                }
                Column(horizontalAlignment=Alignment.End) {
                    if(rule!=null) { Small("Limite diário"); Text(ruleValue(rule),fontSize=13.sp,fontWeight=FontWeight.Medium) }
                    else if(s.settingsFor(id).category.isNotBlank()) Small(s.settingsFor(id).category)
                }
            }
            if(rule!=null&&millis!=null&&rule.amount>0) ProgressLine(millis.toFloat()/(rule.amount*60_000f))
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
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(138.dp),verticalArrangement=Arrangement.SpaceBetween) {
            Small(elapsed(max)); Small(elapsed(max/2)); Small("0")
        }
        Column(Modifier.weight(1f)) {
            Canvas(Modifier.fillMaxWidth().height(138.dp).semantics { contentDescription=description }) {
                for(i in 0..2) { val y=size.height*i/2;drawLine(divider,Offset(0f,y),Offset(size.width,y),1.dp.toPx()) }
                val step=size.width/values.size
                values.forEachIndexed { i,v-> if(v!=null&&v>0) {
                    val h=(size.height*v.toFloat()/max).coerceAtLeast(2.dp.toPx()).coerceAtMost(size.height)
                    drawRoundRect(blue,Offset(i*step+step*.22f,size.height-h),Size(step*.56f,h),CornerRadius(3.dp.toPx()))
                } }
            }
            val stride=if(labels.size<=7) 1 else (labels.size+5)/6
            Row(Modifier.fillMaxWidth().padding(top=4.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                labels.filterIndexed { index,_->index%stride==0 }.forEach { Text(it,fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,letterSpacing=0.sp) }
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

@Composable private fun AnalysisPage(s: ProductState,a: ProductActions,reclassify:(SessionRecord)->Unit,goal:(GoalRecord)->Unit,editRule:(RuleRecord)->Unit,export:()->Unit) {
    var period by remember { mutableStateOf("Dia") }
    var date by remember { mutableStateOf(s.date) }
    var show by remember { mutableIntStateOf(30) }
    val current=s.currentZoneDays.sortedByDescending { it.dayStart }
    val options=(listOf(s.date to "Hoje")+current.map { it.date to it.label }).filter { it.first.isNotEmpty() }.distinctBy { it.first }
    val effectiveDate=date.ifEmpty { s.date }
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
    BigMetric(if(values.isEmpty()) "—" else elapsed(if(period=="Dia") values.sum() else (values.sum()/values.size)),
        if(period=="Dia") "Uso observado" else "Média por dia com duração observada",
        "Dias com duração: "+values.size+" · estimativas, não cobertura completa. Dados ausentes não entram na média.")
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
    InfoNote("Soma de sessões por app; atividades simultâneas podem se sobrepor. Não equivale à união de tempo de tela.")
    Section("Comparação")
    val last=current.filter { it.date!=s.date && it.from==it.dayStart && it.until>=it.dayEnd && it.observedMillis!=null }.take(2)
    if(last.size==2 && last[0].dayEnd-last[0].dayStart==last[1].dayEnd-last[1].dayStart && last[0].dayStart==last[1].dayEnd) {
        val pct=changePercent(last[0].observedMillis,last[1].observedMillis,true)
        Small(if(pct==null) "Base de comparação indisponível." else "Dois dias civis consecutivos arquivados: "+(if(pct>=0) "+" else "")+((pct*10).toInt()/10.0)+"% de duração observada (estimativa).")
    } else InfoNote("Ainda não há dois dias consecutivos arquivados com janela equivalente.",true)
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
    Column {
        slices.sortedByDescending { it.start }.take(show).forEach { slice ->
            SettingAction(s.appName(slice.appId)+" · "+elapsed(slice.end-slice.start),
                (s.timeLabels[slice.start] ?: "")+" – "+(s.timeLabels[slice.end] ?: "")+" · "+slice.classification.ifBlank { "Não classificado" }) { reclassify(slice) }
        }
    }
    if(slices.size>show) TextButton(onClick={show+=30}){Text("Mostrar mais")}
    GoalsSection(s,a,goal)
    Insights(s,editRule)
    Section("Relatório")
    SoftButton("Exportar histórico CSV",export,modifier=Modifier.fillMaxWidth(),icon=Glyph.Download,wide=true)
    Small("O relatório em tela reflete o período selecionado. O CSV contém as durações por app armazenadas.")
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
    if(count==0) InfoNote("Ainda não há evidência suficiente para sugerir uma alteração de limite. Nenhuma regra é modificada automaticamente.",true)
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
            if(numeric) EditorialField(amount,{amount=it.filter(Char::isDigit).take(5)},label={Text(when(kind){RuleKind.Openings->"Quantidade";RuleKind.Pause->"Segundos";else->"Minutos"})},singleLine=true)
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
            EditorialField(minutes,{minutes=it.filter(Char::isDigit).take(4)},label={Text("Minutos por dia")},singleLine=true)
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

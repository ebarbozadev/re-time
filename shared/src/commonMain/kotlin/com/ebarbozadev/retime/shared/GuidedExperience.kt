package com.ebarbozadev.retime.shared

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GuidedShape=RoundedCornerShape(16.dp)

@Composable internal fun GuidedOnboarding(s:ProductState,a:ProductActions) {
    val step=s.onboardingStep.coerceIn(0,8)
    val titles=listOf("Seu tempo, suas escolhas.","O que você deseja melhorar?","Seus dados são seus.","Conheça seu tempo.","Importar sua atividade","Organize seus aplicativos","Do seu jeito","Proteja seus dados","Seu painel está pronto")
    var firstGoal by remember { mutableStateOf(false) }
    var goalMinutes by remember { mutableStateOf("120") }
    var goalSaved by remember { mutableStateOf(s.goals.any { it.name=="Tempo de uso" && it.category.isBlank() }) }
    Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(22.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Small("Etapa "+(step+1)+" de 9")
                TextButton(onClick={a.setOnboardingStep(9)}){Text("Pular configuração")}
            }
            LinearProgressIndicator(progress={ (step+1)/9f },modifier=Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                IconTile(when(step){0->Glyph.Chart;1->Glyph.Target;2->Glyph.Lock;3->Glyph.Shield;4->Glyph.Chart;5->Glyph.Layers;6->Glyph.Sun;7->Glyph.Lock;else->Glyph.Home})
                Text(titles[step],style=MaterialTheme.typography.headlineLarge)
                Crossfade(step,animationSpec=tween(MotionSpec.Onboarding),label="onboarding") { page ->
                    Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        when(page) {
                            0 -> {
                                Text("Re:Time",style=MaterialTheme.typography.displaySmall,color=MaterialTheme.colorScheme.primary)
                                Small("Entenda seus hábitos, organize seus aplicativos e estabeleça limites que façam sentido para você.")
                            }
                            1 -> {
                                Small("Opcional. Escolha uma intenção para sua rotina.")
                                listOf("Conhecer meus hábitos","Reduzir distrações","Melhorar a produtividade","Estabelecer limites").forEach { objective ->
                                    SelectionTile(objective,"",s.onboardingObjective==objective) { a.setOnboardingObjective(objective) }
                                }
                            }
                            2 -> {
                                Panel("Acompanhamento local","O Re:Time utiliza os eventos de uso fornecidos pelo dispositivo e salva os registros localmente.")
                                Panel("Sem ler conteúdo","Não acessa textos, mensagens, senhas ou conteúdo das telas. Cada permissão tem uma finalidade específica.")
                                Small("Você pode revogar permissões e excluir seu histórico a qualquer momento.")
                            }
                            3 -> {
                                Small("Autorize os dados de uso para acompanhar tempo, horários e frequência dos aplicativos.")
                                Panel(if(s.access==UsageAccess.Authorized)"Acesso autorizado" else "Acesso aos dados de uso",if(s.access==UsageAccess.Authorized)"Você já pode importar a atividade disponível." else "Abra os ajustes do Android, selecione Re:Time e permita o acesso. Ao retornar, verificaremos a autorização.")
                                Button(onClick=a.usageSettings,modifier=Modifier.fillMaxWidth(),shape=GuidedShape,enabled=!s.loading){Text(if(s.access==UsageAccess.Authorized)"Rever autorização" else "Permitir acesso")}
                                Small("As notificações e as intervenções serão solicitadas separadamente, quando você decidir utilizá-las.")
                            }
                            4 -> {
                                if(s.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                                Panel(if(s.access==UsageAccess.Authorized)"Importação da atividade disponível" else "Acompanhamento ainda não ativado",
                                    if(s.access==UsageAccess.Authorized) s.today?.observedMillis?.let { formatUsageDuration(it)+" observados hoje · estimativa" } ?: "Ainda não há duração disponível. Use o dispositivo normalmente." else "Você pode continuar sem monitoramento e ativá-lo depois.")
                                if(s.access==UsageAccess.Authorized) TextButton(onClick=a.refresh,enabled=!s.loading){Text("Importar novamente")}
                                else TextButton(onClick=a.usageSettings){Text("Permitir acesso")}

                            }
                            5 -> {
                                Small("Sugestões locais para apps conhecidos. Você decide se quer aplicá-las. Configurações existentes são preservadas. Categorias com regras coletivas ativas não são atribuídas automaticamente.")
                                val candidates=s.catalog.filter { app ->
                                    val suggestion=suggestOrganization(app.id)
                                    !app.system && s.settingsFor(app.id).category.isBlank() && suggestion!=null && suggestion.category in s.categories && s.rules.none { it.enabled&&it.group&&it.target==suggestion.category }
                                }
                                candidates.take(8).forEach { app ->
                                    val suggestion=suggestOrganization(app.id)!!
                                    Panel(app.name,suggestion.category+" · "+suggestion.classification)
                                }
                                if(candidates.size>8) Small("E mais "+(candidates.size-8)+" aplicativo(s) reconhecido(s).")
                                if(candidates.isEmpty()) Small("Não há novas sugestões para os aplicativos reconhecidos.")
                                else Button(onClick={a.applyOrganizationSuggestions();a.setOnboardingStep(6)},enabled=!s.loading,modifier=Modifier.fillMaxWidth(),shape=GuidedShape){Text("Aplicar sugestões e continuar")}
                                Small("Você pode revisar cada categoria e classificação em Aplicativos.")
                            }
                            6 -> {
                                Choice("Tema",s.theme,listOf("System" to "Automático","Light" to "Claro","Dark" to "Escuro"),a.setTheme,Glyph.Sun)
                                ToggleRow("Definir uma primeira meta opcional",firstGoal){firstGoal=it}
                                if(firstGoal) {
                                    DurationEditor(goalMinutes,{goalMinutes=it},1440,"min")
                                    Button(onClick={goalMinutes.toIntOrNull()?.takeIf { it in 1..1440 }?.let { a.saveGoal(GoalRecord("","Tempo de uso",it));goalSaved=true }},enabled=!s.loading&&!goalSaved&&(goalMinutes.toIntOrNull() ?: -1) in 1..1440){Text(if(goalSaved)"Meta adicionada" else "Salvar meta de uso")}
                                }
                            }
                            7 -> {
                                Panel("Continue sem conta","Seu histórico permanece no dispositivo e você pode exportar dados ou salvar um backup criptografado de configurações em Ajustes.")
                                Small("Login Google, Apple, e-mail e recuperação em nuvem ainda não estão disponíveis. Um cadastro não é necessário para usar o aplicativo.")
                            }
                            else -> {
                                val value=s.today?.observedMillis
                                BigMetric(value?.let(::formatUsageDuration) ?: "—","Tempo observado hoje")
                                Small(if(s.access==UsageAccess.Authorized)"Seu painel usa somente os registros reais disponibilizados pelo Android." else "Ative o acompanhamento quando quiser começar a medir seu tempo.")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            s.error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                if(step>0) OutlinedButton(onClick={a.setOnboardingStep(step-1)},modifier=Modifier.weight(1f),shape=GuidedShape){Text("Voltar")}
                Button(onClick={a.setOnboardingStep(step+1)},modifier=Modifier.weight(2f),shape=GuidedShape) {
                    Text(when(step){3->if(s.access==UsageAccess.Authorized)"Continuar" else "Configurar mais tarde";5->"Pular etapa";7->"Continuar sem conta";8->"Abrir meu painel";else->"Continuar"})
                }
            }
        }
    }
}

@Composable private fun SelectionTile(title:String,detail:String,selected:Boolean,action:()->Unit) {
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().background(if(selected)c.primaryContainer else c.surface,GuidedShape)
        .border(1.dp,if(selected)c.primary else c.outlineVariant,GuidedShape)
        .clickable(role=Role.RadioButton,onClick=action).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        RadioButton(selected=selected,onClick=null)
        Column(Modifier.weight(1f)) {
            Text(title,fontWeight=FontWeight.SemiBold)
            if(detail.isNotBlank()) Small(detail)
        }
    }
}

@Composable internal fun TaxonomyPicker(title:String,selected:String,options:List<String>,choose:(String)->Unit,emptyLabel:String) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    MenuCard(Glyph.Layers,title,selected.ifBlank { emptyLabel }){open=true;query=""}
    if(open) EditorialDialog(onDismissRequest={open=false},title={Text(title)},text={
        Column(Modifier.heightIn(max=460.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            EditorialField(query,{query=it},placeholder={Text("Buscar")},singleLine=true)
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                SelectionTile(emptyLabel,"",selected.isBlank()){choose("");open=false}
                options.filter { it.contains(query,true) }.forEach { name -> SelectionTile(name,"",selected==name){choose(name);open=false} }
                if(options.none { it.contains(query,true) }) Small("Nenhum resultado.")
            }
        }
    },confirmButton={},dismissButton={TextButton(onClick={open=false}){Text("Cancelar")}})
}

@Composable internal fun ClassificationPicker(selected:String,options:List<String>,choose:(String)->Unit) {
    val descriptions=mapOf("Produtivo" to "Trabalho, estudo e atividades úteis","Lazer" to "Entretenimento e descanso intencional","Distração" to "Uso que você deseja reduzir","Neutro" to "Uso cotidiano sem classificação específica")
    SelectionTile("Não classificado","Escolher depois",selected.isBlank()){choose("")}
    options.forEach { name -> SelectionTile(name,descriptions[name].orEmpty(),selected==name){choose(name)} }
}

@Composable internal fun TaxonomyManager(s:ProductState,a:ProductActions,kind:TaxonomyKind) {
    val category=kind==TaxonomyKind.Category
    val names=if(category)s.categories else s.classifications
    var draft by remember { mutableStateOf<TaxonomyChange?>(null) }
    var target by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    fun edit(op:TaxonomyOperation,name:String="") {
        draft=TaxonomyChange(kind,op,name)
        target=if(op==TaxonomyOperation.Rename)name else if(op==TaxonomyOperation.Merge)names.firstOrNull { it!=name }.orEmpty() else ""
    }
    EditorialField(query,{query=it},placeholder={Text(if(category)"Buscar categoria" else "Buscar classificação")},singleLine=true)
    Button(onClick={edit(TaxonomyOperation.Create)},modifier=Modifier.fillMaxWidth(),shape=GuidedShape){Text(if(category)"Criar categoria personalizada" else "Criar classificação personalizada")}
    Small(if(category)"Categorias organizam aplicativos. Limites coletivos são configurados em Controle." else "Classificações representam a forma como você usa seus aplicativos. Sessões antigas mantêm suas classificações.")
    names.filter { it.contains(query,true) }.forEach { name ->
        val count=s.settings.count { (if(category)it.category else it.classification).equals(name,true) }
        ExperienceCard {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                IconTile(if(category)categoryGlyph(name) else Glyph.Target)
                Column(Modifier.weight(1f).padding(start=10.dp)){Text(name,fontWeight=FontWeight.SemiBold);Small(count.toString()+" aplicativo(s)")}
                TextButton(onClick={edit(TaxonomyOperation.Rename,name)}){Text("Editar")}
            }
            if(category) Small(s.rules.count { it.group&&it.target==name }.toString()+" regra(s) coletiva(s)")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                TextButton(onClick={edit(TaxonomyOperation.Merge,name)},enabled=names.size>1){Text("Mesclar")}
                TextButton(onClick={edit(TaxonomyOperation.Delete,name)}){Text("Excluir",color=MaterialTheme.colorScheme.error)}
                TextButton(onClick={a.changeTaxonomy(TaxonomyChange(kind,TaxonomyOperation.Up,name))},enabled=names.indexOf(name)>0&&!s.loading){Text("↑")}
                TextButton(onClick={a.changeTaxonomy(TaxonomyChange(kind,TaxonomyOperation.Down,name))},enabled=names.indexOf(name)<names.lastIndex&&!s.loading){Text("↓")}
            }
        }
    }
    draft?.let { change ->
        val action=change.copy(target=target)
        val protected=category&&change.operation==TaxonomyOperation.Delete&&(s.rules.any { it.group&&taxonomyName(it.target).equals(change.source,true) }||s.goals.any { taxonomyName(it.category).equals(change.source,true) })
        EditorialDialog(onDismissRequest={draft=null},title={Text(when(change.operation){TaxonomyOperation.Create->"Criar";TaxonomyOperation.Rename->"Renomear";TaxonomyOperation.Merge->"Mesclar";else->"Excluir"}+" "+if(category)"categoria" else "classificação")},text={
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(change.operation in listOf(TaxonomyOperation.Create,TaxonomyOperation.Rename)) EditorialField(target,{target=it.take(60)},label={Text("Nome")},singleLine=true)
                if(change.operation==TaxonomyOperation.Merge) {
                    Choice("Destino",target,names.filter { it!=change.source }.map { it to it },{target=it})
                    Small(if(category)"As regras coletivas afetadas serão desativadas para revisão; os registros históricos serão preservados." else "Os aplicativos passarão a usar a classificação escolhida. Sessões históricas serão preservadas.")
                }
                if(change.operation==TaxonomyOperation.Delete) Small(if(protected)"Remova ou altere as regras e metas associadas antes de excluir esta categoria." else "Os aplicativos ficarão sem essa atribuição. Nenhum registro histórico será apagado.")
            }
        },confirmButton={Button(onClick={a.changeTaxonomy(action);draft=null},enabled=!protected&&!s.loading&&taxonomyResult(names,action)!=null){Text("Confirmar")}},dismissButton={TextButton(onClick={draft=null}){Text("Cancelar")}})
    }
}

@Composable internal fun Diagnostics(s:ProductState,a:ProductActions) {
    Panel("Acompanhamento",if(s.access==UsageAccess.Authorized)"Autorizado" else "Não autorizado")
    Panel("Notificações",if(s.listenerConnected&&s.notificationsAllowed)"Conectado" else "Não conectado")
    Panel("Intervenções",if(s.interventionConsent&&s.interventionReady&&s.access==UsageAccess.Authorized)"Conectadas; sujeitas às limitações das regras" else "Proteção indisponível ou não autorizada")
    Panel("Qualidade das métricas","Durações estimadas. Aberturas são entradas observadas no app; sessões agrupam transições internas breves. Os dados anteriores à revisão mantêm o histórico, mas não permitem comparação de frequência.")
    Small("Dias com lógica revisada: "+s.timelineV2Days.size+" · dias com registros: "+s.days.size)
    TextButton(onClick=a.usageSettings){Text("Verificar acesso de uso")}
    Button(onClick=a.refresh,enabled=!s.loading){Text("Atualizar diagnóstico")}
    s.error?.let { InfoNote(it,true) }
}

@Composable private fun TimeSelector(label:String,value:Int,change:(Int)->Unit) {
    val time=value.coerceIn(0,1439)
    Small(label)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) { Choice("Hora",(time/60).toString(),(0..23).map { it.toString() to it.toString().padStart(2,'0') },{change(it.toInt()*60+time%60)}) }
        Column(Modifier.weight(1f)) { Choice("Minuto",(time%60).toString(),(0..59).map { it.toString() to it.toString().padStart(2,'0') },{change(time/60*60+it.toInt())}) }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun GuidedDays(days:Int,change:(Int)->Unit) {
    Small("Dias da semana")
    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        listOf("Seg","Ter","Qua","Qui","Sex","Sáb","Dom").forEachIndexed { index,name ->
            EditorialChip(days and (1 shl index)!=0,{change(days xor (1 shl index))},{Text(name)})
        }
    }
    TextButton(onClick={change(127)}){Text("Todos os dias")}
}
private fun daysLabel(days:Int)=listOf("Seg","Ter","Qua","Qui","Sex","Sáb","Dom").filterIndexed { i,_->days and (1 shl i)!=0 }.joinToString(" · ")

@Composable internal fun GuidedRuleEditor(original:RuleRecord,s:ProductState,close:()->Unit,save:(List<RuleRecord>)->Unit,delete:(String)->Unit, fixedApp:String?=null) {
    var step by remember(original) { mutableIntStateOf(0) }
    var draft by remember(original) { mutableStateOf(original) }
    var scope by remember(original) { mutableStateOf(if(original.group)"Categoria" else "Aplicativo") }
    var selected by remember(original) { mutableStateOf(setOf(original.target).filter { it.isNotBlank() }.toSet()) }
    var search by remember { mutableStateOf("") }
    var amount by remember(original){mutableStateOf(original.amount.coerceAtLeast(1).toString())}
    var extra by remember(original){mutableStateOf(original.extensionMinutes.toString())}
    var maximum by remember(original){mutableStateOf(original.maxExtensions.toString())}
    var interval by remember(original){mutableStateOf(original.extensionIntervalMinutes.toString())}
    var deleteConfirmation by remember { mutableStateOf(false) }
    val eligible=s.catalog.filter { it.canControl && !s.settingsFor(it.id).excludeControl }
    val kind=runCatching { RuleKind.valueOf(draft.kind) }.getOrDefault(RuleKind.Daily)
    val scheduled=kind==RuleKind.ForbiddenHours||kind==RuleKind.AllowedHours
    val numeric=kind!=RuleKind.Always&&!scheduled
    val max=when(kind){RuleKind.Weekly->10080;RuleKind.Openings->10000;RuleKind.Pause->60;else->1440}
    val validTarget=when(scope) {"Categoria"->draft.target in s.categories;"Vários aplicativos"->selected.isNotEmpty()&&selected.all { id->eligible.any { it.id==id } };else->eligible.any { it.id==draft.target }}
    val validKind=scope!="Categoria" || kind!=RuleKind.Pause
    val validConditions=draft.days!=0&&(!numeric||(amount.toLongOrNull() ?: -1) in 1L..max.toLong())&&(!scheduled||draft.startMinute!=draft.endMinute)&&
        (extra.toIntOrNull() ?: -1) in 1..60&&(maximum.toIntOrNull() ?: -1) in 0..10&&(interval.toIntOrNull() ?: -1) in 0..1440
    val ready=s.interventionConsent&&s.interventionReady&&s.access==UsageAccess.Authorized
    val targets=when(scope){"Vários aplicativos"->selected.toList();"Categoria"->listOf(draft.target);else->listOf(draft.target)}
    fun result()=targets.map { target->draft.copy(target=target,group=scope=="Categoria",amount=if(numeric)amount.toLong() else 0,extensionMinutes=extra.toInt(),maxExtensions=maximum.toInt(),extensionIntervalMinutes=interval.toInt()) }
    EditorialDialog(onDismissRequest=close,title={Text((if(original.id.isBlank())"Nova regra" else "Editar regra")+" · "+(step+1)+"/4")},text={
        Column(Modifier.heightIn(max=510.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            LinearProgressIndicator(progress={(step+1)/4f},modifier=Modifier.fillMaxWidth())
            when(step) {
                0 -> {
                    Section("O que você deseja limitar?")
                    listOf("Aplicativo","Vários aplicativos","Categoria").filter { (fixedApp==null || it=="Aplicativo") && (original.id.isBlank()||it!="Vários aplicativos") }.forEach { option ->
                        SelectionTile(option,when(option){"Aplicativo"->"Uma regra individual";"Vários aplicativos"->"A mesma configuração em regras individuais";else->"Um limite compartilhado pelos apps da categoria"},scope==option) {
                            scope=option;draft=draft.copy(group=option=="Categoria",target=if(option=="Categoria") s.categories.firstOrNull().orEmpty() else fixedApp ?: eligible.firstOrNull()?.id.orEmpty())
                            if(option=="Categoria"&&draft.kind==RuleKind.Pause.name) draft=draft.copy(kind=RuleKind.Daily.name)
                            if(option=="Vários aplicativos")selected=emptySet()
                        }
                    }
                    if(scope=="Vários aplicativos") {
                        EditorialField(search,{search=it},placeholder={Text("Buscar aplicativo")},singleLine=true)
                        eligible.filter { it.name.contains(search,true) }.forEach { app -> ToggleRow(app.name,app.id in selected){checked->selected=if(checked)selected+app.id else selected-app.id} }
                    } else if(fixedApp!=null) Panel("Aplicativo",s.appName(fixedApp)) else Choice(if(scope=="Categoria")"Categoria" else "Aplicativo",draft.target,if(scope=="Categoria")s.categories.map { it to it } else eligible.map { it.id to it.name },{draft=draft.copy(target=it)})
                    if(scope!="Categoria"&&eligible.isEmpty()) Small("Nenhum app elegível. Funções essenciais permanecem protegidas.")
                }
                1 -> {
                    Section("Qual é o tipo de controle?")
                    kindNames.entries.filter { scope!="Categoria"||it.key!=RuleKind.Pause }.forEach { (key,name) ->
                        SelectionTile(name,"",draft.kind==key.name){draft=draft.copy(kind=key.name);if(key==RuleKind.Pause)amount="10"}
                    }
                }
                2 -> {
                    Section("Defina as condições")
                    if(numeric) DurationEditor(amount,{amount=it},max,when(kind){RuleKind.Openings->"acessos";RuleKind.Pause->"s";else->"min"})
                    if(scheduled) {
                        TimeSelector("Início",draft.startMinute){draft=draft.copy(startMinute=it)}
                        TimeSelector("Fim",draft.endMinute){draft=draft.copy(endMinute=it)}
                        if(draft.endMinute<draft.startMinute) Small("Este horário termina no dia seguinte.")
                    }
                    GuidedDays(draft.days){draft=draft.copy(days=it)}
                    if(kind!=RuleKind.Pause) {
                        Section("Como a regra deve agir?")
                        levelNames.forEach { (level,label) -> SelectionTile(label,when(level){RestrictionLevel.Notice->"Aviso, sem bloqueio";RestrictionLevel.Flexible->"Restrição com extensão quando suportada";RestrictionLevel.Strict->"Restrição sem extensão, quando suportada"},draft.level==level.name){draft=draft.copy(level=level.name)} }
                    }
                    Choice("Perfil",draft.profile,listOf("" to "Independente")+s.profiles.map { it.id to it.name },{draft=draft.copy(profile=it)})
                    Small("Independente: a regra funciona sem depender de um perfil ativo.")
                    if(draft.level==RestrictionLevel.Flexible.name&&kind!=RuleKind.Pause) {
                        Small("Exceções")
                        DurationEditor(extra,{extra=it},60,"min")
                        EditorialField(maximum,{maximum=it.filter(Char::isDigit).take(2)},label={Text("Extensões por dia")},singleLine=true)
                        EditorialField(interval,{interval=it.filter(Char::isDigit).take(4)},label={Text("Intervalo entre extensões (min)")},singleLine=true)
                    }
                    ToggleRow("Regra ativa",draft.enabled){draft=draft.copy(enabled=it)}
                }
                else -> {
                    Section("Revisar regra")
                    Panel("Alvo",if(scope=="Categoria")draft.target else targets.joinToString { s.appName(it) })
                    Panel("Modalidade",ruleName(draft)+(if(numeric)" · "+amount+when(kind){RuleKind.Openings->" acessos";RuleKind.Pause->" s";else->" min"} else if(scheduled)" · "+clock(draft.startMinute)+" – "+clock(draft.endMinute) else ""))
                    Panel("Dias",daysLabel(draft.days))
                    Panel("Restrição",if(kind==RuleKind.Pause)"Pausa de conscientização" else levelNames[runCatching { RestrictionLevel.valueOf(draft.level) }.getOrNull()] ?: draft.level)
                    if(draft.level==RestrictionLevel.Flexible.name&&kind!=RuleKind.Pause) Panel("Extensões",extra+" min · até "+maximum+" por dia")
                    if(!ready) InfoNote("A regra será salva, mas intervenções exigem autorização do uso e consentimento de acessibilidade.",true)
                    if(kind in listOf(RuleKind.Daily,RuleKind.Weekly,RuleKind.Session,RuleKind.Openings,RuleKind.Interval)) InfoNote("Contadores estimados ainda não impõem bloqueios rígidos. A regra pode indicar um limite, mas não garante bloqueio.",true)
                    if(scope=="Vários aplicativos") Small("Serão criadas "+targets.size+" regras individuais. O tempo não será compartilhado.")
                    if(original.id.isNotBlank()&&original.level==RestrictionLevel.Strict.name) InfoNote("Você está alterando uma regra rigorosa. Revise as consequências antes de confirmar.",true)
                    if(original.id.isNotBlank()) TextButton(onClick={deleteConfirmation=true}){Text("Excluir regra",color=MaterialTheme.colorScheme.error)}
                }
            }
        }
    },confirmButton={Button(enabled=!s.loading&&when(step){0->validTarget;1->validKind;2->validConditions;else->validTarget&&validKind&&validConditions},onClick={if(step<3)step++ else save(result())},shape=GuidedShape){Text(if(step==3)"Salvar regra" else "Continuar")}},dismissButton={TextButton(onClick={if(step>0)step-- else close()}){Text(if(step>0)"Voltar" else "Cancelar")}})
    if(deleteConfirmation) EditorialDialog(onDismissRequest={deleteConfirmation=false},title={Text("Excluir regra?")},text={Text("O histórico de intervenções permanece no dispositivo.")},confirmButton={Button(onClick={delete(original.id)}){Text("Excluir")}},dismissButton={TextButton(onClick={deleteConfirmation=false}){Text("Cancelar")}})
}

@Composable internal fun GuidedProfileEditor(original:ProfileRecord,s:ProductState,close:()->Unit,save:(ProfileRecord,Set<String>,List<RuleRecord>)->Unit,delete:(String)->Unit) {
    var draft by remember(original){mutableStateOf(original)}
    var selected by remember(original){mutableStateOf(s.rules.filter { it.profile==original.id&&original.id.isNotBlank() }.map { it.id }.toSet())}
    var remove by remember { mutableStateOf(false) }
    val rules=s.rules.filter { it.profile.isBlank()||it.profile==original.id }
    var additions by remember(original) { mutableStateOf(emptyList<RuleRecord>()) }
    var creating by remember { mutableStateOf(false) }
    if(creating) {
        val initial=remember { RuleRecord("",s.catalog.firstOrNull { it.canControl }?.id.orEmpty(),false,RuleKind.Daily.name,30,RestrictionLevel.Notice.name) }
        GuidedRuleEditor(initial,s,{creating=false},{ additions=additions+it;creating=false },{})
        return
    }
    val canActivate=additions.any { it.enabled } || rules.any { it.id in selected && it.enabled }
    val valid=draft.name.isNotBlank()&&draft.days!=0&&(!draft.scheduled||draft.startMinute!=draft.endMinute)
    EditorialDialog(onDismissRequest=close,title={Text("Perfil de utilização")},text={
        Column(Modifier.heightIn(max=510.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            EditorialField(draft.name,{draft=draft.copy(name=it.take(60))},label={Text("Nome")},placeholder={Text("Nome")},singleLine=true)
            ToggleRow("Agendamento",draft.scheduled){draft=draft.copy(scheduled=it)}
            if(draft.scheduled) { GuidedDays(draft.days){draft=draft.copy(days=it)};TimeSelector("Início",draft.startMinute){draft=draft.copy(startMinute=it)};TimeSelector("Fim",draft.endMinute){draft=draft.copy(endMinute=it)} }
            Section("Regras associadas")
            TextButton(onClick={creating=true}) { Text("Adicionar nova regra") }
            additions.forEachIndexed { index,rule ->
                TextButton(onClick={additions=additions.filterIndexed { i,_->i!=index }}) { Text((if(rule.group)rule.target else s.appName(rule.target))+" · "+ruleValue(rule)+" · Remover") }
            }
            rules.forEach { rule ->
                val target=if(rule.group)rule.target else s.appName(rule.target)
                ToggleRow(target+" · "+ruleName(rule),rule.id in selected){checked->selected=if(checked)selected+rule.id else selected-rule.id}
                Small(ruleValue(rule)+if(rule.enabled)"" else " · desativada")
            }
            if(!canActivate) InfoNote("Pendente de configuração: associe pelo menos uma regra ativa para ativar o perfil.",true)
            else ToggleRow("Ativo",draft.enabled){draft=draft.copy(enabled=it)}
            Small("Perfis simultâneos combinam suas regras. Prevalece a restrição aplicável mais forte. Regras removidas do perfil ficam desativadas para evitar bloqueios inesperados.")
            if(original.id.isNotBlank()) TextButton(onClick={remove=true}){Text("Excluir perfil",color=MaterialTheme.colorScheme.error)}
        }
    },confirmButton={Button(enabled=valid&&!s.loading,onClick={save(draft.copy(enabled=draft.enabled&&canActivate),selected,additions)}){Text("Salvar")}},dismissButton={TextButton(onClick=close){Text("Cancelar")}})
    if(remove) EditorialDialog(onDismissRequest={remove=false},title={Text("Excluir perfil?")},text={Text("As regras associadas serão preservadas e desativadas.")},confirmButton={Button(onClick={delete(original.id)}){Text("Excluir")}},dismissButton={TextButton(onClick={remove=false}){Text("Cancelar")}})
}

private fun categoryGlyph(name:String)=when(name){"Redes sociais"->Glyph.Profile;"Comunicação"->Glyph.Bell;"Entretenimento"->Glyph.Chart;"Educação"->Glyph.Target;"Produtividade"->Glyph.Rules;"Jogos"->Glyph.Grid;"Finanças"->Glyph.Lock;"Compras"->Glyph.Layers;"Ferramentas","Sistema"->Glyph.Settings;else->Glyph.Layers}

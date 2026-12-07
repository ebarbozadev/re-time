package com.ebarbozadev.retime.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class UsageAccess { Unknown, NotAuthorized, Authorized, Unsupported }

internal fun accessMessage(access: UsageAccess): String = when (access) {
    UsageAccess.Unknown -> "Não foi possível verificar a autorização."
    UsageAccess.NotAuthorized -> "Autorize o acesso ao uso nas configurações do dispositivo."
    UsageAccess.Authorized -> "Acesso autorizado. Os dados dependem dos eventos disponibilizados pelo sistema."
    UsageAccess.Unsupported -> "A integração de monitoramento desta plataforma ainda não foi implementada."
}

private val Background = Color(0xFFF8F9FA)
private val SurfaceColor = Color.White
private val PrimaryText = Color(0xFF17191C)
private val SecondaryText = Color(0xFF717780)
private val Accent = Color(0xFF3559DB)
private val DividerColor = Color(0xFFE6E8EC)
private val SmallShape = RoundedCornerShape(8.dp)

private enum class Destination(val label: String, val heading: String) {
    Home("Início", "Hoje"), Apps("Apps", "Aplicativos"), Control("Controle", "Controle"),
    Analytics("Análises", "Análises"), Settings("Ajustes", "Ajustes")
}

@Composable
fun FoundationScreen(
    access: UsageAccess,
    onOpenSettings: (() -> Unit)? = null,
    report: UsageReport? = null,
    appIcons: Map<String, ImageBitmap> = emptyMap(),
    loading: Boolean = false,
    error: String? = null,
    onRefresh: (() -> Unit)? = null
) {
    val scheme = lightColorScheme(
        primary = Accent, background = Background, surface = SurfaceColor,
        onBackground = PrimaryText, onSurface = PrimaryText, onSurfaceVariant = SecondaryText,
        outline = DividerColor
    )
    var destination by remember { mutableStateOf(Destination.Home) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    val currentReport = report.takeIf { access == UsageAccess.Authorized }
    val selectedApp = currentReport?.apps?.firstOrNull { it.id == selectedId }
    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                key(destination, selectedId) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        if (selectedApp != null) {
                            TextButton(onClick = { selectedId = null }) { Text("‹  Voltar") }
                            Heading(selectedApp.name)
                            AppIdentity(selectedApp, appIcons[selectedApp.id])
                            Metric(formatUsageDuration(selectedApp.millis), "Uso observado hoje")
                            DividerLine()
                            SectionTitle("Organização")
                            InfoRow("Categoria", "Ainda indisponível")
                            InfoRow("Classificação", "Ainda indisponível")
                            SectionTitle("Limites individuais")
                            InfoRow("Limite diário", "Não implementado")
                            InfoRow("Limite semanal", "Não implementado")
                            InfoRow("Por sessão", "Não implementado")
                            InfoRow("Aberturas diárias", "Não implementado")
                            InfoRow("Horário permitido", "Não implementado")
                            InfoRow("Nível de restrição", "Não implementado")
                            SectionTitle("Limite coletivo da categoria")
                            Supporting("Disponível quando o motor de regras for implementado.")
                        } else {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Heading(destination.heading)
                                if (onRefresh != null && destination in listOf(Destination.Home, Destination.Apps, Destination.Analytics, Destination.Settings)) {
                                    TextButton(onClick = onRefresh, enabled = !loading) { Text("Atualizar") }
                                }
                            }
                            when (destination) {
                                Destination.Home -> {
                                    currentReport?.let { Supporting(it.dateLabel.replaceFirstChar { c -> c.uppercase() }) }
                                    Metric(currentReport?.totalMillis?.let(::formatUsageDuration) ?: "—", "Uso observado de apps")
                                    Supporting("Estimativa parcial do Android · não é o tempo total de tela.")
                                    StatusSection(access, loading, error, currentReport, onOpenSettings)
                                    SectionTitle("Uso por horário")
                                    HourChart(currentReport)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MetricTile("Desbloqueios registrados", currentReport?.unlocks?.toString() ?: "—", Modifier.weight(1f))
                                        MetricTile("Notificações", "—", Modifier.weight(1f))
                                    }
                                    Supporting("Desbloqueios são eventos de ocultação da tela de bloqueio. Notificações ainda não são coletadas.")
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        SectionTitle("Apps mais usados")
                                        TextButton(onClick = { destination = Destination.Apps }) { Text("Ver todos") }
                                    }
                                    val apps = currentReport?.apps.orEmpty()
                                    if (apps.isEmpty()) Supporting("Nenhum tempo de aplicativo disponível nesta consulta.")
                                    apps.take(5).forEach { app ->
                                        AppRow(app, appIcons[app.id], onClick = { selectedId = app.id })
                                    }
                                }
                                Destination.Apps -> {
                                    OutlinedTextField(value = search, onValueChange = { search = it },
                                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                                        placeholder = { Text("Buscar aplicativo") }, shape = SmallShape)
                                    Surface(color = Accent, shape = SmallShape) {
                                        Text("Todos observados", color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), fontSize = 12.sp)
                                    }
                                    Supporting("Tempo observado hoje · somente apps presentes nos eventos. Categorias e limites ainda não disponíveis.")
                                    StatusSection(access, loading, error, currentReport, onOpenSettings)
                                    val visible = currentReport?.apps.orEmpty().filter { it.name.contains(search, true) || it.id.contains(search, true) }
                                    if (visible.isEmpty() && currentReport != null) Supporting("Nenhum aplicativo encontrado.")
                                    val max = currentReport?.apps?.maxOfOrNull { it.millis } ?: 0L
                                    visible.forEach { app ->
                                        AppRow(app, appIcons[app.id], fraction = if (max > 0) app.millis.toFloat() / max else null, onClick = { selectedId = app.id })
                                    }
                                    if (visible.isNotEmpty()) Supporting("Barras relativas ao aplicativo mais utilizado, não a limites configurados.")
                                }
                                Destination.Control -> {
                                    SectionTitle("Regras ativas")
                                    Notice("Configuração de limites em desenvolvimento", "O motor de regras e a intervenção real ainda não foram implementados. Nenhum aplicativo é bloqueado pelo Re:Time.")
                                    SectionTitle("Perfis")
                                    Supporting("Perfis de trabalho, estudo e descanso fazem parte do escopo aprovado, mas ainda não estão disponíveis.")
                                }
                                Destination.Analytics -> {
                                    Surface(color = Accent, shape = SmallShape) {
                                        Text("Hoje", color = Color.White, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), fontSize = 12.sp)
                                    }
                                    Metric(currentReport?.totalMillis?.let(::formatUsageDuration) ?: "—", "Tempo observado hoje")
                                    StatusSection(access, loading, error, currentReport, onOpenSettings)
                                    SectionTitle("Distribuição por horário")
                                    HourChart(currentReport)
                                    SectionTitle("Uso por aplicativo")
                                    val apps = currentReport?.apps.orEmpty()
                                    if (apps.isEmpty()) Supporting("Nenhuma duração observada disponível.")
                                    val max = apps.maxOfOrNull { it.millis } ?: 0L
                                    apps.take(10).forEach { app -> AppRow(app, appIcons[app.id], if (max > 0) app.millis.toFloat() / max else null) { selectedId = app.id } }
                                    Notice("Histórico e produtividade", "Comparações semanais, mensais, classificações e insights ainda não estão disponíveis. Não há histórico próprio persistido.")
                                }
                                Destination.Settings -> {
                                    SectionTitle("Permissões e integridade")
                                    Notice("Acesso ao uso", accessMessage(access))
                                    if (onOpenSettings != null) OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) { Text("Abrir ajustes de acesso ao uso") }
                                    StatusSection(access, loading, error, currentReport, null, showAuthorizedNote = false)
                                    SectionTitle("Privacidade")
                                    Supporting("A consulta usa eventos fornecidos pelo sistema. Nesta versão, o relatório permanece em memória: não há conta, transmissão nem histórico próprio persistido.")
                                    DividerLine()
                                    SectionTitle("Sobre")
                                    InfoRow("Re:Time", "V0.1 · prova de conceito")
                                    Supporting("A interface segue os tokens aprovados; fonte de sistema temporária. Android e iOS têm capacidades diferentes.")
                                }
                            }
                        }
                    }
                }
                DividerLine()
                Row(
                    Modifier.fillMaxWidth().background(SurfaceColor).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Destination.entries.forEach { item ->
                        val selected = item == destination
                        Column(
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                                .semantics { this.selected = selected }
                                .clickable(role = Role.Tab) { destination = item; selectedId = null },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            NavIcon(item, if (selected) Accent else SecondaryText)
                            Spacer(Modifier.height(4.dp))
                            Text(item.label, fontSize = 10.sp, color = if (selected) Accent else SecondaryText,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun Heading(text: String) {
    Text(text, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = PrimaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
}
@Composable private fun SectionTitle(text: String) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = PrimaryText)
}
@Composable private fun Supporting(text: String) {
    Text(text, color = SecondaryText, fontSize = 13.sp, lineHeight = 19.sp)
}
@Composable private fun DividerLine() { HorizontalDivider(color = DividerColor) }
@Composable private fun Metric(value: String, label: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = SecondaryText, fontSize = 14.sp)
        Text(value, style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold, color = PrimaryText)
    }
}
@Composable private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.border(1.dp, DividerColor, SmallShape).background(SurfaceColor, SmallShape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = SecondaryText, fontSize = 12.sp)
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = PrimaryText)
    }
}
@Composable private fun Notice(title: String, body: String) {
    Column(Modifier.fillMaxWidth().border(1.dp, DividerColor, SmallShape).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = PrimaryText)
        Supporting(body)
    }
}
@Composable private fun StatusSection(
    access: UsageAccess, loading: Boolean, error: String?, report: UsageReport?,
    onOpenSettings: (() -> Unit)?, showAuthorizedNote: Boolean = true
) {
    if (error != null) Notice("Consulta indisponível", error)
    if (access != UsageAccess.Authorized) {
        Notice("Acesso ao uso", accessMessage(access))
        if (onOpenSettings != null) Button(onClick = onOpenSettings, shape = SmallShape) { Text("Permitir acesso") }
    } else if (loading) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Supporting("Consultando eventos do Android…")
        }
    } else if (report != null && showAuthorizedNote) {
        Supporting(if (report.totalMillis == null) "Não há duração observada nesta consulta. Ausência de dados não significa zero uso." else "Dados parciais · atualizados às ${report.updatedLabel}")
    } else if (report == null && error == null && showAuthorizedNote) Supporting("Acesso autorizado; relatório indisponível.")
}
@Composable private fun HourChart(report: UsageReport?) {
    val values = report?.hourMillis.orEmpty()
    if (values.none { it != null }) {
        Notice("Sem gráfico disponível", "As barras aparecem quando houver intervalos de uso registrados.")
        return
    }
    val maximum = maxOf(3_600_000L, values.filterNotNull().maxOrNull() ?: 0L)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(112.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf("60m", "30m", "0").forEach { Text(it, color = SecondaryText, fontSize = 10.sp) }
        }
        Column(Modifier.weight(1f)) {
            Canvas(Modifier.fillMaxWidth().height(112.dp).semantics {
                contentDescription = report?.hourLabels.orEmpty().zip(values).joinToString("; ") { (h, v) ->
                    "$h: ${v?.let(::formatUsageDuration) ?: "sem duração observada"}"
                }
            }) {
                for (i in 0..4) {
                    val y = size.height * i / 4
                    drawLine(DividerColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                val step = size.width / values.size
                values.forEachIndexed { index, value ->
                    if (value != null) {
                        val barHeight = (size.height * (value.toFloat() / maximum)).coerceAtLeast(2.dp.toPx()).coerceAtMost(size.height)
                        drawRoundRect(Accent, Offset(index * step + step * .18f, size.height - barHeight),
                            Size(step * .64f, barHeight), CornerRadius(2.dp.toPx()))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                report?.hourLabels.orEmpty().filterIndexed { i, _ -> i % 4 == 0 }.forEach {
                    Text(it, color = SecondaryText, fontSize = 10.sp)
                }
            }
        }
    }
    Supporting("Sem barra = sem duração observada. Não comprova ausência de uso.")
}
@Composable private fun AppIdentity(app: ObservedApp, icon: ImageBitmap?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppIcon(app.name, icon, Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, fontWeight = FontWeight.SemiBold, color = PrimaryText)
            Supporting(app.id)
        }
    }
}
@Composable private fun AppIcon(name: String, icon: ImageBitmap?, modifier: Modifier) {
    if (icon != null) Image(icon, contentDescription = null, modifier = modifier)
    else Box(modifier.background(DividerColor, SmallShape), contentAlignment = Alignment.Center) {
        Text(name.firstOrNull()?.uppercase() ?: "?", color = SecondaryText, fontWeight = FontWeight.Bold)
    }
}
@Composable private fun AppRow(app: ObservedApp, icon: ImageBitmap?, fraction: Float? = null, onClick: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon(app.name, icon, Modifier.size(36.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(app.name, color = PrimaryText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                fraction?.let {
                    Box(Modifier.fillMaxWidth().height(5.dp).background(DividerColor, SmallShape)) {
                        Box(Modifier.fillMaxWidth(it.coerceIn(0f, 1f)).height(5.dp).background(Accent, SmallShape))
                    }
                }
            }
            Text(formatUsageDuration(app.millis), fontSize = 13.sp, color = PrimaryText)
            Text("›", fontSize = 20.sp, color = SecondaryText)
        }
        DividerLine()
    }
}
@Composable private fun InfoRow(label: String, value: String) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp, color = PrimaryText)
            Text(value, fontSize = 12.sp, color = SecondaryText)
        }
        DividerLine()
    }
}
@Composable private fun NavIcon(item: Destination, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, p(x1,y1), p(x2,y2), strokeWidth = 1.7f*u)
        when (item) {
            Destination.Home -> {
                val path = Path().apply { moveTo(3*u,11*u); lineTo(12*u,3*u); lineTo(21*u,11*u); lineTo(21*u,21*u); lineTo(15*u,21*u); lineTo(15*u,14*u); lineTo(9*u,14*u); lineTo(9*u,21*u); lineTo(3*u,21*u); close() }
                drawPath(path, color, style = Stroke(1.7f*u))
            }
            Destination.Apps -> for (x in listOf(4f, 14f)) for (y in listOf(4f,14f)) {
                drawRoundRect(color, p(x,y), Size(6*u,6*u), CornerRadius(1.4f*u), style = Stroke(1.7f*u))
            }
            Destination.Control -> {
                val path = Path().apply { moveTo(12*u,3*u); lineTo(20*u,6*u); lineTo(20*u,12*u); quadraticBezierTo(20*u,18*u,12*u,22*u); quadraticBezierTo(4*u,18*u,4*u,12*u); lineTo(4*u,6*u); close() }
                drawPath(path, color, style = Stroke(1.7f*u))
            }
            Destination.Analytics -> { line(5f,20f,5f,13f); line(12f,20f,12f,8f); line(19f,20f,19f,3f) }
            Destination.Settings -> {
                drawCircle(color, 8*u, p(12f,12f), style = Stroke(1.7f*u))
                drawCircle(color, 3*u, p(12f,12f), style = Stroke(1.7f*u))
                line(12f,1f,12f,4f); line(12f,20f,12f,23f); line(1f,12f,4f,12f); line(20f,12f,23f,12f)
            }
        }
    }
}

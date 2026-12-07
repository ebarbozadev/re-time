package com.ebarbozadev.retime.shared

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class UsageAccess { Unknown, NotAuthorized, Authorized, Unsupported }

internal fun accessMessage(access: UsageAccess): String = when (access) {
    UsageAccess.Unknown -> "Não foi possível verificar a autorização."
    UsageAccess.NotAuthorized -> "Autorize o acesso ao uso nas configurações do dispositivo."
    UsageAccess.Authorized -> "Acesso autorizado. A coleta de estatísticas ainda não foi implementada."
    UsageAccess.Unsupported -> "A integração de monitoramento desta plataforma ainda não foi implementada."
}

private val Background = Color(0xFFF8F9FA)
private val SurfaceColor = Color.White
private val PrimaryText = Color(0xFF17191C)
private val SecondaryText = Color(0xFF717780)
private val Accent = Color(0xFF3559DB)
private val DividerColor = Color(0xFFE6E8EC)

@Composable
fun FoundationScreen(access: UsageAccess, onOpenSettings: (() -> Unit)? = null) {
    val scheme = lightColorScheme(
        primary = Accent, background = Background, surface = SurfaceColor,
        onBackground = PrimaryText, onSurface = PrimaryText
    )
    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Re:Time", style = MaterialTheme.typography.headlineLarge, color = PrimaryText)
                Text("Fundação · V0.1", color = SecondaryText, fontSize = 14.sp)
                HorizontalDivider(color = DividerColor)
                Text("Tempo de utilização", color = SecondaryText)
                Text("—", style = MaterialTheme.typography.displayMedium, color = PrimaryText)
                Text(accessMessage(access), color = SecondaryText)
                if (onOpenSettings != null && access != UsageAccess.Authorized) {
                    Button(onClick = onOpenSettings) { Text("Configurar acesso ao uso") }
                }
                HorizontalDivider(color = DividerColor)
                Text("Monitoramento ainda não disponível nesta versão.", color = SecondaryText)
            }
        }
    }
}

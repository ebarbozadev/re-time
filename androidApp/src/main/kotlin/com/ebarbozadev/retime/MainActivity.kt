package com.ebarbozadev.retime

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.content.res.Configuration
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import com.ebarbozadev.retime.shared.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val state=mutableStateOf(ProductState())
    private val icons=mutableStateOf<Map<String,ImageBitmap>>(emptyMap())
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val pendingPreferences = mutableStateOf<List<(ProductState) -> ProductState>>(emptyList())
    private val mutex=Mutex()

    private fun preference(key: String, value: String, apply: (ProductState) -> ProductState) {
        updatePreference(apply) { repo.dao.putMeta(MetaRecord(key,value)) }
    }

    private fun updatePreference(apply: (ProductState)->ProductState, write: suspend ()->Unit) {
        pendingPreferences.value += apply
        scope.launch {
            mutex.withLock {
                try {
                    write()
                    state.value = apply(state.value)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    state.value = state.value.copy(error = "Não foi possível salvar a preferência. Tente novamente.")
                } finally {
                    pendingPreferences.value = pendingPreferences.value.filterNot { it === apply }
                }
            }
        }
    }
    private var foregroundRefresh: Job? = null
    private lateinit var repo: ProductRepository
    private var pendingPassword: CharArray? = null
    private val csvDocument=registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri!=null) mutate {
            withContext(Dispatchers.IO) {
                contentResolver.openOutputStream(uri)?.use { out -> BackupFiles.writeCsv(repo.dao,out) }
                    ?: error("Não foi possível abrir o destino.")
            }
        }
    }
    private val backupDocument=registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val password=takePassword()
        if (uri!=null && password!=null) mutate(showProgress=true) {
            try { withContext(Dispatchers.IO) {
                contentResolver.openOutputStream(uri)?.use { BackupFiles.writeConfig(repo.dao,password,it) }
                    ?: error("Não foi possível abrir o destino.")
            } } finally { password.fill('\u0000') }
        } else password?.fill('\u0000')
    }
    private val restoreDocument=registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val password=takePassword()
        if (uri!=null && password!=null) mutate(showProgress=true) {
            try { withContext(Dispatchers.IO) {
                contentResolver.openInputStream(uri)?.use { BackupFiles.restoreConfig(repo.dao,password,it) }
                    ?: error("Não foi possível abrir o arquivo.")
            } } finally { password.fill('\u0000') }
        } else password?.fill('\u0000')
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repo=ProductRepository(applicationContext)
        setContent {
            val screen = pendingPreferences.value.fold(state.value) { current, apply -> apply(current) }
            val theme=screen.theme
            val systemDark=(resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES
            val light=theme=="Light" || (theme=="System" && !systemDark)
            SideEffect {
                WindowCompat.getInsetsController(window,window.decorView).apply {
                    isAppearanceLightStatusBars=light
                    isAppearanceLightNavigationBars=light
                }
            }
            ReTimeScreen(screen,icons.value,androidx.compose.runtime.remember { actions() })
        }
    }
    override fun onResume() {
        super.onResume()
        refresh()
        foregroundRefresh?.cancel()
        foregroundRefresh=scope.launch {
            while(isActive) {
                delay(90_000)
                if(!state.value.loading && DeviceCapabilities.access(applicationContext)==UsageAccess.Authorized) mutate(importUsage=true,showProgress=false) {}
            }
        }
    }
    override fun onPause() {
        foregroundRefresh?.cancel(); foregroundRefresh=null
        super.onPause()
    }
    override fun onDestroy() {
        pendingPassword?.fill('\u0000'); pendingPassword=null
        scope.cancel()
        super.onDestroy()
    }

    private fun takePassword(): CharArray? = pendingPassword.also { pendingPassword=null }
    private fun launchSettings(action: String) {
        runCatching { startActivity(Intent(action)) }.onFailure { state.value=state.value.copy(error="Não foi possível abrir os ajustes do sistema.") }
    }
    private fun refresh() = mutate(importUsage=true) {}
    private fun mutate(importUsage: Boolean=false, showProgress: Boolean=importUsage, action: suspend () -> Unit) {
        scope.launch {
            mutex.withLock {
                state.value=state.value.copy(loading=showProgress,error=null)
                try {
                    action()
                    val (value,appIcons)=repo.load(importUsage)
                    icons.value=appIcons
                    state.value=value
                    MonitoringSchedule.sync(applicationContext,value.backgroundMonitoring && value.access==UsageAccess.Authorized)
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { state.value=state.value.copy(loading=false,error="Não foi possível concluir a operação. Confira os dados e tente novamente.") }
            }
        }
    }
    private fun id(value: String) = value.ifBlank { UUID.randomUUID().toString() }
    private fun actions() = ProductActions(
        refresh=::refresh,
        usageSettings={ launchSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
        notificationSettings={ launchSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
        accessibilitySettings={ launchSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
        setInterventionConsent={ consent -> mutate { repo.dao.putMeta(MetaRecord("interventionConsent",consent.toString())) } },
        setBackgroundMonitoring={ enabled -> mutate { repo.dao.putMeta(MetaRecord("backgroundMonitoring",enabled.toString())) } },
        setDashboardSection={ section, visible -> updatePreference({ current ->
            current.copy(hiddenDashboardSections=if(visible) current.hiddenDashboardSections-section else current.hiddenDashboardSections+section)
        }) {
            require(section in dashboardSections)
            val hidden=repo.dao.meta("hiddenDashboardSections").orEmpty().split("|").filter { it in dashboardSections }.toMutableSet()
            if(visible) hidden.remove(section) else hidden.add(section)
            repo.dao.putMeta(MetaRecord("hiddenDashboardSections",hidden.sorted().joinToString("|")))
        } },
        saveApp={ row -> updatePreference({ current -> current.copy(settings=current.settings.filterNot { it.appId==row.appId }+row) }) {
            val configs=repo.dao.settings()
            val categories=taxonomyRegistry(repo.dao.meta("taxonomy.categories"),defaultCategories,configs.map { it.category }+repo.dao.rules().filter { it.group }.map { it.target }+repo.dao.goals().map { it.category })
            val classes=taxonomyRegistry(repo.dao.meta("taxonomy.classifications"),defaultClassifications,configs.map { it.classification })
            require(row.category.isBlank() || row.category in categories)
            require(row.classification.isBlank() || row.classification in classes)
            repo.dao.saveSettings(row.copy(category=row.category.trim().take(60),classification=row.classification.trim().take(60)))
        } },
        saveRule={ rule -> mutate {
            require(BackupFiles.validRule(rule))
            require(rule.group || DeviceCapabilities.catalog(applicationContext).any { it.id==rule.target && it.canControl })
            if (rule.id.isNotBlank()) repo.dao.deleteRuleExtensions(rule.id)
            repo.dao.saveRule(rule.copy(id=id(rule.id)))
        } },
        deleteRule={ value -> mutate { repo.dao.removeRule(value) } },
        saveProfile={ row -> mutate {
            require(row.name.isNotBlank() && row.name.length<=60 && row.days in 1..127)
            require(!row.scheduled || (row.startMinute in 0..1439 && row.endMinute in 0..1439 && row.startMinute!=row.endMinute))
            repo.dao.saveProfile(row.copy(id=id(row.id),name=row.name.trim(),enabled=row.enabled && repo.dao.rules().any { it.profile==row.id && it.enabled }))
        } },
        deleteProfile={ value -> mutate { repo.dao.removeProfileSafely(value) } },
        saveGoal={ row -> mutate {
            require(row.name.isNotBlank() && row.name.length<=60 && row.targetMinutes in 1..1440)
            repo.dao.saveGoal(row.copy(id=id(row.id),name=row.name.trim()))
        } },
        deleteGoal={ value -> mutate { repo.dao.deleteGoal(value) } },
        extend={ ruleId,appId -> mutate {
            val (fresh,_)=repo.load(true)
            val rule=fresh.rules.firstOrNull { it.id==ruleId } ?: error("Regra inexistente")
            require(rule.level==RestrictionLevel.Flexible.name && rule.enabled && rule.kind!=RuleKind.Pause.name)
            val input=fresh.currentRuleInput(appId)
            require(evaluateRules(listOf(rule.spec()),input).hits.any { it.id==ruleId && it.kind==DecisionKind.Restricted })
            val prior=fresh.extensions.filter { it.ruleId==ruleId && it.appId==appId && it.grantedAt>=fresh.currentDayStart }
            require(prior.size<rule.maxExtensions && prior.none { it.expiresAt>fresh.now })
            val last=prior.maxOfOrNull { it.grantedAt }
            require(last==null || fresh.now-last>=rule.extensionIntervalMinutes*60_000L)
            repo.dao.insertExtension(ExtensionRecord(id(""),ruleId,appId,fresh.now,fresh.now+rule.extensionMinutes*60_000L))
        } },
        reclassify={ slice,label -> mutate { repo.dao.reclassify(slice.dayKey,slice.appId,slice.start,slice.end,label.trim().take(60)) } },
        clearHistory={ mutate { repo.dao.removeHistory(System.currentTimeMillis()) } },
        setTheme={ value -> if (value in listOf("System","Light","Dark")) preference("theme", value) { it.copy(theme=value) } },
        exportCsv={ runCatching { csvDocument.launch("retime-observacoes.csv") } },
        exportSettings={ password -> beginDocument(password,true) },
        importSettings={ password -> beginDocument(password,false) },
        setOnboardingStep={ step ->
            if (step in 0..9) {
                preference("onboarding.step", step.toString()) { it.copy(onboardingStep=step) }
                if (step==4 && state.value.access==UsageAccess.Authorized) refresh()
            }
        },
        setOnboardingObjective={ objective -> preference("onboarding.objective",objective.take(60)) { it.copy(onboardingObjective=objective.take(60)) } },
        applyOrganizationSuggestions={ mutate {
            val existing=repo.dao.settings().associateBy { it.appId }
            val categories=taxonomyRegistry(repo.dao.meta("taxonomy.categories"),defaultCategories,existing.values.map { it.category })
            val classifications=taxonomyRegistry(repo.dao.meta("taxonomy.classifications"),defaultClassifications,existing.values.map { it.classification })
            val activeCategories=repo.dao.rules().filter { it.group && it.enabled }.map { it.target }.toSet()
            DeviceCapabilities.catalog(applicationContext).filterNot { it.system }.forEach { app ->
                val suggestion=suggestOrganization(app.id) ?: return@forEach
                val current=existing[app.id] ?: AppSettingsRecord(app.id)
                val category=categories.firstOrNull { it.equals(suggestion.category,true) }.orEmpty()
                val classification=classifications.firstOrNull { it.equals(suggestion.classification,true) }.orEmpty()
                if(current.category.isBlank() && category.isNotBlank() && category !in activeCategories) repo.dao.saveSettings(current.copy(category=category,classification=current.classification.ifBlank { classification }))
            }
        } },
        changeTaxonomy={ change -> mutate { repo.dao.updateTaxonomy(change) } },
        saveRules={ rows -> mutate {
            require(rows.isNotEmpty() && rows.size<=200 && rows.all { BackupFiles.validRule(it) })
            val catalog=DeviceCapabilities.catalog(applicationContext)
            val configs=repo.dao.settings()
            val categories=taxonomyRegistry(repo.dao.meta("taxonomy.categories"),defaultCategories,configs.map { it.category }+repo.dao.rules().filter { it.group }.map { it.target }+repo.dao.goals().map { it.category })
            val profiles=repo.dao.profiles().map { it.id }.toSet()
            require(rows.all { rule -> (rule.profile.isBlank()||rule.profile in profiles) && (if(rule.group) rule.target in categories else catalog.any { it.id==rule.target && it.canControl }) })
            require(rows.map { it.target to it.group }.distinct().size==rows.size)
            repo.dao.saveRuleBatch(rows.map { it.copy(id=id(it.id)) })
        } },
        saveProfileRules={ row,selected,newRules -> mutate {
            require(row.name.isNotBlank() && row.name.length<=60 && row.days in 1..127)
            require(!row.scheduled || (row.startMinute in 0..1439 && row.endMinute in 0..1439 && row.startMinute!=row.endMinute))
            val profile=row.copy(id=id(row.id),name=row.name.trim())
            require(newRules.all { BackupFiles.validRule(it) && if(it.group) it.target in state.value.categories else state.value.catalog.any { app -> app.id==it.target && app.canControl } })
            val additions=newRules.map { it.copy(id=id(""),profile=profile.id) }
            repo.dao.saveProfileWithRules(profile,selected,additions)
        } }
    )

    private fun beginDocument(password: String, export: Boolean) {
        if (password.length !in 12..256) return
        pendingPassword?.fill('\u0000'); pendingPassword=password.toCharArray()
        runCatching {
            if(export) backupDocument.launch("retime-config.rtb") else restoreDocument.launch(arrayOf("application/octet-stream","*/*"))
        }.onFailure {
            takePassword()?.fill('\u0000')
            state.value=state.value.copy(error="Não foi possível abrir o seletor de arquivos.")
        }
    }
}

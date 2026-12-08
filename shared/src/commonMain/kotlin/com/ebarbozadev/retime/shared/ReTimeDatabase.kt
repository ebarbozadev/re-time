package com.ebarbozadev.retime.shared

import androidx.room.*
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

@Entity(tableName = "days", indices = [Index("dayStart")])
data class DayRecord(
    @PrimaryKey val key: String, val date: String, val zone: String, val label: String,
    val dayStart: Long, val dayEnd: Long, val from: Long, val until: Long,
    val observedMillis: Long?, val unlocks: Int?, val hourLabels: String, val hourValues: String
)
@Entity(tableName = "app_days", primaryKeys = ["dayKey","appId"], indices = [Index("appId")])
data class AppDayRecord(val dayKey: String, val appId: String, val name: String, val millis: Long, val openings: Int?)
@Entity(tableName = "sessions", primaryKeys = ["dayKey","appId","start","end"], indices = [Index("appId"), Index("start")])
data class SessionRecord(val dayKey: String, val appId: String, val start: Long, val end: Long, val classification: String)
@Entity(tableName = "app_settings")
data class AppSettingsRecord(
    @PrimaryKey val appId: String, val category: String = "", val classification: String = "",
    val excludeMonitoring: Boolean = false, val excludeControl: Boolean = false, val excludeProductivity: Boolean = false
)
@Entity(tableName = "rules")
data class RuleRecord(
    @PrimaryKey val id: String, val target: String, val group: Boolean, val kind: String,
    val amount: Long, val level: String, val days: Int = 127, val startMinute: Int = 0,
    val endMinute: Int = 0, val enabled: Boolean = true, val profile: String = "",
    val extensionMinutes: Int = 5, val maxExtensions: Int = 2, val extensionIntervalMinutes: Int = 30
) {
    fun spec() = RuleSpec(id,target,group,RuleKind.valueOf(kind),amount,RestrictionLevel.valueOf(level),days,startMinute,endMinute,enabled,profile)
}
@Entity(tableName = "profiles")
data class ProfileRecord(
    @PrimaryKey val id: String, val name: String, val enabled: Boolean = false,
    val scheduled: Boolean = false, val days: Int = 127, val startMinute: Int = 480, val endMinute: Int = 1080
)
@Entity(tableName = "goals")
data class GoalRecord(@PrimaryKey val id: String, val name: String, val targetMinutes: Int, val category: String = "", val minimum: Boolean = false)
@Entity(tableName = "notifications", indices = [Index("at"), Index("appId")])
data class NotificationRecord(@PrimaryKey val id: String, val appId: String, val at: Long)
@Entity(tableName = "extensions", indices = [Index("ruleId"), Index("grantedAt")])
data class ExtensionRecord(@PrimaryKey val id: String, val ruleId: String, val appId: String, val grantedAt: Long, val expiresAt: Long)
@Entity(tableName = "interventions", indices = [Index("at")])
data class InterventionRecord(@PrimaryKey val id: String, val appId: String, val at: Long, val outcome: String, val ruleIds: String)
@Entity(tableName = "meta")
data class MetaRecord(@PrimaryKey val key: String, val value: String)

@Dao
abstract class ReTimeDao {
    @Query("SELECT * FROM days ORDER BY dayStart DESC LIMIT :limit") abstract suspend fun days(limit: Int = 90): List<DayRecord>
    @Query("SELECT * FROM days WHERE `key` = :key") abstract suspend fun day(key: String): DayRecord?
    @Query("SELECT * FROM app_days WHERE dayKey IN (:keys)") abstract suspend fun appDays(keys: List<String>): List<AppDayRecord>
    @Query("SELECT * FROM sessions WHERE dayKey IN (:keys) ORDER BY start DESC") abstract suspend fun sessions(keys: List<String>): List<SessionRecord>
    @Query("SELECT * FROM app_settings") abstract suspend fun settings(): List<AppSettingsRecord>
    @Query("SELECT * FROM rules") abstract suspend fun rules(): List<RuleRecord>
    @Query("SELECT * FROM profiles") abstract suspend fun profiles(): List<ProfileRecord>
    @Query("SELECT * FROM goals") abstract suspend fun goals(): List<GoalRecord>
    @Query("SELECT * FROM notifications WHERE at >= :start ORDER BY at DESC") abstract suspend fun notifications(start: Long): List<NotificationRecord>
    @Query("SELECT * FROM extensions WHERE grantedAt >= :start ORDER BY grantedAt DESC") abstract suspend fun extensions(start: Long): List<ExtensionRecord>
    @Query("SELECT * FROM interventions ORDER BY at DESC LIMIT 50") abstract suspend fun interventions(): List<InterventionRecord>
    @Query("SELECT `key` FROM meta WHERE `key` LIKE 'timeline.v2:%'") abstract suspend fun timelineV2Keys(): List<String>
    @Query("DELETE FROM meta WHERE `key` LIKE 'timeline.v2:%'") abstract suspend fun clearTimelineVersionKeys()
    @Query("SELECT value FROM meta WHERE `key` = :key") abstract suspend fun meta(key: String): String?
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun saveDay(row: DayRecord)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun saveAppDays(rows: List<AppDayRecord>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun saveSessions(rows: List<SessionRecord>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun saveSettings(row: AppSettingsRecord)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun saveRule(row: RuleRecord)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun saveProfile(row: ProfileRecord)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun saveGoal(row: GoalRecord)
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun insertNotification(row: NotificationRecord)
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun insertExtension(row: ExtensionRecord)
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun insertIntervention(row: InterventionRecord)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun putMeta(row: MetaRecord)
    @Query("DELETE FROM app_days WHERE dayKey = :key") abstract suspend fun deleteAppDays(key: String)
    @Query("DELETE FROM sessions WHERE dayKey = :key") abstract suspend fun deleteSessions(key: String)
    @Query("UPDATE sessions SET classification = :classification WHERE dayKey = :day AND appId = :app AND start = :start AND end = :end")
    abstract suspend fun reclassify(day: String, app: String, start: Long, end: Long, classification: String)
    @Query("DELETE FROM rules WHERE id = :id") abstract suspend fun deleteRule(id: String)
    @Query("DELETE FROM extensions WHERE ruleId = :id") abstract suspend fun deleteRuleExtensions(id: String)
    @Query("DELETE FROM profiles WHERE id = :id") abstract suspend fun deleteProfile(id: String)
    @Query("DELETE FROM goals WHERE id = :id") abstract suspend fun deleteGoal(id: String)
    @Query("DELETE FROM days") abstract suspend fun clearDays()
    @Query("DELETE FROM app_days") abstract suspend fun clearAppDays()
    @Query("DELETE FROM sessions") abstract suspend fun clearSessions()
    @Query("DELETE FROM notifications") abstract suspend fun clearNotifications()
    @Query("DELETE FROM extensions") abstract suspend fun clearExtensions()
    @Query("DELETE FROM interventions") abstract suspend fun clearInterventions()
    @Query("DELETE FROM app_settings") abstract suspend fun clearAppSettings()
    @Query("DELETE FROM rules") abstract suspend fun clearRules()
    @Query("DELETE FROM profiles") abstract suspend fun clearProfiles()
    @Query("DELETE FROM goals") abstract suspend fun clearGoals()

    /** Replace a snapshot, never sum imports. Completed archived dates are not reimported. */
    @Transaction
    open suspend fun replaceSnapshot(day: DayRecord, apps: List<AppDayRecord>, slices: List<SessionRecord>) {
        val cutoff = meta("deleteBefore")?.toLongOrNull() ?: Long.MIN_VALUE
        if (day.from < cutoff || day.until <= cutoff || (day.observedMillis == null && day.unlocks == null)) return
        val previous = this.day(day.key)
        if (previous != null && (previous.until >= previous.dayEnd || previous.until >= day.until)) return
        // Preserve manual session labels when the same slice survives a refresh.
        val labels = if (previous == null) emptyMap() else sessions(listOf(day.key)).associateBy { Triple(it.appId,it.start,it.end) }
        deleteAppDays(day.key)
        deleteSessions(day.key)
        saveDay(day)
        putMeta(MetaRecord("timeline.v2:"+day.key,"true"))
        if (apps.isNotEmpty()) saveAppDays(apps)
        if (slices.isNotEmpty()) saveSessions(slices.map { slice ->
            labels[Triple(slice.appId,slice.start,slice.end)]?.let { slice.copy(classification=it.classification) } ?: slice
        })
    }

    @Transaction
    open suspend fun recordNotification(row: NotificationRecord) {
        if (row.at < (meta("deleteBefore")?.toLongOrNull() ?: Long.MIN_VALUE)) return
        if (settings().any { it.appId == row.appId && it.excludeMonitoring }) return
        insertNotification(row)
    }

    @Transaction
    open suspend fun recordIntervention(row: InterventionRecord) {
        if (row.at < (meta("deleteBefore")?.toLongOrNull() ?: Long.MIN_VALUE)) return
        insertIntervention(row)
    }

    @Transaction
    open suspend fun removeHistory(cutoff: Long) {
        putMeta(MetaRecord("deleteBefore", maxOf(cutoff,meta("deleteBefore")?.toLongOrNull() ?: 0L).toString()))
        clearDays(); clearAppDays(); clearSessions(); clearNotifications(); clearExtensions(); clearInterventions(); clearTimelineVersionKeys()
    }
    @Transaction
    open suspend fun removeRule(id: String) { deleteRuleExtensions(id); deleteRule(id) }

    @Transaction
    open suspend fun saveRuleBatch(rows:List<RuleRecord>) {
        rows.forEach { row -> deleteRuleExtensions(row.id);saveRule(row) }
    }

    @Transaction
    open suspend fun saveProfileWithRules(profile:ProfileRecord,existing:Set<String>,additions:List<RuleRecord>) {
        additions.forEach { saveRule(it) }
        val selected=existing+additions.map { it.id }
        val all=rules()
        require(selected.all { id -> all.any { it.id==id && (it.profile.isBlank()||it.profile==profile.id) } })
        saveProfile(profile.copy(enabled=profile.enabled && all.any { it.id in selected && it.enabled }))
        all.filter { it.profile==profile.id && it.id !in selected }.forEach { saveRule(it.copy(profile="",enabled=false));deleteRuleExtensions(it.id) }
        all.filter { it.id in selected && it.profile!=profile.id }.forEach { saveRule(it.copy(profile=profile.id));deleteRuleExtensions(it.id) }
    }

    @Transaction
    open suspend fun removeProfileSafely(id:String) {
        rules().filter { it.profile==id }.forEach { saveRule(it.copy(profile="",enabled=false));deleteRuleExtensions(it.id) }
        deleteProfile(id)
    }

    @Transaction
    open suspend fun updateTaxonomy(change:TaxonomyChange) {
        val configs=settings()
        val allRules=rules()
        val allGoals=goals()
        val category=change.kind==TaxonomyKind.Category
        val key=if(category) "taxonomy.categories" else "taxonomy.classifications"
        val existing=if(category) configs.map { it.category }+allRules.filter { it.group }.map { it.target }+allGoals.map { it.category } else configs.map { it.classification }
        val current=taxonomyRegistry(meta(key),if(category) defaultCategories else defaultClassifications,existing)
        val updated=taxonomyResult(current,change) ?: error("Nome inválido ou já existente")
        val changesMembership=change.operation in listOf(TaxonomyOperation.Rename,TaxonomyOperation.Merge,TaxonomyOperation.Delete)
        if(changesMembership) {
            val target=if(change.operation==TaxonomyOperation.Delete) "" else if(change.operation==TaxonomyOperation.Merge)
                current.first { it.equals(taxonomyName(change.target),true) && it!=change.source } else taxonomyName(change.target)
            if(category && change.operation==TaxonomyOperation.Delete)
                require(allRules.none { it.group && taxonomyName(it.target).equals(change.source,true) } && allGoals.none { taxonomyName(it.category).equals(change.source,true) })
            configs.filter { taxonomyName(if(category) it.category else it.classification).equals(change.source,true) }.forEach {
                saveSettings(if(category) it.copy(category=target) else it.copy(classification=target))
            }
            if(category && change.operation!=TaxonomyOperation.Delete) {
                val merge=change.operation==TaxonomyOperation.Merge
                allRules.filter { it.group && (taxonomyName(it.target).equals(change.source,true) || merge && taxonomyName(it.target).equals(target,true)) }.forEach {
                    saveRule(it.copy(target=target,enabled=it.enabled && !merge));deleteRuleExtensions(it.id)
                }
                allGoals.filter { taxonomyName(it.category).equals(change.source,true) }.forEach { saveGoal(it.copy(category=target)) }
            }
        }
        putMeta(MetaRecord(key,updated.joinToString("\n")))
    }

    @Transaction
    open suspend fun replaceConfiguration(settings: List<AppSettingsRecord>, rules: List<RuleRecord>, profiles: List<ProfileRecord>, goals: List<GoalRecord>) {
        clearExtensions(); clearRules(); clearProfiles(); clearGoals(); clearAppSettings()
        settings.forEach { saveSettings(it) }
        // Restored rules/profiles require explicit reactivation on this device.
        rules.forEach { saveRule(it.copy(enabled=false)) }
        profiles.forEach { saveProfile(it.copy(enabled=false)) }
        goals.forEach { saveGoal(it) }
    }
}

@Database(entities=[DayRecord::class,AppDayRecord::class,SessionRecord::class,AppSettingsRecord::class,RuleRecord::class,ProfileRecord::class,GoalRecord::class,NotificationRecord::class,ExtensionRecord::class,InterventionRecord::class,MetaRecord::class],version=1,exportSchema=true)
@ConstructedBy(ReTimeDatabaseConstructor::class)
abstract class ReTimeDatabase : RoomDatabase() { abstract fun dao(): ReTimeDao }
@Suppress("KotlinNoActualForExpect")
expect object ReTimeDatabaseConstructor : RoomDatabaseConstructor<ReTimeDatabase> {
    override fun initialize(): ReTimeDatabase
}
fun buildLocalDatabase(builder: RoomDatabase.Builder<ReTimeDatabase>): ReTimeDatabase =
    builder.setDriver(BundledSQLiteDriver()).build()

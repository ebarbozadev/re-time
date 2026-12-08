package com.ebarbozadev.retime

import com.ebarbozadev.retime.shared.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal fun csvCell(value: String): String {
    val firstNonWhitespace = value.firstOrNull { !it.isWhitespace() }
    val needsPrefix = firstNonWhitespace in listOf('=', '+', '-', '@') ||
        value.firstOrNull() in listOf('\t', '\r', '\n')
    val safe = if (needsPrefix) "'" + value else value
    return "\"" + safe.replace("\"", "\"\"") + "\""
}

/** Device-local, user-selected documents. No account, cloud upload or usage data in the encrypted settings backup. */
internal object BackupFiles {
    private val magic="RTB1".toByteArray(Charsets.US_ASCII)
    private const val MAX_BYTES=4*1024*1024

    fun validRule(r: RuleRecord): Boolean {
        val kind=runCatching { RuleKind.valueOf(r.kind) }.getOrNull() ?: return false
        if(runCatching { RestrictionLevel.valueOf(r.level) }.isFailure) return false
        if(r.target.isBlank() || r.target.length>250 || r.days !in 1..127 || r.id.length>80 || r.profile.length>80) return false
        if(r.extensionMinutes !in 1..60 || r.maxExtensions !in 0..10 || r.extensionIntervalMinutes !in 0..1440) return false
        return when(kind) {
            RuleKind.ForbiddenHours,RuleKind.AllowedHours -> r.startMinute in 0..1439 && r.endMinute in 0..1439 && r.startMinute!=r.endMinute
            RuleKind.Always -> true
            RuleKind.Pause -> r.amount in 1..60 && !r.group
            RuleKind.Openings -> r.amount in 1..10000
            RuleKind.Weekly -> r.amount in 1..10080
            else -> r.amount in 1..1440
        }
    }
    private fun key(password: CharArray,salt: ByteArray): SecretKeySpec {
        val spec=PBEKeySpec(password,salt,310_000,256)
        return try {
            val bytes=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            try { SecretKeySpec(bytes,"AES") } finally { bytes.fill(0) }
        } finally { spec.clearPassword() }
    }
    private fun cipher(mode: Int,password: CharArray,salt: ByteArray,iv: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode,key(password,salt),GCMParameterSpec(128,iv)); updateAAD(magic) }

    suspend fun writeConfig(dao: ReTimeDao,password: CharArray,out: OutputStream) {
        require(password.size in 12..256)
        val root=JSONObject().put("version",1)
        root.put("apps",JSONArray(dao.settings().map { JSONObject().put("id",it.appId).put("category",it.category).put("classification",it.classification)
            .put("monitor",it.excludeMonitoring).put("control",it.excludeControl).put("productivity",it.excludeProductivity) }))
        root.put("rules",JSONArray(dao.rules().map { JSONObject().put("id",it.id).put("target",it.target).put("group",it.group).put("kind",it.kind)
            .put("amount",it.amount).put("level",it.level).put("days",it.days).put("start",it.startMinute).put("end",it.endMinute)
            .put("profile",it.profile).put("extra",it.extensionMinutes).put("max",it.maxExtensions).put("interval",it.extensionIntervalMinutes) }))
        root.put("profiles",JSONArray(dao.profiles().map { JSONObject().put("id",it.id).put("name",it.name).put("scheduled",it.scheduled)
            .put("days",it.days).put("start",it.startMinute).put("end",it.endMinute) }))
        root.put("goals",JSONArray(dao.goals().map { JSONObject().put("id",it.id).put("name",it.name).put("minutes",it.targetMinutes)
            .put("category",it.category).put("minimum",it.minimum) }))
        val bytes=root.toString().toByteArray(Charsets.UTF_8)
        try {
            require(bytes.size<MAX_BYTES-64)
            val random=SecureRandom()
            val salt=ByteArray(16).also { random.nextBytes(it) }
            val iv=ByteArray(12).also { random.nextBytes(it) }
            out.write(magic); out.write(salt); out.write(iv)
            out.write(cipher(Cipher.ENCRYPT_MODE,password,salt,iv).doFinal(bytes)); out.flush()
        } finally { bytes.fill(0) }
    }
    suspend fun restoreConfig(dao: ReTimeDao,password: CharArray,input: InputStream) {
        require(password.size in 12..256)
        val out=java.io.ByteArrayOutputStream()
        val chunk=ByteArray(8192)
        while(true) {
            val n=input.read(chunk); if(n<0) break
            require(out.size()+n<=MAX_BYTES); out.write(chunk,0,n)
        }
        val bytes=out.toByteArray()
        require(bytes.size>=48 && bytes.copyOfRange(0,4).contentEquals(magic))
        val clear=cipher(Cipher.DECRYPT_MODE,password,bytes.copyOfRange(4,20),bytes.copyOfRange(20,32)).doFinal(bytes,32,bytes.size-32)
        try {
            val root=JSONObject(clear.toString(Charsets.UTF_8))
            require(root.getInt("version")==1)
            fun list(key: String): List<JSONObject> {
                val array=root.getJSONArray(key); require(array.length()<=5000)
                return List(array.length()) { array.getJSONObject(it) }
            }
            val settings=list("apps").map { AppSettingsRecord(it.getString("id"),it.getString("category"),it.getString("classification"),it.getBoolean("monitor"),it.getBoolean("control"),it.getBoolean("productivity")) }
            require(settings.all { it.appId.length in 1..250 && it.category.length<=60 && it.classification.length<=60 })
            val rules=list("rules").map { RuleRecord(it.getString("id"),it.getString("target"),it.getBoolean("group"),it.getString("kind"),it.getLong("amount"),it.getString("level"),
                it.getInt("days"),it.getInt("start"),it.getInt("end"),false,it.getString("profile"),it.getInt("extra"),it.getInt("max"),it.getInt("interval")) }
            require(rules.all { it.id.isNotBlank() && validRule(it) })
            val profiles=list("profiles").map { ProfileRecord(it.getString("id"),it.getString("name"),false,it.getBoolean("scheduled"),it.getInt("days"),it.getInt("start"),it.getInt("end")) }
            require(profiles.all { it.id.length in 1..80 && it.name.length in 1..60 && it.days in 1..127 && it.startMinute in 0..1439 && it.endMinute in 0..1439 && (!it.scheduled || it.startMinute!=it.endMinute) })
            val goals=list("goals").map { GoalRecord(it.getString("id"),it.getString("name"),it.getInt("minutes"),it.getString("category"),it.getBoolean("minimum")) }
            require(goals.all { it.id.length in 1..80 && it.name.length in 1..60 && it.targetMinutes in 1..1440 && it.category.length<=60 })
            require(settings.distinctBy { it.appId }.size==settings.size && rules.distinctBy { it.id }.size==rules.size && profiles.distinctBy { it.id }.size==profiles.size && goals.distinctBy { it.id }.size==goals.size)
            dao.replaceConfiguration(settings,rules,profiles,goals)
        } finally { clear.fill(0) }
    }
    suspend fun writeCsv(dao: ReTimeDao,out: OutputStream) {
        val days=dao.days(36500)
        val revised=dao.timelineV2Keys().map { it.removePrefix("timeline.v2:") }.toSet()
        // This explicitly exports observed per-app durations, not a complete device-screen metric.
        out.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine("data,fuso,app,duracao_ms,aberturas_observadas,qualidade")
            days.chunked(300).forEach { chunk ->
                val byKey=chunk.associateBy { it.key }
                dao.appDays(chunk.map { it.key }).sortedBy { it.dayKey }.forEach { row ->
                    val day=byKey[row.dayKey] ?: return@forEach
                    writer.appendLine(listOf(csvCell(day.date),csvCell(day.zone),csvCell(row.name),row.millis.toString(),if(row.dayKey in revised) row.openings?.toString().orEmpty() else "",if(row.dayKey in revised)"estimada_v2" else "estimada_anterior").joinToString(","))
                }
            }
        }
    }
}

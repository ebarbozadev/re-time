package com.ebarbozadev.retime.shared

val defaultCategories=listOf("Redes sociais","Comunicação","Entretenimento","Educação","Produtividade","Jogos","Finanças","Compras","Ferramentas","Sistema")
val defaultClassifications=listOf("Produtivo","Lazer","Distração","Neutro")

enum class TaxonomyKind { Category, Classification }
enum class TaxonomyOperation { Create, Rename, Merge, Delete, Up, Down }
data class TaxonomyChange(val kind:TaxonomyKind,val operation:TaxonomyOperation,val source:String="",val target:String="")
data class OrganizationSuggestion(val category:String,val classification:String)

/** Suggestions are local and never applied without confirmation. */
fun suggestOrganization(id:String,system:Boolean=false):OrganizationSuggestion? = when(id.lowercase()) {
    "com.instagram.android","com.zhiliaoapp.musically","com.ss.android.ugc.trill","com.facebook.katana","com.twitter.android" -> OrganizationSuggestion("Redes sociais","Distração")
    "com.whatsapp","com.whatsapp.w4b","org.telegram.messenger","com.google.android.apps.messaging","com.discord" -> OrganizationSuggestion("Comunicação","Neutro")
    "com.netflix.mediaclient","com.google.android.youtube","com.spotify.music","com.amazon.avod.thirdpartyclient" -> OrganizationSuggestion("Entretenimento","Lazer")
    "com.duolingo","org.khanacademy.android" -> OrganizationSuggestion("Educação","Produtivo")
    "com.google.android.apps.docs","com.google.android.apps.docs.editors.docs","com.google.android.apps.docs.editors.sheets","com.microsoft.office.word","notion.id" -> OrganizationSuggestion("Produtividade","Produtivo")
    else -> if(system) OrganizationSuggestion("Sistema","Neutro") else null
}

fun taxonomyName(raw:String):String = raw.trim().replace(Regex("\\s+")," ")
fun taxonomyNames(values:List<String>):List<String> = values.map(::taxonomyName).filter { it.isNotBlank() }.distinctBy { it.lowercase() }
fun validTaxonomyName(name:String):Boolean = name.isNotBlank() && name.length<=60 && name.none { it.code<32 || it.code in 127..159 }
fun taxonomyRegistry(stored:String?,defaults:List<String>,existing:List<String>):List<String> =
    taxonomyNames((stored?.split("\n") ?: defaults)+existing)

fun taxonomyResult(current:List<String>,change:TaxonomyChange):List<String>? {
    val source=current.firstOrNull { it==change.source }
    val target=taxonomyName(change.target)
    val conflict=current.firstOrNull { it.equals(target,true) && it!=source }
    return when(change.operation) {
        TaxonomyOperation.Create -> if(validTaxonomyName(target)&&current.none { it.equals(target,true) }) current+target else null
        TaxonomyOperation.Rename -> if(source!=null&&validTaxonomyName(target)&&conflict==null&&source!=target) current.map { if(it==source)target else it } else null
        TaxonomyOperation.Merge -> if(source!=null&&conflict!=null) current.filterNot { it==source } else null
        TaxonomyOperation.Delete -> if(source!=null) current.filterNot { it==source } else null
        TaxonomyOperation.Up,TaxonomyOperation.Down -> if(source==null) null else {
            val at=current.indexOf(source);val to=at+if(change.operation==TaxonomyOperation.Up) -1 else 1
            if(to !in current.indices) null else current.toMutableList().apply { val item=removeAt(at);add(to,item) }
        }
    }
}

fun profileStatus(s:ProductState,profile:ProfileRecord):String {
    if(s.rules.none { it.profile==profile.id && it.enabled }) return "Pendente de regras"
    if(!profile.enabled) return "Desativado"
    if(!s.interventionConsent || !s.interventionReady || s.access!=UsageAccess.Authorized) return "Permissão pendente"
    return if(profile.id in s.currentProfiles()) "Em execução" else "Agendado"
}

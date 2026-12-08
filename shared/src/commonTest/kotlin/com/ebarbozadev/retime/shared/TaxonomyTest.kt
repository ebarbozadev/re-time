package com.ebarbozadev.retime.shared

import kotlin.test.*

class TaxonomyTest {
    @Test fun noDuplicateNames() {
        assertEquals(listOf("Redes sociais","Lazer"),taxonomyNames(listOf(" Redes   sociais ","redes sociais","Lazer")))
        assertNull(taxonomyResult(defaultCategories,TaxonomyChange(TaxonomyKind.Category,TaxonomyOperation.Create,target=" redes sociais ")))
    }
    @Test fun createRenameMergeDeleteAndOrder() {
        val names=listOf("A","B","C")
        assertEquals(listOf("A","B","C","D"),taxonomyResult(names,TaxonomyChange(TaxonomyKind.Category,TaxonomyOperation.Create,target="D")))
        assertEquals(listOf("X","B","C"),taxonomyResult(names,TaxonomyChange(TaxonomyKind.Category,TaxonomyOperation.Rename,"A","X")))
        assertEquals(listOf("B","C"),taxonomyResult(names,TaxonomyChange(TaxonomyKind.Category,TaxonomyOperation.Merge,"A","B")))
        assertEquals(listOf("A","C"),taxonomyResult(names,TaxonomyChange(TaxonomyKind.Category,TaxonomyOperation.Delete,"B")))
        assertEquals(listOf("B","A","C"),taxonomyResult(names,TaxonomyChange(TaxonomyKind.Category,TaxonomyOperation.Up,"B")))
    }
    @Test fun explicitEmptyRegistryDoesNotRestoreDefaults() {
        assertEquals(emptyList<String>(),taxonomyRegistry("",defaultCategories,emptyList()))
        assertEquals(defaultCategories,taxonomyRegistry(null,defaultCategories,emptyList()))
    }
    @Test fun suggestionsArePackageSpecificAndSeparate() {
        assertEquals(OrganizationSuggestion("Redes sociais","Distração"),suggestOrganization("com.instagram.android"))
        assertEquals(OrganizationSuggestion("Comunicação","Neutro"),suggestOrganization("com.whatsapp"))
        assertNull(suggestOrganization("unknown.app"))
    }
    @Test fun profileDoesNotClaimProtectionWithoutRulesOrPermission() {
        val profile=ProfileRecord("p","Estudo",enabled=true)
        val rule=RuleRecord("r","A",false,RuleKind.Always.name,0,RestrictionLevel.Strict.name,profile="p")
        assertEquals("Pendente de regras",profileStatus(ProductState(),profile))
        val s=ProductState(profiles=listOf(profile),rules=listOf(rule))
        assertEquals("Permissão pendente",profileStatus(s,profile))
        assertEquals("Em execução",profileStatus(s.copy(access=UsageAccess.Authorized,interventionConsent=true,interventionReady=true),profile))
        assertEquals("Desativado",profileStatus(s,profile.copy(enabled=false)))
    }
}

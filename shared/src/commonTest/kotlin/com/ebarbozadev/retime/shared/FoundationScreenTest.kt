package com.ebarbozadev.retime.shared

import kotlin.test.Test
import kotlin.test.assertTrue

class FoundationScreenTest {
    @Test
    fun authorizedDoesNotClaimCollection() {
        assertTrue(accessMessage(UsageAccess.Authorized).contains("ainda não foi implementada"))
    }
    @Test
    fun unsupportedIsExplicit() {
        assertTrue(accessMessage(UsageAccess.Unsupported).contains("ainda não foi implementada"))
    }
}

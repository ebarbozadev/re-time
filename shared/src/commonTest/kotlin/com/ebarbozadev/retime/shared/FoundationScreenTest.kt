package com.ebarbozadev.retime.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FoundationScreenTest {
    @Test fun authorizedDoesNotClaimCompleteCollection() {
        assertTrue(accessMessage(UsageAccess.Authorized).contains("dependem dos eventos"))
    }
    @Test fun unauthorizedDirectsToSettings() {
        assertEquals("Autorize o acesso ao uso nas configurações do dispositivo.", accessMessage(UsageAccess.NotAuthorized))
    }
    @Test fun unknownDoesNotClaimAuthorization() {
        assertEquals("Não foi possível verificar a autorização.", accessMessage(UsageAccess.Unknown))
    }
    @Test fun unimplementedPlatformIsExplicit() {
        assertTrue(accessMessage(UsageAccess.Unsupported).contains("ainda não foi implementada"))
    }
}

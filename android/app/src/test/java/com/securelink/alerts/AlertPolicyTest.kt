package com.securelink.alerts

import org.junit.Assert.*
import org.junit.Test

class AlertPolicyTest {
    @Test fun onlyExplicitConsentAndExactPackagesWithDisplayPermission() {
        val policy = AlertPolicy()
        assertFalse(policy.accepts("com.whatsapp") { true })
        policy.enabled = true
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thoughtcrime.securesms")) {
            assertTrue(policy.accepts(pkg) { true })
            assertFalse(policy.accepts(pkg) { false })
        }
        assertFalse(policy.accepts("com.whatsapp.clone") { true })
        assertFalse(policy.accepts("com.securelink") { true })
        policy.enabled = false
        assertFalse(policy.accepts("org.telegram.messenger") { true })
    }

    @Test fun duplicatesExpireAndStorageIsBoundedAndClearedOnOptOut() {
        val policy = AlertPolicy()
        policy.enabled = true
        assertTrue(policy.first(1, 0))
        assertFalse(policy.first(1, 59_999))
        assertTrue(policy.first(1, 60_000))
        repeat(64) { assertTrue(policy.first(it + 2, 60_001)) }
        assertTrue(policy.first(1, 60_002))
        policy.enabled = false
        policy.enabled = true
        assertTrue(policy.first(1, 60_003))
    }

    @Test fun ignoredSourcesNeverTouchDisplayServices() {
        val policy = AlertPolicy()
        assertFalse(policy.accepts("com.whatsapp") { error("no consent") })
        policy.enabled = true
        assertFalse(policy.accepts("com.other") { error("not allowed") })
    }
}
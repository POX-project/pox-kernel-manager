package com.pox.kernelmanager.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BuildChannelTest {
    @Test
    fun releasesWearNoBadge() {
        assertNull(BuildChannel.kernelBadge("4.14.357-Pox-v3.0.0", "release"))
        assertNull(BuildChannel.badge("release"))
        assertNull(BuildChannel.kernelBadge("4.14.357-Pox", null))
    }

    @Test
    fun otherChannelsAreNamed() {
        assertEquals("BETA", BuildChannel.kernelBadge("4.14.357-Pox-v3.0.0-beta", null))
        assertEquals("ALPHA", BuildChannel.kernelBadge("4.14.357-Pox-v3.0.0-alpha", "release"))
        assertEquals("CUSTOM", BuildChannel.kernelBadge("4.14.357-Pox", "custom"))
    }
}

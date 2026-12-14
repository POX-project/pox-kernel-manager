package com.pox.kernelmanager.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResourceAndOverclockTest {
    @Test
    fun cpuUsageUsesDeltasAndDoesNotCountGuestTimeTwice() {
        val first = HardwareRepository.parseCpuTicks("cpu  30 0 10 60 0 0 0 0 5 0\n")
        val second = HardwareRepository.parseCpuTicks("cpu  50 0 20 100 10 0 0 0 15 0\n")

        requireNotNull(first)
        requireNotNull(second)
        assertEquals(37, second.usageSince(first))
        assertNull(first.usageSince(second))
        assertNull(HardwareRepository.parseCpuTicks("cpu0 1 2 3 4"))
    }

    @Test
    fun acceptsOnlyTheTwoKernelProfileCeilings() {
        assertEquals(OverclockLimits(), OverclockRepository.parseLimits("0 0\n"))
        assertEquals(OverclockLimits(2080000, 2133000), OverclockRepository.parseLimits("2080000 2133000"))
        assertEquals(OverclockLimits(2080000, 2133000, 900000), OverclockRepository.parseLimits("2080000 2133000 900000"))
        assertNull(OverclockRepository.parseLimits("2080000 2133000 900000 1"))
        assertNull(OverclockRepository.parseLimits("-1 0"))
        // Unrooted kernels report it as one line of pox_config.
        assertEquals(OverclockLimits(2080000, 0), OverclockRepository.parseConfig("usb_cdrom=0\noverclock=2080000 0\n"))
        assertNull(OverclockRepository.parseConfig("usb_cdrom=0\n"))
    }
}

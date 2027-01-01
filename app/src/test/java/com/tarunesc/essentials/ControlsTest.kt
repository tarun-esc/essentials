package com.tarunesc.essentials

import org.junit.Assert.*
import org.junit.Test

class ControlsTest {
    @Test fun localPairingInputs() {
        assertTrue(validCode("003281"))
        listOf("12345","1234567","１２３４５６","12 345","a23456").forEach { assertFalse(validCode(it)) }
        assertEquals(39111,validPort("39111"))
        listOf("localhost:3333","80","77777","-3456","3333;","65536").forEach { assertNull(validPort(it)) }
    }
    @Test fun physicalInputOnly() {
        val devices="add device 1: /dev/input/event2\n  name:   \"touch\"\nadd device 2: /dev/input/event0\n  name:  \"gpio-keys\""
        assertEquals("/dev/input/event0",gpioDevice(devices))
        assertNull(gpioDevice(devices.replace("event0","event0;echo x")))
        assertNull(gpioDevice(devices.replace("gpio-keys","keyboard")))
    }
    @Test fun onlyChangedAppsMayBeRestored() {
        val space=spacePackages.first()
        assertEquals(listOf(space),spaceTargets(true,setOf(space,"third.party"),emptySet()))
        assertEquals(listOf(space),spaceTargets(false,emptySet(),setOf(space,"third.party")))
        assertTrue(spaceTargets(false,emptySet(),emptySet()).isEmpty())
    }
    @Test fun silentModeRequiresExplicitSafePolicy() {
        val policy="  mVolumePolicy=VolumePolicy[volumeDownToEnterSilent=false,volumeUpToExitSilent=false,doNotDisturbWhenSilent=false,vibrateToSilentDebounce=400]"
        assertTrue(safeMutePolicy(policy))
        assertFalse(safeMutePolicy(policy.replace("=false","=true")))
        assertFalse(safeMutePolicy("doNotDisturbWhenSilent=false"))
        assertFalse(safeMutePolicy("Unknown option"))
        assertFalse(safeMutePolicy(policy+"\n"+policy.replace("=false","=true")))
    }
    @Test fun cycleOrder() {
        assertEquals(RingState.VIBRATE,nextSound(RingState.RING))
        assertEquals(RingState.MUTE,nextSound(RingState.VIBRATE))
        assertEquals(RingState.RING,nextSound(RingState.MUTE))
    }
}

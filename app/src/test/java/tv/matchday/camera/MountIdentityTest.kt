package tv.matchday.camera

import org.junit.Assert.*
import org.junit.Test

class MountIdentityTest {
    @Test fun onlyRememberedMountCanReconnect() {
        val saved = MountIdentity.id("AA:BB:CC:DD:EE:01")
        val same = MountIdentity.id("aa:bb:cc:dd:ee:01")
        val other = MountIdentity.id("AA:BB:CC:DD:EE:02")
        assertTrue(MountIdentity.matches(saved, same))
        assertFalse(MountIdentity.matches(saved, other))
        assertFalse(MountIdentity.matches(null, other))
        assertFalse(saved.contains(":"))
    }
}

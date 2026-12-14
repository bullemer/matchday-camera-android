package tv.matchday.camera

import java.util.UUID

/** Stable across phones for a stable BLE address. Never send the raw address to the dashboard. */
internal object MountIdentity {
    fun matches(saved: String?, candidate: String): Boolean = saved != null && saved == candidate

    fun id(address: String): String =
        UUID.nameUUIDFromBytes("matchday:chameleon:${address.uppercase()}".toByteArray()).toString()
}

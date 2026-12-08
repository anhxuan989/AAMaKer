package net.prototux.aare.aap

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A head unit that sends its service discovery response in the clear after TLS (#418, a Sony XAV). */
class PlaintextDiscoveryTest {
    @Test
    fun onlyTheAwaitedDiscoveryResponseIsTakenInTheClear() {
        fun msg(id: Int, channel: Int = 0, control: Boolean = false) =
            AapMessage(channel, control, encrypted = false, id = id, body = ByteArray(0))
        val discovery = ControlMsg.SERVICE_DISCOVERY_RESPONSE
        assertTrue(acceptsPlaintextDiscovery(msg(discovery), AapSession.State.DISCOVERY))
        // Once it's in, a second one isn't.
        assertFalse(acceptsPlaintextDiscovery(msg(discovery), AapSession.State.OPENING))
        assertFalse(acceptsPlaintextDiscovery(msg(discovery), AapSession.State.RUNNING))
        // Nothing else, and not on a service channel.
        assertFalse(acceptsPlaintextDiscovery(msg(ControlMsg.PING_REQUEST), AapSession.State.DISCOVERY))
        assertFalse(acceptsPlaintextDiscovery(msg(ControlMsg.SERVICE_DISCOVERY_UPDATE), AapSession.State.DISCOVERY))
        assertFalse(acceptsPlaintextDiscovery(msg(discovery, channel = 3), AapSession.State.DISCOVERY))
        assertFalse(acceptsPlaintextDiscovery(msg(discovery, control = true), AapSession.State.DISCOVERY))
    }
}

package io.github.codingparsa.orb.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportInfoTest {
    @Test
    fun donationAddressesArePresentAndMatchExpectedNetworks() {
        val byId = SupportInfo.addresses.associateBy { it.id }
        assertEquals(4, SupportInfo.addresses.size)
        assertEquals("TSjwWsZQ9s596NNeufQ65Lw9BBuFdANeSy", byId.getValue("tron").address)
        assertEquals("0xdF8BFFD9F30f5254004Dd5D1e63655A5DF806392", byId.getValue("bnb").address)
        assertEquals("0xdF8BFFD9F30f5254004Dd5D1e63655A5DF806392", byId.getValue("eth").address)
        assertEquals("bc1qdh6a6ds6u5ezug6w379tjc4k20eufyfmrd2802", byId.getValue("btc").address)
        // EVM address is shared by BNB Chain and Ethereum; both labels must be explicit.
        assertTrue(byId.getValue("bnb").network.contains("BEP-20"))
        assertTrue(byId.getValue("eth").network.contains("ERC-20"))
        assertTrue(byId.getValue("tron").network.contains("TRC-20"))
        assertTrue(byId.getValue("btc").network == "BTC")
        for (entry in SupportInfo.addresses) {
            assertTrue(entry.address.isNotBlank())
            assertTrue(entry.titleKey.isNotBlank())
        }
    }
}

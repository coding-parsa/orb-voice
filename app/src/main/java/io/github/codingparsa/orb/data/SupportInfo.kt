package io.github.codingparsa.orb.data

data class SupportAddress(
    val id: String,
    val titleKey: String,
    val network: String,
    val address: String,
)

/** Owner's public donation addresses; only public addresses belong here, never private keys. */
object SupportInfo {
    val addresses: List<SupportAddress> = listOf(
        SupportAddress("tron", "TRON", "USDT / TRC-20", "TSjwWsZQ9s596NNeufQ65Lw9BBuFdANeSy"),
        SupportAddress("bnb", "BNB Smart Chain", "USDT / BEP-20", "0xdF8BFFD9F30f5254004Dd5D1e63655A5DF806392"),
        SupportAddress("eth", "Ethereum", "ETH / ERC-20", "0xdF8BFFD9F30f5254004Dd5D1e63655A5DF806392"),
        SupportAddress("btc", "Bitcoin", "BTC", "bc1qdh6a6ds6u5ezug6w379tjc4k20eufyfmrd2802"),
    )
}

package io.github.pylonmc.rebar.config

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter

object RebarBlockLimits {
    private val config = ConfigSection.copyResource(Rebar, "block-limits.yml")
    private val adapter = ConfigAdapter.MAP.from(
        ConfigAdapter.NAMESPACED_KEY,
        ConfigAdapter.INTEGER
    )

    @JvmField
    val PLAYER_LIMITS = config.get("player", adapter, ::mapOf)

    @JvmField
    val CHUNK_LIMITS = config.get("chunk", adapter, ::mapOf)
}
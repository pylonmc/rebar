package io.github.pylonmc.rebar.culling

import io.github.pylonmc.rebar.config.RebarConfig

class PlayerCullingConfig(
    var updateInterval: Int,
    var hiddenInterval: Int,
    var visibleInterval: Int,

    var alwaysShowRadius: Int,
    var cullRadius: Int,

    var maxOccludingCount: Int
) {
    fun copy(): PlayerCullingConfig {
        return PlayerCullingConfig(
            updateInterval = updateInterval,
            hiddenInterval = hiddenInterval,
            visibleInterval = visibleInterval,
            alwaysShowRadius = alwaysShowRadius,
            cullRadius = cullRadius,
            maxOccludingCount = maxOccludingCount
        )
    }

    fun repairInvalid() = apply {
        updateInterval = updateInterval.coerceIn(RebarConfig.CullingEngineConfig.UPDATE_INTERVAL_LIMIT)
        hiddenInterval = hiddenInterval.coerceIn(RebarConfig.CullingEngineConfig.HIDDEN_INTERVAL_LIMIT)
        visibleInterval = visibleInterval.coerceIn(RebarConfig.CullingEngineConfig.VISIBLE_INTERVAL_LIMIT)
        alwaysShowRadius = alwaysShowRadius.coerceIn(RebarConfig.CullingEngineConfig.ALWAYS_SHOW_RADIUS_LIMIT)
        cullRadius = cullRadius.coerceIn(RebarConfig.CullingEngineConfig.CULL_RADIUS_LIMIT)
        maxOccludingCount = maxOccludingCount.coerceIn(RebarConfig.CullingEngineConfig.MAX_OCCLUDING_COUNT_LIMIT)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PlayerCullingConfig) return false

        if (updateInterval != other.updateInterval) return false
        if (hiddenInterval != other.hiddenInterval) return false
        if (visibleInterval != other.visibleInterval) return false
        if (alwaysShowRadius != other.alwaysShowRadius) return false
        if (cullRadius != other.cullRadius) return false
        if (maxOccludingCount != other.maxOccludingCount) return false

        return true
    }

    override fun hashCode(): Int {
        var result = updateInterval
        result = 31 * result + hiddenInterval
        result = 31 * result + visibleInterval
        result = 31 * result + alwaysShowRadius
        result = 31 * result + cullRadius
        result = 31 * result + maxOccludingCount
        return result
    }
}

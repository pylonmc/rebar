package io.github.pylonmc.rebar.waila

import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.waila.Waila.Companion.wailaConfig
import org.bukkit.entity.Player

class PlayerWailaConfig {
    var player: Player? = null

    var enabled: Boolean = true
        set(value) {
            field = value
            player?.wailaConfig = this
        }

    var vanillaWailaEnabled: Boolean = false
        set(value) {
            field = value
            player?.wailaConfig = this
        }

    var type: Waila.Type = RebarConfig.WailaConfig.DEFAULT_TYPE
        set(value) {
            field = value
            player?.wailaConfig = this
        }

    constructor()

    constructor(enabled: Boolean, vanillaWailaEnabled: Boolean, type: Waila.Type) {
        this.enabled = enabled
        this.vanillaWailaEnabled = vanillaWailaEnabled
        this.type = type
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PlayerWailaConfig) return false

        if (enabled != other.enabled) return false
        if (vanillaWailaEnabled != other.vanillaWailaEnabled) return false
        if (type != other.type) return false

        return true
    }

    override fun hashCode(): Int {
        var result = enabled.hashCode()
        result = 31 * result + vanillaWailaEnabled.hashCode()
        result = 31 * result + type.hashCode()
        return result
    }
}
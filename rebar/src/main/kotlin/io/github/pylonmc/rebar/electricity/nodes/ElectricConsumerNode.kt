package io.github.pylonmc.rebar.electricity.nodes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.github.pylonmc.rebar.util.rebarKey
import it.unimi.dsi.fastutil.booleans.BooleanConsumer
import org.bukkit.persistence.PersistentDataContainer
import java.util.*

class ElectricConsumerNode private constructor(
    id: UUID,
    name: String,
    block: BlockPosition,
    internalConnections: MutableSet<UUID>,
    requiredPower: Double
) : ElectricNode(id, name, block, internalConnections) {

    constructor(
        name: String,
        block: BlockPosition,
        requiredPower: Double
    ) : this(UUID.randomUUID(), name, block, mutableSetOf(), requiredPower)

    override val type = ElectricNodeType.CONSUMER

    /**
     * The amount of power that this consumer requires, measured in watts. Should the network not be able to provide this
     * many watts, [isPowered] will be false and the consumer should not operate.
     */
    var requiredPower = requiredPower
        set(value) {
            if (field != value) {
                network.markDirty()
            }
            field = value
        }

    /**
     * Returns `true` if this consumer is receiving at least as much power as it requires, and `false` otherwise.
     */
    var isPowered: Boolean = false
        @JvmSynthetic
        internal set

    @get:JvmSynthetic
    internal var whenPowerChanges = BooleanConsumer {}
        private set

    /**
     * Called with the new state of [isPowered] whenever it changes. Previous handlers are overwritten.
     * Code inside is safe to modify the network, as this is run after network update.
     */
    fun onPowerChange(action: BooleanConsumer) {
        whenPowerChanges = action
    }

    override fun serialize(pdc: PersistentDataContainer) {
        pdc.set(requiredPowerKey, requiredPower)
    }

    companion object {

        private val requiredPowerKey = rebarKey("required_power", RebarSerializers.DOUBLE)

        @JvmSynthetic
        internal fun deserialize(
            id: UUID,
            name: String,
            block: BlockPosition,
            internalConnections: MutableSet<UUID>,
            pdc: PersistentDataContainer
        ): ElectricConsumerNode {
            val requiredPower = pdc.get(requiredPowerKey)!!
            return ElectricConsumerNode(id, name, block, internalConnections, requiredPower)
        }
    }
}
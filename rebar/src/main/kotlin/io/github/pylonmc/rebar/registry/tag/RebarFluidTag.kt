package io.github.pylonmc.rebar.registry.tag

import io.github.pylonmc.rebar.fluid.RebarFluid
import io.github.pylonmc.rebar.registry.RebarRegistry
import org.bukkit.NamespacedKey

/**
 * A tag that can contains [RebarFluid]s
 */
class RebarFluidTag(private val key: NamespacedKey, fluids: Set<RebarFluid>) : AppendableTag<RebarFluid> {

    constructor(key: NamespacedKey, vararg fluids: RebarFluid) : this(key, fluids.toSet())

    private val fluids = fluids.toMutableSet()

    override fun add(value: RebarFluid) {
        fluids.add(value)
    }

    override fun add(key: NamespacedKey) = add(RebarRegistry.FLUIDS.getOrThrow(key))

    override fun isTagged(item: RebarFluid) = item in fluids
    override fun isTagged(key: NamespacedKey): Boolean = RebarRegistry.FLUIDS.getOrThrow(key) in fluids
    override fun getValues(): Set<RebarFluid> = fluids.toSet()
    override fun getKey(): NamespacedKey = key
}
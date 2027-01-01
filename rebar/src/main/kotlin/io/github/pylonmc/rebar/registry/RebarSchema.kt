package io.github.pylonmc.rebar.registry

import io.github.pylonmc.rebar.util.getAddon
import org.bukkit.Keyed

abstract class RebarSchema<T : Keyed> : Keyed, RegistryHandler {
    abstract val entryClass: Class<out T>

    val addon by lazy {  getAddon(key) }
    abstract val isDisabled: Boolean

    fun <C> isType(clazz: Class<C>): Boolean {
        return clazz.isAssignableFrom(entryClass)
    }

    override fun equals(other: Any?): Boolean =
        key == (other as? RebarSchema<*>)?.key && entryClass == other.entryClass
    override fun hashCode(): Int = key.hashCode()
}
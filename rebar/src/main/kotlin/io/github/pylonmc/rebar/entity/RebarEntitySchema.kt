package io.github.pylonmc.rebar.entity

import io.github.pylonmc.rebar.registry.RebarSchema
import io.github.pylonmc.rebar.util.findConstructorMatching
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import java.lang.invoke.MethodHandle

/**
 * Stores information about a Rebar entity type, including its key, vanilla entity class,
 * and Rebar entity class.
 *
 * You should not need to use this if you are not working on Rebar.
 */
class RebarEntitySchema(
    private val key: NamespacedKey,
    val entityClass: Class<*>,
    override val entryClass: Class<out RebarEntity<*>>,
    isPersistent: Boolean,
) : RebarSchema<RebarEntity<*>>() {

    override val isDisabled = false

    @JvmSynthetic
    internal val loadConstructor: MethodHandle? = if (isPersistent) {
        entryClass.findConstructorMatching(entityClass)
            ?: throw NoSuchMethodException("Entity '$key' (${entryClass.simpleName}) is missing a load constructor (${entityClass.simpleName})")
    } else {
        null
    }

    override fun getKey(): NamespacedKey = key

}
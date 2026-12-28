package io.github.pylonmc.rebar.datatypes.vanilla.providers

import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType

/**
 * 'Hold on, why the hell are we returning an entire PDC instead of a list of primitives???'
 * Well for some reason, lists are only counted as primitives if accompanied by a ListPersistentDataType (wtf) - Idra
 */
class SetPersistentDataType<P, C>(
    elementType: PersistentDataType<P, C>
) : PersistentDataType<PersistentDataContainer, Set<C>> {

    private val setValues = rebarKey("values", PersistentDataType.LIST.listTypeFrom(elementType))

    override fun getPrimitiveType(): Class<PersistentDataContainer> = PersistentDataContainer::class.java

    @Suppress("UNCHECKED_CAST") // Yes, this is cursed; no, there's no way around it afaik
    override fun getComplexType(): Class<Set<C>> = Set::class.java as Class<Set<C>>

    override fun toPrimitive(complex: Set<C>, context: PersistentDataAdapterContext): PersistentDataContainer {
        val pdc = context.newPersistentDataContainer()
        pdc.set(setValues, ArrayList(complex))
        return pdc
    }

    override fun fromPrimitive(primitive: PersistentDataContainer, context: PersistentDataAdapterContext): Set<C> =
        primitive.get(setValues)!!.toMutableSet()

    companion object {
        fun <P, C> setTypeFrom(elementType: PersistentDataType<P, C>): PersistentDataType<PersistentDataContainer, Set<C>> =
            SetPersistentDataType(elementType)
    }
}
package io.github.pylonmc.rebar.datatypes

import io.github.pylonmc.rebar.advancements.AdvancementPlayerData
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType

object AdvancementPlayerDataType :
    PersistentDataType<PersistentDataContainer, AdvancementPlayerData> {
    val ADVANCEMENT_KEY_KEY = rebarKey("advancement_key")
    val COMPLETED_CRITERIA_KEY = rebarKey("completed_criteria")
    val COMPLETE_KEY = rebarKey("complete")

    // Kept so that a new set type isn't created on every read and write
    private val CRITERIA_TYPE = RebarSerializers.SET.setTypeFrom(PersistentDataType.STRING)

    override fun getPrimitiveType(): Class<PersistentDataContainer> = PersistentDataContainer::class.java

    override fun getComplexType(): Class<AdvancementPlayerData> = AdvancementPlayerData::class.java

    override fun toPrimitive(
        complex: AdvancementPlayerData,
        context: PersistentDataAdapterContext
    ): PersistentDataContainer {
        val pdc = context.newPersistentDataContainer()
        pdc.set(ADVANCEMENT_KEY_KEY, RebarSerializers.NAMESPACED_KEY, complex.key)
        pdc.set(COMPLETED_CRITERIA_KEY, CRITERIA_TYPE, complex.completedCriteria)
        pdc.set(COMPLETE_KEY, PersistentDataType.BOOLEAN, complex.completed)
        return pdc
    }

    override fun fromPrimitive(
        primitive: PersistentDataContainer,
        context: PersistentDataAdapterContext
    ): AdvancementPlayerData {
        val advancementKey = primitive.get(ADVANCEMENT_KEY_KEY, RebarSerializers.NAMESPACED_KEY)!!
        val completedCriteria =
            primitive.get(COMPLETED_CRITERIA_KEY, CRITERIA_TYPE)!!
                // SetPersistentDataType always reads into a new mutable set, so there is no need to copy it
                as MutableSet<String>
        val complete = primitive.get(COMPLETE_KEY, PersistentDataType.BOOLEAN)!!
        return AdvancementPlayerData(advancementKey, completedCriteria, complete)
    }
}
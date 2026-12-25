package io.github.pylonmc.rebar.nms.pdc

import org.bukkit.craftbukkit.persistence.CraftPersistentDataAdapterContext
import org.bukkit.craftbukkit.persistence.CraftPersistentDataTypeRegistry
import org.bukkit.persistence.PersistentDataAdapterContext

object RebarAdapterContext : PersistentDataAdapterContext {
    val persistentDataTypeRegistry = CraftPersistentDataTypeRegistry()
    val adapterContext = CraftPersistentDataAdapterContext(persistentDataTypeRegistry)

    override fun newPersistentDataContainer() = adapterContext.newPersistentDataContainer()
}
package io.github.pylonmc.rebar.block

import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.registry.RebarSchema
import io.github.pylonmc.rebar.util.findConstructorMatching
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.github.pylonmc.rebar.util.position.position
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TranslatableComponent
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.block.Block
import org.bukkit.persistence.PersistentDataContainer
import java.lang.invoke.MethodHandle

/**
 * Stores information about a Rebar block type, including its key, material, and class.
 *
 * You should generally not need to use this directly in addons.
 */
class RebarBlockSchema(
    private val key: NamespacedKey,
    val material: Material,
    override val entryClass: Class<out RebarBlock>,
) : RebarSchema<RebarBlock>() {

    override val isDisabled = false

    init {
        check(material.isBlock) { "Material $material is not a block" }
    }

    val defaultItem = RebarRegistry.ITEMS[key]

    val nameTranslationKey: TranslatableComponent
    val loreTranslationKey: TranslatableComponent

    init {
        val type = if (defaultItem != null) "item" else "block"
        val prefix = "${key.namespace}.$type.${key.key}"
        nameTranslationKey = Component.translatable("$prefix.name")
        loreTranslationKey = Component.translatable("$prefix.lore")
    }

    private val createConstructor: MethodHandle = try {
        entryClass.findConstructorMatching(
            Block::class.java,
            BlockCreateContext::class.java
        ) ?: throw NoSuchMethodException(
            "Block '$key' ($entryClass) is missing a create constructor (${javaClass.simpleName}, Block, BlockCreateContext)"
        )
    } catch (e: Exception) {
        throw RuntimeException("Error while finding the create constructor for $key", e)
    }

    private val loadConstructor: MethodHandle = try{
        entryClass.findConstructorMatching(
            Block::class.java,
            PersistentDataContainer::class.java
        ) ?: throw NoSuchMethodException(
            "Block '$key' ($entryClass) is missing a load constructor (${javaClass.simpleName}, Block, PersistentDataContainer)"
        )
    } catch (e: Exception) {
        throw RuntimeException("Error while finding the load constructor for $key", e)
    }

    @JvmSynthetic
    internal fun create(block: Block, context: BlockCreateContext): RebarBlock {
        schemaCache[block.position] = this
        return createConstructor.invoke(block, context) as RebarBlock
    }

    @JvmSynthetic
    internal fun load(block: Block, pdc: PersistentDataContainer): RebarBlock {
        schemaCache[block.position] = this
        return loadConstructor.invoke(block, pdc) as RebarBlock
    }

    override fun getKey(): NamespacedKey = key

    companion object {

        // This exists to avoid having to pass a key to the RebarBlock constructor
        internal val schemaCache: MutableMap<BlockPosition, RebarBlockSchema> = mutableMapOf()
    }
}

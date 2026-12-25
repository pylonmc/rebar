package io.github.pylonmc.rebar.block

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.block.context.BlockBreakContext
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.util.getOrSupply
import net.kyori.adventure.text.Component
import org.bukkit.Chunk
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import java.util.concurrent.ConcurrentHashMap

object RebarChunkOwnership {
    @JvmStatic
    val CHUNK_OWNERSHIP_KEY = NamespacedKey(Rebar, "chunk_ownership")

    private val serializer = RebarSerializers.MAP.mapTypeFrom(
        RebarSerializers.NAMESPACED_KEY,
        RebarSerializers.INTEGER
    )

    @JvmSynthetic
    fun add(key: NamespacedKey, ctx: BlockCreateContext) {
        val chunk = ctx.block.chunk
        val data = getData(chunk)
        val newValue = data.getOrDefault(key, 0) + 1
        data[key] = newValue
        saveData(chunk, data)
    }

    fun canAdd(key: NamespacedKey, ctx: BlockCreateContext): Boolean {
        val chunkBlockLimit = limitOf(key)
        if (chunkBlockLimit < 0) return true

        val chunk = ctx.block.chunk
        val data = getData(chunk)
        return  chunkBlockLimit >= data.getOrDefault(key, 0) + 1
    }

    @JvmSynthetic
    fun remove(key: NamespacedKey, ctx: BlockBreakContext) {
        val chunk = ctx.block.chunk
        val data = getData(chunk)
        val newValue = maxOf(data.getOrDefault(key, 0) - 1, 0)
        data[key] = newValue
        saveData(chunk, data)
    }

    @JvmStatic
    fun limitOf(key: NamespacedKey): Int {
        val section = ConfigSection.fromSettings(key)
        return section.get($$"rebar$chunk-block-limit", ConfigAdapter.INTEGER, -1)
    }

    @JvmStatic
    fun getData(chunk: Chunk) = chunk.persistentDataContainer.getOrSupply(CHUNK_OWNERSHIP_KEY, serializer, ::ConcurrentHashMap).toMutableMap()

    private fun saveData(chunk: Chunk, map: Map<NamespacedKey, Int>) {
        chunk.persistentDataContainer[CHUNK_OWNERSHIP_KEY, serializer] = map
    }

    @JvmSynthetic
    fun processedPlacing(key: NamespacedKey, context: BlockCreateContext): RebarBlockResult {
        if (context !is BlockCreateContext.PlayerPlace) return RebarBlockResult.IGNORE
        val player = context.player

        if (canAdd(key, context)) {
            return RebarBlockResult.ALLOW
        }

        val chunkBlockLimit = limitOf(key)
        player.sendMessage(
            Component.translatable(
                "rebar.message.rebar_block_limit.chunk_limit",
                RebarArgument.of("limit", chunkBlockLimit)
            )
        )

        return RebarBlockResult.DENY
    }

    fun sendError(player: Player, key: NamespacedKey) {
        val chunkBlockLimit = limitOf(key)
        player.sendMessage(
            Component.translatable(
                "rebar.message.rebar_block_limit.chunk_limit",
                RebarArgument.of("limit", chunkBlockLimit)
            )
        )
    }
}
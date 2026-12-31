package io.github.pylonmc.rebar.block.ownership

import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.config.RebarBlockLimits
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.github.pylonmc.rebar.util.position.ChunkPosition
import net.kyori.adventure.text.Component
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

object RebarChunkOwnership {

    fun canPlayerPlace(player: Player?, key: NamespacedKey, pos: ChunkPosition): Boolean {
        if (player?.hasPermission("rebar.ownership-ignore-limits.chunk") ?: false) return true

        val chunkBlockLimit = limitOf(key)
        if (chunkBlockLimit < 0) return true

        val schema = RebarRegistry.BLOCKS[key] ?: throw RuntimeException("Should not happen")
        val amount = BlockStorage.getByChunk(pos, schema).size
        return  chunkBlockLimit >= amount + 1
    }

    @JvmStatic
    fun limitOf(key: NamespacedKey): Int {
        return RebarBlockLimits.CHUNK_LIMITS.getOrDefault(key, -1)
    }

    fun sendError(player: Player?, key: NamespacedKey) {
        val chunkBlockLimit = limitOf(key)
        player?.sendMessage(
            Component.translatable(
                "rebar.message.rebar_block_limit.chunk_limit",
                RebarArgument.of("limit", chunkBlockLimit),
                RebarArgument.of("block-name",
                    RebarRegistry.BLOCKS[key]?.nameTranslationKey
                        ?: Component.translatable("rebar.message.rebar_block_limit.unknown_block")
                )
            )
        )
    }
}
package io.github.pylonmc.rebar.block.ownership

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.block.RebarBlockProcessingResult
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.config.RebarBlockLimits
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.github.pylonmc.rebar.util.position.ChunkPosition
import io.github.pylonmc.rebar.util.position.position
import net.kyori.adventure.text.Component
import org.bukkit.Chunk
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.bukkit.persistence.PersistentDataType
import java.util.concurrent.ConcurrentHashMap
import kotlin.collections.iterator

class RebarChunkOwnership {

    private val keyBlockPosMap = ConcurrentHashMap<ChunkPosition, MutableMap<NamespacedKey, MutableList<BlockPosition>>>()
    private val blockPosMap = ConcurrentHashMap<ChunkPosition, MutableMap<BlockPosition, NamespacedKey>>()

    private constructor()

    private constructor(chunkMap: Map<ChunkPosition, Map<NamespacedKey, List<BlockPosition>>>) {
        for ((chunk, map) in chunkMap) {
            keyBlockPosMap[chunk] = mutableMapOf()
            blockPosMap[chunk] = mutableMapOf()
            for ((ns, posList) in map) {
                keyBlockPosMap[chunk]!![ns] = mutableListOf()
                for (pos in posList) {
                    keyBlockPosMap[chunk]!![ns]!!.add(pos)
                    blockPosMap[chunk]!![pos] = ns
                }
            }
        }
    }

    fun add(key: NamespacedKey, pos: BlockPosition) {
        val chunk = pos.chunk
        keyBlockPosMap
            .getOrPut(chunk, ::mutableMapOf)
            .getOrPut(key, ::mutableListOf)
            .add(pos)
        blockPosMap
            .getOrPut(chunk, ::mutableMapOf)[pos] = key
        refreshPDC()
    }

    fun canPlayerPlace(player: Player, key: NamespacedKey, chunk: Chunk): Boolean {
        if (player.hasPermission("rebar.ownership-ignore-limits.chunk")) return true

        val chunkBlockLimit = limitOf(key)
        if (chunkBlockLimit < 0) return true

        val pos = chunk.position
        val amount = keyBlockPosMap[pos]?.get(key)?.size ?: 0
        return  chunkBlockLimit >= amount + 1
    }

    fun remove(pos: BlockPosition) {
        val chunk = pos.chunk

        val key = blockPosMap[chunk]?.get(pos) ?: return
        keyBlockPosMap[chunk]?.get(key)?.remove(pos)
        blockPosMap[chunk]?.remove(pos)
        refreshPDC()
    }

    private fun refreshPDC() {
        Rebar.SERVER_STORAGE[CHUNK_OWNERSHIP_KEY, DataType] = this
    }

    // don't use chunk's PDC otherwise it might cause a huge number of chunks to be loaded without any real need for it
    private object DataType : PersistentDataType<PersistentDataContainer, RebarChunkOwnership> {
        private val serializer = RebarSerializers.MAP.mapTypeFrom(
            RebarSerializers.CHUNK_POSITION,
            RebarSerializers.MAP.mapTypeFrom(
                RebarSerializers.NAMESPACED_KEY,
                RebarSerializers.LIST.listTypeFrom(RebarSerializers.BLOCK_POSITION)
            )
        )

        override fun getPrimitiveType(): Class<PersistentDataContainer> = PersistentDataContainer::class.java

        override fun getComplexType(): Class<RebarChunkOwnership> = RebarChunkOwnership::class.java

        override fun fromPrimitive(
            primitive: PersistentDataContainer,
            context: PersistentDataAdapterContext
        ): RebarChunkOwnership {
            val map = serializer.fromPrimitive(primitive, context);
            return RebarChunkOwnership(map)
        }

        override fun toPrimitive(
            complex: RebarChunkOwnership,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer {
            return serializer.toPrimitive(complex.keyBlockPosMap, context)
        }
    }

    companion object {
        @JvmStatic
        val CHUNK_OWNERSHIP_KEY = NamespacedKey(Rebar, "chunk_ownership")

        @JvmStatic
        fun getOwnership(): RebarChunkOwnership {
            var result = Rebar.SERVER_STORAGE[CHUNK_OWNERSHIP_KEY, DataType]
            if (result == null) {
                result = RebarChunkOwnership()
                result.refreshPDC()
            }

            return result
        }

        @JvmStatic
        fun limitOf(key: NamespacedKey): Int {
            return RebarBlockLimits.CHUNK_LIMITS.getOrDefault(key, -1)
        }

        @JvmSynthetic
        fun processedPlacing(key: NamespacedKey, context: BlockCreateContext): RebarBlockProcessingResult {
            if (context !is BlockCreateContext.PlayerPlace) return RebarBlockProcessingResult.IGNORE

            val ownership = getOwnership()
            if (ownership.canPlayerPlace(context.player, key, context.block.chunk)) {
                return RebarBlockProcessingResult.ALLOW
            }

            return RebarBlockProcessingResult.DENY
        }

        fun processRemoval(blockPosition: BlockPosition) {
            val ownership = getOwnership()
            ownership.remove(blockPosition)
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
}